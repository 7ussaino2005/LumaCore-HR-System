package hrsystem;

import java.awt.AWTEvent;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.ComponentOrientation;
import java.awt.Container;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Toolkit;
import java.awt.event.AWTEventListener;
import java.awt.event.ContainerEvent;
import java.awt.event.WindowEvent;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JPasswordField;
import javax.swing.JDialog;
import javax.swing.JMenuItem;
import javax.swing.JToolTip;
import javax.swing.border.Border;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;

/**
 * Name: Lang
 * Purpose: Shows the program in English or Arabic. The screens keep their
 * English text and it is translated only at the moment it is drawn, so
 * saved data, searches and the audit log never change with the language.
 * The phrases are in the file arabic.txt (English, a tab, Arabic); {} in a
 * phrase stands for a changing part such as a name or a number. In Arabic
 * the layout also runs from right to left.
 *
 * @author Hussain Alaskari
 * @version 7.0
 */
public final class Lang {

    /** Name of the language on the button; the mark stops it being translated. */
    static final String ENGLISH_NAME = "‎English";
    static final String ARABIC_NAME = "العربية";

    private static final String FILE = "/hrsystem/arabic.txt";
    private static final int CACHE_SIZE = 5000;
    private static final String MIRRORED = "lumacore.mirrored";
    private static final String LEFT_TO_RIGHT = "lumacore.leftToRight";

    /** Signs that join two phrases which can be translated one by one. */
    private static final String[] JOINS = {"   ", "  |  ", " | ", "  •  ", " • ", ": ", "  -  ", " - ",
        " – ", ". ", ", "};

    private static final String[][] MONTHS = {{"Jan", "January", "يناير"}, {"Feb", "February", "فبراير"},
        {"Mar", "March", "مارس"}, {"Apr", "April", "أبريل"}, {"May", "May", "مايو"}, {"Jun", "June", "يونيو"},
        {"Jul", "July", "يوليو"}, {"Aug", "August", "أغسطس"}, {"Sep", "September", "سبتمبر"},
        {"Oct", "October", "أكتوبر"}, {"Nov", "November", "نوفمبر"}, {"Dec", "December", "ديسمبر"}};
    private static final Pattern DATE = Pattern.compile("(?<=\\d )([A-Z][a-z]{2,8})\\b|\\b([A-Z][a-z]{2,8})(?= \\d{4})");
    private static final String[][] DAYS = {{"Mon", "Monday", "الاثنين"}, {"Tue", "Tuesday", "الثلاثاء"},
        {"Wed", "Wednesday", "الأربعاء"}, {"Thu", "Thursday", "الخميس"}, {"Fri", "Friday", "الجمعة"},
        {"Sat", "Saturday", "السبت"}, {"Sun", "Sunday", "الأحد"}};
    private static final Pattern DAY = Pattern.compile("\\b(Mon|Tue|Wed|Thu|Fri|Sat|Sun)(?:day|sday|nesday|rsday|urday)?\\b");

    private static final Map<String, String> PHRASES = new HashMap<>();
    private static final List<Template> TEMPLATES = new ArrayList<>();
    private static final Map<String, String> CACHE = new HashMap<>();

    private static boolean arabic;
    private static AWTEventListener mirror;

    private Lang() {
    }

    /** A phrase with changing parts, for example "Page {} of {}". */
    private static final class Template {
        final Pattern pattern;
        final String longest;
        final int letters;
        final String arabic;

        Template(String english, String arabic) {
            StringBuilder regex = new StringBuilder();
            String best = "";
            int count = 0;
            String[] parts = english.split("\\{\\}", -1);
            for (int i = 0; i < parts.length; i++) {
                regex.append(i == 0 ? "" : "(.*?)").append(Pattern.quote(parts[i]));
                best = parts[i].length() > best.length() ? parts[i] : best;
                count += parts[i].replaceAll("[^A-Za-z]", "").length();
            }
            this.pattern = Pattern.compile(regex.toString(), Pattern.DOTALL);
            this.longest = best;
            this.letters = count;
            this.arabic = arabic;
        }
    }

    /** @return true if the program is shown in Arabic */
    public static boolean isArabic() {
        return arabic;
    }

