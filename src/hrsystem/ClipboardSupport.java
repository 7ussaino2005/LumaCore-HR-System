package hrsystem;

import java.awt.AWTEvent;
import java.awt.Component;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.datatransfer.StringSelection;
import javax.swing.AbstractAction;
import javax.swing.InputMap;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPasswordField;
import javax.swing.JPopupMenu;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.text.DefaultEditorKit;
import javax.swing.text.JTextComponent;
import javax.swing.undo.CannotRedoException;
import javax.swing.undo.CannotUndoException;
import javax.swing.undo.UndoManager;

/**
 * Name: ClipboardSupport
 * Purpose: Gives every text field and text area in the program the usual
 * right-click menu (Undo, Redo, Cut, Copy, Paste, Select All) and the
 * usual editing shortcuts. The cross-platform Swing look only knows the
 * Ctrl keys, so on macOS the Cmd keys are added here. Labels and tables
 * get a right-click Copy. It is installed once for the whole application
 * and does not change how any screen looks. Password fields never allow
 * Cut or Copy.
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
        TextHighlighter.installGlobally();
        Toolkit.getDefaultToolkit().addAWTEventListener(event -> {
            Object src = event.getSource();
            if (!(src instanceof JTextComponent)) {
                if (event instanceof MouseEvent && ((MouseEvent) event).isPopupTrigger()) {
                    showCopyMenu((MouseEvent) event);
                }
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
        addEditingKeys(text);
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

    /**
     * Name: addEditingKeys
     * Purpose: Adds copy, paste, cut and select all with the shortcut key
     * of this computer and, on macOS, the usual keys to move by word and
     * by line.
     *
     * @param text the component
     */
    private static void addEditingKeys(JTextComponent text) {
        InputMap keys = text.getInputMap();
        keys.put(KeyboardShortcuts.key(KeyEvent.VK_C), DefaultEditorKit.copyAction);
        keys.put(KeyboardShortcuts.key(KeyEvent.VK_V), DefaultEditorKit.pasteAction);
        keys.put(KeyboardShortcuts.key(KeyEvent.VK_X), DefaultEditorKit.cutAction);
        keys.put(KeyboardShortcuts.key(KeyEvent.VK_A), DefaultEditorKit.selectAllAction);
        if (!KeyboardShortcuts.isMac()) {
            return; // Windows and Linux keys are already part of Swing
        }
        boolean secret = text instanceof JPasswordField; // do not reveal where words end
        int alt = InputEvent.ALT_DOWN_MASK;
        int cmd = InputEvent.META_DOWN_MASK;
        move(keys, KeyEvent.VK_LEFT, cmd, DefaultEditorKit.beginLineAction, DefaultEditorKit.selectionBeginLineAction);
        move(keys, KeyEvent.VK_RIGHT, cmd, DefaultEditorKit.endLineAction, DefaultEditorKit.selectionEndLineAction);
        move(keys, KeyEvent.VK_UP, cmd, DefaultEditorKit.beginAction, DefaultEditorKit.selectionBeginAction);
        move(keys, KeyEvent.VK_DOWN, cmd, DefaultEditorKit.endAction, DefaultEditorKit.selectionEndAction);
        move(keys, KeyEvent.VK_LEFT, alt, secret ? DefaultEditorKit.beginLineAction
                : DefaultEditorKit.previousWordAction, secret ? DefaultEditorKit.selectionBeginLineAction
                : DefaultEditorKit.selectionPreviousWordAction);
        move(keys, KeyEvent.VK_RIGHT, alt, secret ? DefaultEditorKit.endLineAction
                : DefaultEditorKit.nextWordAction, secret ? DefaultEditorKit.selectionEndLineAction
                : DefaultEditorKit.selectionNextWordAction);
        if (!secret) {
            keys.put(KeyStroke.getKeyStroke(KeyEvent.VK_BACK_SPACE, alt), DefaultEditorKit.deletePrevWordAction);
        }
    }

    private static void move(InputMap keys, int key, int modifier, String go, String select) {
        keys.put(KeyStroke.getKeyStroke(key, modifier), go);
        keys.put(KeyStroke.getKeyStroke(key, modifier | InputEvent.SHIFT_DOWN_MASK), select);
    }

    /**
     * Name: copy
     * Purpose: Puts a text on the clipboard of the computer.
     *
     * @param text the text
     */
    static void copy(String text) {
        try {
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(text), null);
        } catch (IllegalStateException busy) {
            Toolkit.getDefaultToolkit().beep(); // another program is using the clipboard
        }
    }

    /**
     * Name: plainText
     * Purpose: Turns the text of a label into plain text.
     *
     * @param text label text, possibly HTML (may be null)
     * @param separator placed between the lines of an HTML label
     * @return the text as the user reads it
     */
    static String plainText(String text, String separator) {
        if (text == null) {
            return "";
        }
        if (!javax.swing.plaf.basic.BasicHTML.isHTMLString(text)) {
            return text.trim();
        }
        StringBuilder out = new StringBuilder();
        for (String line : text.replaceAll("\\s+", " ").split("(?i)<br\\s*/?>|</(?:div|p|tr|li|h[1-6])>")) {
            String clean = line.replaceAll("<[^>]*>", "").replace("&nbsp;", " ").replace("&lt;", "<")
                    .replace("&gt;", ">").replace("&quot;", "\"").replace("&#39;", "'")
                    .replace("&amp;", "&").trim();
            if (!clean.isEmpty()) {
                out.append(out.length() == 0 ? "" : separator).append(clean);
            }
        }
        return out.toString();
    }

    /** Right-click on a label or a table: offers to copy what is shown there. */
    private static void showCopyMenu(MouseEvent m) {
        Component at = SwingUtilities.getDeepestComponentAt(m.getComponent(), m.getX(), m.getY());
        if (at == null) {
            return;
        }
        java.awt.Point p = SwingUtilities.convertPoint(m.getComponent(), m.getPoint(), at);
        JPopupMenu menu = new JPopupMenu();
        if (at instanceof StyledTable) {
            StyledTable table = (StyledTable) at;
            int row = table.rowAtPoint(p);
            int column = table.columnAtPoint(p);
            if (row < 0 || column < 0) {
                return;
            }
            if (!table.isRowSelected(row)) {
                table.setRowSelectionInterval(row, row);
            }
            table.requestFocusInWindow();
            String cell = table.cellText(row, column);
            int rows = table.getSelectedRowCount();
            add(menu, "Highlight Words...", !cell.isEmpty(), () -> new DocumentTextDialog(table, "Highlight Words",
                    Lang.tr(cell)).open());
            add(menu, "Copy Cell", !cell.isEmpty(), () -> copy(cell));
            add(menu, rows > 1 ? "Copy " + rows + " Rows" : "Copy Row", true, table::copySelection);
        } else if (at instanceof JLabel) {
            String text = plainText(Lang.tr(((JLabel) at).getText()), "\n");
            if (text.isEmpty()) {
                return;
            }
            String words = TextHighlighter.isOn((JLabel) at) ? TextHighlighter.getText() : "";
            add(menu, words.isEmpty() ? "Copy" : "Copy Highlighted Words", true, () -> copy(words.isEmpty() ? text : words));
        } else {
            return;
        }
        menu.show(at, p.x, p.y);
        m.consume();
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
