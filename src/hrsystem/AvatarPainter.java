package hrsystem;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import javax.imageio.ImageIO;
import javax.swing.Icon;

/**
 * Name: AvatarPainter
 * Purpose: Round profile picture: the uploaded photo, a ready-made
 * photo, drawn face or symbol, or the initials on a coloured circle. Only
 * the number of a ready-made picture is saved, so the data file stays small.
 *
 * @author Hussain Alaskari
 * @version 6.0
 */
final class AvatarPainter implements Icon {

    /** Number of ready-made symbols. */
    static final int STYLES = 12;

    /** Picture numbers above this value are photos of the program. */
    static final int PHOTO = 100;

    /** Number of photos in the folder "avatars". */
    static final int PHOTOS = 249;

    /** Picture numbers from here on are drawn faces; even numbers are women. */
    static final int FACE = 1000;

    /** Pictures that were already loaded or drawn. */
    private static final java.util.Map<Integer, BufferedImage> CACHE =
            new java.util.LinkedHashMap<Integer, BufferedImage>(64, 0.75f, true) {
        private static final long serialVersionUID = 1L;

        @Override
        protected boolean removeEldestEntry(java.util.Map.Entry<Integer, BufferedImage> eldest) {
            return size() > 400;
        }
    };

    private static final int[][] COLORS = {{0x3B82F6, 0x1E3A8A}, {0x10B981, 0x065F46}, {0x8B5CF6, 0x4C1D95},
        {0xF59E0B, 0x92400E}, {0xEF4444, 0x7F1D1D}, {0x06B6D4, 0x164E63}, {0xEC4899, 0x831843},
        {0x64748B, 0x1E293B}, {0x84CC16, 0x3F6212}, {0x14B8A6, 0x134E4A}, {0xF97316, 0x7C2D12}, {0x6366F1, 0x312E81}};

    private static final int[] SYMBOLS = {SidebarIcon.EMPLOYEES, SidebarIcon.STAR, SidebarIcon.SHIELD,
        SidebarIcon.BOOK, SidebarIcon.CHAT, SidebarIcon.GEAR, SidebarIcon.DEPARTMENTS, SidebarIcon.CAR,
        SidebarIcon.CALENDAR, SidebarIcon.CLOCK, SidebarIcon.ENVELOPE, SidebarIcon.USERS};

    private final BufferedImage photo;
    private final int style;
    private final String initials;
    private final int seed;
    private final int size;

    private AvatarPainter(BufferedImage photo, int style, String name, int size) {
        BufferedImage ready = photo == null && style > PHOTO ? ready(style, size > 64) : photo;
        this.photo = ready;
        this.style = ready == null && style > STYLES ? 0 : style; // a missing photo shows the initials
        this.initials = initials(name);
        this.seed = Math.abs((name == null ? "" : name).hashCode() % COLORS.length);
        this.size = size;
    }

    /**
     * Name: of
     * Purpose: Returns the picture of an account.
     *
     * @param account the account, or null
     * @param name name used for the initials
     * @param size width and height in pixels
     * @return the icon
     */
    static AvatarPainter of(UserAccount account, String name, int size) {
        BufferedImage photo = null;
        int style = 0;
        if (account != null) {
            style = account.getProfile().getAvatarStyle();
            photo = read(account.getProfile().getAvatar());
        }
        return new AvatarPainter(photo, style, name, size);
    }

    /** Returns a ready-made avatar for the chooser. */
    static AvatarPainter style(int style, String name, int size) {
        return new AvatarPainter(null, style, name, size);
    }

    /** Returns the picture of a photo that is not saved yet. */
    static AvatarPainter photo(BufferedImage image, int size) {
        return new AvatarPainter(image, 0, "", size);
    }

