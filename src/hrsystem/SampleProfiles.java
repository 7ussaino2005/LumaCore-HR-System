package hrsystem;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Name: SampleProfiles
 * Purpose: Gives the sample employees a profile picture and every sample
 * user a short biography, so the system looks like one that people really
 * use. It runs once for a data file. A picture or text that somebody chose
 * is never replaced, and administrators are left out completely.
 *
 * @author Hussain Alaskari
 * @version 6.1
 */
final class SampleProfiles {

    /** Part of the employees who get a picture, in percent. */
    static final int PERCENT = 79;

    /** Part of these pictures that are drawn faces, in percent. */
    private static final int FACES = 15;

    /**
     * Subjects of the photos in the folder "avatars": the interest,
     * first photo, last photo, and two sentences for the biography.
     */
    private static final String[][] SUBJECTS = {
        {"Coffee", "1", "16",
            "My day starts with a good coffee.",
            "I know every coffee shop near the office."},
        {"Technology", "17", "22",
            "I build small computer projects in the evening.",
            "I like to learn how new tools work."},
        {"Reading", "23", "27",
            "I always have a book with me.",
            "Ask me for a good book, I have a long list."},
        {"Writing", "28", "34",
            "I write and draw in a notebook every day.",
            "I still like pen and paper best."},
        {"Plants and flowers", "35", "53",
            "My balcony is full of plants.",
            "Flowers make every desk better."},
        {"Pottery", "54", "55",
            "I am learning pottery. My cups are almost round.",
            "Working with clay helps me relax."},
        {"Photography", "56", "66",
            "I take far too many photos.",
            "My camera comes with me on every trip."},
        {"The sea", "67", "90",
            "I feel best near the sea.",
            "A sunset at the beach is the best end of a day."},
        {"Friends", "91", "93",
            "My friends and family come first.",
            "Good friends are the best thing in life."},
        {"Hiking", "94", "113",
            "I spend my holidays in the mountains.",
            "I collect hiking trails, not souvenirs."},
        {"Camping", "114", "118",
            "In winter I go camping with friends.",
            "A tent and a fire are all I need."},
        {"Sneakers", "119", "124",
            "I have more sneakers than I need.",
            "Comfortable shoes are important to me."},
        {"Skateboarding", "125", "127",
            "I still go skateboarding at the weekend.",
            "I fell off my skateboard many times, and I always got up again."},
        {"Cats", "128", "133",
            "My cat thinks that my laptop is a bed.",
            "At home my cat is the manager."},
        {"Dogs", "134", "139",
            "The dog in my picture makes me smile every day.",
            "I know most dogs in my street by name."},
        {"Birds", "140", "143",
            "I like to watch birds early in the morning.",
            "I can listen to birds for hours."},
        {"Horses", "144", "149",
            "I have loved horses since I was a child.",
            "On Fridays I go riding."},
        {"Cooking", "150", "158",
            "At home I like to try new recipes.",
            "I bring something home-made to every team lunch."},
        {"Nature", "159", "171",
            "Quiet places in nature give me energy.",
            "I like mountains, lakes and fresh air."},
        {"The desert", "172", "176",
            "The quiet of the desert is special to me.",
            "In winter you will find me in the desert."},
        {"Palm trees and travel", "177", "179",
            "I like warm evenings and palm trees.",
            "I am always planning the next trip."},
        {"Astronomy", "180", "184",
            "I look at the stars whenever the sky is clear.",
            "I know the phases of the moon by heart."},
        {"Cars", "185", "191",
            "I like classic cars and long drives.",
            "I am saving for my dream car."},
        {"Motorcycles", "192", "194",
            "I love my motorcycle, and I always wear a helmet.",
            "A short ride clears my head."},
        {"Cycling", "195", "200",
            "I cycle when the weather is cool.",
            "Two wheels are better than four."},
        {"Football", "201", "203",
            "I play football with friends every week.",
            "I never miss a big match."},
        {"Basketball", "204", "206",
            "I play basketball after work.",
            "I am not tall, but I am quick."},
        {"Chess", "207", "208",
            "I never say no to a game of chess.",
            "I think three moves ahead, sometimes four."},
        {"Music", "209", "220",
            "There is always music playing near me.",
            "I play music at home, and my neighbours are patient."},
        {"Surfing", "221", "224",
            "I learned surfing on holiday and never stopped.",
            "I check the waves before the news."},
        {"Travel", "225", "233",
            "I am always planning the next trip.",
            "I want to see one new country every year."},
        {"Walking in the rain", "234", "238",
            "I am one of the few people who love rain.",
            "A walk in the rain is never a bad idea."},
        {"Watches", "239", "241",
            "I like watches, so I have no excuse to be late.",
            "I collect old watches."},
        {"Swimming", "242", "244",
            "I try to swim before work.",
            "I am happiest in the water."},
        {"Butterflies", "245", "247",
            "I like the small things that others walk past.",
            "I photograph butterflies in the garden."},
        {"Running", "248", "249",
            "I run a few kilometres before breakfast.",
            "I am training for my first long run."}};

