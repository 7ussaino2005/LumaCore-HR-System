package hrsystem;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * Name: StatCard
 * Purpose: GUI class - a clickable key-figure card for the dashboard. It
 * shows an icon tile, the value, a caption and a hint line, and opens the
 * matching records when clicked.
 *
 * @author Hussain Alaskari
 * @version 3.0
 */
public class StatCard extends CardPanel {

    private static final long serialVersionUID = 1L;

    private final JLabel value = UITheme.label("0", Font.BOLD, 26, UITheme.TEXT);
    private final JLabel hint = UITheme.label(" ", Font.PLAIN, 12, UITheme.TEXT_MUTED);
    private final Color accent;

    /**
     * Name: StatCard Constructor
     * Purpose: Creates a card.
     *
     * @param caption caption, e.g. "Total Employees"
     * @param iconType SidebarIcon constant
     * @param accent accent colour
     * @param action action when clicked (may be null)
     */
    public StatCard(String caption, int iconType, Color accent, Runnable action) {
        super(new BorderLayout(14, 0));
        this.accent = accent;
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 16));
        add(new JLabel(AvatarIcon.roundTile(SidebarIcon.of(iconType, accent, 22), 46,
                Badges.soft(accent, 0.85))), BorderLayout.WEST);
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel cap = UITheme.label(caption, Font.PLAIN, 13, UITheme.TEXT_MUTED);
        text.add(cap);
        text.add(value);
        text.add(hint);
        add(text, BorderLayout.CENTER);
        if (action != null) {
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText("Click to open " + caption.toLowerCase());
            EasyClick.on(this, e -> action.run());
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    setFill(UITheme.isDark() ? UITheme.ROW_HOVER : Badges.soft(StatCard.this.accent, 0.95));
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    setFill(UITheme.SURFACE);
                }
            });
        }
    }

    /**
     * Name: doLayout
     * Purpose: Makes a long figure smaller in a narrow window, so an amount
     * is never cut off.
     */
    @Override
    public void doLayout() {
        int room = getWidth() - getInsets().left - getInsets().right - 60; // icon and gap
        int size = 26;
        while (size > 13 && getFontMetrics(UITheme.font(Font.BOLD, size)).stringWidth(value.getText()) > room) {
            size--;
        }
        if (value.getFont().getSize() != size) {
            value.setFont(UITheme.font(Font.BOLD, size));
        }
        super.doLayout();
    }

    /**
     * Name: setValue
     * Purpose: Updates the figure and hint.
     *
     * @param text the value
     * @param hintText hint line
     * @param hintColor colour of the hint
     */
    public void setValue(String text, String hintText, Color hintColor) {
        value.setText(text);
        hint.setText(hintText == null || hintText.isEmpty() ? " " : hintText);
        hint.setForeground(hintColor == null ? UITheme.TEXT_MUTED : hintColor);
    }
}
