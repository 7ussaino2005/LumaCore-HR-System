package hrsystem;

import java.awt.Color;

/**
 * Name: ColorMath
 * Purpose: Foundation helper for colours: contrast, mixing and choosing a
 * readable text colour. The formula is the contrast ratio of the W3C
 * accessibility guidelines.
 *
 * @author Hussain Alaskari
 * @version 6.0
 */
final class ColorMath {

    /** Contrast needed for normal text. */
    static final double READABLE = 4.5;

    private ColorMath() {
    }

    private static double channel(int value) {
        double v = value / 255.0;
        return v <= 0.04045 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
    }

    private static double luminance(Color c) {
        return 0.2126 * channel(c.getRed()) + 0.7152 * channel(c.getGreen()) + 0.0722 * channel(c.getBlue());
    }

    /**
     * Name: contrast
     * Purpose: Returns the contrast ratio of two colours.
     *
     * @param a one colour
     * @param b the other colour
     * @return 1 (same) to 21 (black on white)
     */
    static double contrast(Color a, Color b) {
        double x = luminance(a);
        double y = luminance(b);
        return (Math.max(x, y) + 0.05) / (Math.min(x, y) + 0.05);
    }

    static boolean isDark(Color c) {
        return contrast(c, Color.WHITE) > contrast(c, Color.BLACK);
    }

    /**
     * Name: mix
     * Purpose: Mixes two colours.
     *
     * @param a first colour
     * @param b second colour
     * @param share share of the second colour, 0 to 1
     * @return the mixture
     */
    static Color mix(Color a, Color b, double share) {
        return new Color((int) Math.round(a.getRed() + (b.getRed() - a.getRed()) * share),
                (int) Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * share),
                (int) Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * share));
    }

    /**
     * Name: readable
     * Purpose: Changes a colour step by step until it can be read on a
     * background. It becomes lighter on dark backgrounds and darker on
     * light ones.
     *
     * @param wanted the wanted text colour
     * @param background the background
     * @param ratio the contrast needed
     * @return the closest readable colour
     */
    static Color readable(Color wanted, Color background, double ratio) {
        Color goal = isDark(background) ? Color.WHITE : Color.BLACK;
        Color c = wanted;
        for (int i = 1; i <= 20 && contrast(c, background) < ratio; i++) {
            c = mix(wanted, goal, i / 20.0);
        }
        return c;
    }

    /**
     * Name: parse
     * Purpose: Reads "#1A2B3C", "1A2B3C" or "26, 43, 60".
     *
     * @param text the text
     * @return the colour
     * @throws IllegalArgumentException if it is not a colour
     */
    static Color parse(String text) {
        String t = text == null ? "" : text.trim().replace("#", "");
        if (t.matches("[0-9a-fA-F]{6}")) {
            return new Color(Integer.parseInt(t, 16));
        }
        String[] rgb = t.replaceAll("(?i)rgb|[()]", "").trim().split("\\s*,\\s*");
        if (rgb.length == 3 && rgb[0].matches("\\d{1,3}") && rgb[1].matches("\\d{1,3}") && rgb[2].matches("\\d{1,3}")) {
            int r = Integer.parseInt(rgb[0]);
            int g = Integer.parseInt(rgb[1]);
            int b = Integer.parseInt(rgb[2]);
            if (r < 256 && g < 256 && b < 256) {
                return new Color(r, g, b);
            }
        }
        throw new IllegalArgumentException("Enter a colour as HEX (#1A2B3C) or RGB (26, 43, 60).");
    }

    static String hex(Color c) {
        return String.format("#%06X", c.getRGB() & 0xFFFFFF);
    }
}
