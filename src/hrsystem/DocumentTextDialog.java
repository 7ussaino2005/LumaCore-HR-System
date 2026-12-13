package hrsystem;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Window;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

/**
 * Name: DocumentTextDialog
 * Purpose: Shows a longer text that can be scrolled and copied.
 *
 * @author Hussain Alaskari
 * @version 6.0
 */
final class DocumentTextDialog extends ModalDialog {

    private static final long serialVersionUID = 1L;

    /**
     * Name: DocumentTextDialog Constructor
     * Purpose: Builds the dialog.
     *
     * @param parent parent component
     * @param title dialog title
     * @param text the text
     */
    DocumentTextDialog(Component parent, String title, String text) {
        super(parent instanceof Window ? (Window) parent : SwingUtilities.getWindowAncestor(parent), title, 760);
        JTextArea area = new JTextArea(text);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(UITheme.font(Font.PLAIN, 13));
        area.setForeground(UITheme.TEXT);
        area.setBackground(UITheme.SURFACE_MUTED);
        area.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        area.setCaretPosition(0);
        JScrollPane scroll = new JScrollPane(area);
        UITheme.styleScrollPane(scroll, UITheme.SURFACE_MUTED);
        scroll.setBorder(BorderFactory.createLineBorder(UITheme.BORDER));
        scroll.setPreferredSize(new Dimension(690, 420));
        addRow(scroll, 0, 0);
        JButton close = UITheme.button("Close", UITheme.ButtonStyle.PRIMARY);
        close.addActionListener(e -> dispose());
        addFooterButton(close);
    }
}
