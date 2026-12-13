package hrsystem;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.Random;

/**
 * Name: FacePainter
 * Purpose: Draws a friendly cartoon face. The same number always gives the
 * same face, and different numbers change skin, hair, clothes, glasses and
 * background. The sample employees are not real people, so the program draws
 * a face instead of using the photo of a stranger.
 *
 * @author Hussain Alaskari
 * @version 6.1
 */
final class FacePainter {

    private static final int[] SKIN = {0xF6D3B8, 0xEBBF9A, 0xDDA77B, 0xC68B5E, 0xA66E45, 0x7F5133};
    private static final int[] HAIR = {0x1C1715, 0x2B211C, 0x3E2C23, 0x5A3F2E, 0x6F5240, 0x8C8A88};
    private static final int[] CLOTH = {0x2F5D8A, 0x7A3E57, 0x3F6B4F, 0xB5652F, 0x5B4B8A, 0x2E6F73, 0x8A2F3A, 0x44505E};
    private static final int[] SCARF = {0x23272E, 0x1F3A5F, 0x8C5A6E, 0xB08D6A, 0x47685C, 0x6C5B93, 0xC9A9A6, 0x7B8794};
    private static final int[] BACK = {0xCFE3F5, 0xFCE2C6, 0xD8EFD9, 0xE8DCF5, 0xF9D6DC, 0xD3EEEE, 0xF4ECC2, 0xDCE1E8};

    private FacePainter() {
    }

    /**
     * Name: draw
     * Purpose: Draws the face for a number.
     *
     * @param seed number of the face
     * @param female true for a woman
     * @param size width and height in pixels
     * @return the picture
     */
    static BufferedImage draw(int seed, boolean female, int size) {
        Random r = new Random(seed * 7919L + 17);
        r.nextInt();
        Color skin = pick(SKIN, r);
        Color hair = pick(HAIR, r);
        Color cloth = pick(CLOTH, r);
        Color scarf = pick(SCARF, r);
        Color back = pick(BACK, r);
        int style = r.nextInt(5);
        boolean glasses = r.nextInt(4) == 0;
        int beard = r.nextInt(3);
        int smile = r.nextInt(3);
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.scale(size / 200.0, size / 200.0);
        g.setColor(back);
        g.fillRect(0, 0, 200, 200);
        g.setColor(ColorMath.mix(back, Color.WHITE, 0.45));
        g.fill(new Ellipse2D.Double(22, 14, 156, 156));

        boolean covered = female && style < 3;
        boolean ghutra = !female && style == 0;
        if (female && !covered) { // long hair behind the shoulders
            g.setColor(hair);
            g.fill(new RoundRectangle2D.Double(50, 44, 100, style == 3 ? 122 : 92, 90, 90));
        }
        if (covered) {
            g.setColor(scarf);
            g.fill(new Ellipse2D.Double(45, 28, 110, 132));
        }
        if (ghutra) {
            g.setColor(new Color(0xF7F7F4));
            Path2D cloak = new Path2D.Double();
            cloak.moveTo(100, 26);
            cloak.curveTo(40, 26, 52, 90, 36, 168);
            cloak.lineTo(164, 168);
            cloak.curveTo(148, 90, 160, 26, 100, 26);
            g.fill(cloak);
        }
        // shoulders and neck
        g.setColor(ghutra ? new Color(0xFBFBF9) : cloth);
        g.fill(new RoundRectangle2D.Double(28, 152, 144, 90, 80, 80));
        g.setColor(ColorMath.mix(skin, Color.BLACK, 0.12));
        if (!covered) {
            g.fill(new RoundRectangle2D.Double(84, 124, 32, 42, 24, 24));
        }
        if (!ghutra && !covered) {
            g.setColor(Color.WHITE);
            Path2D collar = new Path2D.Double();
            collar.moveTo(80, 154);
            collar.lineTo(100, 178);
            collar.lineTo(120, 154);
            collar.lineTo(130, 162);
            collar.lineTo(100, 192);
            collar.lineTo(70, 162);
            collar.closePath();
            g.fill(collar);
        }
        // ears and face
        g.setColor(skin);
        if (!covered && !ghutra) {
            g.fill(new Ellipse2D.Double(56, 88, 16, 24));
            g.fill(new Ellipse2D.Double(128, 88, 16, 24));
        }
        Ellipse2D face = new Ellipse2D.Double(62, 50, 76, 94);
        g.fill(face);
        if (!female && beard > 0) {
            java.awt.Shape clip = g.getClip();
            g.clip(face);
            g.setColor(beard == 1 ? ColorMath.mix(skin, hair, 0.35) : hair);
            Path2D b = new Path2D.Double();
            b.moveTo(58, 98);
            b.curveTo(72, 118, 84, 112, 100, 112);
            b.curveTo(116, 112, 128, 118, 142, 98);
            b.lineTo(142, 150);
            b.lineTo(58, 150);
            b.closePath();
            g.fill(b);
            g.setClip(clip);
        }
        hair(g, female, covered, ghutra, style, hair, scarf, face);
        features(g, skin, hair, female, glasses, smile);
        g.dispose();
        return image;
    }

