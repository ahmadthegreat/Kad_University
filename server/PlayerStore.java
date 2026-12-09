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
        // Parallel arrays: collectionIds[i] <-> collectionCounts[i], number of pairs = collectionCount.
        public String[] collectionIds = new String[MAX_UNIS];
        public int[] collectionCounts = new int[MAX_UNIS];
        public int collectionCount = 0;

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
            sb.append("}}");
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