    /** Photos that show a woman, for example from behind. */
    private static final List<Integer> WOMEN = java.util.Arrays.asList(
        1, 12, 15, 24, 29, 30, 35, 37, 38, 39, 40, 41, 45, 46, 47, 49, 50, 67, 72, 74, 75, 77, 80, 82, 96, 97,
        107, 110, 199, 236, 237, 240);

    /** Photos that show a man, for example from behind. */
    private static final List<Integer> MEN = java.util.Arrays.asList(
        58, 70, 76, 78, 79, 81, 100, 102, 103, 108, 113, 119, 120, 124, 125, 126, 127, 149, 190, 192, 193, 194,
        200, 239, 241, 244);

    /** Interests of people without a photo, with a matching sentence. */
    private static final String[][] HOBBIES = {
        {"Reading", "I always have a book with me."},
        {"Football", "I play football with friends every week."},
        {"Cooking", "At home I like to try new recipes."},
        {"Walking", "A long walk in the evening clears my head."},
        {"Photography", "I take far too many photos of the sea."},
        {"Swimming", "I try to swim before work."},
        {"Travel", "I am always planning the next trip."},
        {"Drawing", "I draw small sketches in every notebook."},
        {"Gardening", "My balcony is full of plants."},
        {"Chess", "I never say no to a game of chess."},
        {"Languages", "I am learning a new language, slowly."},
        {"Family time", "Weekends are for my family."},
        {"Fishing", "On quiet mornings I go fishing."},
        {"Cycling", "I cycle when the weather is cool."},
        {"Music", "There is always music playing near me."},
        {"Board games", "I bring the board games to every gathering."}};

    /** Words found in department names, with what the people there do. */
    private static final String[][] WORK = {
        {"Customer", "I help our customers and make sure their questions are answered.",
            "I like it when a worried customer leaves with a smile."},
        {"Engineering", "I work on our engineering projects, from the first drawing to the last check.",
            "I enjoy finding out why something does not work."},
        {"Finance", "I look after numbers, invoices and monthly reports.", "I like a balance sheet that closes the first time."},
        {"Human", "I support our employees from their first day.", "My door is open if you need help with an HR question."},
        {"Information", "I keep our systems running and help when technology does not.",
            "Yes, I will ask if you have restarted it."},
        {"Legal", "I read contracts and rules, so others do not have to.", "Clear and simple wording is important to me."},
        {"Marketing", "I help people discover what we do.", "Good ideas usually come to me during lunch."},
        {"Operations", "I make sure the daily work runs smoothly.", "I like a good plan and a short meeting."},
        {"Research", "I test new ideas and see which of them work.", "I ask \"what if\" very often."},
        {"Sales", "I meet customers and find the right solution for them.", "I enjoy meeting new people every day."}};

    private static final String[] GREETING = {"Hello! ", "Hi, welcome to my profile. ", "Salam! ", "", "", ""};

    private static final String[] CLOSING = {"Say hello if you see me.", "Coffee is always a good idea.",
        "I am happy to help new colleagues.", "Send me a message at any time.", "", "", ""};

    private SampleProfiles() {
    }

