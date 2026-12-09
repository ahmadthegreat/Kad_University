import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

/**
 * The full card dataset: all universities from
 * https://en.wikipedia.org/wiki/List_of_universities_in_Malaysia
 * (public universities, homegrown private universities, foreign branch campuses and
 * private university colleges — polytechnics excluded as they are not degree-granting universities).
 */
public final class Universities {

    public static class Uni {
        public final String id, abbr, name, emoji, rarity, location, type,
                students, courses, nickname, website, fun, motto;
        public final int founded;

        Uni(String id, String abbr, String name, String emoji, String rarity,
            int founded, String location, String type, String students, String courses,
            String nickname, String website, String fun, String motto) {
            this.id = id; this.abbr = abbr; this.name = name; this.emoji = emoji;
            this.rarity = rarity; this.founded = founded; this.location = location;
            this.type = type; this.students = students; this.courses = courses;
            this.nickname = nickname; this.website = website; this.fun = fun; this.motto = motto;
        }
    }

    /**
     * Plain array storage with a counter (rule 4: no Java Collections).
     * ALL holds every university; BY_ID indexes into ALL so lookups are O(n) linear searches.
     */
    public static final Uni[] ALL = new Uni[200];
    public static int count = 0;
    private static final Uni[] BY_ID = new Uni[200];
    private static int idCount = 0;

    private static void add(Uni u) {
        ALL[count++] = u;
        BY_ID[idCount++] = u;
    }

    /** Linear search for a university by id (replaces HashMap.get). */
    public static Uni byId(String id) {
        for (int i = 0; i < count; i++) {
            if (ALL[i].id.equals(id)) return ALL[i];
        }
        return null;
    }

    /** Fills the given array with universities of one rarity; returns how many were found. */
    public static int byRarity(String rarity, Uni[] out) {
        int n = 0;
        for (int i = 0; i < count && n < out.length; i++) {
            if (ALL[i].rarity.equals(rarity)) out[n++] = ALL[i];
        }
        return n;
    }

    /** Number of universities stored. */
    public static int size() { return count; }

