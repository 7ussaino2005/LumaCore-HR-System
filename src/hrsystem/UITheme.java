package hrsystem;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Arrays;
import java.util.List;
import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.ButtonModel;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPasswordField;
import javax.swing.JRadioButton;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.border.AbstractBorder;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicArrowButton;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicComboBoxRenderer;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicPasswordFieldUI;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.plaf.basic.BasicTextAreaUI;
import javax.swing.plaf.basic.BasicTextFieldUI;
import javax.swing.text.JTextComponent;

/**
 * Name: UITheme
 * Purpose: Application-domain helper that defines the look of the
 * whole program in one place: colours, fonts and reusable styling for
 * buttons, text fields, drop-down lists, check boxes, radio buttons and
 * scroll bars. Keeping the styling here makes every screen consistent.
 *
 * @author Hussain Alaskari
 * @version 2.0
 */
public final class UITheme {

    // ---- Colours ---------------------------------------------------
    /** Sidebar background. */
    public static Color SIDEBAR = RoleTheme.CHARCOAL.getSidebar();
    /** Background of the selected sidebar item. */
    public static Color SIDEBAR_ACTIVE = RoleTheme.CHARCOAL.getSelected();
    /** Text colour of unselected sidebar items. */
    public static Color SIDEBAR_TEXT = RoleTheme.CHARCOAL.getSidebarText();
    /** Text of the group headings and status line in the sidebar. */
    public static Color SIDEBAR_HEADING = RoleTheme.CHARCOAL.getHeading();
    /** Accent of the current theme. */
    public static Color ACCENT = RoleTheme.CHARCOAL.getAccent();
    /** Page background. */
    public static Color PAGE = new Color(0xF5F6F8);
    /** Login page background. */
    public static Color LOGIN_BG = new Color(229, 231, 235);
    /** Card / surface background. */
    public static Color SURFACE = Color.WHITE;
    /** Light grey surface used for table headers and read-only fields. */
    public static Color SURFACE_MUTED = new Color(249, 250, 251);
    /** Border colour of cards and dividers. */
    public static Color BORDER = new Color(0xE2E5E9);
    /** Border colour of input fields. */
    public static Color INPUT_BORDER = new Color(209, 213, 219);
    /** Main text colour. */
    public static Color TEXT = new Color(0x1F2937);
    /** Secondary text colour. */
    public static Color TEXT_MUTED = new Color(107, 114, 128);
    /** Placeholder text colour. */
    public static Color PLACEHOLDER = new Color(156, 163, 175);
    /** Primary action colour of the current theme. */
    public static Color PRIMARY = RoleTheme.CHARCOAL.getSidebar();
    /** Primary colour when hovered. */
    public static Color PRIMARY_HOVER = RoleTheme.CHARCOAL.getSelected();
    /** Light tint of the accent, for selections and icon tiles. */
    public static Color PRIMARY_SOFT = tint(RoleTheme.CHARCOAL.getAccent());
    /** Dark button colour (login). */
    public static Color DARK = new Color(17, 24, 39);
    /** Danger colour (delete). */
    public static Color DANGER = new Color(220, 38, 38);
    /** Danger colour when hovered. */
    public static final Color DANGER_HOVER = new Color(185, 28, 28);
    /** Light red tint. */
    public static Color DANGER_SOFT = new Color(254, 226, 226);
    /** Success colour (green). */
    public static Color SUCCESS = new Color(22, 163, 74);
    /** Light green tint used for badges. */
    public static Color SUCCESS_SOFT = new Color(220, 252, 231);
    /** Dark green text used on badges. */
    public static Color SUCCESS_TEXT = new Color(22, 101, 52);
    /** Amber text for warnings. */
    public static Color WARNING = new Color(0x92400E);
    /** Light grey used for avatars and secondary buttons. */
    public static Color NEUTRAL_SOFT = new Color(229, 231, 235);
    /** Row hover colour in tables. */
    public static Color ROW_HOVER = new Color(243, 246, 252);

    /** Text of links and icons on cards; readable in every mode. */
    public static Color LINK = PRIMARY;
    /** Text on primary buttons. */
    public static Color ON_PRIMARY = Color.WHITE;
    /** Text of a selected menu item. */
    public static Color ON_SELECTED = Color.WHITE;
    /** Background of information notes. */
    public static Color INFO_SOFT = new Color(239, 246, 255);

    /** Text size in percent of the normal size. */
    private static int textPercent = 100;

    /** True while dark or high-contrast surfaces are used. */
    private static boolean dark;

    /** Corner radius used for buttons, inputs and cards. */
    public static final int RADIUS = 10;

    /** Font family chosen for this computer. */
    private static final String FAMILY = chooseFamily();

    /**
     * Name: UITheme Constructor
     * Purpose: Private constructor - utility class.
     */
    private UITheme() {
    }

    /**
     * Name: apply
     * Purpose: Switches the program to a role theme with light surfaces.
     *
     * @param theme the theme
     */
    public static void apply(RoleTheme theme) {
        apply(theme, null);
    }