    /**
     * Name: use
     * Purpose: Chooses the language for windows opened from now on.
     *
     * @param language "ar" for Arabic, anything else for English
     */
    public static synchronized void use(String language) {
        arabic = "ar".equals(language);
        Toolkit toolkit = Toolkit.getDefaultToolkit();
        if (arabic && mirror == null) {
            load();
            mirror = Lang::prepare;
            toolkit.addAWTEventListener(mirror, AWTEvent.CONTAINER_EVENT_MASK | AWTEvent.WINDOW_EVENT_MASK);
        } else if (!arabic && mirror != null) {
            toolkit.removeAWTEventListener(mirror);
            mirror = null;
        }
    }

    private static synchronized void load() {
        if (!PHRASES.isEmpty()) {
            return;
        }
        try (InputStream in = Lang.class.getResourceAsStream(FILE)) {
            if (in == null) {
                return; // without the file the program stays in English
            }
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            String line = reader.readLine();
            while (line != null) {
                int tab = line.indexOf('\t');
                if (tab > 0) {
                    add(line.substring(0, tab), line.substring(tab + 1));
                }
                line = reader.readLine();
            }
        } catch (IOException e) {
            System.err.println("The Arabic phrases could not be read: " + e.getMessage());
        }
        // the phrase with the most fixed letters is the best match
        TEMPLATES.sort((a, b) -> Integer.compare(b.letters, a.letters));
    }

    private static void add(String english, String translated) {
        if (english.contains("{}")) {
            Template t = new Template(english, translated);
            if (t.letters >= 2) {
                TEMPLATES.add(t);
            }
        } else {
            PHRASES.put(english, translated);
        }
    }

    /**
     * Name: tr
     * Purpose: Returns a text in the language of the program. A text that
     * is not in the phrase file, such as a person's name, stays the same.
     *
     * @param text the English text, possibly HTML (may be null)
     * @return the text to show
     */
    public static String tr(String text) {
        return arabic ? arabic(text) : text;
    }

    /**
     * Name: arabic
     * Purpose: Translates a text whatever language the program uses, for
     * example for an Arabic contract.
     *
     * @param text the English text (may be null)
     * @return the Arabic text, or the same text if it is unknown
     */
    static synchronized String arabic(String text) {
        if (text == null || text.trim().isEmpty()) {
            return text;
        }
        load();
        String known = CACHE.get(text);
        if (known == null) {
            known = text.startsWith("<html") ? html(text) : lines(text);
            if (CACHE.size() >= CACHE_SIZE) {
                CACHE.clear();
            }
            CACHE.put(text, known);
        }
        return known;
    }

    /** Translates the words of an HTML text and leaves its tags alone. */
    private static String html(String text) {
        StringBuilder out = new StringBuilder();
        Matcher m = Pattern.compile("<[^>]*>").matcher(text);
        int last = 0;
        while (m.find()) {
            out.append(words(text.substring(last, m.start()))).append(m.group());
            last = m.end();
        }
        return out.append(words(text.substring(last))).toString();
    }

    private static final Pattern ENTITY = Pattern.compile("&(?:[a-zA-Z]+|#\\d+);");

    /** Translates the words of one text node; entities such as &amp;nbsp; are kept. */
    private static String words(String part) {
        if (part.trim().isEmpty()) {
            return part;
        }
        boolean fixedSpaces = part.contains("&nbsp;");
        String plain = part.replace("&nbsp;", " ").replace("&lt;", "<").replace("&gt;", ">")
                .replace("&quot;", "\"").replace("&#39;", "'").replace("&amp;", "&");
        if (ENTITY.matcher(plain).find()) {
            return part; // an unusual entity: leave the node alone
        }
        String translated = lines(plain);
        if (translated.equals(plain)) {
            return part;
        }
        String html = translated.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        return fixedSpaces ? html.replace(" ", "&nbsp;") : html;
    }

    private static String lines(String text) {
        String[] lines = text.split("\n", -1);
        for (int i = 0; i < lines.length; i++) {
            String core = lines[i].trim();
            if (!core.isEmpty()) {
                int start = lines[i].indexOf(core);
                lines[i] = lines[i].substring(0, start) + dates(phrase(core, 0))
                        + lines[i].substring(start + core.length());
            }
        }
        return String.join("\n", lines);
    }

