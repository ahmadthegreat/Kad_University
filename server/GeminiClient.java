import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

/**
 * Calls the Google Gemini API to answer questions about a university.
 * Enabled when a key is provided via the GEMINI_API_KEY environment variable,
 * the gemini-api-key.txt file next to the server, or the first main() argument;
 * otherwise the caller falls back to the built-in keyword answers.
 */
public class GeminiClient {
    private static final String MODEL = "gemini-3.8-flash";
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(20))
            .build();

    private static String apiKey = null;

    /** Resolves the key once: env var -> gemini-api-key.txt file -> program argument. */
    public static void init(String[] args) {
        String env = System.getenv("GEMINI_API_KEY");
        if (env != null && !env.isBlank()) { apiKey = env.trim(); return; }
        try {
            Path keyFile = Path.of("gemini-api-key.txt");
            if (Files.exists(keyFile)) {
                String fromFile = Files.readString(keyFile).trim();
                if (!fromFile.isBlank()) { apiKey = fromFile; return; }
            }
        } catch (IOException ignored) {}
        if (args != null && args.length > 0 && !args[0].isBlank()) {
            apiKey = args[0].trim();
        }
    }

    public static boolean enabled() {
        return apiKey != null && !apiKey.isBlank();
    }

    /** Returns null on any failure so the caller can fall back. */
    public static String ask(Universities.Uni u, String question) {
        if (!enabled()) return null;
        String prompt = "You are a friendly quiz-game guide card for the university \""
                + u.name + " (" + u.abbr + ")\" in Malaysia. Known facts: located in " + u.location
                + "; founded " + u.founded + "; type: " + u.type + "; " + u.students
                + "; known for courses: " + u.courses + ". Fun fact: " + u.fun
                + ". Answer the user's question in at most 3 short sentences, in a warm and playful tone. "
                + "If you are not sure about something, say so honestly. Question: " + question;

        String body = "{\"contents\":[{\"parts\":[{\"text\":"
                + geminiJsonString(prompt) + "}]}]}";
        try {
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create("https://generativelanguage.googleapis.com/v1beta/models/"
                            + MODEL + ":generateContent?key=" + apiKey))
                    .timeout(Duration.ofSeconds(90))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                    .build();
            HttpResponse<String> resp = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() != 200) return null;
            return extractText(resp.body());
        } catch (IOException | InterruptedException e) {
            return null;
        }
    }

    /** Pulls the concatenated text of candidates[].content.parts[].text out of the response. */
    private static String extractText(String json) {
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

    /** Serializes a Java string into a JSON string literal without external libs. */
    private static String geminiJsonString(String s) {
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
