package hrsystem;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import javax.imageio.ImageIO;

/**
 * Name: Wallpapers
 * Purpose: Application-domain helper that supplies the company photos. The
 * photos are part of the program, so no internet is needed. There is one
 * collection for the login screen and one for each group of roles. The
 * login collection is general, so the screen never hints at the role of
 * a user. Sources and licences are in photos/credits.txt.
 *
 * @author Hussain Alaskari
 * @version 6.0
 */
final class Wallpapers {

    /** Collection shown before sign-in. */
    static final String LOGIN = "login";

    private static final Random RANDOM = new Random();

    /** Last photo shown of each collection, to avoid a repetition. */
    private static final Map<String, Integer> LAST = new HashMap<>();

    /** Recently used photos that are already loaded. */
    private static final Map<String, BufferedImage> CACHE =
            new java.util.LinkedHashMap<String, BufferedImage>(8, 0.75f, true) {
        private static final long serialVersionUID = 1L;

        @Override
        protected boolean removeEldestEntry(Map.Entry<String, BufferedImage> eldest) {
            return size() > 6;
        }
    };

    private Wallpapers() {
    }

    /**
     * Name: groupOf
     * Purpose: Returns the photo collection of a role.
     *
     * @param role the role
     * @return collection name
     */
    static String groupOf(HrTypes.Role role) {
        switch (RoleTheme.of(role)) {
            case OLIVE:
                return "hr";
            case BLUE:
                return "operations";
            case CHARCOAL:
            default:
                return "governance";
        }
    }

    private static String path(String group, int number) {
        return String.format("/hrsystem/photos/%s_%02d.jpg", group, number);
    }

    /**
     * Name: count
     * Purpose: Counts the photos of a collection.
     *
     * @param group collection name
     * @return number of photos
     */
    static int count(String group) {
        int n = 0;
        while (Wallpapers.class.getResource(path(group, n + 1)) != null) {
            n++;
        }
        return n;
    }

    /**
     * Name: next
     * Purpose: Chooses a photo at random, never the same one twice in a
     * row. The last login photo is remembered between program starts.
     *
     * @param group collection name
     * @return photo number, or 0 if there is none
     */
    static int next(String group) {
        int n = count(group);
        if (n == 0) {
            return 0;
        }
        java.util.prefs.Preferences memory = java.util.prefs.Preferences.userNodeForPackage(Wallpapers.class);
        Integer before = LAST.get(group);
        int last = before != null ? before : memory.getInt("photo." + group, 0);
        int number = 1 + RANDOM.nextInt(n);
        if (n > 1 && number == last) {
            number = number % n + 1;
        }
        LAST.put(group, number);
        memory.putInt("photo." + group, number);
        return number;
    }

    /**
     * Name: load
     * Purpose: Loads a photo.
     *
     * @param group collection name
     * @param number photo number
     * @return the photo, or null if it does not exist
     */
    static synchronized BufferedImage load(String group, int number) {
        String path = path(group, number);
        BufferedImage image = CACHE.get(path);
        if (image == null) {
            URL url = Wallpapers.class.getResource(path);
            if (url == null) {
                return null;
            }
            try {
                image = ImageIO.read(url);
            } catch (IOException exception) {
                return null;
            }
            CACHE.put(path, image);
        }
        return image;
    }

    /**
     * Name: credits
     * Purpose: Returns the list of sources and licences.
     *
     * @return the text
     */
    static String credits() {
        try (InputStream in = Wallpapers.class.getResourceAsStream("/hrsystem/photos/credits.txt")) {
            if (in == null) {
                return "No photos are installed.";
            }
            List<Byte> bytes = new ArrayList<>();
            int b = in.read();
            while (b >= 0) {
                bytes.add((byte) b);
                b = in.read();
            }
            byte[] all = new byte[bytes.size()];
            for (int i = 0; i < all.length; i++) {
                all[i] = bytes.get(i);
            }
            return new String(all, java.nio.charset.StandardCharsets.UTF_8);
        } catch (IOException exception) {
            return "The list of photos could not be read.";
        }
    }

    /**
     * Name: paintCover
     * Purpose: Draws a photo so it fills an area without being stretched.
     *
     * @param g graphics
     * @param image the photo
     * @param w width of the area
     * @param h height of the area
     */
    static void paintCover(Graphics2D g, BufferedImage image, int w, int h) {
        double scale = Math.max(w / (double) image.getWidth(), h / (double) image.getHeight());
        int iw = (int) Math.ceil(image.getWidth() * scale);
        int ih = (int) Math.ceil(image.getHeight() * scale);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(image, (w - iw) / 2, (h - ih) / 2, iw, ih, null);
    }
}
