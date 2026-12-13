package hrsystem;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Name: UserProfile
 * Purpose: Architecture-domain class with the parts of a profile that the
 * user writes: picture, cover, biography, skills and links. Official
 * employment data is not stored here and cannot be changed here.
 *
 * @author Hussain Alaskari
 * @version 6.0
 */
public class UserProfile implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Who may see an optional part of the profile. */
    public enum Visibility {
        /** Every signed-in user. */
        EVERYONE("Everyone in the company"),
        /** People who manage employee records. */
        HR("HR only"),
        /** Nobody else. */
        ONLY_ME("Only me");

        private final String label;

        Visibility(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** Optional parts with their own privacy setting. */
    public enum Part {
        BIOGRAPHY("Biography", Visibility.EVERYONE),
        LINKS("Social media links", Visibility.EVERYONE),
        SKILLS("Skills and achievements", Visibility.EVERYONE),
        INTERESTS("Interests and hobbies", Visibility.EVERYONE),
        CONTACT("Phone and e-mail", Visibility.HR),
        BIRTHDAY("Birthday (day and month only)", Visibility.ONLY_ME);

        private final String label;
        private final Visibility standard;

        Part(String label, Visibility standard) {
            this.label = label;
            this.standard = standard;
        }

        /** @return the setting used until the user changes it */
        public Visibility getStandard() {
            return standard;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** Supported links and the only web addresses they may point to. */
    public enum Link {
        LINKEDIN("LinkedIn", "linkedin.com"),
        INSTAGRAM("Instagram", "instagram.com"),
        GITHUB("GitHub", "github.com"),
        WEBSITE("Website", "");

        private final String label;
        private final String host;

        Link(String label, String host) {
            this.label = label;
            this.host = host;
        }

        /**
         * Name: check
         * Purpose: Checks and completes a link. Only secure web addresses
         * are accepted, and a LinkedIn link must really go to LinkedIn.
         *
         * @param typed the address or the user name
         * @return the full address, or an empty text
         */
        String check(String typed) {
            String t = typed == null ? "" : typed.trim();
            if (t.isEmpty()) {
                return "";
            }
            if (!host.isEmpty() && t.matches("@?[A-Za-z0-9._-]{2,40}") && !t.contains(host)) {
                t = "https://www." + host + (this == LINKEDIN ? "/in/" : "/") + t.replace("@", "");
            }
            if (!t.matches("(?i)[a-z]+://.*")) {
                t = "https://" + t;
            }
            java.net.URI uri;
            try {
                uri = new java.net.URI(t);
            } catch (java.net.URISyntaxException exception) {
                throw new IllegalArgumentException("The " + label + " address is not valid.", exception);
            }
            String h = uri.getHost() == null ? "" : uri.getHost().toLowerCase(java.util.Locale.ROOT);
            boolean right = host.isEmpty() ? h.contains(".") : h.equals(host) || h.endsWith("." + host);
            if (!"https".equalsIgnoreCase(uri.getScheme()) || !right || uri.getUserInfo() != null || t.length() > 200) {
                throw new IllegalArgumentException("The " + label + " address must start with https://"
                        + (host.isEmpty() ? "" : " and belong to " + host) + ".");
            }
            return t;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    static final int MAX_BIO = 400;
    private static final int MAX_ITEMS = 12;

    private byte[] avatar;
    private int avatarStyle;
    private byte[] cover;
    private int coverStyle;
    private String biography = "";
    private ArrayList<String> skills = new ArrayList<>();
    private ArrayList<String> interests = new ArrayList<>();
    private ArrayList<String> achievements = new ArrayList<>();
    private EnumMap<Link, String> links = new EnumMap<>(Link.class);
    private EnumMap<Part, Visibility> privacy = new EnumMap<>(Part.class);

    /** @return the uploaded picture as a JPEG, or null */
    public byte[] getAvatar() {
        return avatar == null ? null : avatar.clone();
    }

    void setAvatar(byte[] jpeg) {
        avatar = jpeg == null ? null : jpeg.clone();
    }

    /** @return number of the chosen ready-made avatar, 0 for initials */
    public int getAvatarStyle() {
        return avatarStyle;
    }

    void setAvatarStyle(int style) {
        avatarStyle = style;
        avatar = null;
    }

    /** @return the uploaded cover as a JPEG, or null */
    public byte[] getCover() {
        return cover == null ? null : cover.clone();
    }

    void setCover(byte[] jpeg) {
        cover = jpeg == null ? null : jpeg.clone();
    }

    /** @return number of the chosen cover photo, 0 for a changing one */
    public int getCoverStyle() {
        return coverStyle;
    }

    void setCoverStyle(int style) {
        coverStyle = style;
        cover = null;
    }

    public String getBiography() {
        return biography;
    }

    public List<String> getSkills() {
        return new ArrayList<>(skills);
    }

    public List<String> getInterests() {
        return new ArrayList<>(interests);
    }

    public List<String> getAchievements() {
        return new ArrayList<>(achievements);
    }

    /** @return copy of the links */
    public Map<Link, String> getLinks() {
        return new EnumMap<>(links);
    }

    /**
     * Name: getVisibility
     * Purpose: Returns who may see a part of the profile.
     *
     * @param part the part
     * @return the setting
     */
    public Visibility getVisibility(Part part) {
        Visibility v = privacy.get(part);
        return v == null ? part.getStandard() : v;
    }

    void setVisibility(Part part, Visibility visibility) {
        privacy.put(part, visibility);
    }

    /**
     * Name: setTexts
     * Purpose: Saves the written parts after checking their length.
     *
     * @param bio biography
     * @param skillList skills, separated by commas
     * @param interestList interests, separated by commas
     * @param achievementList achievements, one on each line
     */
    void setTexts(String bio, String skillList, String interestList, String achievementList) {
        String b = HrRecords.optional(bio);
        if (b.length() > MAX_BIO) {
            throw new IllegalArgumentException("The biography can have at most " + MAX_BIO + " characters (now "
                    + b.length() + ").");
        }
        ArrayList<String> s = items(skillList, ",", "skills");
        ArrayList<String> i = items(interestList, ",", "interests");
        ArrayList<String> a = items(achievementList, "\n", "achievements");
        biography = b;
        skills = s;
        interests = i;
        achievements = a;
    }

    private static ArrayList<String> items(String text, String separator, String what) {
        ArrayList<String> list = new ArrayList<>();
        for (String part : HrRecords.optional(text).split(separator)) {
            String t = part.trim();
            if (t.length() > 80) {
                throw new IllegalArgumentException("One of the " + what + " is longer than 80 characters.");
            }
            if (!t.isEmpty() && !list.contains(t)) {
                list.add(t);
            }
        }
        if (list.size() > MAX_ITEMS) {
            throw new IllegalArgumentException("Enter at most " + MAX_ITEMS + " " + what + ".");
        }
        return list;
    }

    /**
     * Name: setLinks
     * Purpose: Saves the links after checking all of them.
     *
     * @param typed addresses typed by the user
     */
    void setLinks(Map<Link, String> typed) {
        EnumMap<Link, String> checked = new EnumMap<>(Link.class);
        for (Map.Entry<Link, String> l : typed.entrySet()) {
            String url = l.getKey().check(l.getValue());
            if (!url.isEmpty()) {
                checked.put(l.getKey(), url);
            }
        }
        links = checked;
    }
}
