package hrsystem;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import javax.swing.JPanel;
import javax.swing.SwingWorker;
import javax.swing.Timer;

/**
 * Name: PhotoPanel
 * Purpose: Application-domain panel with a photo behind its components. A
 * dark gradient keeps white text readable. The photo can change by itself
 * with a soft transition; users who prefer less motion get a direct change.
 *
 * @author Hussain Alaskari
 * @version 6.0
 */
class PhotoPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private static final int STEP = 40;
    private static final float FADE = 0.06f;

    private final int radius;
    private transient BufferedImage current;
    private transient BufferedImage coming;
    private float progress;
    private Timer change;
    private final Timer fade;

    /**
     * Name: PhotoPanel Constructor
     * Purpose: Creates a panel without a photo.
     *
     * @param layout layout manager
     * @param radius corner radius, 0 for square corners
     */
    PhotoPanel(LayoutManager layout, int radius) {
        super(layout);
        this.radius = radius;
        setOpaque(false);
        fade = new Timer(STEP, e -> {
            progress += FADE;
            if (progress >= 1) {
                current = coming;
                coming = null;
                ((Timer) e.getSource()).stop();
            }
            repaint();
        });
    }

    /**
     * Name: setPhoto
     * Purpose: Shows a photo at once.
     *
     * @param image the photo, or null for a plain background
     */
    void setPhoto(BufferedImage image) {
        fade.stop();
        current = image;
        coming = null;
        repaint();
    }

    /**
     * Name: rotate
     * Purpose: Shows another photo of a collection every few seconds. The
     * photo is loaded in the background, so typing is never interrupted.
     *
     * @param group collection name
     * @param seconds time between two photos
     * @param motion false to change without a transition
     */
    void rotate(String group, int seconds, boolean motion) {
        setPhoto(Wallpapers.load(group, Wallpapers.next(group)));
        change = new Timer(seconds * 1000, e -> new SwingWorker<BufferedImage, Void>() {
            @Override
            protected BufferedImage doInBackground() {
                return Wallpapers.load(group, Wallpapers.next(group));
            }

            @Override
            protected void done() {
                try {
                    show(get(), motion);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                } catch (java.util.concurrent.ExecutionException exception) {
                    change.stop(); // keep the photo that is already shown
                }
            }
        }.execute());
        change.start();
    }

    private void show(BufferedImage image, boolean motion) {
        if (image == null || !isShowing()) {
            return;
        }
        if (!motion) {
            setPhoto(image);
            return;
        }
        coming = image;
        progress = 0;
        fade.start();
    }

    @Override
    public void removeNotify() {
        if (change != null) {
            change.stop();
        }
        fade.stop();
        super.removeNotify();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        int w = getWidth();
        int h = getHeight();
        if (radius > 0) {
            g.clip(new RoundRectangle2D.Double(0, 0, w, h, radius * 2.0, radius * 2.0));
        }
        g.setColor(UITheme.SIDEBAR);
        g.fillRect(0, 0, w, h);
        if (current != null) {
            Wallpapers.paintCover(g, current, w, h);
        }
        if (coming != null) {
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.min(1f, progress)));
            Wallpapers.paintCover(g, coming, w, h);
            g.setComposite(AlphaComposite.SrcOver);
        }
        g.setPaint(new GradientPaint(0, 0, new Color(10, 16, 26, 25), 0, h, new Color(10, 16, 26, 195)));
        g.fillRect(0, 0, w, h);
        // the words are on the left, so this side is darker
        g.setPaint(new GradientPaint(0, 0, new Color(10, 16, 26, 130), w * 0.6f, 0, new Color(10, 16, 26, 0)));
        g.fillRect(0, 0, w, h);
        g.dispose();
        super.paintComponent(graphics);
    }
}
