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
    public static final Color SIDEBAR = new Color(30, 41, 59);
    /** Background of the selected sidebar item. */
    public static final Color SIDEBAR_ACTIVE = new Color(15, 23, 42);
    /** Text colour of unselected sidebar items. */
    public static final Color SIDEBAR_TEXT = new Color(203, 213, 225);
    /** Brand accent (amber, taken from the company logo). */
    public static final Color ACCENT = new Color(245, 166, 35);
    /** Page background. */
    public static final Color PAGE = new Color(248, 249, 251);
    /** Login page background. */
    public static final Color LOGIN_BG = new Color(229, 231, 235);
    /** Card / surface background. */
    public static final Color SURFACE = Color.WHITE;
    /** Light grey surface used for table headers and read-only fields. */
    public static final Color SURFACE_MUTED = new Color(249, 250, 251);
    /** Border colour of cards and dividers. */
    public static final Color BORDER = new Color(229, 231, 235);
    /** Border colour of input fields. */
    public static final Color INPUT_BORDER = new Color(209, 213, 219);
    /** Main text colour. */
    public static final Color TEXT = new Color(17, 24, 39);
    /** Secondary text colour. */
    public static final Color TEXT_MUTED = new Color(107, 114, 128);
    /** Placeholder text colour. */
    public static final Color PLACEHOLDER = new Color(156, 163, 175);
    /** Primary action colour (blue). */
    public static final Color PRIMARY = new Color(37, 99, 235);
    /** Primary colour when hovered. */
    public static final Color PRIMARY_HOVER = new Color(29, 78, 216);
    /** Light blue tint. */
    public static final Color PRIMARY_SOFT = new Color(219, 234, 254);
    /** Dark button colour (login). */
    public static final Color DARK = new Color(17, 24, 39);
    /** Danger colour (delete). */
    public static final Color DANGER = new Color(220, 38, 38);
    /** Danger colour when hovered. */
    public static final Color DANGER_HOVER = new Color(185, 28, 28);
    /** Light red tint. */
    public static final Color DANGER_SOFT = new Color(254, 226, 226);
    /** Success colour (green). */
    public static final Color SUCCESS = new Color(22, 163, 74);
    /** Light green tint used for badges. */
    public static final Color SUCCESS_SOFT = new Color(220, 252, 231);
    /** Dark green text used on badges. */
    public static final Color SUCCESS_TEXT = new Color(22, 101, 52);
    /** Light grey used for avatars and secondary buttons. */
    public static final Color NEUTRAL_SOFT = new Color(229, 231, 235);
    /** Row hover colour in tables. */
    public static final Color ROW_HOVER = new Color(243, 246, 252);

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
        return new Font(FAMILY, style, size);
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
                button.setForeground(Color.WHITE);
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
                button.setBorder(BorderFactory.createEmptyBorder(4, 2, 4, 2));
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
     * Name: ModernButtonUI
     * Purpose: Paints flat, rounded buttons with hover and pressed
     * effects, independent of the operating system look and feel.
     */
    private static final class ModernButtonUI extends BasicButtonUI {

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
                    fill = hover || pressed ? new Color(31, 41, 55) : DARK;
                    break;
                case SECONDARY:
                    fill = hover || pressed ? NEUTRAL_SOFT : new Color(243, 244, 246);
                    break;
                case OUTLINE:
                    fill = selected ? PRIMARY : (hover ? SURFACE_MUTED : SURFACE);
                    outline = selected ? PRIMARY : INPUT_BORDER;
                    b.setForeground(selected ? Color.WHITE : TEXT);
                    break;
                case NAV:
                    if (selected) {
                        fill = SIDEBAR_ACTIVE;
                    } else if (hover) {
                        fill = new Color(51, 65, 85);
                    }
                    b.setForeground(selected || hover ? Color.WHITE : SIDEBAR_TEXT);
                    break;
                case LINK:
                default:
                    break;
            }
            if (!b.isEnabled() && fill != null) {
                fill = new Color(229, 231, 235);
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
                g2.setColor(ACCENT);
                g2.fillRoundRect(0, 8, 4, h - 16, 4, 4);
            }
            if (style == ButtonStyle.LINK && hover) {
                b.setForeground(PRIMARY_HOVER);
            } else if (style == ButtonStyle.LINK) {
                b.setForeground(PRIMARY);
            }
            g2.dispose();
            super.paint(g, c);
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
            return new Insets(padding.top, padding.left, padding.bottom, padding.right);
        }

        @Override
        public Insets getBorderInsets(Component c, Insets insets) {
            insets.set(padding.top, padding.left, padding.bottom, padding.right);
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
            icon.paintIcon(c, g2, 14, (c.getHeight() - icon.getIconHeight()) / 2);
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
            g2.drawString(placeholder, in.left, y);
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
            setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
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
        button.setIcon(new CheckIcon(radio, false));
        button.setSelectedIcon(new CheckIcon(radio, true));
        button.setRolloverIcon(new CheckIcon(radio, false));
        button.setRolloverSelectedIcon(new CheckIcon(radio, true));
        button.setFont(font(Font.PLAIN, 14));
        button.setForeground(new Color(55, 65, 81));
        button.setOpaque(false);
        button.setFocusPainted(false);
        button.setIconTextGap(8);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        if (button instanceof JCheckBox || radio) {
            button.setBorder(BorderFactory.createEmptyBorder(2, 0, 2, 12));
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
            if (radio) {
                g2.setColor(Color.WHITE);
                g2.fillOval(0, 0, 18, 18);
                g2.setColor(selected ? PRIMARY : TEXT_MUTED);
                g2.setStroke(new BasicStroke(1.4f));
                g2.drawOval(0, 0, 17, 17);
                if (selected) {
                    g2.fillOval(4, 4, 10, 10);
                }
            } else {
                g2.setColor(selected ? PRIMARY : Color.WHITE);
                g2.fillRoundRect(0, 0, 18, 18, 5, 5);
                g2.setColor(selected ? PRIMARY : TEXT_MUTED);
                g2.setStroke(new BasicStroke(1.4f));
                g2.drawRoundRect(0, 0, 17, 17, 5, 5);
                if (selected) {
                    g2.setColor(Color.WHITE);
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
            return 18;
        }

        @Override
        public int getIconHeight() {
            return 18;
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
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.getVerticalScrollBar().setPreferredSize(new Dimension(10, 0));
        scroll.getHorizontalScrollBar().setPreferredSize(new Dimension(0, 10));
    }

    /** Thin rounded scroll bar. */
    private static final class ThinScrollBarUI extends BasicScrollBarUI {
        @Override
        protected void configureScrollBarColors() {
            thumbColor = new Color(203, 213, 225);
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