    /**
     * Name: apply
     * Purpose: Switches the program to a role theme and the personal
     * settings of a user. It is called before a window is built, so all its
     * components use the same colours. Text colours are corrected
     * automatically, so a colour chosen by the user is always readable.
     *
     * @param theme the theme of the role
     * @param prefs personal settings, or null
     */
    public static void apply(RoleTheme theme, UserPreferences prefs) {
        UserPreferences.Mode mode = prefs == null ? UserPreferences.Mode.LIGHT : prefs.getMode();
        boolean contrast = mode == UserPreferences.Mode.CONTRAST;
        dark = contrast || mode == UserPreferences.Mode.DARK
                || mode == UserPreferences.Mode.SYSTEM && SystemTheme.isDark();
        textPercent = prefs == null ? 100 : prefs.getTextPercent();
        surfaces(contrast);

        Color side = prefs == null || prefs.getSidebar() == null ? theme.getSidebar() : prefs.getSidebar();
        Color accent = prefs == null || prefs.getAccent() == null ? theme.getAccent() : prefs.getAccent();
        Color chosen = prefs != null && prefs.getSelected() != null ? prefs.getSelected()
                : side.equals(theme.getSidebar()) ? theme.getSelected()
                : ColorMath.mix(side, ColorMath.isDark(side) ? Color.WHITE : Color.BLACK, 0.16);
        if (contrast) {
            side = Color.BLACK;
            accent = new Color(0xFFD400);
            chosen = new Color(0xFFD400);
        }
        SIDEBAR = side;
        SIDEBAR_ACTIVE = chosen;
        SIDEBAR_TEXT = ColorMath.readable(side.equals(theme.getSidebar()) ? theme.getSidebarText()
                : ColorMath.mix(side, ColorMath.isDark(side) ? Color.WHITE : Color.BLACK, 0.85), side,
                ColorMath.READABLE);
        SIDEBAR_HEADING = ColorMath.readable(side.equals(theme.getSidebar()) ? theme.getHeading()
                : ColorMath.mix(side, SIDEBAR_TEXT, 0.6), side, ColorMath.READABLE);
        ON_SELECTED = ColorMath.isDark(chosen) ? Color.WHITE : Color.BLACK;
        ACCENT = accent;
        // buttons must stand out from a dark page, so they use the accent there
        PRIMARY = dark ? accent : side;
        PRIMARY_HOVER = dark ? ColorMath.mix(accent, Color.WHITE, 0.15) : chosen;
        ON_PRIMARY = ColorMath.contrast(Color.WHITE, PRIMARY) >= ColorMath.READABLE ? Color.WHITE : Color.BLACK;
        if (ColorMath.contrast(ON_PRIMARY, PRIMARY) < ColorMath.READABLE) {
            PRIMARY = ColorMath.readable(PRIMARY, ON_PRIMARY, ColorMath.READABLE);
        }
        LINK = ColorMath.readable(dark ? accent : side, SURFACE, ColorMath.READABLE);
        PRIMARY_SOFT = dark ? ColorMath.mix(SURFACE, accent, 0.28) : tint(accent);
        INFO_SOFT = dark ? ColorMath.mix(SURFACE, new Color(0x3B82F6), 0.18) : new Color(239, 246, 255);
        installColors();
    }

    /** Sets the page, card, border and text colours. */
    private static void surfaces(boolean contrast) {
        PAGE = new Color(contrast ? 0x000000 : dark ? 0x14171C : 0xF5F6F8);
        LOGIN_BG = new Color(dark ? 0x14171C : 0xE5E7EB);
        SURFACE = new Color(contrast ? 0x0A0A0A : dark ? 0x1E2329 : 0xFFFFFF);
        SURFACE_MUTED = new Color(contrast ? 0x000000 : dark ? 0x252B33 : 0xF9FAFB);
        BORDER = new Color(contrast ? 0xFFFFFF : dark ? 0x353D47 : 0xE2E5E9);
        INPUT_BORDER = new Color(contrast ? 0xFFFFFF : dark ? 0x4A5563 : 0xD1D5DB);
        TEXT = new Color(contrast ? 0xFFFFFF : dark ? 0xE8EBEF : 0x1F2937);
        TEXT_MUTED = new Color(contrast ? 0xFFFFFF : dark ? 0xA9B3BF : 0x6B7280);
        PLACEHOLDER = new Color(contrast ? 0xD9D9D9 : dark ? 0x8C97A5 : 0x9CA3AF);
        DARK = new Color(contrast ? 0xFFFFFF : dark ? 0x3A434E : 0x111827);
        DANGER = new Color(contrast ? 0xFF8A8A : dark ? 0xF87171 : 0xDC2626);
        DANGER_SOFT = new Color(dark ? 0x4A2328 : 0xFEE2E2);
        SUCCESS = new Color(contrast ? 0x6BFF9C : dark ? 0x4ADE80 : 0x16A34A);
        SUCCESS_SOFT = new Color(dark ? 0x1D3B2A : 0xDCFCE7);
        SUCCESS_TEXT = new Color(contrast ? 0x6BFF9C : dark ? 0x86EFAC : 0x166534);
        WARNING = new Color(contrast ? 0xFFC266 : dark ? 0xFBBF24 : 0x92400E);
        NEUTRAL_SOFT = new Color(contrast ? 0x333333 : dark ? 0x3A434E : 0xE5E7EB);
        ROW_HOVER = new Color(contrast ? 0x333333 : dark ? 0x2A313A : 0xF3F6FC);
    }

    /** @return true while dark surfaces are used */
    public static boolean isDark() {
        return dark;
    }

