package hrsystem;

import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.Icon;

/**
 * Name: AvatarIcon
 * Purpose: Application-domain icon that draws a coloured circle with
 * a person's initials (e.g. "JD"), or a rounded square holding another
 * icon, as used for employee avatars and department tiles.
 *
 * @author Hussain Alaskari
 * @version 2.0
 */
public class AvatarIcon implements Icon {

    /** Text drawn in the middle, or null when an inner icon is used. */
    private final String text;
    /** Icon drawn in the middle, or null when text is used. */
    private final Icon inner;
    /** Diameter / width in pixels. */
    private final int size;
    /** Background colour. */
    private final Color background;
    /** Text colour. */
    private final Color foreground;
    /** True for a circle, false for a rounded square (icon tiles). */
    private boolean round;

    /**
     * Name: AvatarIcon Constructor
     * Purpose: Creates a round avatar showing initials.
     *
     * @param text initials to show
     * @param size diameter in pixels
     */
    public AvatarIcon(String text, int size) {
        this(text, null, size, UITheme.NEUTRAL_SOFT, new Color(75, 85, 99));
        this.round = true;
    }

    /**
     * Name: roundTile
     * Purpose: Creates a circle holding an icon (e.g. the green success tick).
     *
     * @param inner the icon to show
     * @param size diameter in pixels
     * @param background circle colour
     * @return the avatar icon
     */
    public static AvatarIcon roundTile(Icon inner, int size, Color background) {
        AvatarIcon icon = new AvatarIcon(inner, size, background);
        icon.round = true;
        return icon;
    }

    /**
     * Name: AvatarIcon Constructor
     * Purpose: Creates a rounded square tile holding an icon.
     *
     * @param inner the icon to show
     * @param size width and height in pixels
     * @param background tile colour
     */
    public AvatarIcon(Icon inner, int size, Color background) {
        this(null, inner, size, background, UITheme.PRIMARY);
    }

    /**
     * Name: AvatarIcon Constructor
     * Purpose: Full constructor used by the others.
     *
     * @param text initials or null
     * @param inner inner icon or null
     * @param size size in pixels
     * @param background background colour
     * @param foreground text colour
     */
    private AvatarIcon(String text, Icon inner, int size, Color background,
            Color foreground) {
        this.text = text;
        this.inner = inner;
        this.size = size;
        this.background = background;
        this.foreground = foreground;
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setColor(background);
        if (inner != null) {
            if (round) {
                g2.fillOval(x, y, size, size);
            } else {
                g2.fillRoundRect(x, y, size, size, size / 3, size / 3);
            }
            inner.paintIcon(c, g2, x + (size - inner.getIconWidth()) / 2,
                    y + (size - inner.getIconHeight()) / 2);
        } else {
            g2.fillOval(x, y, size, size);
            g2.setColor(foreground);
            g2.setFont(UITheme.font(Font.PLAIN, Math.max(11, size * 2 / 5)));
            FontMetrics fm = g2.getFontMetrics();
            String t = text == null ? "" : text;
            g2.drawString(t, x + (size - fm.stringWidth(t)) / 2,
                    y + (size - fm.getHeight()) / 2 + fm.getAscent());
        }
        g2.dispose();
    }

    @Override
    public int getIconWidth() {
        return size;
    }

    @Override
    public int getIconHeight() {
        return size;
    }
}