    /**
     * Name: ready
     * Purpose: Returns a photo or drawn face of the program. They are kept
     * in memory, so long lists scroll smoothly.
     *
     * @param number number of the picture
     * @param large true for 256 pixels, false for a sharp small copy
     * @return the picture, or null if it does not exist
     */
    static synchronized BufferedImage ready(int number, boolean large) {
        int key = large ? number : -number;
        BufferedImage image = CACHE.get(key);
        if (image == null) {
            if (number >= FACE) {
                image = FacePainter.draw(number - FACE, number % 2 == 0, 256);
            } else {
                java.net.URL file = AvatarPainter.class.getResource(
                        String.format("/hrsystem/avatars/%03d.jpg", number - PHOTO));
                try {
                    image = file == null ? null : ImageIO.read(file);
                } catch (IOException exception) {
                    image = null;
                }
            }
            if (image != null && !large) {
                BufferedImage small = new BufferedImage(112, 112, BufferedImage.TYPE_INT_RGB);
                Graphics2D g = small.createGraphics();
                g.drawImage(image.getScaledInstance(112, 112, java.awt.Image.SCALE_AREA_AVERAGING), 0, 0, null);
                g.dispose();
                image = small;
            }
            if (image != null) {
                CACHE.put(key, image);
            }
        }
        return image;
    }

    static BufferedImage read(byte[] jpeg) {
        if (jpeg == null) {
            return null;
        }
        try {
            return ImageIO.read(new ByteArrayInputStream(jpeg));
        } catch (IOException exception) {
            return null;
        }
    }

    private static String initials(String name) {
        StringBuilder sb = new StringBuilder();
        for (String part : (name == null ? "" : name).trim().split("\\s+")) {
            if (!part.isEmpty() && sb.length() < 2) {
                sb.append(Character.toUpperCase(part.charAt(0)));
            }
        }
        return sb.toString();
    }

    @Override
    public int getIconWidth() {
        return size;
    }

    @Override
    public int getIconHeight() {
        return size;
    }

    @Override
    public void paintIcon(Component c, Graphics graphics, int x, int y) {
        Graphics2D g = (Graphics2D) graphics.create(x, y, size, size);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        Ellipse2D circle = new Ellipse2D.Double(0.5, 0.5, size - 1.0, size - 1.0);
        if (photo == null) {
            int[] pair = COLORS[style > 0 ? (style - 1) % COLORS.length : seed];
            g.setPaint(new GradientPaint(0, 0, new Color(pair[0]), size, size, new Color(pair[1])));
            g.fill(circle);
        }
        if (photo != null) {
            // the photo is used as paint, so the edge of the circle is smooth
            double side = size * Math.max(1, Math.max(photo.getWidth() / (double) photo.getHeight(),
                    photo.getHeight() / (double) photo.getWidth()));
            double w = photo.getWidth() >= photo.getHeight() ? side : size;
            double h = photo.getWidth() >= photo.getHeight() ? size : side;
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.setPaint(new java.awt.TexturePaint(photo,
                    new java.awt.geom.Rectangle2D.Double((size - w) / 2, (size - h) / 2, w, h)));
            g.fill(circle);
        } else if (style > 0) {
            int s = size * 56 / 100;
            SidebarIcon.of(SYMBOLS[(style - 1) % SYMBOLS.length], Color.WHITE, s)
                    .paintIcon(c, g, (size - s) / 2, (size - s) / 2);
        } else {
            g.setColor(Color.WHITE);
            g.setFont(new Font(UITheme.font(Font.BOLD, 12).getFamily(), Font.BOLD, Math.max(9, size * 38 / 100)));
            FontMetrics fm = g.getFontMetrics();
            g.drawString(initials, (size - fm.stringWidth(initials)) / 2, (size - fm.getHeight()) / 2 + fm.getAscent());
        }
        if (size >= 70) {
            g.setColor(UITheme.SURFACE);
            g.setStroke(new BasicStroke(4));
            g.draw(new Ellipse2D.Double(2, 2, size - 4.0, size - 4.0));
        }
        g.dispose();
    }
}