    /** Colours of the standard Swing components. */
    private static void installColors() {
        UIManager.put("Panel.background", PAGE);
        UIManager.put("OptionPane.background", SURFACE);
        UIManager.put("Label.foreground", TEXT);
        UIManager.put("ComboBox.selectionBackground", PRIMARY_SOFT);
        UIManager.put("ComboBox.selectionForeground", TEXT);
        for (String key : new String[] {"PopupMenu", "MenuItem", "List", "ComboBox", "Viewport", "TextField",
            "TextArea", "PasswordField", "Table", "ScrollPane", "CheckBoxMenuItem", "ToolTip", "FileChooser",
            "ColorChooser", "Slider", "Spinner", "FormattedTextField", "TextPane", "EditorPane"}) {
            UIManager.put(key + ".background", SURFACE);
            UIManager.put(key + ".foreground", TEXT);
        }
        UIManager.put("MenuItem.border", BorderFactory.createEmptyBorder(10, 12, 10, 24));
        UIManager.put("MenuItem.selectionBackground", PRIMARY_SOFT);
        UIManager.put("MenuItem.selectionForeground", TEXT);
        UIManager.put("List.selectionBackground", PRIMARY_SOFT);
        UIManager.put("List.selectionForeground", TEXT);
        UIManager.put("TextField.caretForeground", TEXT);
        UIManager.put("TextArea.caretForeground", TEXT);
        UIManager.put("PasswordField.caretForeground", TEXT);
        UIManager.put("ToolTip.border", BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(4, 8, 4, 8)));
    }

    private static Color tint(Color c) {
        return new Color((c.getRed() + 255 * 3) / 4, (c.getGreen() + 255 * 3) / 4, (c.getBlue() + 255 * 3) / 4);
    }

    /**
     * Name: chooseFamily
     * Purpose: Picks the nicest installed font (Segoe UI on Windows,
     * Helvetica Neue on macOS) and falls back to the Java default.
     *
     * @return the font family name
     */
    private static String chooseFamily() {
        try {
            List<String> installed = Arrays.asList(GraphicsEnvironment
                    .getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
            for (String family : new String[]{"Inter", "Segoe UI",
                "Helvetica Neue", "Roboto", "Arial"}) {
                if (installed.contains(family)) {
                    return family;
                }
            }
        } catch (RuntimeException exception) {
            // headless or unusual system - use the default below
        }
        return Font.SANS_SERIF;
    }

    /**
     * Name: font
     * Purpose: Returns the application font in a given style and size.
     *
     * @param style Font.PLAIN or Font.BOLD
     * @param size point size
     * @return the font
     */
    public static Font font(int style, int size) {
        return new Font(FAMILY, style, Math.round(size * textPercent / 100f));
    }

    /**
     * Name: install
     * Purpose: Installs the cross-platform look and feel and the
     * default colours and fonts. Called once when the program starts.
     */
    public static void install() {
        try {
            UIManager.put("swing.boldMetal", Boolean.FALSE);
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (ReflectiveOperationException
                | javax.swing.UnsupportedLookAndFeelException exception) {
            // the default look and feel is still usable
        }
        UIManager.put("LabelUI", TextLabelUI.class.getName());
        Font base = font(Font.PLAIN, 14);
        for (String key : new String[]{"Label.font", "Button.font",
            "TextField.font", "PasswordField.font", "TextArea.font",
            "ComboBox.font", "CheckBox.font", "RadioButton.font",
            "Table.font", "TableHeader.font", "List.font", "OptionPane.messageFont",
            "OptionPane.buttonFont", "ToolTip.font"}) {
            UIManager.put(key, base);
        }
        UIManager.put("Panel.background", PAGE);
        UIManager.put("OptionPane.background", SURFACE);
        UIManager.put("Label.foreground", TEXT);
        UIManager.put("ComboBox.selectionBackground", PRIMARY_SOFT);
        UIManager.put("ComboBox.selectionForeground", TEXT);
        UIManager.put("ScrollBar.width", 10);
        UIManager.put("Button.focus", new Color(0, 0, 0, 0));
        UIManager.put("CheckBox.focus", new Color(0, 0, 0, 0));
        UIManager.put("RadioButton.focus", new Color(0, 0, 0, 0));
    }

    // ---- Labels -----------------------------------------------------

    /**
     * Name: label
     * Purpose: Creates a label with the given font settings and colour.
     *
     * @param text label text
     * @param style font style
     * @param size font size
     * @param color text colour
     * @return the label
     */
    public static JLabel label(String text, int style, int size, Color color) {
        JLabel label = new JLabel(text);
        styleLabel(label, style, size, color);
        return label;
    }

    /**
     * Name: styleLabel
     * Purpose: Applies a font and colour to an existing label.
     *
     * @param label the label
     * @param style font style
     * @param size font size
     * @param color text colour
     */
    public static void styleLabel(JLabel label, int style, int size, Color color) {
        label.setFont(font(style, size));
        label.setForeground(color);
    }

    /**
     * Name: errorLabel
     * Purpose: Creates a red inline validation message label (hidden
     * until text is set).
     *
     * @return the error label
     */
    public static JLabel errorLabel() {
        JLabel label = label(" ", Font.PLAIN, 13, DANGER);
        label.setIcon(SidebarIcon.of(SidebarIcon.ALERT, DANGER, 16));
        label.setIconTextGap(6);
        label.setVisible(false);
        return label;
    }

    /**
     * Name: showError
     * Purpose: Shows or hides an inline error label.
     *
     * @param label the error label
     * @param message the message, or null to hide the label
     */
    public static void showError(JLabel label, String message) {
        label.setText(message == null ? " " : message);
        label.setVisible(message != null);
    }

    // ---- Buttons ------------------------------------------------------

    /** Visual variants of buttons. */
    public enum ButtonStyle {
        /** Blue filled button. */
        PRIMARY,
        /** Red filled button. */
        DANGER,
        /** Near-black filled button. */
        DARK,
        /** Light grey button for Cancel. */
        SECONDARY,
        /** White button with a grey outline (pagination). */
        OUTLINE,
        /** Text-only link style button. */
        LINK,
        /** Sidebar navigation item. */
        NAV
    }

    /**
     * Name: button
     * Purpose: Creates a styled button.
     *
     * @param text button text
     * @param style visual variant
     * @return the button
     */
    public static JButton button(String text, ButtonStyle style) {
        JButton button = new JButton(text);
        styleButton(button, style);
        return button;
    }

    /**
     * Name: textOn
     * Purpose: Returns the readable text colour of a filled button.
     *
     * @param style the button variant
     * @return black or white
     */
    static Color textOn(ButtonStyle style) {
        Color fill = style == ButtonStyle.DANGER ? DANGER : style == ButtonStyle.DARK ? DARK : PRIMARY;
        return style == ButtonStyle.PRIMARY ? ON_PRIMARY
                : ColorMath.contrast(Color.WHITE, fill) >= ColorMath.READABLE ? Color.WHITE : Color.BLACK;
    }

    /**
     * Name: logo
     * Purpose: Returns the company logo. On dark surfaces its black
     * letters are drawn light, so the name stays readable.
     *
     * @return the logo
     */
    static Icon logo() {
        try {
            java.awt.image.BufferedImage image = javax.imageio.ImageIO.read(
                    UITheme.class.getResource("/hrsystem/logo.png"));
            java.awt.image.BufferedImage out = new java.awt.image.BufferedImage(image.getWidth(), image.getHeight(),
                    java.awt.image.BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    int p = image.getRGB(x, y);
                    int r = p >> 16 & 255;
                    int g = p >> 8 & 255;
                    int b = p & 255;
                    boolean grey = Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b)) < 40;
                    if (dark && grey) {
                        // dark letters become light; a white background becomes transparent
                        int alpha = Math.min(p >>> 24, 255 - (r + g + b) / 3);
                        p = alpha << 24 | TEXT.getRGB() & 0xFFFFFF;
                    }
                    out.setRGB(x, y, p);
                }
            }
            return new javax.swing.ImageIcon(out);
        } catch (java.io.IOException | IllegalArgumentException exception) {
            return new javax.swing.ImageIcon();
        }
    }

    /** Colour as text for HTML labels. */
    static String html(Color c) {
        return ColorMath.hex(c);
    }

    /**
     * Name: styleButton
     * Purpose: Applies one of the button variants to any button,
     * including buttons created by the NetBeans GUI Builder.
     *
     * @param button the button to style
     * @param style visual variant
     */
    public static void styleButton(AbstractButton button, ButtonStyle style) {
        button.setUI(new ModernButtonUI(style));
        button.setFont(font(style == ButtonStyle.NAV ? Font.PLAIN : Font.BOLD,
                style == ButtonStyle.LINK ? 14 : 14));
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        button.setOpaque(false);
        button.setRolloverEnabled(true);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setIconTextGap(style == ButtonStyle.NAV ? 14 : 8);
        switch (style) {
            case PRIMARY:
            case DANGER:
            case DARK:
                button.setForeground(textOn(style));
                button.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));
                break;
            case SECONDARY:
            case OUTLINE:
                button.setForeground(TEXT);
                button.setFont(font(Font.PLAIN, 14));
                button.setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 18));
                break;
            case LINK:
                button.setForeground(PRIMARY);
                button.setFont(font(Font.PLAIN, 14));
                button.setBorder(BorderFactory.createEmptyBorder(11, 10, 11, 10));
                break;
            case NAV:
                button.setForeground(SIDEBAR_TEXT);
                button.setFont(font(Font.PLAIN, 15));
                button.setHorizontalAlignment(SwingConstants.LEFT);
                button.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 12));
                break;
            default:
                break;
        }
    }

    /**
     * Name: TextButtonUI
     * Purpose: Shows the text of a button in the chosen language.
     */
    private static class TextButtonUI extends BasicButtonUI {

        /** Places the icon and the translated text and returns the text. */
        private String place(AbstractButton b, Rectangle view, Rectangle icon, Rectangle text) {
            Icon shown = b.getIcon();
            return SwingUtilities.layoutCompoundLabel(b, b.getFontMetrics(b.getFont()), Lang.tr(b.getText()), shown,
                    b.getVerticalAlignment(), TextLabelUI.side(b.getHorizontalAlignment()),
                    b.getVerticalTextPosition(), b.getHorizontalTextPosition(), view, icon, text,
                    b.getText() == null || b.getText().isEmpty() ? 0 : b.getIconTextGap());
        }

        @Override
        public void paint(Graphics g, JComponent c) {
            if (!Lang.isArabic()) {
                super.paint(g, c);
                return;
            }
            AbstractButton b = (AbstractButton) c;
            Insets in = b.getInsets();
            Rectangle view = new Rectangle(in.left, in.top, b.getWidth() - in.left - in.right,
                    b.getHeight() - in.top - in.bottom);
            Rectangle icon = new Rectangle();
            Rectangle text = new Rectangle();
            String shown = place(b, view, icon, text);
            if (b.getIcon() != null) {
                paintIcon(g, c, icon);
            }
            if (shown != null && !shown.isEmpty()) {
                paintText(g, b, text, shown);
            }
        }

        @Override
        public Dimension getPreferredSize(JComponent c) {
            if (!Lang.isArabic()) {
                return super.getPreferredSize(c);
            }
            AbstractButton b = (AbstractButton) c;
            Rectangle icon = new Rectangle();
            Rectangle text = new Rectangle();
            place(b, new Rectangle(Short.MAX_VALUE, Short.MAX_VALUE), icon, text);
            Rectangle all = icon.union(text);
            Insets in = b.getInsets();
            return new Dimension(all.width + in.left + in.right, all.height + in.top + in.bottom);
        }

        @Override
        public Dimension getMinimumSize(JComponent c) {
            return Lang.isArabic() ? getPreferredSize(c) : super.getMinimumSize(c);
        }
    }

    /**
     * Name: ModernButtonUI
     * Purpose: Paints flat, rounded buttons with hover and pressed
     * effects, independent of the operating system look and feel.
     */
    private static final class ModernButtonUI extends TextButtonUI {

        /** The variant this UI paints. */
        private final ButtonStyle style;

        /**
         * Name: ModernButtonUI Constructor
         * Purpose: Creates the UI for a variant.
         *
         * @param style the button variant
         */
        ModernButtonUI(ButtonStyle style) {
            this.style = style;
        }

        @Override
        public void paint(Graphics g, JComponent c) {
            AbstractButton b = (AbstractButton) c;
            ButtonModel m = b.getModel();
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            boolean hover = m.isRollover() && b.isEnabled();
            boolean pressed = m.isArmed() && m.isPressed();
            boolean selected = b.isSelected();
            Color fill = null;
            Color outline = null;
            switch (style) {
                case PRIMARY:
                    fill = hover || pressed ? PRIMARY_HOVER : PRIMARY;
                    break;
                case DANGER:
                    fill = hover || pressed ? DANGER_HOVER : DANGER;
                    break;
                case DARK:
                    fill = hover || pressed ? ColorMath.mix(DARK, Color.GRAY, 0.2) : DARK;
                    break;
                case SECONDARY:
                    // a clear border, so it looks like a button and not like text
                    fill = hover || pressed ? NEUTRAL_SOFT : SURFACE;
                    outline = hover || pressed ? TEXT_MUTED : INPUT_BORDER;
                    break;
                case OUTLINE:
                    fill = selected ? PRIMARY : (hover ? SURFACE_MUTED : SURFACE);
                    outline = selected ? PRIMARY : INPUT_BORDER;
                    b.setForeground(selected ? ON_PRIMARY : TEXT);
                    break;
                case NAV:
                    if (selected) {
                        fill = SIDEBAR_ACTIVE;
                    } else if (hover) {
                        fill = new Color((SIDEBAR.getRed() + SIDEBAR_ACTIVE.getRed()) / 2,
                                (SIDEBAR.getGreen() + SIDEBAR_ACTIVE.getGreen()) / 2,
                                (SIDEBAR.getBlue() + SIDEBAR_ACTIVE.getBlue()) / 2);
                    }
                    b.setForeground(selected ? ON_SELECTED : hover ? ColorMath.mix(SIDEBAR_TEXT, ColorMath.isDark(SIDEBAR)
                            ? Color.WHITE : Color.BLACK, 0.5) : SIDEBAR_TEXT);
                    break;
                case LINK:
                default:
                    break;
            }
            if (!b.isEnabled() && fill != null) {
                fill = NEUTRAL_SOFT;
            }
            int w = c.getWidth();
            int h = c.getHeight();
            if (fill != null) {
                g2.setColor(fill);
                g2.fillRoundRect(0, 0, w, h, RADIUS, RADIUS);
            }
            if (outline != null) {
                g2.setColor(outline);
                g2.drawRoundRect(0, 0, w - 1, h - 1, RADIUS, RADIUS);
            }
            if (style == ButtonStyle.NAV && selected) {
                g2.setColor(ON_SELECTED);
                g2.fillRoundRect(Lang.isArabic() ? w - 4 : 0, 8, 4, h - 16, 4, 4);
            }
            Object badge = c.getClientProperty("badge");
            if (style == ButtonStyle.NAV && badge instanceof Integer && (Integer) badge > 0) {
                paintBadge(g2, (Integer) badge, w, h, w < 80);
            }
            if (style == ButtonStyle.LINK && hover) {
                b.setForeground(ColorMath.mix(LINK, TEXT, 0.4));
            } else if (style == ButtonStyle.LINK) {
                b.setForeground(LINK);
            }
            g2.dispose();
            super.paint(g, c);
        }

        /** Draws the number of new items at the right side of a menu item. */
        private static void paintBadge(Graphics2D g, int number, int w, int h, boolean small) {
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(new Color(0xDC2626));
            if (small) {
                g.fillOval(w - 16, 5, 10, 10);
                return;
            }
            String text = number > 99 ? "99+" : String.valueOf(number);
            g.setFont(font(Font.BOLD, 11));
            FontMetrics fm = g.getFontMetrics();
            int bw = Math.max(20, fm.stringWidth(text) + 12);
            int left = Lang.isArabic() ? 10 : w - bw - 10;
            g.fillRoundRect(left, (h - 18) / 2, bw, 18, 18, 18);
            g.setColor(Color.WHITE);
            g.drawString(text, left + (bw - fm.stringWidth(text)) / 2, (h - 18) / 2 + 13);
        }

        @Override
        protected void paintText(Graphics g, AbstractButton b, Rectangle textRect,
                String text) {
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            FontMetrics fm = g2.getFontMetrics(b.getFont());
            g2.setColor(b.isEnabled() ? b.getForeground()
                    : PLACEHOLDER);
            g2.setFont(b.getFont());
            g2.drawString(text, textRect.x, textRect.y + fm.getAscent());
        }
    }

    // ---- Borders --------------------------------------------------------

    /**
     * Name: RoundedBorder
     * Purpose: Rounded outline border used for inputs and cards. The
     * outline turns blue when the component has keyboard focus and red
     * when it is marked as invalid.
     */
    public static final class RoundedBorder extends AbstractBorder {

        private static final long serialVersionUID = 1L;

        /** Normal outline colour. */
        private final Color color;
        /** Inner padding. */
        private final Insets padding;

        /**
         * Name: RoundedBorder Constructor
         * Purpose: Creates a rounded border.
         *
         * @param color outline colour
         * @param padding inner padding
         */
        public RoundedBorder(Color color, Insets padding) {
            this.color = color;
            this.padding = padding;
        }

        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            Color outline = color;
            boolean invalid = c instanceof JComponent
                    && Boolean.TRUE.equals(((JComponent) c).getClientProperty("invalid"));
            if (invalid) {
                outline = DANGER;
            } else if (c.isFocusOwner() && c.isEnabled()
                    && (c instanceof JTextComponent || c instanceof JComboBox)) {
                outline = PRIMARY;
            }
            g2.setColor(outline);
            g2.setStroke(new BasicStroke(outline == color ? 1f : 1.6f));
            g2.drawRoundRect(x, y, w - 1, h - 1, RADIUS, RADIUS);
            g2.dispose();
        }

        @Override
        public Insets getBorderInsets(Component c) {
            return getBorderInsets(c, new Insets(0, 0, 0, 0));
        }

        @Override
        public Insets getBorderInsets(Component c, Insets insets) {
            boolean turned = !c.getComponentOrientation().isLeftToRight();
            insets.set(padding.top, turned ? padding.right : padding.left, padding.bottom,
                    turned ? padding.left : padding.right);
            return insets;
        }
    }

    /**
     * Name: inputBorder
     * Purpose: Returns the standard rounded border for input fields.
     *
     * @param leftPadding left padding (larger when an icon is shown)
     * @return the border
     */
    public static Border inputBorder(int leftPadding) {
        return new RoundedBorder(INPUT_BORDER, new Insets(10, leftPadding, 10, 14));
    }

    /**
     * Name: setInvalid
     * Purpose: Marks a field as invalid (red outline) or valid.
     *
     * @param component the field
     * @param invalid true to show the red outline
     */
    public static void setInvalid(JComponent component, boolean invalid) {
        component.putClientProperty("invalid", invalid ? Boolean.TRUE : null);
        component.repaint();
    }

    // ---- Text inputs -----------------------------------------------------

    /**
     * Name: styleTextField
     * Purpose: Styles a text field or password field with a rounded
     * border, a grey placeholder hint and an optional icon.
     *
     * @param field the field (JTextField or JPasswordField)
     * @param placeholder hint shown while the field is empty
     * @param icon optional icon shown on the left, or null
     */
    public static void styleTextField(JTextComponent field, String placeholder, Icon icon) {
        if (field instanceof JPasswordField) {
            field.setUI(new HintPasswordUI(placeholder, icon));
        } else {
            field.setUI(new HintTextFieldUI(placeholder, icon));
        }
        commonInputStyle(field, icon == null ? 14 : 42);
        if (placeholder != null && placeholder.startsWith("Search")) {
            field.putClientProperty(PagePanel.SEARCH_FIELD, Boolean.TRUE);
        }
    }

    /**
     * Name: styleTextArea
     * Purpose: Styles a multi-line text area used as a form input.
     *
     * @param area the text area
     * @param placeholder hint shown while the area is empty
     */
    public static void styleTextArea(JTextArea area, String placeholder) {
        area.setUI(new HintTextAreaUI(placeholder));
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        commonInputStyle(area, 14);
    }

    /**
     * Name: commonInputStyle
     * Purpose: Shared settings for all text inputs.
     *
     * @param field the input
     * @param leftPadding left padding inside the border
     */
    private static void commonInputStyle(JTextComponent field, int leftPadding) {
        field.setFont(font(Font.PLAIN, 14));
        field.setForeground(TEXT);
        field.setBackground(SURFACE);
        field.setCaretColor(TEXT);
        field.setSelectionColor(PRIMARY_SOFT);
        field.setSelectedTextColor(TEXT);
        field.setOpaque(false);
        field.setBorder(inputBorder(leftPadding));
        field.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                field.repaint();
            }

            @Override
            public void focusLost(FocusEvent e) {
                field.repaint();
            }
        });
    }

    /**
     * Name: paintFieldBackground
     * Purpose: Paints the rounded background and the placeholder or icon
     * of a text input.
     *
     * @param g graphics
     * @param c the text component
     * @param placeholder hint text
     * @param icon optional icon
     */
    private static void paintFieldBackground(Graphics g, JTextComponent c,
            String placeholder, Icon icon) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(c.isEditable() && c.isEnabled() ? c.getBackground() : SURFACE_MUTED);
        g2.fillRoundRect(0, 0, c.getWidth(), c.getHeight(), RADIUS, RADIUS);
        if (icon != null) {
            icon.paintIcon(c, g2, !c.getComponentOrientation().isLeftToRight() ? c.getWidth() - 14 - icon.getIconWidth() : 14, (c.getHeight() - icon.getIconHeight()) / 2);
        }
        if (c.getDocument().getLength() == 0 && placeholder != null) {
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setColor(PLACEHOLDER);
            g2.setFont(c.getFont());
            Insets in = c.getInsets();
            FontMetrics fm = g2.getFontMetrics();
            int y = c instanceof JTextArea ? in.top + fm.getAscent()
                    : (c.getHeight() - fm.getHeight()) / 2 + fm.getAscent();
            String hint = Lang.tr(placeholder);
            g2.drawString(hint, !c.getComponentOrientation().isLeftToRight() ? c.getWidth() - in.right - fm.stringWidth(hint) : in.left, y);
        }
        g2.dispose();
    }

    /** Text field UI that draws a placeholder and icon. */
    private static final class HintTextFieldUI extends BasicTextFieldUI {
        private final String hint;
        private final Icon icon;

        HintTextFieldUI(String hint, Icon icon) {
            this.hint = hint;
            this.icon = icon;
        }

        @Override
        protected void paintSafely(Graphics g) {
            // Swing skips paintBackground for non-opaque fields, so the
            // rounded background, icon and hint are painted here.
            paintFieldBackground(g, getComponent(), hint, icon);
            super.paintSafely(g);
        }
    }

    /** Password field UI that draws a placeholder and icon. */
    private static final class HintPasswordUI extends BasicPasswordFieldUI {
        private final String hint;
        private final Icon icon;

        HintPasswordUI(String hint, Icon icon) {
            this.hint = hint;
            this.icon = icon;
        }

        @Override
        protected void paintSafely(Graphics g) {
            // Swing skips paintBackground for non-opaque fields, so the
            // rounded background, icon and hint are painted here.
            paintFieldBackground(g, getComponent(), hint, icon);
            super.paintSafely(g);
        }
    }

    /** Text area UI that draws a placeholder. */
    private static final class HintTextAreaUI extends BasicTextAreaUI {
        private final String hint;

        HintTextAreaUI(String hint) {
            this.hint = hint;
        }

        @Override
        protected void paintSafely(Graphics g) {
            // Swing skips paintBackground for non-opaque fields, so the
            // rounded background, icon and hint are painted here.
            paintFieldBackground(g, getComponent(), hint, null);
            super.paintSafely(g);
        }
    }

    // ---- Combo boxes ------------------------------------------------------

    /**
     * Name: styleComboBox
     * Purpose: Styles a drop-down list with a rounded border, a modern
     * arrow and an optional grey placeholder for the first item.
     *
     * @param combo the combo box
     * @param placeholder text shown for a null item, or null
     */
    @SuppressWarnings("unchecked")
    public static void styleComboBox(JComboBox<?> combo, String placeholder) {
        combo.setUI(new ModernComboUI());
        combo.setFont(font(Font.PLAIN, 14));
        combo.setForeground(TEXT);
        combo.setBackground(SURFACE);
        combo.setOpaque(false);
        combo.setBorder(new RoundedBorder(INPUT_BORDER, new Insets(4, 8, 4, 6)));
        combo.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        combo.setMaximumRowCount(10);
        combo.setRenderer(new PlaceholderRenderer(placeholder));
        combo.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                combo.repaint();
            }

            @Override
            public void focusLost(FocusEvent e) {
                combo.repaint();
            }
        });
    }

    /** Combo box UI with a flat look and a chevron arrow. */
    private static final class ModernComboUI extends BasicComboBoxUI {

        @Override
        protected JButton createArrowButton() {
            JButton arrow = new BasicArrowButton(SwingConstants.SOUTH) {
                private static final long serialVersionUID = 1L;

                @Override
                public void paint(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                            RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(TEXT_MUTED);
                    g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND,
                            BasicStroke.JOIN_ROUND));
                    int cx = getWidth() / 2;
                    int cy = getHeight() / 2;
                    g2.drawLine(cx - 5, cy - 2, cx, cy + 3);
                    g2.drawLine(cx, cy + 3, cx + 5, cy - 2);
                    g2.dispose();
                }

                @Override
                public Dimension getPreferredSize() {
                    return new Dimension(30, 30);
                }
            };
            arrow.setBorder(BorderFactory.createEmptyBorder());
            arrow.setOpaque(false);
            arrow.setContentAreaFilled(false);
            return arrow;
        }

        @Override
        public void paintCurrentValueBackground(Graphics g, Rectangle bounds,
                boolean hasFocus) {
            // background is painted in paint() below
        }

        @Override
        public void paint(Graphics g, JComponent c) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(c.isEnabled() ? SURFACE : SURFACE_MUTED);
            g2.fillRoundRect(0, 0, c.getWidth(), c.getHeight(), RADIUS, RADIUS);
            g2.dispose();
            hasFocus = false; // do not paint the selection highlight
            super.paint(g, c);
        }
    }

    /** Renderer that shows a grey placeholder for null items. */
    @SuppressWarnings("rawtypes")
    private static final class PlaceholderRenderer extends BasicComboBoxRenderer {
        private static final long serialVersionUID = 1L;
        private final String placeholder;

        PlaceholderRenderer(String placeholder) {
            this.placeholder = placeholder;
        }

        @Override
        public Component getListCellRendererComponent(JList list, Object value,
                int index, boolean isSelected, boolean cellHasFocus) {
            super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
            setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
            setFont(font(Font.PLAIN, 14));
            if (value == null) {
                setText(placeholder == null ? " " : placeholder);
                setForeground(index < 0 ? PLACEHOLDER : TEXT_MUTED);
            } else {
                setForeground(TEXT);
            }
            if (index < 0) {
                setOpaque(false);
            } else {
                setOpaque(true);
                setBackground(isSelected ? PRIMARY_SOFT : SURFACE);
            }
            return this;
        }
    }

    // ---- Check boxes, radio buttons, scroll panes -----------------------

    /**
     * Name: styleCheck
     * Purpose: Styles a check box or radio button with a custom drawn
     * indicator.
     *
     * @param button the JCheckBox or JRadioButton
     */
    public static void styleCheck(AbstractButton button) {
        boolean radio = button instanceof JRadioButton;
        if (Lang.isArabic()) {
            button.setUI(new TextButtonUI());
        }
        button.setIcon(new CheckIcon(radio, false));
        button.setSelectedIcon(new CheckIcon(radio, true));
        button.setRolloverIcon(new CheckIcon(radio, false));
        button.setRolloverSelectedIcon(new CheckIcon(radio, true));
        button.setFont(font(Font.PLAIN, 14));
        button.setForeground(TEXT);
        button.setOpaque(false);
        button.setFocusPainted(false);
        button.setIconTextGap(8);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        if (button instanceof JCheckBox || radio) {
            button.setBorder(BorderFactory.createEmptyBorder(8, 4, 8, 14));
        }
    }

    /** Icon that draws a modern check box or radio indicator. */
    private static final class CheckIcon implements Icon {
        private final boolean radio;
        private final boolean selected;

        CheckIcon(boolean radio, boolean selected) {
            this.radio = radio;
            this.selected = selected;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.translate(x, y);
            g2.scale(22 / 18.0, 22 / 18.0);
            if (radio) {
                g2.setColor(SURFACE);
                g2.fillOval(0, 0, 18, 18);
                g2.setColor(selected ? PRIMARY : TEXT_MUTED);
                g2.setStroke(new BasicStroke(1.4f));
                g2.drawOval(0, 0, 17, 17);
                if (selected) {
                    g2.fillOval(4, 4, 10, 10);
                }
            } else {
                g2.setColor(selected ? PRIMARY : SURFACE);
                g2.fillRoundRect(0, 0, 18, 18, 5, 5);
                g2.setColor(selected ? PRIMARY : TEXT_MUTED);
                g2.setStroke(new BasicStroke(1.4f));
                g2.drawRoundRect(0, 0, 17, 17, 5, 5);
                if (selected) {
                    g2.setColor(ON_PRIMARY);
                    g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND,
                            BasicStroke.JOIN_ROUND));
                    g2.drawLine(4, 9, 8, 13);
                    g2.drawLine(8, 13, 14, 5);
                }
            }
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return 22;
        }

        @Override
        public int getIconHeight() {
            return 22;
        }
    }

    /**
     * Name: styleScrollPane
     * Purpose: Removes the default border of a scroll pane and gives it
     * thin modern scroll bars.
     *
     * @param scroll the scroll pane
     * @param background viewport background colour
     */
    public static void styleScrollPane(JScrollPane scroll, Color background) {
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(background);
        scroll.setBackground(background);
        scroll.getVerticalScrollBar().setUI(new ThinScrollBarUI());
        scroll.getHorizontalScrollBar().setUI(new ThinScrollBarUI());
        scroll.getVerticalScrollBar().setBackground(background);
        scroll.getHorizontalScrollBar().setBackground(background);
        SmoothScroll.install(scroll);
        scroll.getVerticalScrollBar().setUnitIncrement(28);
        scroll.getVerticalScrollBar().setPreferredSize(new Dimension(16, 0));
        scroll.getHorizontalScrollBar().setPreferredSize(new Dimension(0, 16));
    }

    /** Thin rounded scroll bar. */
    private static final class ThinScrollBarUI extends BasicScrollBarUI {
        @Override
        protected void configureScrollBarColors() {
            thumbColor = dark ? new Color(0x6B7787) : new Color(0xA9B4C2);
            trackColor = new Color(0, 0, 0, 0);
        }

        @Override
        protected JButton createDecreaseButton(int orientation) {
            return zeroButton();
        }

        @Override
        protected JButton createIncreaseButton(int orientation) {
            return zeroButton();
        }

        @Override
        protected Dimension getMinimumThumbSize() {
            return new Dimension(16, 44);
        }

        private JButton zeroButton() {
            JButton b = new JButton();
            b.setPreferredSize(new Dimension(0, 0));
            return b;
        }

        @Override
        protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
            // transparent track
        }

        @Override
        protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
            if (r.isEmpty() || !scrollbar.isEnabled()) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(isThumbRollover() ? new Color(148, 163, 184) : thumbColor);
            boolean vertical = scrollbar.getOrientation() == JScrollBar.VERTICAL;
            if (vertical) {
                g2.fillRoundRect(r.x + 2, r.y + 2, r.width - 4, r.height - 4, 8, 8);
            } else {
                g2.fillRoundRect(r.x + 2, r.y + 2, r.width - 4, r.height - 4, 8, 8);
            }
            g2.dispose();
        }
    }

    /**
     * Name: addHoverCursor
     * Purpose: Gives a component a hand cursor so users know it is
     * clickable.
     *
     * @param component the component
     */
    public static void addHoverCursor(JComponent component) {
        component.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        component.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                component.repaint();
            }
        });
    }
}
