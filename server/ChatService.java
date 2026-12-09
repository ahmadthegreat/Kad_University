import java.util.List;
import java.util.Locale;

/** Keyword-based Q&A about a university, served from the dataset facts. */
public final class ChatService {

    public static String answer(Universities.Uni u, String question) {
        String s = question.toLowerCase(Locale.ROOT);
        if (s.isBlank()) return "Ask me anything about " + u.name + "!";

        // specific topics first — generic single-word checks like "degree" or "student" run last
        if (has(s, "qualification", "entry", "requirement", "admission", "apply", "gpa", "spmi", "foundation", "diploma", "matrix"))
            return "For entry requirements at " + u.name + ", the general path is: SPM/O-Levels for foundation and diploma programmes, "
                    + "or STPM/A-Levels/UEC/matriculation (or an equivalent diploma) for degree programmes. "
                    + "Exact cut-off points differ per course — check " + u.website + " or their admissions office for the specific programme you want.";
        if (has(s, "fee", "cost", "tuition", "price", "expensive", "scholarship", "financial"))
            return "I don't have exact fee figures for " + u.name + " in my card data, but as a " + u.type
                    + " its fees vary a lot by programme. The best source is the fees page on " + u.website
                    + " — and most Malaysian universities offer merit scholarships and PTPTN loan support.";
        if (has(s, "accommodation", "hostel", "dorm", "stay", "living"))
            return u.name + " is in " + u.location + ". Most Malaysian universities offer on-campus hostels and help "
                    + "find nearby off-campus housing — ask their student services via " + u.website + " for current rates and availability.";
        if (has(s, "recogni", "accredit", "mqa", "valid"))
            return "Degrees from " + u.name + ", a " + u.type + ", are accredited by the Malaysian Qualifications Agency (MQA). "
                    + "Recognition by specific overseas bodies depends on the programme — " + u.fun;
        if (has(s, "club", "society", "activity", "sport", "student life", "culture"))
            return "I don't have a detailed student-life profile for " + u.name + ", but with " + u.students
                    + " there's a campus community with clubs, sports and events. Their student affairs page on " + u.website + " has the full list.";
        if (has(s, "locat", "where", "campus", "situated"))
            return u.name + " is located in " + u.location + ".";
        if (has(s, "found", "establish", "when", "year", "history", "old", "age"))
            return u.name + " was " + (u.founded >= 2000 ? "founded" : "established") + " in " + u.founded
                    + ", making it " + (2026 - u.founded) + " years old.";
        if (has(s, "course", "program", "degree", "study", "major", "offer", "faculty", "field"))
            return u.name + " is well known for: " + u.courses + ".";
        if (has(s, "student", "how many", "size", "enrol"))
            return u.name + " has " + u.students + ".";
        if (has(s, "fun", "fact", "interesting", "cool", "special", "unique", "know"))
            return "Here's something cool: " + u.fun;
        if (has(s, "type", "public", "private", "kind", "ownership"))
            return u.name + " is a " + u.type + ".";
        if (has(s, "motto")) return "Its motto is \"" + u.motto + "\".";
        if (has(s, "nick", "called", "known as")) return "It's often nicknamed \"" + u.nickname + "\".";
        if (has(s, "website", "site", "link", "url")) return "You can visit them at " + u.website + ".";
        if (has(s, "rank", "good", "best", "top"))
            return u.fun + (u.rarity.equals("legend") ? " It is considered one of Malaysia's top institutions." : "");
        if (has(s, "hello", "hi ", "hey", "salam"))
            return "Hello! What would you like to know about " + u.name + "?";
        if (has(s, "who", "what is", "what's", "tell me about", "about"))
            return u.name + " (" + u.abbr + ") is a " + u.type + " in " + u.location + ", founded in " + u.founded
                    + ". It has " + u.students + " and is known for " + firstCourse(u.courses)
                    + ". Fun fact: " + u.fun;
        if (has(s, "how", "why", "compare", "better", "vs", "worth"))
            return u.name + " at a glance: a " + u.type + " in " + u.location + ", founded " + u.founded + ", with " + u.students
                    + ". Its strengths are " + u.courses + ". Fun fact: " + u.fun
                    + " — but for anything beyond these card facts (fees, entry requirements, rankings), check " + u.website + ".";

        // honest fallback instead of repeating the same blurb
        return "That's a bit beyond my card data! I know " + u.name + " is a " + u.type + " in " + u.location
                + ", founded " + u.founded + ", with " + u.students + ", known for " + u.courses
                + ". For details like that, try " + u.website + " — or ask me about its location, history, courses, students or fun facts.";
    }

    private static boolean has(String s, String... kws) {
        for (String k : kws) if (s.contains(k)) return true;
        return false;
    }

    private static String firstCourse(String courses) {
        List<String> parts = List.of(courses.split(", "));
        return parts.get(0);
    }

    private ChatService() {}
}
