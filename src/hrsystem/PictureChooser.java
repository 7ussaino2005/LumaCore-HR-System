package hrsystem;

import java.awt.Component;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Window;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/**
 * Name: PictureChooser
 * Purpose: Dialog with ready-made pictures and a button to upload one.
 *
 * @author Hussain Alaskari
 * @version 6.0
 */
final class PictureChooser extends ModalDialog {

    private static final long serialVersionUID = 1L;

    private int chosen = -1;
    private boolean upload;

    /**
     * Name: PictureChooser Constructor
     * Purpose: Builds the dialog.
     *
     * @param parent parent component
     * @param title dialog title
     * @param pictures the ready-made pictures
     * @param columns pictures in one row
     * @param note explanation
     */
    PictureChooser(Component parent, String title, List<ImageIcon> pictures, int columns, String note) {
        super(parent instanceof Window ? (Window) parent : SwingUtilities.getWindowAncestor(parent), title, 680);
        addRow(UITheme.label(note, Font.PLAIN, 13, UITheme.TEXT_MUTED), 0, 0);
        JPanel grid = new JPanel(new GridLayout(0, columns, 10, 10));
        grid.setOpaque(false);
        for (int i = 0; i < pictures.size(); i++) {
            int number = i;
            JButton b = new JButton(pictures.get(i));
            b.setContentAreaFilled(false);
            b.setBorder(BorderFactory.createLineBorder(UITheme.BORDER));
            b.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            b.setToolTipText("Choose picture " + (i + 1));
            b.getAccessibleContext().setAccessibleName("Picture " + (i + 1));
            b.addActionListener(e -> {
                chosen = number;
                setConfirmed(true);
                dispose();
            });
            grid.add(b);
        }
        addRow(grid, 1, 14);
        JButton own = UITheme.button("Upload My Own", UITheme.ButtonStyle.PRIMARY);
        own.addActionListener(e -> {
            upload = true;
            setConfirmed(true);
            dispose();
        });
        JButton cancel = UITheme.button("Cancel", UITheme.ButtonStyle.SECONDARY);
        cancel.addActionListener(e -> dispose());
        addFooterButton(cancel);
        addFooterButton(own);
    }

    /** @return position of the chosen picture */
    int getChosen() {
        return chosen;
    }

    /** @return true if the user wants to upload a file */
    boolean isUpload() {
        return upload;
    }
}
