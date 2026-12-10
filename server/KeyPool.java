import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Thread-safe pool of Gemini API keys with automatic failover (rule 4: plain arrays only).
 *
 * Behavior:
 * - Keys come from environment variables GEMINI_API_KEY_1..N, then gemini-api-key.txt
 *   (one key per line), then a single key file. Keys never leave the server.
 * - On HTTP 429 the key is put on cooldown until Google's retryDelay (or a default
 *   backoff) and the next key is tried immediately.
 * - On HTTP 5xx or timeouts the SAME call is retried (transient server-side errors),
 *   then the next key is tried.
 * - Cooldowns expire automatically, restoring keys to the available pool.
 * - All state is guarded by a single lock so simultaneous player requests
 *   never corrupt the rotation.
 */
public class KeyPool {

    private static final int MAX_KEYS = 20;
    private static final long DEFAULT_COOLDOWN_MS = 60_000L; // 1 min if Google gives no retryDelay
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(60);
    private static final java.net.http.HttpClient HTTP = java.net.http.HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .build();

    // --- rotation state (guarded by lock) ---
    private final String[] keys = new String[MAX_KEYS];
    private final long[] cooldownUntil = new long[MAX_KEYS];
    private int keyCount = 0;
    private int roundRobin = 0; // start position so different players don't pile on the same key

    private static final KeyPool INSTANCE = new KeyPool();

    private KeyPool() {
        loadKeys();
    }

    private KeyPool(boolean skipLoad) {} // temporary pool for player keys (no file/env loading)

    public static KeyPool get() { return INSTANCE; }

    /** Validates and uses a player-supplied key for ONE request without storing it. */
    public static GeminiClient.Result trySingleKey(String key, String prompt) {
        KeyPool tmp = new KeyPool(true);
        tmp.addKey(key);
        try {
            return tmp.askWithFailover(prompt);
        } catch (NoKeysAvailableException e) {
            return null; // player's key is rate-limited or invalid
        }
    }

    /** Accepts a key at runtime (program argument). */
    public synchronized void acceptRuntimeKey(String k) {
        if (k != null && !k.isBlank()) addKey(k);
        runtimeKey = k;
    }

    private String runtimeKey;

    public static boolean hasRuntimeKey() {
        return INSTANCE.runtimeKey != null && !INSTANCE.runtimeKey.isBlank();
    }

    /** Loads keys from env vars (GEMINI_API_KEY_1..10), then API_KEY_SETUP.txt / gemini-api-key.txt. */
    private void loadKeys() {
        for (int i = 1; i <= 10; i++) {
            String env = System.getenv("GEMINI_API_KEY_" + i);
            if (env != null && !env.isBlank()) addKey(env.trim());
        }
        // also support the plain GEMINI_API_KEY var
        String single = System.getenv("GEMINI_API_KEY");
        if (single != null && !single.isBlank()) addKey(single.trim());
        // API_KEY_SETUP.txt — the user-friendly setup file (has instructions + markers)
        loadFile(Path.of("API_KEY_SETUP.txt"));
        // API_KEY_SETUP_LOCAL.txt — a user's private copy (so the template stays clean for git)
        loadFile(Path.of("API_KEY_SETUP_LOCAL.txt"));
        // gemini-api-key.txt — plain one-key-per-line file (power users / legacy)
        loadFile(Path.of("gemini-api-key.txt"));
    }

    /** Reads key lines from a file. Accepts: bare key lines, keys inside <YOUR_KEY_HERE>
     *  markers, and skips instruction text (only lines that look like real keys are used). */
    private void loadFile(Path f) {
        try {
            if (!Files.exists(f)) return;
            boolean inMarker = false;
            for (String raw : Files.readAllLines(f, StandardCharsets.UTF_8)) {
                String line = raw.trim();
                if (line.isEmpty()) continue;
                if (line.contains("PASTE YOUR KEY ON THE LINE BELOW")) { inMarker = true; continue; }
                if (line.contains("PASTE YOUR KEY ON THE LINE ABOVE")) { inMarker = false; continue; }
                if (line.contains("PASTE YOUR KEY")) continue; // other instruction lines
                if (line.startsWith("<") && line.endsWith(">")) {
                    // the placeholder between markers — not a real key
                    continue;
                }
                if (isKeyLine(line, inMarker)) addKey(line);
            }
        } catch (IOException ignored) {}
    }

