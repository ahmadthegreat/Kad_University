import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Per-browser game state, persisted to a JSON text file keyed by a client-generated player id.
 * Uses parallel plain arrays with counters (rule 4: no Java Collections, no java.util storage).
 */
public class PlayerStore {
    private static final Path DIR = Path.of("unipacks-data");
    private static final int MAX_UNIS = 200;

    public static class Player {
        public int coins = GameService.START_COINS;
        public int totalCards = 0;
        public int packsOpened = 0;
        /** Epoch millis of the last passive-income accrual. */
        public long lastTick = System.currentTimeMillis();
        /** Sliding window of premium-pack open times (epoch millis) for the 5/hour limit. */
        public long[] premiumTimes = new long[50];
        public int premiumCount = 0;

        /**
         * Records a premium pack open into the sliding window and prunes entries
         * older than one hour. Returns how many opens remain in the current window.
         */
        public int recordPremiumOpen(long now) {
            long cutoff = now - 3_600_000L;
            // prune expired entries (times are in insertion order; prune from the front)
            int keep = 0;
            for (int i = 0; i < premiumCount; i++) {
                if (premiumTimes[i] >= cutoff) premiumTimes[keep++] = premiumTimes[i];
            }
            premiumCount = keep;
            if (premiumCount < premiumTimes.length) {
                premiumTimes[premiumCount++] = now;
            }
            return 5 - premiumCount; // MAX_PREMIUM_PER_HOUR minus used
        }

        /** How many premium opens are still allowed right now (prunes expired ones first). */
        public int premiumRemaining(long now) {
            long cutoff = now - 3_600_000L;
            int keep = 0;
            for (int i = 0; i < premiumCount; i++) {
                if (premiumTimes[i] >= cutoff) premiumTimes[keep++] = premiumTimes[i];
            }
            premiumCount = keep;
            return 5 - premiumCount;
        }

        /** Earliest epoch millis when a premium slot frees up (0 if one is available now). */
        public long premiumNextAvailable(long now) {
            if (premiumRemaining(now) > 0) return 0;
            long oldest = Long.MAX_VALUE;
            for (int i = 0; i < premiumCount; i++) {
                if (premiumTimes[i] < oldest) oldest = premiumTimes[i];
            }
            return oldest + 3_600_000L;
        }
        // Parallel arrays: collectionIds[i] <-> collectionCounts[i], number of pairs = collectionCount.
        public String[] collectionIds = new String[MAX_UNIS];
        public int[] collectionCounts = new int[MAX_UNIS];
        public int collectionCount = 0;
        // Parallel arrays for universities the player has already asked about (first-question bonus tracking).
        public String[] askedIds = new String[MAX_UNIS];
        public int askedCount = 0;

        /** True if this is the FIRST question about this university; records it. */
        public boolean markAsked(String uniId) {
            for (int i = 0; i < askedCount; i++) {
                if (askedIds[i].equals(uniId)) return false;
            }
            if (askedCount < MAX_UNIS) {
                askedIds[askedCount++] = uniId;
            }
            return true;
        }

        /** Linear search for the count of a university id; returns 0 if not owned. */
        public int countOf(String uniId) {
            for (int i = 0; i < collectionCount; i++) {
                if (collectionIds[i].equals(uniId)) return collectionCounts[i];
            }
            return 0;
        }

        /** Adds one card of the given id, growing the arrays' used slots. Returns true if this was a NEW card. */
        public boolean addCard(String uniId) {
            for (int i = 0; i < collectionCount; i++) {
                if (collectionIds[i].equals(uniId)) {
                    collectionCounts[i]++;
                    return false;
                }
            }
            if (collectionCount >= MAX_UNIS) return false; // storage full; ignore silently
            collectionIds[collectionCount] = uniId;
            collectionCounts[collectionCount] = 1;
            collectionCount++;
            return true;
        }

        /** Removes one copy of a card (caller guarantees count >= 2). */
        public void removeCard(String uniId) {
            for (int i = 0; i < collectionCount; i++) {
                if (collectionIds[i].equals(uniId)) {
                    collectionCounts[i]--;
                    if (collectionCounts[i] <= 0) {
                        // compact the arrays by shifting the last pair into this slot
                        collectionIds[i] = collectionIds[collectionCount - 1];
                        collectionCounts[i] = collectionCounts[collectionCount - 1];
                        collectionIds[collectionCount - 1] = null;
                        collectionCounts[collectionCount - 1] = 0;
                        collectionCount--;
                    }
                    return;
                }
            }
        }
    }

    public static Player get(String playerId) {
        Player p = new Player();
        Path f = DIR.resolve(safeId(playerId) + ".json");
        if (Files.exists(f)) {
            try {
                String j = Files.readString(f, StandardCharsets.UTF_8);
                p.coins = intField(j, "coins", p.coins);
                p.totalCards = intField(j, "totalCards", p.totalCards);
                p.packsOpened = intField(j, "packsOpened", p.packsOpened);
                p.lastTick = longField(j, "lastTick", System.currentTimeMillis());
                parseCollection(j, p);
            } catch (Exception ignored) {}
        }
        accruePassive(p);
        return p;
    }

