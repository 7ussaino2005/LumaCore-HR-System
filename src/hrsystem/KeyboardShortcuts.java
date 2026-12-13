package hrsystem;

import java.awt.Component;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.KeyStroke;

/**
 * Name: KeyboardShortcuts
 * Purpose: GUI helper shared by every window that has keyboard shortcuts.
 * It uses the normal shortcut key of the computer: Cmd on macOS and Ctrl
 * on Windows and Linux.
 *
 * @author Hussain Alaskari
 * @version 5.1
 */
public final class KeyboardShortcuts {

    private KeyboardShortcuts() {
    }

    /**
     * Name: isMac
     * Purpose: Tells whether the program runs on macOS.
     *
     * @return true on macOS
     */
    static boolean isMac() {
        return System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT).contains("mac");
    }

    /**
     * Name: key
     * Purpose: Returns a key pressed together with Cmd (macOS) or Ctrl.
     *
     * @param keyCode a KeyEvent.VK_ constant
     * @return the key stroke
     */
    static KeyStroke key(int keyCode) {
        return key(keyCode, 0);
    }

    /**
     * Name: key
     * Purpose: Returns a key pressed together with Cmd (macOS) or Ctrl and
     * other modifier keys.
     *
     * @param keyCode a KeyEvent.VK_ constant
     * @param extra more modifiers, e.g. InputEvent.SHIFT_DOWN_MASK
     * @return the key stroke
     */
    static KeyStroke key(int keyCode, int extra) {
        return KeyStroke.getKeyStroke(keyCode, Toolkit.getDefaultToolkit().getMenuShortcutKeyMask() | extra);
    }

    /**
     * Name: bind
     * Purpose: Runs some work when a key is pressed anywhere in the window
     * that holds the component.
     *
     * @param component a component of the window, usually its root pane
     * @param stroke the key
     * @param work the work to run
     */
    static void bind(JComponent component, KeyStroke stroke, Runnable work) {
        String name = "lumacore-" + stroke;
        component.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(stroke, name);
        component.getActionMap().put(name, new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent e) {
                work.run();
            }
        });
    }

    /**
     * Name: helpText
     * Purpose: Lists the shortcuts with the key names of this computer.
     *
     * @return the text, one shortcut per line
     */
    static String helpText() {
        String k = isMac() ? "Cmd + " : "Ctrl + ";
        return "TEXT\n"
                + k + "C / V / X:   Copy, paste, cut\n"
                + k + "A:   Select all\n"
                + k + "Z:   Undo\n"
                + (isMac() ? "Shift + Cmd + Z" : "Ctrl + Y") + ":   Redo\n\n"
                + "TABLES\n"
                + "Right-click:   Copy a cell or a row\n"
                + k + "C:   Copy the selected rows\n"
                + k + "A:   Select all rows\n"
                + "Arrow keys, then Enter:   Choose and open a row\n\n"
                + "PROGRAM\n"
                + k + "F:   Search on this page\n"
                + k + "K:   Find a feature\n"
                + k + "N:   Add a new record on this page\n"
                + k + "S:   Save\n"
                + k + "R or F5:   Refresh the page\n"
                + k + "1 to 9:   Open a page of the side menu\n"
                + k + "W or Esc:   Close a dialog\n"
                + "F1:   Show this list";
    }

    /**
     * Name: showHelp
     * Purpose: Shows the list of shortcuts.
     *
     * @param parent the component the dialog belongs to
     */
    static void showHelp(Component parent) {
        AppDialog.showMessage(parent, "Keyboard Shortcuts", helpText(), AppDialog.Kind.INFO);
    }
}