    /** A line counts as a key if it's inside the markers, or looks like a real key token. */
    private static boolean isKeyLine(String line, boolean inMarker) {
        if (inMarker) return !line.startsWith("STEP") && !line.startsWith("---") && !line.startsWith("=");
        // outside markers: accept only lines that look like actual API keys
        return line.startsWith("AIza") || line.startsWith("AQ.") || line.startsWith("sk-");
    }

    private synchronized void addKey(String k) {
        for (int i = 0; i < keyCount; i++) {
            if (keys[i].equals(k)) return; // dedupe
        }
        if (keyCount < MAX_KEYS) keys[keyCount++] = k;
    }

    /** One attempt with a specific key. Throws NoKeysAvailableException if none are free. */
    public GeminiClient.Result askWithFailover(String prompt) throws NoKeysAvailableException {
        List<Integer> order;
        long now;
        synchronized (this) {
            now = System.currentTimeMillis();
            pruneCooldowns(now);
            if (keyCount == 0) throw new NoKeysAvailableException("No API keys are configured on the server.");
            if (availableCount() == 0) {
                long waitMs = soonestRecovery(now) - now;
                throw new NoKeysAvailableException(String.format(
                    "All API keys are rate-limited right now. The pool resets automatically — try again in about %d min %02d sec.",
                    waitMs / 60000, (waitMs % 60000) / 1000));
            }
            // build a try-order: round-robin start, skipping keys on cooldown
            order = new ArrayList<>();
            for (int i = 0; i < keyCount; i++) {
                int idx = (roundRobin + i) % keyCount;
                if (cooldownUntil[idx] <= now) order.add(idx);
            }
            roundRobin = (roundRobin + 1) % Math.max(1, keyCount);
        }

        Exception lastTransient = null;
        for (int idx : order) {
            // per-attempt retries for transient errors (5xx/timeouts), then fail over
            for (int attempt = 0; attempt < 2; attempt++) {
                AttemptResult r = tryKey(idx, prompt);
                if (r.result != null) return r.result;
                if (r.rateLimited) {
                    // 429: put this key on cooldown and move to the next key immediately
                    synchronized (this) {
                        cooldownUntil[idx] = r.cooldownUntil;
                    }
                    break; // next key
                }
                // transient (5xx / timeout / network): brief pause, retry same key once
                lastTransient = r.error;
                try { Thread.sleep(2000); } catch (InterruptedException ignored) { return null; }
            }
        }
        // every available key failed with transient errors — tell the caller honestly
        NoKeysAvailableException ex = new NoKeysAvailableException(
                "The AI service is temporarily unavailable (server errors). Please try again in a few seconds.");
        ex.initCause(lastTransient);
        throw ex;
    }

    // ----- per-call outcome -----
    private static class AttemptResult {
        final GeminiClient.Result result; // null on failure
        final boolean rateLimited;
        final long cooldownUntil;
        final Exception error;
        AttemptResult(GeminiClient.Result result, boolean rateLimited, long cooldownUntil, Exception error) {
            this.result = result; this.rateLimited = rateLimited;
            this.cooldownUntil = cooldownUntil; this.error = error;
        }
    }