    static {
        // ============ PUBLIC RESEARCH UNIVERSITIES (legendary) ============
        add(new Uni("um", "UM", "Universiti Malaya", "🏛️", "mythic", 1905,
                "Kuala Lumpur", "Public research university", "~22,000 students",
                "Medicine, Engineering, Law, Business, Computer Science, Economics",
                "Malaysia's oldest university", "um.edu.my",
                "UM is Malaysia's oldest and highest-ranked university, sitting in the QS World Top 100.",
                "Ilmu Mutiila Bangsa (Knowledge is the Jewel of the Nation)"));
        add(new Uni("ukm", "UKM", "Universiti Kebangsaan Malaysia", "🇲🇾", "mythic", 1970,
                "Bangi, Selangor (main); Cheras, Kuala Lumpur (health)", "Public research university", "~27,000 students",
                "Medicine, Social Sciences, Engineering, Islamic Studies, Science & Technology",
                "The National University of Malaysia", "ukm.my",
                "UKM was founded on the mission of upholding Malay as the language of knowledge.",
                "Ilmu Budi Bakti"));
        add(new Uni("utm", "UTM", "Universiti Teknologi Malaysia", "⚙️", "mythic", 1904,
                "Skudai, Johor (main); Jalan Semarak, Kuala Lumpur", "Public research university", "~30,000 students",
                "Civil, Mechanical & Electrical Engineering, Architecture, Geoinformatics, AI",
                "Malaysia's technology powerhouse", "utm.my",
                "UTM specialises in engineering, architecture and technology education.",
                "Keranian Berilmu (leading with knowledge)"));
        add(new Uni("upm", "UPM", "Universiti Putra Malaysia", "🌾", "mythic", 1931,
                "Serdang, Selangor", "Public research university", "~25,000 students",
                "Agriculture, Forestry, Veterinary Medicine, Food Science, Biotechnology, Economics",
                "Malaysia's agricultural university", "upm.edu.my",
                "UPM began as an agricultural school and remains Malaysia's top university for agriculture & forestry.",
                "Ilmu Membawa Perubahan (Knowledge Brings Change)"));
        add(new Uni("usm", "USM", "Universiti Sains Malaysia", "🔬", "mythic", 1969,
                "Gelugor, Penang (main); Engineering campus in Nibong Tebal", "Public research university (APEX)", "~28,000 students",
                "Pharmacy, Materials Science, Oceanography, Medicine, Computer Science",
                "The Science University", "usm.my",
                "USM was the first Malaysian university chosen as an APEX (Accelerated Programme for Excellence) university.",
                "Ilmu Setia Bakti"));

        // ============ OTHER PUBLIC UNIVERSITIES ============
        add(new Uni("iium", "IIUM", "International Islamic University Malaysia", "🕌", "epic", 1983,
                "Gombak, Kuala Lumpur (main); Kuantan & Pagoh campuses", "Public university", "~18,000 students",
                "Islamic Studies, Law, Medicine, Engineering, Economics, Arabic & English languages",
                "IIUM / UIA", "iium.edu.my",
                "IIUM uses Arabic and English as principal teaching languages, integrating Islamic values across disciplines.",
                "Ilmu, Budi, Bakti"));
        add(new Uni("uitm", "UiTM", "Universiti Teknologi MARA", "🎨", "epic", 1956,
                "Shah Alam (main) + 34 state campuses", "Public university (Bumiputera-focused)", "~170,000 students",
                "Mass Communication, Art & Design, Business, Law, Engineering, Music",
                "Malaysia's largest university", "uitm.edu.my",
                "With about 170,000 students across 35 campuses, UiTM is by far the biggest university system in Malaysia.",
                "Usaha Taqwa Mulia"));
        add(new Uni("usim", "USIM", "Islamic Science University of Malaysia", "📖", "rare", 2000,
                "Nilai, Negeri Sembilan", "Public university", "~10,000 students",
                "Islamic Science, Medicine, Dentistry, Quran & Sunnah Studies, Fintech",
                "The Islamic science university", "usim.edu.my",
                "USIM integrates Islamic sciences with modern disciplines such as medicine and fintech.",
                "Membina Peradaban Ilmu"));
        add(new Uni("upnm", "UPNM", "National Defence University of Malaysia", "🪖", "rare", 1995,
                "Sungai Besi, Kuala Lumpur", "Public university (military)", "~3,000 students",
                "Defence Studies, Engineering, Security & Strategic Studies, Maritime Technology",
                "The military university", "upnm.edu.my",
                "UPNM trains officer cadets of the Malaysian Armed Forces alongside civilian students.",
                "Berilmu, Berdisiplin, Berbakti"));
        add(new Uni("uum", "UUM", "Universiti Utara Malaysia", "💼", "epic", 1984,
                "Sintok, Kedah", "Public university", "~30,000 students",
                "Business Administration, Accounting, Law, Information Technology, Tourism",
                "The management university", "uum.edu.my",
                "UUM's 1,061-hectare campus in Sintok is one of the largest university campuses in Malaysia.",
                "Ilmu Budi Saksiwa"));
        add(new Uni("upsi", "UPSI", "Sultan Idris Education University", "👩\u200D🏫", "rare", 1922,
                "Tanjung Malim, Perak", "Public university", "~15,000 students",
                "Education, Teaching, Languages, Mathematics Education, Physical Education",
                "The teachers' university", "upsi.edu.my",
                "UPSI began as the Sultan Idris Training College, the cradle of Malay teachers and nationalism.",
                "Knowledge, Character, Service"));
        add(new Uni("unisza", "UniSZA", "Universiti Sultan Zainal Abidin", "🌴", "rare", 2006,
                "Kuala Terengganu & Gong Badak, Terengganu", "Public university", "~13,000 students",
                "Islamic Studies, Medicine, Business, Design, Languages & History",
                "Terengganu's university", "unisza.edu.my",
                "UniSZA is the only Malaysian university with a dedicated Faculty of Languages and Communication in the east coast.",
                "Ilmu Muti Bangsa"));
        add(new Uni("utem", "UTeM", "Technical University of Malaysia Malacca", "🔧", "rare", 2000,
                "Ayer Keroh, Melaka", "Public university (technical)", "~12,000 students",
                "Electrical & Mechanical Engineering, Manufacturing, IT, Accounting",
                "Malacca's technical university", "utem.edu.my",
                "UTeM was established as Malaysia's fourth technical university, based in historic Melaka.",
                "Ilmu, Budi, Bakti"));
        add(new Uni("uthm", "UTHM", "Tun Hussein Onn University of Malaysia", "🏗️", "rare", 1993,
                "Parit Raja, Batu Pahat, Johor", "Public university (technical)", "~15,000 students",
                "Civil Engineering, Technology Management, Vocational Education, Built Environment",
                "The engineering-technology university", "uthm.edu.my",
                "UTHM grew from an engineering college into a full technical university named after Malaysia's third Prime Minister.",
                "Ilmu, Sopan, Santun"));
        add(new Uni("umk", "UMK", "University of Malaysia Kelantan", "🐃", "rare", 2007,
                "Pengkalan Chepa & Jeli, Kelantan", "Public university", "~13,000 students",
                "Entrepreneurship, Veterinary Medicine, Agro Industry, Creative Technology, Heritage Studies",
                "The entrepreneurship university", "umk.edu.my",
                "UMK's tagline is 'Universiti Usahawan' (The Entrepreneurship University) with a focus on agro-business.",
                "ilmu, Budi, Bakti"));
        add(new Uni("ump", "UMP", "University of Malaysia Pahang Al-Sultan Abdullah", "🛠️", "rare", 2002,
                "Gambang, Kuantan & Pekan, Pahang", "Public university (technical)", "~16,000 students",
                "Chemical & Process Engineering, Automotive, Manufacturing, Industrial Technology",
                "Pahang's technical university", "ump.edu.my",
                "UMP was renamed in 2023 to honour the Al-Sultan Abdullah, and is strong in automotive and process engineering.",
                "ilmu, Kemahiran, Keyakinan"));
        add(new Uni("unimap", "UniMAP", "University of Malaysia Perlis", "📡", "rare", 2001,
                "Arau, Perlis", "Public university (technical)", "~15,000 students",
                "Microelectronics, Mechatronics, Telecommunications, Materials Engineering",
                "The northern frontier university", "unimap.edu.my",
                "UniMAP specialises in microelectronics and mechatronic engineering in Malaysia's smallest state.",
                "ilmu, Budi, Bakti"));
        add(new Uni("ums", "UMS", "Universiti Malaysia Sabah", "🏝️", "epic", 1994,
                "Kota Kinabalu, Sabah", "Public university", "~17,000 students",
                "Marine Science, Tropical Biology, Engineering, International Relations, Psychology",
                "The university on the sea", "ums.edu.my",
                "UMS is famously called 'UniMS in a resort' for its scenic seaside campus facing the South China Sea.",
                "Strive to Excel"));
        add(new Uni("unimas", "UNIMAS", "Universiti Malaysia Sarawak", "🌴", "epic", 1992,
                "Kota Samarahan, Sarawak", "Public university", "~15,000 students",
                "Computer Science, Medicine & Health, Resource Science, Cognitive Science, Economics",
                "Borneo's first university", "unimas.my",
                "UNIMAS was the first public university established in East Malaysia (Borneo).",
                "Ilmu untuk kemanusiaan (Knowledge for Humanity)"));
        add(new Uni("umt", "UMT", "University of Malaysia Terengganu", "🐠", "rare", 1999,
                "Kuala Nerus, Terengganu", "Public university", "~15,000 students",
                "Marine Science, Fisheries, Oceanography, Maritime Technology, Business",
                "The ocean university", "umt.edu.my",
                "UMT is Malaysia's leading university for marine and fisheries science, right by the South China Sea.",
                "ilmu, Budi, Bakti"));

        // ============ HOMEGROWN PRIVATE UNIVERSITIES ============
        add(new Uni("aimst", "AIMST", "AIMST University", "🧬", "uncommon", 2001,
                "Bedong, Kedah", "Private university", "~5,000 students",
                "Medicine, Dentistry, Pharmacy, Biotechnology, Engineering",
                "The MIIT-founded university", "aimst.edu.my",
                "AIMST was founded by the Malaysian Indian Congress to widen access to science education.",
                "Knowledge is Power"));
        add(new Uni("aiu", "AIU", "Albukhary International University", "🤝", "uncommon", 2010,
                "Alor Setar, Kedah", "Private (non-profit) university", "~1,000 students",
                "Business Administration, Social Development, Information Technology, Education",
                "The scholarship university", "aiu.edu.my",
                "AIU offers full scholarships to students from disadvantaged communities across the Muslim world.",
                "We Care, We Grow"));
        add(new Uni("mediu", "MEDIU", "Al-Madinah International University", "🌙", "uncommon", 2007,
                "Shah Alam, Selangor (online-first)", "Private university (open & online)", "~15,000 students",
                "Islamic Studies, Arabic Language, Business, Computer Science, Education",
                "The Madinah-linked online university", "mediu.edu.my",
                "MEDIU is affiliated with Al-Madinah International University in Saudi Arabia and teaches much of its curriculum online.",
                "ilmu, Akhlak, Amal"));
        add(new Uni("aeu", "AeU", "Asia e University", "💻", "uncommon", 2007,
                "Kuala Lumpur (open & distance learning)", "Private university (online)", "~20,000 students",
                "Business Administration, Education, ICT, Early Childhood Education",
                "The ASEAN e-university", "aeu.edu.my",
                "AeU was set up under the Asia Cooperation Dialogue as an e-learning university for the Asian region.",
                "Education Without Boundaries"));
        add(new Uni("amu", "AMU", "Asia Metropolitan University", "🏥", "uncommon", 2004,
                "Johor Bahru (main); Cheras, Kuala Lumpur", "Private university", "~4,000 students",
                "Nursing, Physiotherapy, Medical Imaging, Business, Occupational Safety",
                "The allied-health university", "amu.edu.my",
                "AMU focuses on allied health sciences and grew from a nursing college in Johor.",
                "ilmu, Budi, Bakti"));
        add(new Uni("apu", "APU", "Asia Pacific University of Technology & Innovation", "🚀", "epic", 1993,
                "Kuala Lumpur (TPM, Bukit Jalil)", "Private university", "~12,000 students",
                "Computer Science, Data Science, Cybersecurity, Business, Engineering, Media",
                "The tech innovation university", "apu.edu.my",
                "APU is one of Malaysia's top private universities for computing, with a partner campus run with APIIT.",
                "ilmu, Inovasi, Integriti"));
        add(new Uni("binary", "Binary", "Binary University", "📊", "uncommon", 1984,
                "Puchong, Selangor", "Private university", "~3,000 students",
                "Management, Entrepreneurship, Accounting, Digital Marketing, HR Management",
                "The management specialist", "binary.edu.my",
                "Binary University specialises in management and entrepreneurship education with industry mentorships.",
                "ilmu, Budi, Bakti"));
        add(new Uni("cityu", "CityU", "City University Malaysia", "🏙️", "uncommon", 1984,
                "Petaling Jaya, Selangor", "Private university", "~5,000 students",
                "Architecture, Business, Accounting, Computing, Hospitality",
                "The urban campus university", "city.edu.my",
                "CityU grew from Unity College and is known for its affordable, city-style campus in PJ.",
                "ilmu, Budi, Bakti"));
        add(new Uni("dhu", "DHU", "DRB-HICOM University of Automotive Malaysia", "🚗", "uncommon", 2010,
                "Pekan, Pahang", "Private university (industry-owned)", "~2,000 students",
                "Automotive Engineering, Technology Management, Business, Logistics",
                "The automotive university", "dhuniversity.edu.my",
                "DHU is owned by DRB-HICOM, Malaysia's biggest automotive group, and sits beside its car assembly plant.",
                "ilmu, Budi, Bakti"));
        add(new Uni("gnu", "GNU", "GlobalNxt University", "🌐", "uncommon", 2012,
                "Kuala Lumpur (online)", "Private university (online)", "~5,000 students",
                "Business Administration, Education, Data Analytics, MBA",
                "The global online university", "globalnxt.edu.my",
                "GlobalNxt delivers fully online degrees built on a global faculty model, born out of Notting Hill College UK.",
                "ilmu Tanpa Sempadan"));
        add(new Uni("help", "HELP", "HELP University", "🧠", "epic", 1986,
                "Kuala Lumpur (Damansara Heights & Subang)", "Private university", "~12,000 students",
                "Psychology, Business, Law, Communication, Computing, American Degree Program",
                "The psychology powerhouse", "help.edu.my",
                "HELP University is best known for its psychology programme, one of the largest in Southeast Asia.",
                "Pursuit of Excellence"));
        add(new Uni("imu", "IMU", "IMU University", "🩺", "epic", 1992,
                "Bukit Jalil, Kuala Lumpur", "Private university (health sciences)", "~4,000 students",
                "Medicine, Dentistry, Pharmacy, Nursing, Chiropractic, Nutrition",
                "The health-sciences specialist", "imu.edu.my",
                "IMU was Malaysia's first private medical university and pioneered the partner-school medical twinning model.",
                "ilmu, Budi, Bakti"));
        add(new Uni("inceif", "INCEIF", "INCEIF University", "🏦", "rare", 2006,
                "Kuala Lumpur", "Private university (Islamic finance)", "~1,000 students",
                "Islamic Finance, Islamic Banking, Actuarial Science, Chartered Islamic Finance Professional",
                "The Islamic finance university", "inceif.org",
                "INCEIF was founded by Bank Negara Malaysia as the global university for Islamic finance.",
                "ilmu, Adab, Amanah"));
        add(new Uni("inti", "INTI", "INTI International University", "🌍", "rare", 1986,
                "Nilai, Negeri Sembilan (main); Subang & Penang campuses", "Private university", "~15,000 students",
                "Business, Computing, Engineering, Health Sciences, Design, US/AU/UK degree transfer",
                "The transfer-degree pioneer", "inti.edu.my",
                "INTI pioneered twinning and credit-transfer programmes with UK, US and Australian universities in Malaysia.",
                "ilmu, Budi, Bakti"));
        add(new Uni("uim", "UIM", "Islamic University of Malaysia", "🕌", "uncommon", 2015,
                "Kuantan, Pahang", "Private university", "~2,000 students",
                "Islamic Studies, Business Administration, Education, Arabic Studies",
                "The Pahang Islamic university", "uim.edu.my",
                "UIM was founded in Pahang to blend traditional Islamic scholarship with contemporary fields.",
                "ilmu, Budi, Bakti"));
        add(new Uni("klust", "KLUST", "Kuala Lumpur University of Science & Technology", "🔬", "rare", 2006,
                "Kuala Lumpur", "Private university", "~3,000 students",
                "Life Sciences, Forensic Science, Biotechnology, Business, Computing",
                "The former UCSI-run science campus", "klust.edu.my",
                "KLUST was formerly known as UCSI University's Kuala Lumpur campus before being renamed for science & technology focus.",
                "ilmu, Budi, Bakti"));
        add(new Uni("limkokwing", "Limkokwing", "Limkokwing University of Creative Technology", "🎭", "rare", 1991,
                "Cyberjaya, Selangor", "Private university", "~6,000 students",
                "Design, Film & TV, Fashion, Architecture, Music, Creative Multimedia",
                "The creative university", "limkokwing.net",
                "Limkokwing built one of the most international student bodies in Malaysia, drawing students from 100+ countries.",
                "ilmu, Kreativiti, Inovasi"));
        add(new Uni("mahsa", "MAHSA", "MAHSA University", "⚕️", "rare", 2005,
                "Jenjarom, Selangor", "Private university (health sciences)", "~8,000 students",
                "Medicine, Dentistry, Pharmacy, Nursing, Physiotherapy, Business",
                "The health campus university", "mahsa.edu.my",
                "MAHSA stands for Malaysian Allied Health Sciences Academy and runs one of the largest nursing schools in Malaysia.",
                "ilmu, Budi, Bakti"));
        add(new Uni("unimel", "UNIMEL", "Malacca Islamic University", "🕌", "uncommon", 2006,
                "Masjid Tanah, Melaka", "Private university (Islamic)", "~3,000 students",
                "Islamic Studies, Law, Business, Engineering, Islamic Banking",
                "Melaka's Islamic university", "unimel.edu.my",
                "UNIMEL is a private Islamic university in Melaka run by the state's Islamic foundation.",
                "ilmu, Akhlak, Amanah"));
        add(new Uni("must", "MUST", "Malaysia University of Science & Technology", "🛰️", "uncommon", 2000,
                "Kelana Jaya, Petaling Jaya", "Private university", "~2,000 students",
                "Engineering, Information Technology, Biotechnology, Management, Logistics",
                "The MIT-inspired university", "must.edu.my",
                "MUST was established with MIT's collaboration and originally modelled its postgraduate programmes on MIT's.",
                "ilmu, Budi, Bakti"));
        add(new Uni("msu", "MSU", "Management & Science University", "🎯", "rare", 2001,
                "Shah Alam, Selangor", "Private university", "~15,000 students",
                "Management, Medicine, Health Sciences, Hospitality, Forensic Science, Fashion",
                "The industry-focused university", "msu.edu.my",
                "MSU is known for aggressive industry partnerships and its top-ranked MBA among private universities.",
                "ilmu, Budi, Bakti"));
        add(new Uni("mila", "MILA", "MILA University", "🎓", "uncommon", 2011,
                "Shah Alam, Selangor", "Private university", "~1,500 students",
                "Business Administration, Accounting, Early Childhood Education, English",
                "The boutique university", "mila.edu.my",
                "MILA University (formerly managed by KDU) offers small-class, British-style education in Shah Alam.",
                "ilmu, Budi, Bakti"));
        add(new Uni("misi", "MISI", "MISI University", "🧵", "uncommon", 2012,
                "Shah Alam, Selangor", "Private university (fashion & design)", "~1,000 students",
                "Fashion Design, Textile Technology, Fashion Business, Retail Management",
                "The fashion university", "misi.edu.my",
                "MISI University is Malaysia's specialist university for fashion, textiles and the apparel industry.",
                "ilmu, Budi, Bakti"));
        add(new Uni("mmu", "MMU", "Multimedia University", "💻", "epic", 1996,
                "Cyberjaya (main); Melaka campus", "Private university", "~13,000 students",
                "Multimedia, Software Engineering, Animation & VFX, Creative Multimedia, Business",
                "Malaysia's first private university", "mmu.edu.my",
                "MMU was the first private university in Malaysia, founded to power the Multimedia Super Corridor.",
                "Ilmu dan Budi"));
        add(new Uni("uniten", "UNITEN", "National Energy University", "⚡", "rare", 1997,
                "Kajang, Selangor", "Private university (utility-owned)", "~10,000 students",
                "Electrical Power Engineering, Energy Systems, Business, Computer Science, Mechanical Engineering",
                "The energy university", "uniten.edu.my",
                "UNITEN is owned by TNB, Malaysia's national utility, and specialises in power and energy engineering.",
                "ilmu, Budi, Bakti"));
        add(new Uni("nilaiu", "Nilai U", "Nilai University", "🌱", "uncommon", 1997,
                "Nilai, Negeri Sembilan", "Private university", "~3,000 students",
                "Business, Computing, Nursing, Hospitality, Engineering",
                "The quiet campus university", "nilai.edu.my",
                "Nilai University sits on a leafy 105-acre campus in the education hub town of Nilai.",
                "ilmu, Budi, Bakti"));
        add(new Uni("oum", "OUM", "Open University Malaysia", "🔓", "rare", 2000,
                "Kuala Lumpur (open & distance learning)", "Private university (open)", "~50,000 students",
                "Business Administration, Education, Nursing, IT, Islamic Studies (part-time & online)",
                "The working-adult university", "oum.edu.my",
                "OUM is Malaysia's premier open university, letting working adults earn degrees through blended online learning.",
                "ilmu untuk Semua (Knowledge for All)"));
        add(new Uni("pu", "PU", "Perdana University", "🧑\u200D⚕️", "uncommon", 2011,
                "Kuala Lumpur", "Private university", "~2,000 students",
                "Medicine, Occupational Therapy, Bioinformatics, Data Science",
                "The royal-address university", "perdanauniversity.edu.my",
                "Perdana University once hosted the Johns Hopkins and Royal College of Surgeons in Ireland medical programmes.",
                "ilmu, Budi, Bakti"));
        add(new Uni("utp", "UTP", "PETRONAS University of Technology", "🛢️", "epic", 1997,
                "Seri Iskandar, Perak", "Private university (industry-owned)", "~7,000 students",
                "Petroleum Engineering, Chemical Engineering, Geoscience, Mechanical Engineering, Computer Science",
                "The energy university", "utp.edu.my",
                "UTP is owned by PETRONAS and specialises in petroleum and energy-related engineering.",
                "Knowledge, Productivity, Integrity"));
        add(new Uni("uptm", "UPTM", "Poly-Tech University of Malaysia", "📐", "uncommon", 2013,
                "Kuala Lumpur (Cheras)", "Private university", "~2,000 students",
                "Business, Accounting, Geomatics, Engineering Technology, Optometry",
                "From poly-tech college to university", "uptm.edu.my",
                "UPTM was upgraded from Kolej Poly-Tech MARA, inheriting strong technical and MARA-linked programmes.",
                "ilmu, Budi, Bakti"));
        add(new Uni("qiu", "QIU", "Quest International University", "❓", "uncommon", 2011,
                "Ipoh, Perak", "Private university", "~4,000 students",
                "Medicine, Pharmacy, Business, Computer Science, Mass Communication",
                "Perak's city university", "qiu.edu.my",
                "QIU is Perak's home-grown private university, launched by the state government to boost higher education in Ipoh.",
                "ilmu, Budi, Bakti"));
        add(new Uni("segi", "SEGi", "SEGi University", "🌟", "rare", 1999,
                "Kota Damansara, Selangor", "Private university", "~12,000 students",
                "Medicine, Dentistry, Pharmacy, Business, Early Childhood, Hospitality",
                "The growing giant", "segi.edu.my",
                "SEGi grew from a nursing college into one of Malaysia's largest private education groups with 5 campuses.",
                "ilmu, Budi, Bakti"));
        add(new Uni("uis", "UIS", "Selangor Islamic University", "🕌", "uncommon", 2018,
                "Bandar Seri Putra, Bangi, Selangor", "Private university (Islamic)", "~2,000 students",
                "Islamic Studies, Business, Creative Arts, Communication",
                "The Selangor royal university", "uis.edu.my",
                "UIS was founded under the Selangor Sultan's patronage, formerly known as UNISEL's Islamic wing.",
                "ilmu, Budi, Bakti"));
        add(new Uni("unishams", "UniSHAMS", "Sultan Abdul Halim Mu'adzam Shah International Islamic University", "🕋", "uncommon", 2014,
                "Kedah (Alor Setar & Jitra)", "Private university (Islamic)", "~2,000 students",
                "Islamic Studies, Law, Arabic, Business Administration",
                "Kedah's Islamic university", "unishams.edu.my",
                "UniSHAMS is named after the Sultan of Kedah and focuses on Arabic-medium Islamic higher education.",
                "ilmu, Budi, Bakti"));
        add(new Uni("usas", "USAS", "Sultan Azlan Shah University", "👑", "uncommon", 2016,
                "Kuala Kangsar, Perak", "Private university (Islamic)", "~1,000 students",
                "Islamic Studies, Law, Business, Usuluddin",
                "The royal-town university", "usas.edu.my",
                "USAS is named after Sultan Azlan Shah and sits in the royal town of Kuala Kangsar.",
                "ilmu, Budi, Bakti"));
        add(new Uni("sunway", "Sun-U", "Sunway University", "🌈", "epic", 2004,
                "Bandar Sunway, Selangor", "Private university", "~13,000 students",
                "Business, Accounting, Computer Science, Culinary Arts, Healthcare, Design",
                "The sustainable campus", "sunway.edu.my",
                "Sunway University sits inside the self-contained township of Bandar Sunway next to Sunway Lagoon theme park.",
                "Knowledge for Sustainable Development"));
        add(new Uni("taylors", "TU", "Taylor's University", "☕", "epic", 1969,
                "Subang Jaya, Selangor", "Private university", "~12,000 students",
                "Hospitality & Tourism, Culinary Arts, Business, Computer Science, Architecture",
                "Lakeside campus", "taylors.edu.my",
                "Taylor's hospitality school is ranked among the world's top for hospitality & leisure management.",
                "Virtus et Veritas"));
        add(new Uni("utar", "UTAR", "Tunku Abdul Rahman University", "🏮", "epic", 2002,
                "Kampar, Perak (main); Sungai Long, Selangor", "Private (non-profit) university", "~20,000 students",
                "Engineering, Business, Medicine, Chinese Studies, Accountancy, Computer Science",
                "The community-founded university", "utar.edu.my",
                "UTAR was founded by the MCA education foundation and named after Malaysia's first father of independence.",
                "ilmu, Budi, Bakti"));
        add(new Uni("tarumt", "TAR UMT", "Tunku Abdul Rahman University of Management & Technology", "📈", "rare", 1969,
                "Setapak, Kuala Lumpur", "Private university college (university status 2022)", "~30,000 students",
                "Accounting, Business, Computing, Engineering Technology, Design",
                "TAR College grown up", "tarc.edu.my",
                "TAR UMT is the former TARC, one of Malaysia's most affordable and popular colleges for accountancy and business.",
                "ilmu, Budi, Bakti"));
        add(new Uni("unirazak", "UNIRAZAK", "Tun Abdul Razak University", "🏛️", "uncommon", 1997,
                "Kuala Lumpur", "Private university", "~2,000 students",
                "Business Administration, Accounting, Government Studies, Banking & Finance",
                "The capital-city university", "unirazak.edu.my",
                "UNIRAZAK is named after Malaysia's second Prime Minister and specialises in banking, finance and government studies.",
                "ilmu, Budi, Bakti"));
        add(new Uni("ucsi", "UCSI", "UCSI University", "🎵", "epic", 1986,
                "Cheras, Kuala Lumpur (main); Springhill & Kuching campuses", "Private university", "~11,000 students",
                "Medicine, Pharmacy, Music, Architecture, Business, Culinary Arts",
                "The music & medicine university", "ucsiuniversity.edu.my",
                "UCSI runs one of Asia's most respected classical music conservatoires alongside a full medical school.",
                "ilmu, Budi, Bakti"));
        add(new Uni("unitar", "UNITAR", "UNITAR International University", "📡", "uncommon", 1997,
                "Petaling Jaya, Selangor", "Private university", "~10,000 students",
                "Business, Education, Early Childhood, Design, Law",
                "The blended-learning pioneer", "unitar.my",
                "UNITAR was Malaysia's first virtual university and now blends online and campus learning for working adults.",
                "ilmu, Budi, Bakti"));
        add(new Uni("uoc", "UoC", "University of Cyberjaya", "🖥️", "rare", 2005,
                "Cyberjaya, Selangor", "Private university", "~5,000 students",
                "Medicine, Pharmacy, Occupational Therapy, Psychology, Business, Data Science",
                "The tech-city university", "cyberjaya.edu.my",
                "UoC began as Cyberjaya University College of Medical Sciences and grew into a full university in Malaysia's tech hub.",
                "ilmu, Budi, Bakti"));
        add(new Uni("unikl", "UniKL", "University of Kuala Lumpur", "🛩️", "epic", 2002,
                "Kuala Lumpur + 7 branch campuses nationwide", "Private university (MARA-owned)", "~20,000 students",
                "Aviation, Marine Engineering, Business, Medical Science Technology, Manufacturing, Design",
                "The industry-skills university", "unikl.edu.my",
                "UniKL operates 7 specialised institutes including Malaysia's leading aviation and marine engineering schools.",
                "ilmu, Budi, Bakti"));
        add(new Uni("umwales", "UM-Wales", "University of Malaya-Wales", "🤝", "common", 2013,
                "Kuala Lumpur", "Private university (joint venture)", "~3,000 students",
                "Business Administration, Design, Marketing, Accounting, IT",
                "The UM-UKW joint venture", "umwales.edu.my",
                "UM-Wales is a joint venture between Universiti Malaya and the University of Wales, UK, focused on the creative economy.",
                "ilmu, Budi, Bakti"));
        add(new Uni("unisel", "UNISEL", "University of Selangor", "🌏", "rare", 1999,
                "Bestari Jaya (main); Shah Alam campus", "Private (state-owned) university", "~15,000 students",
                "Education, Biotechnology, Business, Industrial Technology, Information Technology",
                "The Selangor state university", "unisel.edu.my",
                "UNISEL is owned by the Selangor state government and is the first state-owned private university in Malaysia.",
                "ilmu, Budi, Bakti"));
        add(new Uni("uts", "UTS", "University of Technology Sarawak", "🦏", "common", 2013,
                "Sibu, Sarawak", "Private (state-owned) university", "~2,000 students",
                "Civil Engineering, Quantity Surveying, Business, Applied Science, Architecture",
                "Sibu's university", "uts.edu.my",
                "UTS (formerly UCTS) was Sarawak's first private university, founded to serve the central region's industry needs.",
                "ilmu, Budi, Bakti"));
        add(new Uni("unimy", "UniMy", "University Malaysia of Computer Science & Engineering", "🤖", "common", 2012,
                "Putrajaya", "Private university", "~1,500 students",
                "Computer Science, Software Engineering, Data Science, Cybersecurity, Business Computing",
                "The pure-CS university", "unimy.edu.my",
                "UniMy is Malaysia's only specialist computer science and engineering university, based in Putrajaya.",
                "ilmu, Budi, Bakti"));
        add(new Uni("wou", "WOU", "Wawasan Open University", "🌅", "common", 2006,
                "George Town, Penang (open & distance learning)", "Private (non-profit) university", "~10,000 students",
                "Business Administration, Accounting, Education, Psychology, Technology Management",
                "The Penang open university", "wou.edu.my",
                "WOU was founded by the Wawasan Education Foundation in Penang for affordable adult and distance learning.",
                "ilmu untuk Semua"));

        // ============ FOREIGN UNIVERSITY BRANCH CAMPUSES ============
        add(new Uni("curtin", "Curtin MY", "Curtin University Malaysia", "🦘", "rare", 1999,
                "Miri, Sarawak", "Private (Australian branch campus)", "~4,000 students",
                "Engineering, Business, Applied Science, Media & Communication",
                "Curtin's largest overseas campus", "curtin.edu.my",
                "Curtin Malaysia is the largest international campus of Australia's Curtin University, set beside the Borneo coastline.",
                "Make Tomorrow Better"));
        add(new Uni("hwum", "HWUM", "Heriot-Watt University Malaysia", "🏭", "rare", 2012,
                "Putrajaya", "Private (UK branch campus)", "~2,000 students",
                "Engineering, Business, Psychology, Data Science, Actuarial Science",
                "The Scottish award-winner", "hw.ac.uk/malaysia",
                "Heriot-Watt Malaysia is Putrajaya's only university, a green-campus Scottish institution dating to 1821.",
                "Leading Minds, Creating Futures"));
        add(new Uni("monash", "Monash MY", "Monash University Malaysia", "🦘", "epic", 1998,
                "Bandar Sunway, Selangor", "Private (Australian branch campus)", "~8,000 students",
                "Pharmacy, Business, Engineering, Computer Science, Psychology, Medicine",
                "Monash Malaysia", "monash.edu.my",
                "Monash Malaysia is the third-largest campus of Australia's Monash University and its first overseas campus.",
                "Ancora Imparo (I am still learning)"));
        add(new Uni("numed", "NUMed", "Newcastle University Medicine Malaysia", "🩺", "rare", 2009,
                "Iskandar Puteri, Johor", "Private (UK branch campus)", "~1,000 students",
                "Medicine (MBBS), Biomedical Sciences",
                "The Johor medical campus", "ncl.ac.uk/numed",
                "NUMed awards the exact same Newcastle University UK medical degree, studied entirely in Malaysia.",
                "Ilmu, Budi, Bakti"));
        add(new Uni("rui", "RUI", "Raffles University Iskandar", "🎨", "uncommon", 2011,
                "Iskandar Puteri, Johor", "Private (Singapore-linked) university", "~1,000 students",
                "Design, Fashion, Business, Psychology, Accounting",
                "The Raffles education branch", "raffles-university.edu.my",
                "RUI is part of the Raffles Education Corporation, Singapore's largest private design education group.",
                "ilmu, Budi, Bakti"));
        add(new Uni("rumc", "RUMC", "RCSI & UCD Malaysia Campus", "⚕️", "rare", 1996,
                "George Town, Penang", "Private (Irish branch campus)", "~500 students",
                "Medicine (MB BCh BAO), Transnational Medical Education",
                "The Irish medical campus", "rumc.ie",
                "RUMC awards a joint Irish medical degree from RCSI and University College Dublin, with clinical years in Penang hospitals.",
                "Consilio Manuque (Scholarship and Dexterity)"));
        add(new Uni("swinburne", "Swinburne", "Swinburne University of Technology Sarawak Campus", "🌊", "rare", 2000,
                "Kuching, Sarawak", "Private (Australian branch campus)", "~4,000 students",
                "Engineering, Business, Design, Computer Science, Science",
                "The Kuching tech campus", "swinburne.edu.my",
                "Swinburne Sarawak is the only Australian university campus in East Malaysia, awarding Melbourne degrees in Borneo.",
                "ilmu, Budi, Bakti"));
        add(new Uni("unmc", "UoN MY", "University of Nottingham Malaysia", "🎓", "legend", 2000,
                "Semenyih, Selangor", "Private (UK branch campus)", "~5,000 students",
                "Engineering, Business, Psychology, Computer Science, Biosciences",
                "A UK degree in Malaysia", "nottingham.edu.my",
                "It was the first UK university to open a full branch campus in Malaysia; degrees are awarded by Nottingham UK.",
                "Sapientia Urbs Conditur (A City is Built on Wisdom)"));
        add(new Uni("uorm", "UoRM", "University of Reading Malaysia", "📚", "common", 2015,
                "Iskandar Puteri, Johor", "Private (UK branch campus)", "~800 students",
                "Business, Finance, Real Estate, Psychology, Law",
                "Reading in EduCity", "reading.edu.my",
                "UoRM is the University of Reading's Asia campus in EduCity Iskandar, with degrees identical to its UK ones.",
                "ilmu, Budi, Bakti"));
        add(new Uni("usmc", "USMC", "University of Southampton Malaysia", "🚢", "rare", 2012,
                "Iskandar Puteri, Johor", "Private (UK branch campus)", "~500 students",
                "Engineering (Aeronautics, Mechanical, EEE), Business, Foundation",
                "The Southampton engineering campus", "southampton.edu.my",
                "USMC is a top-100 UK engineering university's Asia campus, sharing its curriculum with the UK degree programme.",
                "ilmu, Budi, Bakti"));
        add(new Uni("uowmy", "UOW MY", "University of Wollongong Malaysia", "🇦🇺", "common", 2019,
                "Batu Kawan, Penang", "Private (Australian branch campus)", "~1,500 students",
                "Business, Computing, Engineering, Communication & Media",
                "Wollongong's newest campus", "uow.edu.my",
                "UOW Malaysia (formerly KDU) joined Australia's University of Wollongong network, bringing NSW degrees to Penang.",
                "ilmu, Budi, Bakti"));
        add(new Uni("xmum", "XMUM", "Xiamen University Malaysia", "🏮", "rare", 2016,
                "Salak Tinggi, Sepang, Selangor", "Private (Chinese branch campus)", "~6,000 students",
                "Chinese Studies, Economics, Accounting, Journalism, Electrical Engineering, Traditional Chinese Medicine",
                "China's first campus in Malaysia", "xmu.edu.my",
                "XMUM is the first overseas campus of a Chinese public university and the first to teach maritime silk-road economics.",
                "Pursue Excellence, Strive for Perfection"));

        // ============ PRIVATE UNIVERSITY COLLEGES ============
        add(new Uni("berjayauc", "BERJAYA UC", "BERJAYA University College", "🏨", "common", 2008,
                "Kuala Lumpur", "Private university college", "~2,000 students",
                "Hospitality, Culinary Arts, Retail Management, Business, Event Management",
                "The hospitality specialist", "berjaya.edu.my",
                "BERJAYA UC is owned by the Berjaya Corporation group and trains students in its own 5-star hotels.",
                "ilmu, Budi, Bakti"));
        add(new Uni("firstcity", "First City", "First City University College", "🏙️", "common", 1988,
                "Bandar Utama, Petaling Jaya", "Private university college", "~4,000 students",
                "Computing, Business, Design, Engineering, Mass Communication",
                "The Bandar Utama college", "firstcity.edu.my",
                "First City UC is located beside the 1 Utama shopping centre, founded by the FC Group.",
                "ilmu, Budi, Bakti"));
        add(new Uni("gmiucas", "GMI-UcAS", "GMI-University College of Applied Sciences", "⚙️", "common", 1986,
                "Kuala Lumpur (Kajang)", "Private university college (technical)", "~1,500 students",
                "Mechatronics, Tool & Die Engineering, Industrial Maintenance, Automation Technology",
                "The German-Malaysian institute", "gmiuc.edu.my",
                "GMI was established as a joint German-Malaysian institute for precision industrial skills.",
                "ilmu, Budi, Bakti"));
        add(new Uni("hcuc", "HCUC", "Han Chiang University College of Communication", "📰", "common", 1999,
                "Jelutong, Penang", "Private university college", "~2,000 students",
                "Journalism, Broadcasting, Business, Chinese Studies, IT",
                "Penang's Chinese-media college", "hchu.edu.my",
                "HCUC began as Han Chiang College and is Penang's leading Chinese-language media school.",
                "ilmu, Budi, Bakti"));
        add(new Uni("ijnuc", "IJNUC", "IJN University College", "❤️", "common", 2011,
                "Kuala Lumpur", "Private university college", "~1,000 students",
                "Cardiovascular Technology, Perfusion, Nursing, Allied Health Sciences",
                "The heart institute college", "ijn.com.my",
                "IJNUC is run by the National Heart Institute (IJN), Malaysia's premier cardiac hospital.",
                "ilmu, Budi, Bakti"));
        add(new Uni("juc", "JUC", "Jesselton University College", "🌺", "common", 2008,
                "Kota Kinabalu, Sabah", "Private university college", "~1,500 students",
                "Business, Hospitality, Tourism, Culinary Arts, Early Childhood Education",
                "Sabah's city college", "juc.edu.my",
                "JUC is named after Jesselton, Kota Kinabalu's colonial name, and focuses on hospitality for Borneo tourism.",
                "ilmu, Budi, Bakti"));
        add(new Uni("luc", "LUC", "Lincoln University College", "🧑\u200D⚕️", "common", 2002,
                "Petaling Jaya, Selangor", "Private university college", "~10,000 students",
                "Medicine, Dentistry, Pharmacy, Nursing, Business, Engineering",
                "The international-student hub", "lincoln.edu.my",
                "Lincoln UC has one of Malaysia's most international student bodies, drawing thousands of foreign students.",
                "ilmu, Budi, Bakti"));
        add(new Uni("linton", "LINTON", "Linton University College", "🔩", "common", 1985,
                "Mantin, Negeri Sembilan", "Private university college", "~4,000 students",
                "Engineering, Built Environment, Business, IT, Design",
                "The engineering veteran", "linton.edu.my",
                "Linton is one of Malaysia's oldest private engineering colleges, now part of the UCSI Education Group.",
                "ilmu, Budi, Bakti"));
        add(new Uni("neuc", "NEUC", "New Era University College", "✨", "common", 1997,
                "Kajang, Selangor", "Private (non-profit) university college", "~2,000 students",
                "Chinese Studies, Art & Design, Media Studies, Education, Business",
                "The community college", "newera.edu.my",
                "NEUC was founded by Malaysia's Chinese community to provide mother-tongue tertiary education.",
                "ilmu, Budi, Bakti"));
        add(new Uni("saito", "SAITO UC", "SAITO University College", "✂️", "common", 1988,
                "Kuala Lumpur", "Private university college", "~2,000 students",
                "Culinary Arts, Business, Graphic Design, Fashion Design, Hospitality",
                "The creative skills college", "saito.edu.my",
                "SAITO UC grew from a design college into a full university college with strong culinary and design programmes.",
                "ilmu, Budi, Bakti"));
        add(new Uni("southernuc", "Southern UC", "Southern University College", "🌴", "common", 2012,
                "Skudai, Johor", "Private (non-profit) university college", "~3,000 students",
                "Business, Art & Design, Chinese Studies, Engineering, IT",
                "Johor's community college", "southern.edu.my",
                "Southern UC was founded by the Johor Chinese community, upgrading from Southern College (1990).",
                "ilmu, Budi, Bakti"));
        add(new Uni("twintech", "Twintech", "Twintech International University College of Technology", "🏗️", "common", 1993,
                "Kuala Lumpur", "Private university college", "~2,000 students",
                "Architecture, Engineering, Biotechnology, Business, Nursing",
                "The twin-technology college", "twintech.edu.my",
                "Twintech is known for affordable architecture and biotechnology programmes in the heart of KL.",
                "ilmu, Budi, Bakti"));
        add(new Uni("klmuc", "KLMUC", "UNITAR University College Kuala Lumpur", "🏙️", "common", 1991,
                "Kuala Lumpur", "Private university college", "~3,000 students",
                "Mass Communication, Business, Fashion Design, Cosmetology, Psychology",
                "The KL city college", "klmuc.edu.my",
                "KLMUC (formerly Berkeley UCKL) sits in central KL and is known for its media and fashion programmes.",
                "ilmu, Budi, Bakti"));
        add(new Uni("ucsf", "UCSF", "University College Sabah Foundation", "🌿", "common", 2012,
                "Kota Kinabalu, Sabah", "Private university college", "~2,000 students",
                "Conservation Biology, Tropical Forestry, Ecotourism, Business, Social Work",
                "The Yayasan Sabah college", "ucsf.edu.my",
                "UCSF is owned by Yayasan Sabah and specialises in Borneo's unique ecology and conservation.",
                "ilmu, Budi, Bakti"));
        add(new Uni("uctati", "UC TATI", "University College TATI", "⛽", "common", 2004,
                "Kemaman, Terengganu", "Private university college (technical)", "~2,000 students",
                "Petroleum Engineering, Welding Technology, Manufacturing, Electrical Engineering",
                "The oil-and-gas college", "tati.edu.my",
                "UC TATI began as a welding school (Terengganu Advanced Technical Institute) and now serves the east-coast oil & gas industry.",
                "ilmu, Budi, Bakti"));
        add(new Uni("widaduc", "Widad UC", "Widad University College", "🩹", "common", 1997,
                "Kuantan, Pahang", "Private university college", "~3,000 students",
                "Nursing, Physiotherapy, Business, Accountancy, Early Childhood Education",
                "Kuantan's health college", "widad.edu.my",
                "Widad UC (formerly Kolej Widad) is one of Pahang's oldest private colleges, strong in health sciences.",
                "ilmu, Budi, Bakti"));
        add(new Uni("ucam", "UCAM", "University College of Agroscience Malaysia", "🌾", "common", 2011,
                "Klang, Selangor", "Private university college", "~1,500 students",
                "Agroscience, Plantation Management, Food Science, Business, Land Management",
                "The agro college", "ucam.edu.my",
                "UCAM specialises in plantation and agro-industry management, tied to Malaysia's commodity sector.",
                "ilmu, Budi, Bakti"));
    }

    private Universities() {}
}