    /**
     * Name: fill
     * Purpose: Adds the pictures and biographies, once for a data file,
     * as soon as at least half of the employees have an account.
     *
     * @param system the HR system
     * @return number of profiles that were changed
     */
    static int fill(HrSystem system) {
        Workspace w = system.workspace();
        int linked = 0;
        for (UserAccount u : system.getUsers()) {
            linked += u.getEmployeeId() > 0 ? 1 : 0;
        }
        if (w.sampleProfiles || linked == 0 || linked * 2 < system.getEmployees().size()) {
            return 0; // after a clean start it waits until the employees have accounts
        }
        List<String> admins = new ArrayList<>();
        for (UserAccount u : system.getUsers()) {
            if (u.getRole() == HrTypes.Role.ADMIN) {
                admins.add(u.getDisplayName().trim().toLowerCase(java.util.Locale.ROOT));
            }
        }
        List<UserAccount> people = new ArrayList<>();
        int own = 0;
        int skipped = 0;
        int changed = 0;
        for (UserAccount u : system.getUsers()) {
            if (u.getRole() == HrTypes.Role.ADMIN
                    || admins.contains(u.getDisplayName().trim().toLowerCase(java.util.Locale.ROOT))) {
                skipped += u.getEmployeeId() > 0 ? 1 : 0;
                continue; // the administrator's profile is never touched
            }
            if (u.getEmployeeId() > 0 && hasPicture(u)) {
                own++;
            } else if (u.getEmployeeId() > 0) {
                people.add(u);
            } else {
                changed += write(system, u, 0) ? 1 : 0;
            }
        }
        // a fixed shuffle: the same data always gives the same pictures
        java.util.Collections.shuffle(people, new Random(79_2026L));
        int wanted = Math.min(people.size(),
                Math.round((people.size() + own + skipped) * PERCENT / 100f) - own);
        int[] used = new int[AvatarPainter.PHOTOS + 1];
        Random random = new Random(2026L);
        for (int i = 0; i < people.size(); i++) {
            UserAccount u = people.get(i);
            int style = 0;
            if (i < wanted) {
                Employee e = system.findEmployee(u.getEmployeeId());
                boolean female = e != null && Character.toUpperCase(e.getGender()) == 'F';
                style = i * 100L / Math.max(1, wanted) < FACES ? AvatarPainter.FACE + i * 2 + (female ? 0 : 1)
                        : AvatarPainter.PHOTO + nextPhoto(used, female ? MEN : WOMEN, random);
                u.getProfile().setAvatarStyle(style);
            }
            changed += write(system, u, style) || style > 0 ? 1 : 0;
        }
        w.sampleProfiles = true;
        system.audit("UPDATE", "SAMPLE DATA", "Sample pictures and biographies added to " + changed + " profiles");
        return changed;
    }

    /** Takes one of the least used photos that fits to the person. */
    private static int nextPhoto(int[] used, List<Integer> unsuitable, Random random) {
        List<Integer> best = new ArrayList<>();
        for (int i = 1; i < used.length; i++) {
            if (!unsuitable.contains(i)) {
                if (!best.isEmpty() && used[i] < used[best.get(0)]) {
                    best.clear();
                }
                if (best.isEmpty() || used[i] == used[best.get(0)]) {
                    best.add(i);
                }
            }
        }
        int photo = best.get(random.nextInt(best.size()));
        used[photo]++;
        return photo;
    }

    static boolean hasPicture(UserAccount u) {
        return u.getProfile().getAvatar() != null || u.getProfile().getAvatarStyle() > 0;
    }

    /** Writes the biography of a person who has none. */
    private static boolean write(HrSystem system, UserAccount u, int style) {
        UserProfile p = u.getProfile();
        if (!p.getBiography().isEmpty()) {
            return false;
        }
        Random r = new Random(u.getUsername().hashCode() * 31L + 7);
        r.nextInt();
        Employee e = system.findEmployee(u.getEmployeeId());
        Department d = e == null ? null : system.getDepartmentOf(e);
        String[] hobby = HOBBIES[r.nextInt(HOBBIES.length)];
        String about = hobby[1];
        String interest = hobby[0];
        String[] subject = subject(style);
        if (subject != null) { // the text fits to the picture
            interest = subject[0] + (subject[0].equals(hobby[0]) ? "" : ", " + hobby[0]);
            about = subject[3 + r.nextInt(2)];
        }
        StringBuilder bio = new StringBuilder(pick(GREETING, r)).append(work(u, d, r)).append(' ').append(about);
        String end = pick(CLOSING, r);
        if (!end.isEmpty()) {
            bio.append(' ').append(end);
        }
        p.setTexts(bio.toString(), String.join(", ", p.getSkills()),
                p.getInterests().isEmpty() ? interest : String.join(", ", p.getInterests()),
                String.join("\n", p.getAchievements()));
        return true;
    }

    private static String work(UserAccount u, Department d, Random r) {
        switch (u.getRole()) {
            case HR_MANAGER:
                return "I lead the HR team and I care about a fair and friendly workplace.";
            case PAYROLL_OFFICER:
                return "I prepare the payroll, so that everyone is paid correctly and on time.";
            case DEPARTMENT_MANAGER:
                return d == null ? "I lead a great team." : "I lead the " + d.getName() + " team and I am proud of it.";
            default:
                break;
        }
        for (String[] w : WORK) {
            if (d != null && d.getName().contains(w[0])) {
                return r.nextBoolean() ? w[1] : w[1] + " " + w[2];
            }
        }
        return d == null ? "I am part of the LumaCore team." : "I am part of the " + d.getName() + " team.";
    }

    private static String[] subject(int style) {
        int photo = style - AvatarPainter.PHOTO;
        for (String[] s : SUBJECTS) {
            if (style < AvatarPainter.FACE && photo >= Integer.parseInt(s[1]) && photo <= Integer.parseInt(s[2])) {
                return s;
            }
        }
        return null;
    }

    private static String pick(String[] list, Random r) {
        return list[r.nextInt(list.length)];
    }
}
