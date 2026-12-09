import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

/**
 * AI answer pipeline. All API calls go through KeyPool, which manages multiple
 * Gemini keys with automatic failover, cooldowns and thread-safe rotation.
 * Key material never leaves the server.
 */
public class GeminiClient {
    public static final String MODEL = "gemini-3.5-flash";

    /** Loads the key pool. Keys come from env vars and/or gemini-api-key.txt. */
    public static void init(String[] args) {
        // KeyPool loads from env vars + key file; a key passed as the first
        // program argument is also accepted for convenience.
        if (args != null && args.length > 0 && !args[0].isBlank()) {
            KeyPool.get().acceptRuntimeKey(args[0].trim());
        }
    }

    public static boolean enabled() {
        return KeyPool.enabled();
    }

    /** One AI answer with automatic key failover. Returns null only on total failure. */
    public static Result ask(Universities.Uni u, String question) {
        try {
            return KeyPool.get().askWithFailover(buildPrompt(u, question));
        } catch (NoKeysAvailableException e) {
            System.out.println("[GeminiClient] " + e.getMessage());
            return null;
        }
    }

    static String buildPrompt(Universities.Uni u, String question) {
        return "You are the AI guide inside a university card-collecting game. The player is asking about the Malaysian university \""
                + u.name + " (" + u.abbr + ")\".\n\n"
                + "Card facts you already know (from the game database): located in " + u.location
                + "; founded " + u.founded + "; type: " + u.type + "; " + u.students
                + "; known for courses: " + u.courses + ". Fun fact: " + u.fun + ".\n\n"
                + "How to behave:\n"
                + "1. Sound like a helpful AI assistant, not a script. Answer naturally, like ChatGPT would — 2 to 5 sentences, or a short list if it helps.\n"
                + "2. Be accurate: prefer verified information. If you are not sure of a specific figure (fees, rankings, requirements), say clearly that the player should check " + u.website + " instead of guessing a number.\n"
                + "3. Never invent statistics, dates or programme names.\n"
                + "4. The question is about " + u.name + ". Stay on that topic.\n\n"
                + "Player's question: " + question;
    }

    /** One AI answer with automatic key failover. Returns null only on total failure. */
    public static Result askPrompt(String prompt) {
        try {
            return KeyPool.get().askWithFailover(prompt);
        } catch (NoKeysAvailableException e) {
            System.out.println("[GeminiClient] " + e.getMessage());
            return null;
        }
    }

    /** Result of one AI call: answer text plus cited web sources (if grounding was available). */
    public static class Result {
        public final String answer;
        public final String[] sources;
        public final int sourceCount;
        public Result(String answer, String[] sources, int sourceCount) {
            this.answer = answer;
            this.sources = sources;
            this.sourceCount = sourceCount;
        }
    }

    // ---------- shared response-parsing helpers used by KeyPool ----------

    /** Pulls the concatenated text of candidates[].content.parts[].text out of the response. */
    static String extractText(String json) {
        StringBuilder sb = new StringBuilder();
        int i = 0;
        while ((i = json.indexOf("\"text\":", i)) >= 0) {
            int open = json.indexOf('"', i + 7);
            if (open < 0) break;
            StringBuilder val = new StringBuilder();
            int j = open + 1;
            while (j < json.length()) {
                char c = json.charAt(j);
                if (c == '\\' && j + 1 < json.length()) {
                    char e = json.charAt(j + 1);
                    switch (e) {
                        case 'n' -> val.append('\n');
                        case '"' -> val.append('"');
                        case '\\' -> val.append('\\');
                        case '/' -> val.append('/');
                        case 'u' -> {
                            if (j + 5 < json.length()) {
                                val.append((char) Integer.parseInt(json.substring(j + 2, j + 6), 16));
                                j += 4;
                            }
                        }
                        default -> val.append(e);
                    }
                    j += 2;
                } else if (c == '"') {
                    j++;
                    break;
                } else {
                    val.append(c);
                    j++;
                }
            }
            sb.append(val);
            i = j;
        }
        String t = sb.toString().trim();
        return t.isEmpty() ? null : t;
    }

    /** Extracts grounding chunks (web sources) from groundingMetadata; flat [title,url,...] pairs, max 5. */
    static String[] extractSources(String json) {
        String[] out = new String[10];
        int g = json.indexOf("\"groundingChunks\"");
        if (g < 0) return out;
        int end = json.indexOf("\"searchEntryPoint\"", g);
        if (end < 0) end = json.indexOf("\"webSearchQueries\"", g);
        if (end < 0) end = json.length();
        String section = json.substring(g, Math.min(end, json.length()));
        int idx = 0;
        int pos = 0;
        while (idx < 5) {
            int chunk = section.indexOf("\"chunk\"", pos);
            if (chunk < 0) break;
            int uri = section.indexOf("\"uri\":", chunk);
            int title = section.indexOf("\"title\":", chunk);
            int nextChunk = section.indexOf("\"chunk\"", chunk + 7);
            if (uri < 0 || uri > (nextChunk < 0 ? section.length() : nextChunk)) { pos = chunk + 7; continue; }
            String url = strAfter(section, uri);
            String ttl = (title >= 0 && title < (nextChunk < 0 ? section.length() : nextChunk)) ? strAfter(section, title) : "";
            out[idx * 2] = ttl;
            out[idx * 2 + 1] = url;
            idx++;
            pos = chunk + 7;
        }
        return out;
    }

    private static String strAfter(String s, int keyPos) {
        int open = s.indexOf('"', s.indexOf(':', keyPos) + 1);
        if (open < 0) return "";
        StringBuilder b = new StringBuilder();
        int j = open + 1;
        while (j < s.length()) {
            char c = s.charAt(j);
            if (c == '\\' && j + 1 < s.length()) {
                char e = s.charAt(j + 1);
                if (e == 'n') b.append('\n');
                else if (e == '"') b.append('"');
                else if (e == '\\') b.append('\\');
                else if (e == '/') b.append('/');
                else if (e == 'u' && j + 5 < s.length()) {
                    b.append((char) Integer.parseInt(s.substring(j + 2, j + 6), 16));
                    j += 4;
                } else b.append(e);
                j += 2;
            } else if (c == '"') break;
            else { b.append(c); j++; }
        }
        return b.toString();
    }

    /** Serializes a Java string into a JSON string literal without external libs. */
    static String jsonEscape(String s) {
        StringBuilder b = new StringBuilder("\"");
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"'  -> b.append("\\\"");
                case '\\' -> b.append("\\\\");
                case '\n' -> b.append("\\n");
                case '\r' -> b.append("\\r");
                case '\t' -> b.append("\\t");
                default -> {
                    if (c < 0x20) b.append(String.format("\\u%04x", (int) c));
                    else b.append(c);
                }
            }
        }
        return b.append('"').toString();
    }

    private GeminiClient() {}
}