    /** Parses "collection":{"id":count,...} into the parallel arrays. */
    private static void parseCollection(String j, Player p) {
        int ci = j.indexOf("\"collection\"");
        if (ci < 0) return;
        int open = j.indexOf('{', ci);
        int close = j.indexOf('}', open);
        if (open < 0 || close <= open) return;
        String body = j.substring(open + 1, close);
        int pos = 0;
        while (pos < body.length() && p.collectionCount < MAX_UNIS) {
            int q1 = body.indexOf('"', pos);
            if (q1 < 0) break;
            int q2 = body.indexOf('"', q1 + 1);
            if (q2 < 0) break;
            String id = body.substring(q1 + 1, q2);
            int colon = body.indexOf(':', q2);
            if (colon < 0) break;
            int end = body.indexOf(',', colon);
            if (end < 0) end = body.length();
            String numStr = body.substring(colon + 1, end).trim();
            int n = 0;
            for (int k = 0; k < numStr.length() && Character.isDigit(numStr.charAt(k)); k++) {
                n = n * 10 + (numStr.charAt(k) - '0');
            }
            if (n > 0 && Universities.byId(id) != null) {
                p.collectionIds[p.collectionCount] = id;
                p.collectionCounts[p.collectionCount] = n;
                p.collectionCount++;
            }
            pos = end + 1;
        }
        // parse premium open times: "premiumTimes":[t1,t2,...]
        int pi = j.indexOf("\"premiumTimes\"");
        if (pi >= 0) {
            int open2 = j.indexOf('[', pi);
            int close2 = j.indexOf(']', open2);
            if (open2 >= 0 && close2 > open2) {
                String nums = j.substring(open2 + 1, close2);
                for (String tok : nums.split(",")) {
                    tok = tok.trim();
                    if (!tok.isEmpty() && p.premiumCount < p.premiumTimes.length) {
                        try { p.premiumTimes[p.premiumCount++] = Long.parseLong(tok); }
                        catch (NumberFormatException ignored) {}
                    }
                }
            }
        }
        // parse asked universities: "askedUnis":["id1","id2",...]
        int ai = j.indexOf("\"askedUnis\"");
        if (ai >= 0) {
            int open3 = j.indexOf('[', ai);
            int close3 = j.indexOf(']', open3);
            if (open3 >= 0 && close3 > open3) {
                for (String tok : j.substring(open3 + 1, close3).split(",")) {
                    tok = tok.replace("\"", "").trim();
                    if (!tok.isEmpty() && p.askedCount < MAX_UNIS) {
                        p.askedIds[p.askedCount++] = tok;
                    }
                }
            }
        }
    }

    /** Adds COINS_PER_MINUTE for every elapsed minute since the last tick (capped), then re-anchors the tick. */
    private static void accruePassive(Player p) {
        long now = System.currentTimeMillis();
        long minutes = (now - p.lastTick) / 60_000L;
        if (minutes > 0) {
            if (minutes > GameService.MAX_PASSIVE_MINUTES) minutes = GameService.MAX_PASSIVE_MINUTES;
            p.coins += (int) minutes * GameService.COINS_PER_MINUTE;
        }
        p.lastTick = now;
    }

    public static void save(String playerId, Player p) {
        try {
            Files.createDirectories(DIR);
            StringBuilder sb = new StringBuilder();
            sb.append("{").append(Json.num("coins", p.coins)).append(",")
              .append(Json.num("totalCards", p.totalCards)).append(",")
              .append(Json.num("packsOpened", p.packsOpened)).append(",")
              .append(Json.num("lastTick", p.lastTick)).append(",\"collection\":{");
            for (int i = 0; i < p.collectionCount; i++) {
                if (i > 0) sb.append(",");
                sb.append("\"").append(p.collectionIds[i]).append("\":").append(p.collectionCounts[i]);
            }
            sb.append("},\"premiumTimes\":[");
            for (int i = 0; i < p.premiumCount; i++) {
                if (i > 0) sb.append(",");
                sb.append(p.premiumTimes[i]);
            }
            sb.append("],\"askedUnis\":[");
            for (int i = 0; i < p.askedCount; i++) {
                if (i > 0) sb.append(",");
                sb.append("\"").append(p.askedIds[i]).append("\"");
            }
            sb.append("]}");
            Files.writeString(DIR.resolve(safeId(playerId) + ".json"), sb.toString(), StandardCharsets.UTF_8);
        } catch (Exception ignored) {}
    }

    private static String safeId(String id) {
        return id.replaceAll("[^a-zA-Z0-9_-]", "");
    }

    private static int intField(String json, String key, int def) {
        int i = json.indexOf("\"" + key + "\"");
        if (i < 0) return def;
        i = json.indexOf(':', i + key.length() + 2);
        if (i < 0) return def;
        i++;
        StringBuilder b = new StringBuilder();
        while (i < json.length() && (Character.isDigit(json.charAt(i)))) b.append(json.charAt(i++));
        if (b.length() == 0) return def;
        return Integer.parseInt(b.toString());
    }

    private static long longField(String json, String key, long def) {
        int i = json.indexOf("\"" + key + "\"");
        if (i < 0) return def;
        i = json.indexOf(':', i + key.length() + 2);
        if (i < 0) return def;
        i++;
        StringBuilder b = new StringBuilder();
        while (i < json.length() && (Character.isDigit(json.charAt(i)))) b.append(json.charAt(i++));
        if (b.length() == 0) return def;
        return Long.parseLong(b.toString());
    }
}