    private static String phrase(String text, int depth) {
        String found = PHRASES.get(text);
        if (found != null || depth > 4) {
            return found == null ? text : found;
        }
        for (Template t : TEMPLATES) {
            if (text.contains(t.longest)) {
                Matcher m = t.pattern.matcher(text);
                if (m.matches() && !joined(m)) {
                    return fill(t.arabic, m, depth);
                }
            }
        }
        for (String join : JOINS) {
            if (text.contains(join)) {
                String[] parts = text.split(Pattern.quote(join), -1);
                for (int i = 0; i < parts.length; i++) {
                    parts[i] = phrase(parts[i], depth + 1);
                }
                return String.join(join, parts);
            }
        }
        return text;
    }

    /**
     * @return true if a changing part of a matched template holds a join such
     * as " | ", so the template swallowed several phrases of a line; the line
     * is then split on the join instead, and each phrase is looked up alone
     */
    private static boolean joined(Matcher m) {
        for (int i = 1; i <= m.groupCount(); i++) {
            for (String join : JOINS) {
                if (m.group(i).contains(join)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static String fill(String translated, Matcher m, int depth) {
        StringBuilder out = new StringBuilder();
        String[] parts = translated.split("\\{\\}", -1);
        for (int i = 0; i < parts.length; i++) {
            out.append(parts[i]);
            if (i < parts.length - 1 && i < m.groupCount()) {
                String value = m.group(i + 1);
                out.append(value.equals("s") ? "" : phrase(value, depth + 1)); // "s" is an English plural
            }
        }
        return out.toString();
    }

    /** Writes the month and day of a date such as Sunday, 13 Dec 2026 in Arabic. */
    private static String dates(String text) {
        Matcher m = DATE.matcher(text);
        StringBuffer out = new StringBuffer();
        while (m.find()) {
            String month = m.group(1) == null ? m.group(2) : m.group(1);
            String found = month;
            for (String[] names : MONTHS) {
                if (names[0].equals(found) || names[1].equals(found)) {
                    month = names[2];
                }
            }
            m.appendReplacement(out, Matcher.quoteReplacement(month));
        }
        m.appendTail(out);
        Matcher d = DAY.matcher(out.toString());
        StringBuffer days = new StringBuffer();
        while (d.find()) {
            String day = d.group();
            for (String[] names : DAYS) {
                if (names[0].equals(day) || names[1].equals(day)) {
                    day = names[2];
                }
            }
            d.appendReplacement(days, Matcher.quoteReplacement(day));
        }
        return d.appendTail(days).toString();
    }

    // ---- Right-to-left layout --------------------------------------------------

    /** Turns every part added to a window so that it reads from the right. */
    private static void prepare(AWTEvent event) {
        if (event.getID() == ContainerEvent.COMPONENT_ADDED) {
            ContainerEvent added = (ContainerEvent) event;
            turnLayout(added.getContainer(), added.getChild());
            turn(added.getChild());
        } else if (event.getID() == WindowEvent.WINDOW_OPENED && event.getSource() instanceof JDialog) {
            JDialog dialog = (JDialog) event.getSource();
            dialog.setTitle(tr(dialog.getTitle()));
        }
    }

    /**
     * Name: keepLeftToRight
     * Purpose: Keeps a field left to right in Arabic too, for text that is
     * always typed in Latin letters such as usernames and passwords, so the
     * cursor and symbols do not jump while typing.
     *
     * @param c the field
     */
    static void keepLeftToRight(JComponent c) {
        c.putClientProperty(LEFT_TO_RIGHT, Boolean.TRUE);
        c.setComponentOrientation(ComponentOrientation.LEFT_TO_RIGHT);
    }

    private static boolean keepsLeftToRight(Component c) {
        // passwords are always typed left to right, in every dialog
        return c instanceof JPasswordField
                || c instanceof JComponent && ((JComponent) c).getClientProperty(LEFT_TO_RIGHT) != null;
    }

    private static void turn(Component c) {
        if (keepsLeftToRight(c)) {
            return;
        }
        if (c.getComponentOrientation() == ComponentOrientation.RIGHT_TO_LEFT && !(c instanceof Container
                && ((Container) c).getComponentCount() > 0)) {
            return;
        }
        c.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        if (c instanceof JMenuItem) {
            ((JMenuItem) c).setText(tr(((JMenuItem) c).getText()));
        } else if (c instanceof JToolTip) {
            ((JToolTip) c).setTipText(tr(((JToolTip) c).getTipText()));
        }
        if (c instanceof JComponent && ((JComponent) c).getClientProperty(MIRRORED) == null) {
            JComponent part = (JComponent) c;
            part.putClientProperty(MIRRORED, Boolean.TRUE);
            Border border = part.getBorder();
            Border turned = turn(border);
            if (turned != border) {
                part.setBorder(turned);
            }
        }
        if (c instanceof Container) {
            for (Component child : ((Container) c).getComponents()) {
                turnLayout((Container) c, child);
                turn(child);
            }
        }
    }

    /**
     * Name: turnLayout
     * Purpose: Replaces left and right in a layout by start and end, so the
     * layout itself mirrors the parts when the container reads from the
     * right. Box layouts along the page axis mirror the alignment of their
     * parts on their own, so alignments are never changed here.
     *
     * @param parent the container
     * @param child the part just added
     */
    private static void turnLayout(Container parent, Component child) {
        if (parent.getLayout() instanceof GridBagLayout) {
            GridBagLayout layout = (GridBagLayout) parent.getLayout();
            GridBagConstraints gbc = layout.getConstraints(child);
            int anchor = relative(gbc.anchor);
            if (anchor != gbc.anchor) {
                gbc.anchor = anchor;
                layout.setConstraints(child, gbc);
            }
        } else if (parent.getLayout() instanceof BorderLayout) {
            BorderLayout layout = (BorderLayout) parent.getLayout();
            Object place = layout.getConstraints(child);
            if (BorderLayout.WEST.equals(place) || BorderLayout.EAST.equals(place)) {
                layout.removeLayoutComponent(child);
                layout.addLayoutComponent(child, BorderLayout.WEST.equals(place) ? BorderLayout.LINE_START
                        : BorderLayout.LINE_END);
            }
        } else if (parent.getLayout() instanceof FlowLayout) {
            FlowLayout layout = (FlowLayout) parent.getLayout();
            if (layout.getAlignment() == FlowLayout.LEFT) {
                layout.setAlignment(FlowLayout.LEADING);
            } else if (layout.getAlignment() == FlowLayout.RIGHT) {
                layout.setAlignment(FlowLayout.TRAILING);
            }
        } else if (parent.getLayout() instanceof BoxLayout) {
            int axis = ((BoxLayout) parent.getLayout()).getAxis();
            if (axis == BoxLayout.X_AXIS) {
                parent.setLayout(new BoxLayout(parent, BoxLayout.LINE_AXIS));
            } else if (axis == BoxLayout.Y_AXIS) {
                parent.setLayout(new BoxLayout(parent, BoxLayout.PAGE_AXIS));
            }
        }
        if (parent.getComponentOrientation() != ComponentOrientation.RIGHT_TO_LEFT) {
            parent.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        }
    }

    /** The orientation-aware form of a grid-bag anchor. */
    private static int relative(int anchor) {
        switch (anchor) {
            case GridBagConstraints.WEST:
                return GridBagConstraints.LINE_START;
            case GridBagConstraints.EAST:
                return GridBagConstraints.LINE_END;
            case GridBagConstraints.NORTHWEST:
                return GridBagConstraints.FIRST_LINE_START;
            case GridBagConstraints.NORTHEAST:
                return GridBagConstraints.FIRST_LINE_END;
            case GridBagConstraints.SOUTHWEST:
                return GridBagConstraints.LAST_LINE_START;
            case GridBagConstraints.SOUTHEAST:
                return GridBagConstraints.LAST_LINE_END;
            default:
                return anchor;
        }
    }

    private static Border turn(Border border) {
        if (border instanceof CompoundBorder) {
            CompoundBorder both = (CompoundBorder) border;
            return BorderFactory.createCompoundBorder(turn(both.getOutsideBorder()), turn(both.getInsideBorder()));
        }
        if (border != null && border.getClass() == EmptyBorder.class) {
            Insets in = ((EmptyBorder) border).getBorderInsets();
            return in.left == in.right ? border : new EmptyBorder(in.top, in.right, in.bottom, in.left);
        }
        return border;
    }
}
