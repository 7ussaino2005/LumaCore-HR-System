package hrsystem;

import java.awt.Color;
import java.awt.Component;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/**
 * Name: EasyClick
 * Purpose: Reliable left click for cards, rows and tables. Java reports a
 * "click" only if the mouse does not move at all between press and release,
 * so a click with a slightly moving hand was lost. This class accepts small
 * movements, and it ignores the second half of a double click, so a fast
 * double click does not open two things.
 *
 * @author Hussain Alaskari
 * @version 6.1
 */
final class EasyClick extends MouseAdapter {

    /** Movement in pixels that still counts as a click. */
    static final int TOLERANCE = 14;

    /** A second click this fast belongs to a double click, in milliseconds. */
    static final int DOUBLE = 250;

    private final Consumer<MouseEvent> action;
    private final boolean every;
    private Point start;

    /** Time of the last click that opened something. */
    private static long last;

    private EasyClick(Consumer<MouseEvent> action, boolean every) {
        this.action = action;
        this.every = every;
    }

    /**
     * Name: on
     * Purpose: Runs an action when a component is clicked.
     *
     * @param component the component
     * @param action receives the mouse event of the press position
     */
    static void on(Component component, Consumer<MouseEvent> action) {
        component.addMouseListener(new EasyClick(action, false));
    }

    /**
     * Name: onEvery
     * Purpose: Like on(), but fast repeated clicks all count. It is used
     * for switches such as the sort order of a column.
     *
     * @param component the component
     * @param action receives the mouse event of the press position
     */
    static void onEvery(Component component, Consumer<MouseEvent> action) {
        component.addMouseListener(new EasyClick(action, true));
    }

    @Override
    public void mousePressed(MouseEvent e) {
        start = SwingUtilities.isLeftMouseButton(e) && !e.isPopupTrigger() ? e.getPoint() : null;
    }

    @Override
    public void mouseReleased(MouseEvent e) {
        Point from = start;
        start = null;
        Component c = e.getComponent();
        if (from == null || !c.isEnabled() || from.distance(e.getPoint()) > TOLERANCE) {
            return;
        }
        long now = System.currentTimeMillis();
        if (!every && now - last < DOUBLE) {
            return; // the second half of a double click
        }
        // the place where the button went down is the one the user aimed at
        action.accept(new MouseEvent(c, MouseEvent.MOUSE_CLICKED, e.getWhen(), e.getModifiersEx(), from.x, from.y,
                Math.max(1, e.getClickCount()), false, MouseEvent.BUTTON1));
        last = System.currentTimeMillis();
    }

    /**
     * Name: highlight
     * Purpose: Changes the background while the mouse is over a clickable
     * area, so the user sees what a click will open.
     *
     * @param area the clickable area
     */
    static void highlight(JPanel area) {
        boolean opaque = area.isOpaque();
        Color normal = area.getBackground();
        area.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (area instanceof CardPanel) {
                    ((CardPanel) area).setFill(UITheme.ROW_HOVER);
                } else {
                    area.setOpaque(true);
                    area.setBackground(UITheme.ROW_HOVER);
                }
                area.repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (area instanceof CardPanel) {
                    ((CardPanel) area).setFill(UITheme.SURFACE);
                } else {
                    area.setOpaque(opaque);
                    area.setBackground(normal);
                }
                area.repaint();
            }
        });
    }
}
