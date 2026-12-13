package hrsystem;

import java.awt.Component;
import java.awt.Point;
import java.awt.Window;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;

/**
 * Name: SmoothScroll
 * Purpose: Smooth scrolling with a trackpad or mouse wheel. Java normally
 * moves in whole steps and ignores small movements. A list inside a page
 * also caught the wheel, so the page stood still. Here small movements count,
 * and at the end of a list the page around it continues.
 *
 * @author Hussain Alaskari
 * @version 6.2
 */
final class SmoothScroll {

    /** Pixels for one step of the wheel. */
    private static final double STEP = 18;

    /** Movement that is smaller than one pixel and not used yet. */
    private double rest;

    private final JScrollPane pane;

    private SmoothScroll(JScrollPane pane) {
        this.pane = pane;
    }

    /**
     * Name: install
     * Purpose: Gives a scroll pane smooth scrolling.
     *
     * @param pane the scroll pane
     */
    static void install(JScrollPane pane) {
        if (pane.getClientProperty("smooth") == null) {
            pane.putClientProperty("smooth", Boolean.TRUE);
            pane.setWheelScrollingEnabled(false);
            pane.addMouseWheelListener(new SmoothScroll(pane)::scroll);
        }
    }

    private void scroll(MouseWheelEvent e) {
        boolean sideways = e.isShiftDown();
        double move = e.getPreciseWheelRotation() * Math.max(1, e.getScrollAmount()) * STEP;
        JScrollBar bar = sideways ? pane.getHorizontalScrollBar() : pane.getVerticalScrollBar();
        if (move == 0) {
            return;
        }
        int last = bar.getMaximum() - bar.getVisibleAmount();
        boolean stuck = !bar.isVisible() || (move < 0 ? bar.getValue() <= bar.getMinimum() : bar.getValue() >= last);
        if (stuck) {
            rest = 0;
            Component outer = SwingUtilities.getAncestorOfClass(JScrollPane.class, pane);
            if (outer != null) {
                outer.dispatchEvent(SwingUtilities.convertMouseEvent(pane, e, outer));
            }
            return;
        }
        rest += move;
        int pixels = (int) rest;
        rest -= pixels;
        if (pixels != 0) {
            bar.setValue(Math.max(bar.getMinimum(), Math.min(last, bar.getValue() + pixels)));
            SwingUtilities.invokeLater(this::updateHover);
        }
        e.consume();
    }

    /** The mouse did not move, but another row is under it now. */
    private void updateHover() {
        Window window = SwingUtilities.getWindowAncestor(pane);
        Point p = window == null || !window.isShowing() ? null : window.getMousePosition(true);
        if (p != null) {
            window.dispatchEvent(new MouseEvent(window, MouseEvent.MOUSE_MOVED, System.currentTimeMillis(),
                    0, p.x, p.y, 0, false));
        }
    }
}
