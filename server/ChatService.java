import java.util.Locale;

/**
 * Chat topic gating for the AI guide. All answers come from Gemini (web-grounded);
 * this class only decides whether a question is on-topic for the university —
 * no premade answers (removed per game design change).
 */
public final class ChatService {

    /** Words a question must touch to be considered about the university. */
    private static final String[] TOPIC_WORDS = {
        "university", "universiti", "uni", "college", "kolej", "campus", "kampus", "school",
        "student", "students", "study", "studies", "course", "courses", "program", "programme",
        "degree", "diploma", "foundation", "master", "phd", "bachelor", "faculty", "class",
        "fee", "fees", "tuition", "cost", "price", "scholarship", "loan", "ptptn",
        "admission", "entry", "requirement", "qualify", "qualification", "qualifications",
        "apply", "application", "enrol", "enroll", "register", "intake", "cgpa", "gpa", "spmi", "spmm", "muet", "ielts",
        "hostel", "accommodation", "dorm", "library", "cafeteria", "canteen", "shuttle",
        "location", "located", "where", "address", "city", "state", "campuses",
        "history", "founded", "established", "old", "year", "age", "when",
        "motto", "nickname", "logo", "website", "rank", "ranking", "accredit", "mqa", "recogni",
        "club", "clubs", "society", "societies", "sport", "sports", "activity", "activities", "event", "life",
        "professor", "lecturer", "teacher", "teaching", "research", "lab", "laboratory",
        "international", "local", "malaysia", "malaysian", "borneo", "kuala", "selangor", "johor", "penang", "sabah", "sarawak",
        "good", "best", "worth", "popular", "famous", "known", "special", "fun", "fact",
        "ai", "artificial", "intelligence", "engineering", "medicine", "business", "law", "science",
        "computer", "software", "data", "design", "architecture", "accounting", "psychology",
    };

    /**
     * Heuristic relevance check (rule 4 spirit: pure Java logic). A question is
     * on-topic if it mentions the university by name/abbr, or contains at least one
     * known topic word as a whole word. Bare greetings are also allowed.
     */
    public static boolean isRelevant(Universities.Uni u, String question) {
        String s = question.toLowerCase(Locale.ROOT);
        if (s.isBlank()) return false;
        if (has(s, "hello", "hi ", "hey", "thanks", "thank", "salam", "bye")) return true;
        if (s.contains(u.name.toLowerCase(Locale.ROOT))) return true;
        if (s.contains(u.abbr.toLowerCase(Locale.ROOT))) return true;
        // whole-word matching so "capital" doesn't match "it", "Paris" doesn't match "is", etc.
        StringBuilder word = new StringBuilder();
        for (int i = 0; i <= s.length(); i++) {
            char c = i < s.length() ? s.charAt(i) : ' ';
            if (Character.isLetterOrDigit(c)) {
                word.append(c);
            } else {
                if (word.length() > 0) {
                    String w = word.toString();
                    for (String t : TOPIC_WORDS) {
                        if (t.equals(w)) return true;
                    }
                    word.setLength(0);
                }
            }
        }
        return false;
    }

    private static boolean has(String s, String... kws) {
        for (String k : kws) if (s.contains(k)) return true;
        return false;
    }

    private ChatService() {}
}
