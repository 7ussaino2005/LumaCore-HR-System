package hrsystem;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/**
 * Name: AppDialog
 * Purpose: Application-domain class providing ready-made styled
 * dialogs: information and error messages, confirmations (e.g.
 * "Delete Employee") and a drop-down chooser. They replace the plain
 * JOptionPane boxes so every message matches the rest of the design.
 *
 * @author Hussain Alaskari
 * @version 2.0
 */
public final class AppDialog extends ModalDialog {

    private static final long serialVersionUID = 1L;

    /** Kinds of message, which decide the icon and colour. */
    public enum Kind {
        /** Neutral information (blue). */
        INFO,
        /** Something went well (green). */
        SUCCESS,
        /** Something could not be done (red). */
        ERROR,
        /** A warning or destructive confirmation (red). */
        WARNING
    }

    /** Drop-down list used by the chooser variant, otherwise null. */
    private JComboBox<Object> chooser;

    /**
     * Name: AppDialog Constructor
     * Purpose: Builds a message or confirmation dialog.
     *
     * @param owner window the dialog belongs to
     * @param title dialog title
     * @param message message text
     * @param kind kind of message
     */
    private AppDialog(Window owner, String title, String message, Kind kind) {
        super(owner, title, 520);
        JPanel row = new JPanel(new GridBagLayout());
        row.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.anchor = GridBagConstraints.NORTHWEST;
        c.insets = new Insets(0, 0, 0, 16);
        row.add(new JLabel(iconFor(kind)), c);
        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(8, 0, 0, 0);
        row.add(messageLabel(message, 360), c);
        addRow(row, 0, 0);
    }

    /**
     * Name: iconFor
     * Purpose: Chooses the round icon shown beside the message.
     *
     * @param kind kind of message
     * @return the icon
     */
    private static AvatarIcon iconFor(Kind kind) {
        switch (kind) {
            case SUCCESS:
                return AvatarIcon.roundTile(SidebarIcon.of(SidebarIcon.CHECK,
                        UITheme.SUCCESS, 26), 46, UITheme.SUCCESS_SOFT);
            case ERROR:
            case WARNING:
                return AvatarIcon.roundTile(SidebarIcon.of(SidebarIcon.ALERT,
                        UITheme.DANGER, 26), 46, UITheme.DANGER_SOFT);
            case INFO:
            default:
                return AvatarIcon.roundTile(SidebarIcon.of(SidebarIcon.ALERT,
                        UITheme.PRIMARY, 26), 46, UITheme.PRIMARY_SOFT);
        }
    }

    /**
     * Name: windowOf
     * Purpose: Finds the window that contains a component.
     *
     * @param parent any component (may be null)
     * @return its window, or null
     */
    private static Window windowOf(Component parent) {
        if (parent == null) {
            return null;
        }
        return parent instanceof Window ? (Window) parent
                : SwingUtilities.getWindowAncestor(parent);
    }

    /**
     * Name: showMessage
     * Purpose: Shows a message with a single OK button.
     *
     * @param parent component the message belongs to
     * @param title dialog title
     * @param message message text
     * @param kind kind of message
     */
    public static void showMessage(Component parent, String title, String message,
            Kind kind) {
        AppDialog dialog = new AppDialog(windowOf(parent), title, message, kind);
        JButton ok = UITheme.button("OK", kind == Kind.ERROR
                ? UITheme.ButtonStyle.DARK : UITheme.ButtonStyle.PRIMARY);
        ok.addActionListener(e -> {
            dialog.setConfirmed(true);
            dialog.dispose();
        });
        dialog.addFooterButton(ok);
        dialog.getRootPane().setDefaultButton(ok);
        dialog.open();
    }

    /**
     * Name: showError
     * Purpose: Shows an error message.
     *
     * @param parent component the message belongs to
     * @param title dialog title
     * @param message message text
     */
    public static void showError(Component parent, String title, String message) {
        showMessage(parent, title, message, Kind.ERROR);
    }

    /**
     * Name: confirm
     * Purpose: Asks the user to confirm an action, showing Cancel and
     * a confirm button. If successMessage is not null the dialog shows
     * it in the green success state after the action has run.
     *
     * @param parent component the dialog belongs to
     * @param title dialog title, e.g. "Delete Employee"
     * @param message the question
     * @param confirmText text of the confirm button, e.g. "Delete"
     * @param danger true to use a red confirm button
     * @param action work to do when confirmed (may throw a
     * RuntimeException whose message is then shown), or null
     * @param successMessage message shown after the action, or null
     * @return true if the user confirmed and the action succeeded
     */
    public static boolean confirm(Component parent, String title, String message,
            String confirmText, boolean danger, Runnable action, String successMessage) {
        AppDialog dialog = new AppDialog(windowOf(parent), title, message,
                danger ? Kind.WARNING : Kind.INFO);
        JButton cancel = UITheme.button("Cancel", UITheme.ButtonStyle.SECONDARY);
        cancel.addActionListener(e -> dialog.dispose());
        JButton ok = UITheme.button(confirmText, danger
                ? UITheme.ButtonStyle.DANGER : UITheme.ButtonStyle.PRIMARY);
        ok.addActionListener(e -> {
            try {
                if (action != null) {
                    action.run();
                }
                if (successMessage != null) {
                    dialog.showSuccess(successMessage);
                } else {
                    dialog.setConfirmed(true);
                    dialog.dispose();
                }
            } catch (RuntimeException exception) {
                dialog.dispose();
                showError(parent, title, exception.getMessage());
            }
        });
        dialog.addFooterButton(cancel);
        dialog.addFooterButton(ok);
        return dialog.open();
    }

    /**
     * Name: choose
     * Purpose: Asks the user to pick one item from a drop-down list.
     *
     * @param parent component the dialog belongs to
     * @param title dialog title
     * @param message explanation shown above the list
     * @param items items to choose from
     * @param placeholder text shown before a choice is made
     * @param confirmText text of the confirm button
     * @param <T> type of the items
     * @return the chosen item, or null if cancelled
     */
    @SuppressWarnings("unchecked")
    public static <T> T choose(Component parent, String title, String message,
            List<T> items, String placeholder, String confirmText) {
        AppDialog dialog = new AppDialog(windowOf(parent), title, message, Kind.INFO);
        dialog.chooser = new JComboBox<>();
        dialog.chooser.addItem(null);
        for (T item : items) {
            dialog.chooser.addItem(item);
        }
        UITheme.styleComboBox(dialog.chooser, placeholder);
        dialog.chooser.setPreferredSize(new Dimension(420, 44));
        dialog.addRow(dialog.chooser, 1, 18);
        JLabel error = UITheme.errorLabel();
        dialog.addRow(error, 2, 6);

        JButton cancel = UITheme.button("Skip", UITheme.ButtonStyle.SECONDARY);
        cancel.addActionListener(e -> dialog.dispose());
        JButton ok = UITheme.button(confirmText, UITheme.ButtonStyle.PRIMARY);
        ok.addActionListener(e -> {
            if (dialog.chooser.getSelectedItem() == null) {
                UITheme.showError(error, "Please make a selection");
                dialog.fitToScreen();
                return;
            }
            dialog.setConfirmed(true);
            dialog.dispose();
        });
        dialog.addFooterButton(cancel);
        dialog.addFooterButton(ok);
        if (!dialog.open()) {
            return null;
        }
        return (T) dialog.chooser.getSelectedItem();
    }
}