    private AttemptResult tryKey(int idx, String prompt) {
        String url = "https://generativelanguage.googleapis.com/v1beta/models/"
                + GeminiClient.MODEL + ":generateContent?key=" + keys[idx];
        StringBuilder body = new StringBuilder();
        body.append("{\"contents\":[{\"role\":\"user\",\"parts\":[{\"text\":")
            .append(GeminiClient.jsonEscape(prompt))
            .append("}]}]}");

        try {
            java.net.http.HttpRequest req = java.net.http.HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(REQUEST_TIMEOUT)
                    .header("Content-Type", "application/json")
                    .POST(java.net.http.HttpRequest.BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8))
                    .build();
            java.net.http.HttpResponse<String> resp = HTTP.send(req, java.net.http.HttpResponse.BodyHandlers.ofString());
            int code = resp.statusCode();
            if (code == 200) {
                String json = resp.body();
                String text = GeminiClient.extractText(json);
                if (text == null || text.isEmpty()) {
                    return new AttemptResult(null, false, 0, new Exception("empty AI response"));
                }
                String[] sources = GeminiClient.extractSources(json);
                int n = 0;
                for (int i = 0; i < sources.length; i += 2) {
                    if (sources[i] != null && !sources[i].isEmpty()) n++;
                }
                return new AttemptResult(new GeminiClient.Result(text, sources, n), false, 0, null);
            }
            String err = resp.body();
            if (code == 429) {
                long cd = parseRetryDelay(err, DEFAULT_COOLDOWN_MS);
                System.out.println("[KeyPool] key #" + (idx + 1) + " rate-limited; cooldown " + (cd / 60000) + " min");
                return new AttemptResult(null, true, System.currentTimeMillis() + cd, null);
            }
            if (code >= 500) {
                System.out.println("[KeyPool] key #" + (idx + 1) + " server error " + code);
                return new AttemptResult(null, false, 0, new IOException("HTTP " + code));
            }
            // other 4xx (bad key etc.): disable this key for the whole runtime — it will never work
            System.out.println("[KeyPool] key #" + (idx + 1) + " permanently rejected (HTTP " + code + "); disabling");
            synchronized (this) { cooldownUntil[idx] = Long.MAX_VALUE; }
            return new AttemptResult(null, true, Long.MAX_VALUE, null);
        } catch (IOException | InterruptedException e) {
            System.out.println("[KeyPool] key #" + (idx + 1) + " " + e.getClass().getSimpleName() + ": " + e.getMessage());
            return new AttemptResult(null, false, 0, e);
        }
    }

    /** Parses Google's retryDelay ("123s") out of an error body; falls back to a default. */
    private static long parseRetryDelay(String errBody, long defMs) {
        try {
            int i = errBody.indexOf("\"retryDelay\"");
            if (i >= 0) {
                int q = errBody.indexOf('"', errBody.indexOf(':', i) + 1);
                int q2 = errBody.indexOf('"', q + 1);
                String v = errBody.substring(q + 1, q2).replace("s", "");
                return (long) (Double.parseDouble(v) * 1000);
            }
        } catch (Exception ignored) {}
        return defMs;
    }

    private synchronized void pruneCooldowns(long now) {
        for (int i = 0; i < keyCount; i++) {
            if (cooldownUntil[i] != Long.MAX_VALUE && cooldownUntil[i] <= now) cooldownUntil[i] = 0;
        }
    }

    private synchronized int availableCount() {
        long now = System.currentTimeMillis();
        int n = 0;
        for (int i = 0; i < keyCount; i++) {
            if (cooldownUntil[i] <= now && cooldownUntil[i] != Long.MAX_VALUE) n++;
        }
        return n;
    }

    private synchronized long soonestRecovery(long now) {
        long soonest = Long.MAX_VALUE;
        for (int i = 0; i < keyCount; i++) {
            if (cooldownUntil[i] != Long.MAX_VALUE && cooldownUntil[i] > now && cooldownUntil[i] < soonest) {
                soonest = cooldownUntil[i];
            }
        }
        return soonest == Long.MAX_VALUE ? now : soonest;
    }

    /** True if at least one usable key exists. */
    public static boolean enabled() { return INSTANCE.keyCount > 0; }
}
