package hrsystem;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.geom.RoundRectangle2D;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.Timer;

/**
 * Name: ModalDialog
 * Purpose: Application-domain base class for all pop-up windows
 * (Add/Edit Employee, Add/Edit Department, confirmations and
 * messages). It gives every dialog the same look as the design: a
 * white rounded window with a title, a close (X) button, a divider, a
 * body and right-aligned action buttons. While a dialog is open the
 * main window behind it is dimmed. Dialogs can switch to a green
 * "success" state that closes automatically.
 *
 * @author Hussain Alaskari
 * @version 2.0
 */
public class ModalDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    /** Time (ms) a success message stays visible before closing. */
    private static final int SUCCESS_DELAY = 1600;

    /** Panel that holds the body and footer (replaced on success). */
    private final JPanel contentArea;

    /** Panel subclasses add their form fields to. */
    private final JPanel body;

    /** Panel holding the action buttons. */
    private final JPanel footer;

    /** True when the user completed the dialog's action. */
    private boolean confirmed;

    /**
     * Name: ModalDialog Constructor
     * Purpose: Creates an empty dialog with a title bar.
     *
     * @param owner the window that opened the dialog
     * @param title title shown at the top of the dialog
     * @param width dialog width in pixels
     */
    public ModalDialog(Window owner, String title, int width) {
        super(owner, title, ModalityType.APPLICATION_MODAL);
        setUndecorated(true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UITheme.SURFACE);
        root.setBorder(BorderFactory.createLineBorder(UITheme.BORDER));

        // Header: title and close button
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.BORDER),
                BorderFactory.createEmptyBorder(20, 28, 18, 18)));
        JLabel titleLabel = UITheme.label(title, Font.BOLD, 18, UITheme.TEXT);
        header.add(titleLabel, BorderLayout.WEST);
        JButton close = new JButton(SidebarIcon.of(SidebarIcon.CLOSE,
                UITheme.TEXT_MUTED, 22));
        UITheme.styleButton(close, UITheme.ButtonStyle.LINK);
        close.setToolTipText("Close");
        close.addActionListener(e -> dispose());
        header.add(close, BorderLayout.EAST);
        root.add(header, BorderLayout.NORTH);

        body = new JPanel(new GridBagLayout());
        body.setOpaque(false);
        body.setBorder(BorderFactory.createEmptyBorder(22, 28, 8, 28));

        footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createEmptyBorder(12, 28, 24, 16));

        contentArea = new JPanel(new BorderLayout());
        contentArea.setOpaque(false);
        JScrollPane bodyScroll = new JScrollPane(body,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        UITheme.styleScrollPane(bodyScroll, UITheme.SURFACE);
        contentArea.add(bodyScroll, BorderLayout.CENTER);
        contentArea.add(footer, BorderLayout.SOUTH);
        root.add(contentArea, BorderLayout.CENTER);

        setContentPane(root);
        setMinimumSize(new Dimension(width, 10));

        // Escape closes the dialog
        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "close");
        root.getActionMap().put("close", new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent e) {
                dispose();
            }
        });
        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyboardShortcuts.key(KeyEvent.VK_W), "close");
    }

    /**
     * Name: saveWithKeyboard
     * Purpose: Lets Ctrl/Cmd+S press the save button of the dialog.
     *
     * @param save the save button
     */
    protected void saveWithKeyboard(JButton save) {
        KeyboardShortcuts.bind(getRootPane(), KeyboardShortcuts.key(KeyEvent.VK_S), save::doClick);
    }

    /**
     * Name: getBody
     * Purpose: Returns the panel (GridBagLayout) where subclasses place
     * their content.
     *
     * @return the body panel
     */
    protected JPanel getBody() {
        return body;
    }

    /**
     * Name: addFooterButton
     * Purpose: Adds an action button to the bottom-right of the dialog.
     *
     * @param button the button to add
     */
    protected void addFooterButton(JButton button) {
        button.setPreferredSize(new Dimension(
                Math.max(104, button.getPreferredSize().width), 44));
        footer.add(button);
    }

    /**
     * Name: isConfirmed
     * Purpose: Tells the caller whether the action was completed.
     *
     * @return true if the user completed the action
     */
    public boolean isConfirmed() {
        return confirmed;
    }

    /**
     * Name: setConfirmed
     * Purpose: Records whether the action was completed.
     *
     * @param confirmed true if the action was completed
     */
    protected void setConfirmed(boolean confirmed) {
        this.confirmed = confirmed;
    }

    /**
     * Name: open
     * Purpose: Sizes, centres and shows the dialog, dimming the owner
     * window while it is open. Blocks until the dialog is closed.
     *
     * @return true if the user completed the action
     */
    public boolean open() {
        fitToScreen();
        setLocationRelativeTo(getOwner());
        Component oldGlass = null;
        JFrame frame = getOwner() instanceof JFrame ? (JFrame) getOwner() : null;
        if (frame != null) {
            oldGlass = frame.getGlassPane();
            DimPane dim = new DimPane();
            frame.setGlassPane(dim);
            dim.setVisible(true);
        }
        try {
            setVisible(true);
        } finally {
            if (frame != null) {
                frame.getGlassPane().setVisible(false);
                frame.setGlassPane(oldGlass);
            }
        }
        return confirmed;
    }

    /**
     * Name: fitToScreen
     * Purpose: Packs the dialog to its natural size but never taller
     * than the screen (the body then scrolls), and re-applies the
     * rounded window shape. Also used by subclasses after error
     * messages appear or disappear.
     */
    protected void fitToScreen() {
        pack();
        java.awt.Rectangle screen = getGraphicsConfiguration() == null
                ? new java.awt.Rectangle(0, 0, 1280, 800)
                : getGraphicsConfiguration().getBounds();
        int maxHeight = screen.height - 60;
        if (getHeight() > maxHeight) {
            setSize(getWidth() + 12, maxHeight);
        }
        setShape(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 16, 16));
    }

    /**
     * Name: showSuccess
     * Purpose: Replaces the dialog content with a green tick and a
     * success message, then closes the dialog automatically.
     *
     * @param message the success message, e.g. "Employee added
     * successfully!"
     */
    protected void showSuccess(String message) {
        confirmed = true;
        int width = getWidth();
        contentArea.removeAll();
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createEmptyBorder(48, 28, 56, 28));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.insets = new Insets(0, 0, 18, 0);
        panel.add(new JLabel(AvatarIcon.roundTile(SidebarIcon.of(
                SidebarIcon.CHECK, UITheme.SUCCESS, 40), 70, UITheme.SUCCESS_SOFT)), c);
        c.insets = new Insets(0, 0, 10, 0);
        JLabel text = UITheme.label(message, Font.BOLD, 18, UITheme.TEXT);
        text.setHorizontalAlignment(SwingConstants.CENTER);
        panel.add(text, c);
        panel.add(UITheme.label("This window will close automatically...",
                Font.PLAIN, 13, UITheme.TEXT_MUTED), c);
        contentArea.add(panel, BorderLayout.CENTER);
        contentArea.revalidate();
        fitToScreen();
        setSize(Math.max(width, getWidth()), getHeight());
        setShape(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 16, 16));
        setLocationRelativeTo(getOwner());
        repaint();
        Timer timer = new Timer(SUCCESS_DELAY, e -> dispose());
        timer.setRepeats(false);
        timer.start();
    }

    // ---- Form layout helpers ----------------------------------------------

    /**
     * Name: addRow
     * Purpose: Adds a component spanning both columns of the body.
     *
     * @param component the component
     * @param row grid row
     * @param top space above in pixels
     */
    protected void addRow(Component component, int row, int top) {
        addCell(component, 0, row, 2, top);
    }

    /**
     * Name: addCell
     * Purpose: Adds a component to the body grid.
     *
     * @param component the component
     * @param column grid column (0 or 1)
     * @param row grid row
     * @param span number of columns to span
     * @param top space above in pixels
     */
    protected void addCell(Component component, int column, int row, int span, int top) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = column;
        c.gridy = row;
        c.gridwidth = span;
        c.weightx = 1.0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(top, column == 1 ? 10 : 0, 0, column == 0 && span == 1 ? 10 : 0);
        body.add(component, c);
    }

    /**
     * Name: fieldLabel
     * Purpose: Creates the small dark label shown above a form field.
     *
     * @param text label text
     * @return the label
     */
    protected static JLabel fieldLabel(String text) {
        return UITheme.label(text, Font.PLAIN, 14, UITheme.TEXT);
    }

    /**
     * Name: messageLabel
     * Purpose: Creates a wrapped multi-line message label.
     *
     * @param message the message
     * @param width wrapping width in pixels
     * @return the label
     */
    protected static JLabel messageLabel(String message, int width) {
        String html = "<html><div style='width:" + width + "px;line-height:1.5'>"
                + escape(message).replace("\n", "<br>") + "</div></html>";
        return UITheme.label(html, Font.PLAIN, 15, UITheme.TEXT);
    }

    /**
     * Name: escape
     * Purpose: Escapes characters that have a meaning in HTML.
     *
     * @param text plain text
     * @return HTML-safe text
     */
    protected static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    /**
     * Name: iconLabel
     * Purpose: Creates a label holding only an icon.
     *
     * @param icon the icon
     * @return the label
     */
    protected static JLabel iconLabel(Icon icon) {
        return new JLabel(icon);
    }

    /**
     * Name: DimPane
     * Purpose: Semi-transparent grey glass pane drawn over the main
     * window while a dialog is open (matches the design mock-ups).
     */
    private static final class DimPane extends JComponent {
        private static final long serialVersionUID = 1L;

        @Override
        protected void paintComponent(Graphics g) {
            g.setColor(new Color(17, 24, 39, 110));
            g.fillRect(0, 0, getWidth(), getHeight());
        }
    }
}
