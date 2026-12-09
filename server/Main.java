import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * KadUniversiti backend — pure Java, no external dependencies.
 * Serves the static frontend and a JSON API on http://localhost:8080
 * All storage uses plain arrays with counters; custom exceptions are thrown and
 * caught per the project's mandatory coding restrictions (rules 2-4).
 */
public class Main {

    private static final int PORT = 8080;
    private static final Path WEB_ROOT = Path.of("web");

    public static void main(String[] args) throws IOException {
        GeminiClient.init(args); // key from env var, gemini-api-key.txt, or first program argument
        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);
        server.createContext("/", Main::handleStatic);
        server.createContext("/api/universities", Main::handleUniversities);
        server.createContext("/api/pack/open", Main::handleOpenPack);
        server.createContext("/api/state", Main::handleState);
        server.createContext("/api/reset", Main::handleReset);
        server.createContext("/api/chat", Main::handleChat);
        server.createContext("/api/sell", Main::handleSell);
        // thread pool so long AI calls don't block or starve other requests
        server.setExecutor(java.util.concurrent.Executors.newFixedThreadPool(8));
        server.start();
        System.out.println("KadUniversiti server running at http://localhost:" + PORT);
        System.out.println("Universities in dataset: " + Universities.size());
        System.out.println("Gemini AI chat: " + (GeminiClient.enabled() ? "ENABLED" : "disabled (no API key found)"));
    }

    // ---------- handlers ----------

    private static void handleStatic(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        if (path.equals("/")) path = "/index.html";
        Path file = WEB_ROOT.resolve(path.substring(1)).normalize();
        if (!file.startsWith(WEB_ROOT) || !Files.exists(file)) {
            send(ex, 404, "text/plain; charset=utf-8", "not found");
            return;
        }
        String type = "application/octet-stream";
        String name = file.getFileName().toString().toLowerCase();
        if (name.endsWith(".html")) type = "text/html; charset=utf-8";
        else if (name.endsWith(".css")) type = "text/css; charset=utf-8";
        else if (name.endsWith(".js")) type = "application/javascript; charset=utf-8";
        else if (name.endsWith(".png")) type = "image/png";
        else if (name.endsWith(".jpg") || name.endsWith(".jpeg")) type = "image/jpeg";
        else if (name.endsWith(".webp")) type = "image/webp";
        else if (name.endsWith(".avif")) type = "image/avif";
        else if (name.endsWith(".gif")) type = "image/gif";
        else if (name.endsWith(".svg")) type = "image/svg+xml";
        send(ex, 200, type, Files.readAllBytes(file));
    }

    private static void handleUniversities(HttpExchange ex) throws IOException {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < Universities.count; i++) {
            if (i > 0) sb.append(",");
            Universities.Uni u = Universities.ALL[i];
            sb.append("{")
              .append(Json.str("id", u.id)).append(",")
              .append(Json.str("abbr", u.abbr)).append(",")
              .append(Json.str("name", u.name)).append(",")
              .append(Json.str("emoji", u.emoji)).append(",")
              .append(Json.str("rarity", u.rarity)).append(",")
              .append(Json.num("founded", u.founded)).append(",")
              .append(Json.str("location", u.location)).append(",")
              .append(Json.str("type", u.type)).append(",")
              .append(Json.str("students", u.students)).append(",")
              .append(Json.str("courses", u.courses)).append(",")
              .append(Json.str("nickname", u.nickname)).append(",")
              .append(Json.str("website", u.website)).append(",")
              .append(Json.str("fun", u.fun)).append(",")
              .append(Json.str("motto", u.motto))
              .append("}");
        }
        sb.append("]");
        send(ex, 200, "application/json; charset=utf-8", sb.toString());
    }

    private static void handleOpenPack(HttpExchange ex) throws IOException {
        String body = readBody(ex);
        String packId = Json.getString(body, "packId");
        String playerId = Json.getString(body, "playerId");
        try {
            if (playerId == null || playerId.isBlank()) throw new InvalidPlayerException("missing");
            Pack pack = GameService.packById(packId);

            PlayerStore.Player p = PlayerStore.get(playerId); // get() accrues passive coins first
            pack.checkAffordable(p.coins); // throws InsufficientCoinsException when too poor

            // Premium packs are limited to 5 opens per hour (sliding window, persisted)
            if (pack.premium()) {
                long now = System.currentTimeMillis();
                if (p.premiumRemaining(now) <= 0) {
                    throw new PremiumLimitException(p.premiumNextAvailable(now) - now);
                }
                p.recordPremiumOpen(now);
            }

            p.coins -= pack.cost();
            String[] ids = pack.rollPack(); // polymorphic: uses the pack's own odds
            boolean[] isNew = new boolean[GameService.PACK_SIZE];
            for (int i = 0; i < GameService.PACK_SIZE; i++) {
                isNew[i] = p.addCard(ids[i]);
                p.totalCards++;
            }
            p.packsOpened++;
            p.coins += GameService.REWARD_PER_PACK;
            PlayerStore.save(playerId, p);

            StringBuilder sb = new StringBuilder("{");
            sb.append(Json.num("coins", p.coins)).append(",")
              .append(Json.num("totalCards", p.totalCards)).append(",")
              .append(Json.num("packsOpened", p.packsOpened)).append(",")
              .append("\"cards\":[");
            for (int i = 0; i < GameService.PACK_SIZE; i++) {
                if (i > 0) sb.append(",");
                Universities.Uni u = Universities.byId(ids[i]);
                sb.append("{")
                  .append(Json.str("id", u.id)).append(",")
                  .append(Json.str("abbr", u.abbr)).append(",")
                  .append(Json.str("name", u.name)).append(",")
                  .append(Json.str("emoji", u.emoji)).append(",")
                  .append(Json.str("rarity", u.rarity)).append(",")
                  .append(Json.bool("isNew", isNew[i]))
                  .append("}");
            }
            sb.append("],\"unlocked\":[");
            for (int i = 0; i < p.collectionCount; i++) {
                if (i > 0) sb.append(",");
                sb.append("\"").append(p.collectionIds[i]).append("\"");
            }
            sb.append("]}");
            send(ex, 200, "application/json; charset=utf-8", sb.toString());
        } catch (GameException ge) {
            // custom exceptions caught here and reported as user-facing errors
            sendErr(ex, ge.getMessage());
        }
    }

    private static void handleState(HttpExchange ex) throws IOException {
        String q = ex.getRequestURI().getQuery();
        String playerId = null;
        if (q != null) {
            for (String kv : q.split("&")) {
                String[] p = kv.split("=", 2);
                if (p.length == 2 && p[0].equals("playerId")) playerId = Json.urlDecode(p[1]);
            }
        }
        try {
            if (playerId == null || playerId.isBlank()) throw new InvalidPlayerException("missing");
            PlayerStore.Player p = PlayerStore.get(playerId);
            StringBuilder sb = new StringBuilder("{");
            sb.append(Json.num("coins", p.coins)).append(",")
              .append(Json.num("totalCards", p.totalCards)).append(",")
              .append(Json.num("packsOpened", p.packsOpened)).append(",")
              .append(Json.num("lastTick", p.lastTick)).append(",\"collection\":{");
            for (int i = 0; i < p.collectionCount; i++) {
                if (i > 0) sb.append(",");
                sb.append("\"").append(p.collectionIds[i]).append("\":").append(p.collectionCounts[i]);
            }
            sb.append("}}");
            send(ex, 200, "application/json; charset=utf-8", sb.toString());
        } catch (GameException ge) {
            sendErr(ex, ge.getMessage());
        }
    }

    private static void handleReset(HttpExchange ex) throws IOException {
        String body = readBody(ex);
        String playerId = Json.getString(body, "playerId");
        try {
            if (playerId == null || playerId.isBlank()) throw new InvalidPlayerException("missing");
            PlayerStore.Player p = new PlayerStore.Player();
            PlayerStore.save(playerId, p);
            send(ex, 200, "application/json; charset=utf-8", "{"
                    + Json.num("coins", p.coins) + "," + Json.num("totalCards", 0)
                    + "," + Json.num("packsOpened", 0) + "," + Json.num("lastTick", p.lastTick)
                    + ",\"collection\":{}}");
        } catch (GameException ge) {
            sendErr(ex, ge.getMessage());
        }
    }

    private static void handleChat(HttpExchange ex) throws IOException {
        String body = readBody(ex);
        String uniId = Json.getString(body, "uniId");
        String playerId = Json.getString(body, "playerId");
        String question = Json.getString(body, "question");
        try {
            if (uniId == null || Universities.byId(uniId) == null) throw new UnknownUniversityException(uniId == null ? "null" : uniId);
            if (question == null || question.isBlank()) throw new InvalidQuestionException("empty");
            if (question.length() > 500) throw new InvalidQuestionException("too long (max 500 chars)");
            Universities.Uni u = Universities.byId(uniId);

            // off-topic questions: rejected before any AI call, and earn no coins
            if (!ChatService.isRelevant(u, question)) {
                throw new OffTopicQuestionException(u.name);
            }

            // ALL answers come from Gemini with web research — no premade fallbacks.
            // If the AI is unavailable, the player gets an honest error instead of canned text.
            GeminiClient.Result gr = GeminiClient.ask(u, question);
            if (gr == null) {
                throw new AIUnavailableException();
            }
            String answer = gr.answer;
            String source = "gemini";
            StringBuilder ssrc = new StringBuilder("[");
            for (int i = 0; i < gr.sourceCount; i++) {
                if (i > 0) ssrc.append(",");
                String t = gr.sources[i * 2];
                String url = gr.sources[i * 2 + 1];
                if (t.isEmpty()) t = url;
                ssrc.append("{").append(Json.str("title", t)).append(",").append(Json.str("url", url)).append("}");
            }
            ssrc.append("]");
            String sourcesJson = ssrc.toString();

            // reward coins for asking: 100 for the FIRST question about a university, 10 after.
            // Requires owning at least one card. Off-topic questions never reach this code.
            int earned = 0;
            if (playerId != null && !playerId.isBlank()) {
                PlayerStore.Player p = PlayerStore.get(playerId);
                if (p.totalCards > 0) {
                    earned = p.markAsked(uniId) ? GameService.QUESTION_REWARD_FIRST : GameService.QUESTION_REWARD_REPEAT;
                    p.coins += earned;
                    PlayerStore.save(playerId, p);
                }
            }
            send(ex, 200, "application/json; charset=utf-8", "{"
                    + Json.str("answer", answer) + ","
                    + Json.str("source", source) + ","
                    + "\"sources\":" + sourcesJson + ","
                    + Json.num("earned", earned) + "}");
        } catch (GameException ge) {
            sendErr(ex, ge.getMessage());
        } catch (Exception e) {
            // unexpected crash: log the stack trace so silent thread deaths surface
            System.out.println("[handleChat] UNEXPECTED ERROR:");
            e.printStackTrace();
            sendErr(ex, "Internal error: " + e.getClass().getSimpleName());
        }
    }

    /** Sells one copy of a card. Only duplicates (count >= 2) can be sold; selling keeps at least one copy. */
    private static void handleSell(HttpExchange ex) throws IOException {
        String body = readBody(ex);
        String uniId = Json.getString(body, "uniId");
        String playerId = Json.getString(body, "playerId");
        try {
            if (playerId == null || playerId.isBlank()) throw new InvalidPlayerException("missing");
            Universities.Uni u = Universities.byId(uniId == null ? "" : uniId);
            if (u == null) throw new UnknownUniversityException(uniId);

            PlayerStore.Player p = PlayerStore.get(playerId);
            int count = p.countOf(uniId);
            if (count < 2) throw new CannotSellLastCardException(u.name);

            p.removeCard(uniId);
            p.totalCards--;
            int earned = GameService.sellValue(u.rarity);
            p.coins += earned;
            PlayerStore.save(playerId, p);

            send(ex, 200, "application/json; charset=utf-8", "{"
                    + Json.num("coins", p.coins) + ","
                    + Json.num("earned", earned) + ","
                    + Json.num("remaining", count - 1) + "}");
        } catch (GameException ge) {
            sendErr(ex, ge.getMessage());
        }
    }

    // ---------- helpers ----------

    private static String readBody(HttpExchange ex) throws IOException {
        try (InputStream in = ex.getRequestBody()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static void sendErr(HttpExchange ex, String msg) throws IOException {
        send(ex, 400, "application/json; charset=utf-8", "{\"error\":\"" + Json.escape(msg) + "\"}");
    }

    private static void send(HttpExchange ex, int status, String type, Object body) throws IOException {
        byte[] bytes = body instanceof byte[] b ? b : ((String) body).getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", type);
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }
}
