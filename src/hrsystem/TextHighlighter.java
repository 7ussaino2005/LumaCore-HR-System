package hrsystem;

import java.awt.AWTEvent;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.KeyboardFocusManager;
import java.awt.Point;
import java.awt.Toolkit;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import javax.swing.JLabel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

/**
 * Name: TextHighlighter
 * Purpose: Lets the user highlight words on any screen with the mouse and
 * copy them, like on a web page. Drag over the words, double-click one word
 * or click three times for the whole text, then press Cmd/Ctrl + C. Cards
 * and rows that open with a click still do so.
 *
 * @author Hussain Alaskari
 * @version 7.0
 */
final class TextHighlighter {

    /** A smaller movement is a click, not a highlight. */
    private static final int MOVE = 3;

    private static boolean installed;
    private static JLabel label;
    private static Point pressed;
    private static int anchor;
    private static int start;
    private static int end;

    private TextHighlighter() {
    }

    /** Starts watching the mouse and the copy keys (once). */
    static synchronized void installGlobally() {
        if (installed) {
            return;
        }
        installed = true;
        Toolkit.getDefaultToolkit().addAWTEventListener(event -> {
            if (event instanceof MouseEvent) {
                mouse((MouseEvent) event);
            }
        }, AWTEvent.MOUSE_EVENT_MASK | AWTEvent.MOUSE_MOTION_EVENT_MASK);
        KeyStroke copy = KeyboardShortcuts.key(KeyEvent.VK_C);
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(e -> {
            if (!getText().isEmpty() && copy.equals(KeyStroke.getKeyStrokeForEvent(e))) {
                ClipboardSupport.copy(getText());
                return true;
            }
            return false;
        });
    }

    static boolean isOn(JLabel l) {
        return l == label && end > start;
    }

    static int getStart() {
        return start;
    }

    static int getEnd() {
        return end;
    }

    /** @return the highlighted words, or an empty text */
    static String getText() {
        if (label == null || end <= start) {
            return "";
        }
        String text = TextLabelUI.shownText(label);
        return text.substring(Math.min(start, text.length()), Math.min(end, text.length())).trim();
    }

    private static void mouse(MouseEvent e) {
        switch (e.getID()) {
            case MouseEvent.MOUSE_PRESSED:
                if (SwingUtilities.isLeftMouseButton(e)) {
                    press(e);
                }
                break;
            case MouseEvent.MOUSE_DRAGGED:
                drag(e);
                break;
            case MouseEvent.MOUSE_RELEASED:
                pressed = null;
                break;
            case MouseEvent.MOUSE_MOVED:
                showCursor(e);
                break;
            default:
                break;
        }
    }

    private static JLabel labelAt(MouseEvent e) {
        Component at = SwingUtilities.getDeepestComponentAt(e.getComponent(), e.getX(), e.getY());
        return at instanceof JLabel && !TextLabelUI.shownText((JLabel) at).trim().isEmpty() ? (JLabel) at : null;
    }

    private static void press(MouseEvent e) {
        select(0, 0);
        label = labelAt(e);
        if (label == null) {
            return;
        }
        pressed = SwingUtilities.convertPoint(e.getComponent(), e.getPoint(), label);
        anchor = TextLabelUI.letterAt(label, pressed.x, pressed.y);
        if (e.getClickCount() == 1 || isClickable(label)) {
            return;
        }
        String text = TextLabelUI.shownText(label);
        if (e.getClickCount() == 2) {
            int from = Math.min(anchor, text.length());
            int to = from;
            while (from > 0 && Character.isLetterOrDigit(text.charAt(from - 1))) {
                from--;
            }
            while (to < text.length() && Character.isLetterOrDigit(text.charAt(to))) {
                to++;
            }
            select(from, to);
        } else {
            select(0, text.length());
        }
    }

    private static void drag(MouseEvent e) {
        if (label == null || pressed == null) {
            return;
        }
        Point p = SwingUtilities.convertPoint(e.getComponent(), e.getPoint(), label);
        int needed = isClickable(label) ? EasyClick.TOLERANCE : MOVE;
        if (end > start || pressed.distance(p) > needed) {
            int here = TextLabelUI.letterAt(label, p.x, p.y);
            select(Math.min(anchor, here), Math.max(anchor, here));
        }
    }

    private static void select(int from, int to) {
        start = from;
        end = to;
        if (label != null) {
            label.repaint();
        }
    }

    /** True if a click on the label opens something. */
    private static boolean isClickable(JLabel l) {
        for (Component c = l; c != null; c = c.getParent()) {
            for (MouseListener m : c.getMouseListeners()) {
                if (m instanceof EasyClick) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Shows the text cursor over words that can be highlighted. */
    private static void showCursor(MouseEvent e) {
        JLabel l = labelAt(e);
        if (l != null && !l.isCursorSet() && !isClickable(l)) {
            l.setCursor(Cursor.getPredefinedCursor(Cursor.TEXT_CURSOR));
        }
    }
}
