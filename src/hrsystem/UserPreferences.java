package hrsystem;

import java.awt.Color;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Name: UserPreferences
 * Purpose: Architecture-domain class with the personal settings of one
 * user: theme, colours, text size, dashboard layout and notification
 * choices. It is saved with the account, so it comes back after the next
 * sign-in. It never affects permissions.
 *
 * @author Hussain Alaskari
 * @version 6.0
 */
public class UserPreferences implements Serializable {

    private static final long serialVersionUID = 1L;

    /** How bright the program looks. */
    public enum Mode {
        /** White surfaces. */
        LIGHT("Light"),
        /** Dark surfaces. */
        DARK("Dark"),
        /** Follows the computer. */
        SYSTEM("Same as my computer"),
        /** Black, white and yellow for maximum readability. */
        CONTRAST("High contrast");

        private final String label;

        Mode(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** Ready-made sidebar and accent colours. */
    public enum Preset {
        MIDNIGHT("Midnight Blue", 0x191970, 0x6C7BD9),
        OCEAN("Ocean Blue", 0x0B4F7A, 0x3B9BD6),
        EMERALD("Emerald Green", 0x0B5D46, 0x2FAF87),
        ROYAL("Royal Purple", 0x4B2A86, 0x9A78E0),
        BURGUNDY("Burgundy", 0x6B1830, 0xC7566F),
        SLATE("Slate Grey", 0x3F4C5C, 0x8496AB),
        CHARCOAL("Charcoal Black", 0x202327, 0x7D8590),
        TURQUOISE("Turquoise", 0x0E5F66, 0x2BB5BE),
        SUNSET("Sunset Orange", 0x8A3A10, 0xF08A4B),
        ROSE("Rose Gold", 0x7A4650, 0xD39AA2),
        LAVENDER("Lavender", 0x5B4E8C, 0xA99AE0),
        NAVY("Corporate Navy", 0x14284B, 0x5C82C4);

        private final String label;
        private final int sidebar;
        private final int accent;

        Preset(String label, int sidebar, int accent) {
            this.label = label;
            this.sidebar = sidebar;
            this.accent = accent;
        }

        /** @return sidebar colour */
        public Color getSidebar() {
            return new Color(sidebar);
        }

        /** @return accent colour */
        public Color getAccent() {
            return new Color(accent);
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** Smallest and largest text size in percent. */
    static final int MIN_TEXT = 90;
    static final int MAX_TEXT = 120;

    private static final int MAX_READ = 2000;

    private Mode mode = Mode.LIGHT;
    /** "ar", "en" or null for the language of the sign-in screen. */
    private String language;
    private Integer sidebar;
    private Integer selected;
    private Integer accent;
    private int textPercent = 100;
    private boolean reducedMotion;
    private boolean sidebarCollapsed;
    /** Hidden groups of the sidebar; null in older data files. */
    private java.util.TreeSet<String> folded;
    private ArrayList<String> widgetOrder = new ArrayList<>();
    private HashSet<String> hiddenWidgets = new HashSet<>();
    private ArrayList<String> shortcuts = new ArrayList<>();
    private HashSet<String> mutedCategories = new HashSet<>();
    private LinkedHashSet<String> readNotifications = new LinkedHashSet<>();

    /**
     * Name: copyAppearance
     * Purpose: Copies the colours and text size, for a preview that can be
     * cancelled.
     *
     * @return a separate copy
     */
    UserPreferences copyAppearance() {
        UserPreferences p = new UserPreferences();
        p.mode = mode;
        p.sidebar = sidebar;
        p.selected = selected;
        p.accent = accent;
        p.textPercent = textPercent;
        p.reducedMotion = reducedMotion;
        return p;
    }

    /**
     * Name: useAppearance
     * Purpose: Takes over the colours and text size of a preview.
     *
     * @param p the preview
     */
    void useAppearance(UserPreferences p) {
        mode = p.mode;
        sidebar = p.sidebar;
        selected = p.selected;
        accent = p.accent;
        textPercent = p.textPercent;
        reducedMotion = p.reducedMotion;
    }

    public Mode getMode() {
        return mode == null ? Mode.LIGHT : mode;
    }

    public void setMode(Mode mode) {
        this.mode = mode;
    }

    /** @return own sidebar colour, or null for the role theme */
    public Color getSidebar() {
        return sidebar == null ? null : new Color(sidebar);
    }

    public void setSidebar(Color c) {
        sidebar = c == null ? null : c.getRGB() & 0xFFFFFF;
    }

    /** @return own colour of the selected menu item, or null */
    public Color getSelected() {
        return selected == null ? null : new Color(selected);
    }

    public void setSelected(Color c) {
        selected = c == null ? null : c.getRGB() & 0xFFFFFF;
    }

    /** @return own accent colour, or null */
    public Color getAccent() {
        return accent == null ? null : new Color(accent);
    }

    public void setAccent(Color c) {
        accent = c == null ? null : c.getRGB() & 0xFFFFFF;
    }

    public int getTextPercent() {
        return textPercent < MIN_TEXT ? 100 : textPercent;
    }

    public void setTextPercent(int percent) {
        textPercent = Math.max(MIN_TEXT, Math.min(MAX_TEXT, percent));
    }

    public boolean isReducedMotion() {
        return reducedMotion;
    }

    public void setReducedMotion(boolean value) {
        reducedMotion = value;
    }

    public boolean isSidebarCollapsed() {
        return sidebarCollapsed;
    }

    public void setSidebarCollapsed(boolean value) {
        sidebarCollapsed = value;
    }

    /** @return names of the dashboard widgets in the chosen order */
    public List<String> getWidgetOrder() {
        return new ArrayList<>(widgetOrder);
    }

    /** @return names of hidden dashboard widgets */
    public Set<String> getHiddenWidgets() {
        return new HashSet<>(hiddenWidgets);
    }

    /**
     * Name: setWidgets
     * Purpose: Saves the dashboard layout. Two empty lists restore the
     * default layout.
     *
     * @param order widget names in order
     * @param hidden widget names that are not shown
     */
    public void setWidgets(List<String> order, Set<String> hidden) {
        widgetOrder = new ArrayList<>(order);
        hiddenWidgets = new HashSet<>(hidden);
    }

    /** @return page keys of the favourite shortcuts */
    public List<String> getShortcuts() {
        return new ArrayList<>(shortcuts);
    }

    public void setShortcuts(List<String> keys) {
        shortcuts = new ArrayList<>(keys);
    }

    /** @return notification categories the user switched off */
    public Set<String> getMutedCategories() {
        return new HashSet<>(mutedCategories);
    }

    public void setMutedCategories(Set<String> categories) {
        mutedCategories = new HashSet<>(categories);
    }

    public boolean isRead(String key) {
        return readNotifications.contains(key);
    }

    /**
     * Name: setRead
     * Purpose: Marks a notification as read or unread. Only the newest
     * entries are kept, so the data file does not grow without limit.
     *
     * @param key notification key
     * @param read true for read
     */
    public void setRead(String key, boolean read) {
        readNotifications.remove(key);
        if (read) {
            readNotifications.add(key);
            while (readNotifications.size() > MAX_READ) {
                readNotifications.remove(readNotifications.iterator().next());
            }
        }
    }

    /**
     * Name: toggleGroup
     * Purpose: Hides or shows a group of the sidebar.
     *
     * @param title the heading of the group
     */
    void toggleGroup(String title) {
        if (folded == null) {
            folded = new java.util.TreeSet<>();
        }
        if (!folded.remove(title)) {
            folded.add(title);
        }
    }

    /** @return true if the group of the sidebar is hidden */
    boolean isFolded(String title) {
        return folded != null && folded.contains(title);
    }

    /** @return "ar", "en" or null if the user has not chosen */
    public String getLanguage() {
        return language;
    }

    /**
     * Name: setLanguage
     * Purpose: Remembers the language of the user.
     *
     * @param language "ar" for Arabic or "en" for English
     */
    public void setLanguage(String language) {
        this.language = "ar".equals(language) ? "ar" : "en";
    }
}