    private static void hair(Graphics2D g, boolean female, boolean covered, boolean ghutra, int style, Color hair,
            Color scarf, Ellipse2D face) {
        java.awt.Shape clip = g.getClip();
        if (covered) {
            g.setColor(scarf);
            java.awt.geom.Area a = new java.awt.geom.Area(new Ellipse2D.Double(45, 28, 110, 132));
            a.subtract(new java.awt.geom.Area(new Ellipse2D.Double(66, 60, 68, 82)));
            g.fill(a);
            Path2D drape = new Path2D.Double();
            drape.moveTo(52, 112);
            drape.curveTo(60, 160, 120, 168, 152, 112);
            drape.lineTo(160, 170);
            drape.curveTo(130, 196, 70, 196, 40, 170);
            drape.closePath();
            g.fill(drape);
            g.setColor(ColorMath.mix(scarf, Color.BLACK, 0.2));
            g.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Arc2D.Double(58, 104, 92, 66, 200, 120, Arc2D.OPEN));
        } else if (ghutra) {
            g.clip(new java.awt.Rectangle(40, 20, 120, 52));
            g.setColor(new Color(0xF7F7F4));
            g.fill(new Ellipse2D.Double(56, 34, 88, 74));
            g.setClip(clip);
            g.setColor(new Color(0x1B1B1D));
            g.setStroke(new BasicStroke(5f));
            g.draw(new Arc2D.Double(57, 46, 86, 34, 12, 156, Arc2D.OPEN));
            g.draw(new Arc2D.Double(57, 39, 86, 34, 14, 152, Arc2D.OPEN));
        } else {
            g.setColor(hair);
            Path2D top = new Path2D.Double();
            top.moveTo(60, 90);
            top.curveTo(52, 30, 148, 30, 140, 90);
            if (female) {
                top.curveTo(136, 70, style == 3 ? 100 : 84, 72, style == 3 ? 100 : 76, 58);
                top.curveTo(style == 3 ? 100 : 74, 72, 66, 70, 60, 90);
            } else if (style == 1) {
                top.curveTo(134, 64, 112, 68, 84, 62);
                top.curveTo(74, 66, 66, 72, 60, 90);
            } else if (style == 2) {
                top.curveTo(134, 58, 66, 58, 60, 90);
            } else {
                top.curveTo(136, 70, 120, 60, 100, 66);
                top.curveTo(84, 58, 66, 66, 60, 90);
            }
            top.closePath();
            g.fill(top);
        }
        g.setClip(clip);
    }

    private static void features(Graphics2D g, Color skin, Color hair, boolean female, boolean glasses, int smile) {
        Color ink = new Color(0x2A211D);
        g.setColor(Color.WHITE);
        g.fill(new Ellipse2D.Double(76, 88, 17, 11));
        g.fill(new Ellipse2D.Double(107, 88, 17, 11));
        g.setColor(ink);
        g.fill(new Ellipse2D.Double(80, 88.5, 9, 10));
        g.fill(new Ellipse2D.Double(111, 88.5, 9, 10));
        g.setColor(Color.WHITE);
        g.fill(new Ellipse2D.Double(85, 90, 3, 3));
        g.fill(new Ellipse2D.Double(116, 90, 3, 3));
        g.setColor(ColorMath.mix(hair, ink, 0.4));
        g.setStroke(new BasicStroke(female ? 2.2f : 3.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Arc2D.Double(75, 79, 19, 12, 30, 120, Arc2D.OPEN));
        g.draw(new Arc2D.Double(106, 79, 19, 12, 30, 120, Arc2D.OPEN));
        g.setColor(ColorMath.mix(skin, Color.BLACK, 0.22));
        g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Arc2D.Double(94, 98, 12, 12, 200, 140, Arc2D.OPEN));
        if (smile == 0) {
            g.setColor(Color.WHITE);
            g.fill(new Arc2D.Double(86, 108, 28, 22, 180, 180, Arc2D.CHORD));
        }
        g.setColor(female ? new Color(0xB5484F) : new Color(0x8C4A42));
        g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(smile == 0 ? new Arc2D.Double(86, 108, 28, 22, 180, 180, Arc2D.CHORD)
                : new Arc2D.Double(86, 106, 28, smile == 1 ? 20 : 14, 205, 130, Arc2D.OPEN));
        if (glasses) {
            g.setColor(new Color(0x2B3038));
            g.setStroke(new BasicStroke(2.4f));
            g.draw(new RoundRectangle2D.Double(71, 82, 26, 22, 12, 12));
            g.draw(new RoundRectangle2D.Double(103, 82, 26, 22, 12, 12));
            g.draw(new Arc2D.Double(95, 86, 10, 8, 20, 140, Arc2D.OPEN));
        }
    }

    private static Color pick(int[] list, Random r) {
        return new Color(list[r.nextInt(list.length)]);
    }
}
