package hrsystem;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import javax.swing.JPanel;

/**
 * Name: CardPanel
 * Purpose: Application-domain component - a white panel with rounded
 * corners, a light border and a soft shadow, used as the "card"
 * container on every screen.
 *
 * @author Hussain Alaskari
 * @version 2.0
 */
public class CardPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    /** Corner radius in pixels. */
    private final int radius;

    /** Fill colour of the card. */
    private Color fill;

    /**
     * Name: CardPanel Constructor
     * Purpose: Creates a white card with the given layout.
     *
     * @param layout layout manager for the card's contents
     */
    public CardPanel(LayoutManager layout) {
        this(layout, 12, UITheme.SURFACE);
    }

    /**
     * Name: CardPanel Constructor
     * Purpose: Creates a card with a custom radius and colour.
     *
     * @param layout layout manager for the card's contents
     * @param radius corner radius
     * @param fill fill colour
     */
    public CardPanel(LayoutManager layout, int radius, Color fill) {
        super(layout);
        this.radius = radius;
        this.fill = fill;
        setOpaque(false);
    }

    /**
     * Name: setFill
     * Purpose: Changes the fill colour.
     *
     * @param fill new fill colour
     */
    public void setFill(Color fill) {
        this.fill = fill;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();
        g2.setColor(new Color(15, 23, 42, 10));
        g2.fillRoundRect(0, 2, w, h - 2, radius + 2, radius + 2);
        g2.setColor(fill);
        g2.fillRoundRect(0, 0, w - 1, h - 3, radius, radius);
        g2.setColor(UITheme.BORDER);
        g2.drawRoundRect(0, 0, w - 1, h - 3, radius, radius);
        g2.dispose();
        super.paintComponent(g);
    }
}
