package hrsystem;

import java.awt.AWTEvent;
import java.awt.Component;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import javax.swing.AbstractAction;
import javax.swing.JMenuItem;
import javax.swing.JPasswordField;
import javax.swing.JPopupMenu;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.text.JTextComponent;
import javax.swing.undo.CannotRedoException;
import javax.swing.undo.CannotUndoException;
import javax.swing.undo.UndoManager;

/**
 * Name: ClipboardSupport
 * Purpose: Gives every text field and text area in the program the usual
 * right-click menu (Undo, Redo, Cut, Copy, Paste, Select All) and the
 * Ctrl/Cmd+Z and Ctrl/Cmd+Y (or Shift+Cmd+Z) shortcuts. It is installed
 * once for the whole application and does not change how any screen
 * looks. Password fields never allow Cut or Copy.
 *
 * @author Hussain Alaskari
 * @version 4.0
 */
public final class ClipboardSupport {

    private static final String UNDO_KEY = "lumacore.undo";
    private static boolean installed;

    private ClipboardSupport() {
    }

    /**
     * Name: installGlobally
     * Purpose: Watches mouse and focus events for the whole program and
     * adds the menu and undo support to text components as they are used.
     */
    public static synchronized void installGlobally() {
        if (installed) {
            return;
        }
        installed = true;
        Toolkit.getDefaultToolkit().addAWTEventListener(event -> {
            Object src = event.getSource();
            if (!(src instanceof JTextComponent)) {
                return;
            }
            JTextComponent text = (JTextComponent) src;
            install(text);
            if (event instanceof MouseEvent) {
                MouseEvent m = (MouseEvent) event;
                if (m.isPopupTrigger()) {
                    show(text, m);
                }
            }
        }, AWTEvent.MOUSE_EVENT_MASK | AWTEvent.FOCUS_EVENT_MASK);
    }

    /**
     * Name: install
     * Purpose: Adds undo / redo to one text component (once).
     *
     * @param text the component
     */
    public static void install(JTextComponent text) {
        if (text.getClientProperty(UNDO_KEY) != null) {
            return;
        }
        UndoManager undo = new UndoManager();
        undo.setLimit(200);
        text.getDocument().addUndoableEditListener(undo);
        text.addPropertyChangeListener("document", e -> {
            undo.discardAllEdits();
            text.getDocument().addUndoableEditListener(undo);
        });
        text.putClientProperty(UNDO_KEY, undo);
        int menu = Toolkit.getDefaultToolkit().getMenuShortcutKeyMask();
        text.getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_Z, menu), "lumacore-undo");
        text.getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_Y, menu), "lumacore-redo");
        text.getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_Z, menu | InputEvent.SHIFT_DOWN_MASK),
                "lumacore-redo");
        text.getActionMap().put("lumacore-undo", new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent e) {
                undo(text);
            }
        });
        text.getActionMap().put("lumacore-redo", new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent e) {
                redo(text);
            }
        });
    }

    private static UndoManager manager(JTextComponent text) {
        Object o = text.getClientProperty(UNDO_KEY);
        return o instanceof UndoManager ? (UndoManager) o : null;
    }

    private static void undo(JTextComponent text) {
        UndoManager u = manager(text);
        try {
            if (u != null && u.canUndo() && text.isEditable()) {
                u.undo();
            }
        } catch (CannotUndoException ignored) {
            // nothing to undo
        }
    }

    private static void redo(JTextComponent text) {
        UndoManager u = manager(text);
        try {
            if (u != null && u.canRedo() && text.isEditable()) {
                u.redo();
            }
        } catch (CannotRedoException ignored) {
            // nothing to redo
        }
    }

    private static void show(JTextComponent text, MouseEvent m) {
        if (!text.isShowing()) {
            return;
        }
        boolean editable = text.isEditable() && text.isEnabled();
        boolean secret = text instanceof JPasswordField;
        boolean selected = text.getSelectionStart() != text.getSelectionEnd();
        UndoManager u = manager(text);
        JPopupMenu menu = new JPopupMenu();
        add(menu, "Undo", editable && u != null && u.canUndo(), () -> undo(text));
        add(menu, "Redo", editable && u != null && u.canRedo(), () -> redo(text));
        menu.addSeparator();
        add(menu, "Cut", editable && selected && !secret, text::cut);
        add(menu, "Copy", selected && !secret, text::copy);
        add(menu, "Paste", editable, text::paste);
        add(menu, "Delete", editable && selected, () -> text.replaceSelection(""));
        menu.addSeparator();
        add(menu, "Select All", text.getDocument().getLength() > 0, () -> {
            text.requestFocusInWindow();
            text.selectAll();
        });
        Component c = (Component) m.getSource();
        java.awt.Point p = SwingUtilities.convertPoint(c, m.getPoint(), text);
        menu.show(text, p.x, p.y);
        m.consume();
    }

    private static void add(JPopupMenu menu, String text, boolean enabled, Runnable action) {
        JMenuItem item = new JMenuItem(text);
        item.setFont(UITheme.font(java.awt.Font.PLAIN, 13));
        item.setEnabled(enabled);
        item.addActionListener(e -> action.run());
        menu.add(item);
    }
}
