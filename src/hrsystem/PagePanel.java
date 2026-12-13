package hrsystem;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * Name: PagePanel
 * Purpose: Application-domain base class for every screen shown in the
 * dashboard's content area. It provides the page title row (title on
 * the left, action buttons on the right), consistent spacing and small
 * helpers used by several screens.
 *
 * @author Hussain Alaskari
 * @version 2.0
 */
public abstract class PagePanel extends JPanel {

    private static final long serialVersionUID = 1L;

    /** Client property of a search box, so Ctrl/Cmd+F can find it. */
    static final String SEARCH_FIELD = "lumacore.search";

    /** Client property of a button that adds a record, for Ctrl/Cmd+N. */
    private static final String NEW_RECORD = "lumacore.new";

    /** Object used to move between screens and report changes. */
    private final PageNavigator navigator;

    /** Title label at the top of the page. */
    private final JLabel titleLabel;

    /** Right-hand side of the title row, for action buttons. */
    private final JPanel actions;

    /** Main content area below the title row. */
    private final JPanel content;

    /** Buttons that are shown only with one of their permissions. */
    private final java.util.Map<JComponent, UserAccount.Permission[]> gates = new java.util.LinkedHashMap<>();

    /**
     * Name: PagePanel Constructor
     * Purpose: Creates a page with a title.
     *
     * @param navigator object used for navigation and saving
     * @param title page title
     * @throws NullPointerException if navigator is null
     */
    protected PagePanel(PageNavigator navigator, String title) {
        super(new BorderLayout());
        if (navigator == null) {
            throw new NullPointerException("Navigator cannot be null.");
        }
        this.navigator = navigator;
        setBackground(UITheme.PAGE);
        setBorder(BorderFactory.createEmptyBorder(26, 30, 26, 30));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(0, 0, 22, 0));
        titleLabel = UITheme.label(title, Font.BOLD, 26, UITheme.TEXT);
        header.add(titleLabel, BorderLayout.CENTER);
        actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        actions.setOpaque(false);
        header.add(actions, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        content = new JPanel(new BorderLayout());
        content.setOpaque(false);
        add(content, BorderLayout.CENTER);
    }

    /**
     * Name: getNavigator
     * Purpose: Returns the navigator.
     *
     * @return the navigator
     */
    protected PageNavigator getNavigator() {
        return navigator;
    }

    /**
     * Name: getSystem
     * Purpose: Returns the HR system shown by the page.
     *
     * @return the HR system
     */
    protected HrSystem getSystem() {
        return navigator.getSystem();
    }

    /**
     * Name: getContent
     * Purpose: Returns the area below the title row.
     *
     * @return the content panel
     */
    protected JPanel getContent() {
        return content;
    }

    /**
     * Name: addAction
     * Purpose: Adds a button to the right of the page title.
     *
     * @param button the button
     */
    protected void addAction(JButton button) {
        button.setPreferredSize(new Dimension(
                Math.max(110, button.getPreferredSize().width + 8), 46));
        actions.add(button);
    }

    /**
     * Name: refresh
     * Purpose: Reloads the information shown on the page from the HR
     * system. Called whenever the page is shown or data changes.
     */
    public abstract void refresh();

    /**
     * Name: actionButton
     * Purpose: Creates a button with an icon in front of the text.
     *
     * @param text button text
     * @param iconType SidebarIcon type constant
     * @param style button style
     * @return the button
     */
    protected static JButton actionButton(String text, int iconType,
            UITheme.ButtonStyle style) {
        JButton button = UITheme.button(text, style);
        Color iconColor = style == UITheme.ButtonStyle.SECONDARY
                || style == UITheme.ButtonStyle.OUTLINE ? UITheme.TEXT : UITheme.textOn(style);
        if (style == UITheme.ButtonStyle.LINK) {
            iconColor = UITheme.TEXT_MUTED;
        }
        button.setIcon(SidebarIcon.of(iconType, iconColor, 20));
        if (iconType == SidebarIcon.PLUS) {
            button.putClientProperty(NEW_RECORD, Boolean.TRUE);
        }
        return button;
    }

    /**
     * Name: detailGrid
     * Purpose: Creates the two-column grid of "label / value" pairs
     * used on the details screens.
     *
     * @param pairs alternating label and value strings
     * @return the grid panel
     */
    protected static JPanel detailGrid(String... pairs) {
        return detailGrid(2, pairs);
    }

    /** Like detailGrid(pairs), with a chosen number of columns. */
    static JPanel detailGrid(int columns, String... pairs) {
        JPanel grid = new JPanel(new GridLayout(0, columns, 28, 22));
        grid.setOpaque(false);
        grid.setBorder(BorderFactory.createEmptyBorder(20, 30, 22, 30));
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            grid.add(detailItem(pairs[i], pairs[i + 1]));
        }
        return grid;
    }

    /**
     * Name: detailItem
     * Purpose: Creates one grey label with its value underneath.
     *
     * @param label the caption
     * @param value the value
     * @return the item panel
     */
    protected static JPanel detailItem(String label, String value) {
        JPanel item = new JPanel();
        item.setOpaque(false);
        item.setLayout(new BoxLayout(item, BoxLayout.Y_AXIS));
        JLabel caption = UITheme.label(label, Font.PLAIN, 14, UITheme.TEXT_MUTED);
        JLabel text = UITheme.label(value, Font.PLAIN, 15, UITheme.TEXT);
        caption.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));
        text.setToolTipText(value != null && value.length() > 24 ? value : null);
        item.add(caption);
        item.add(text);
        return item;
    }

    /**
     * Name: profileHeader
     * Purpose: Creates the top section of a details card: a large
     * avatar or tile, a bold title and a grey subtitle.
     *
     * @param icon the avatar or tile icon
     * @param title the name
     * @param subtitle the ID or other short text
     * @return the header panel
     */
    protected static JPanel profileHeader(Icon icon, String title, String subtitle) {
        JPanel header = new JPanel(new BorderLayout(22, 0));
        header.setOpaque(false);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.BORDER),
                BorderFactory.createEmptyBorder(24, 30, 24, 30)));
        header.add(new JLabel(icon), BorderLayout.WEST);
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel name = UITheme.label(title, Font.BOLD, 24, UITheme.TEXT);
        JLabel sub = UITheme.label(subtitle, Font.PLAIN, 15, UITheme.TEXT_MUTED);
        name.setBorder(BorderFactory.createEmptyBorder(8, 0, 6, 0));
        text.add(name);
        text.add(sub);
        header.add(text, BorderLayout.CENTER);
        return header;
    }

    /**
     * Name: card
     * Purpose: Wraps content in a white card with a title.
     *
     * @param title card title (may be null)
     * @param body the content
     * @return the card
     */
    protected static CardPanel card(String title, javax.swing.JComponent body) {
        CardPanel card = new CardPanel(new BorderLayout(0, 10));
        card.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        if (title != null) {
            card.add(UITheme.label(title, Font.BOLD, 16, UITheme.TEXT), BorderLayout.NORTH);
        }
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    /**
     * Name: scrollable
     * Purpose: Puts a tall page body in a vertical scroll pane.
     *
     * @param body the body
     * @return the scroll pane
     */
    protected static javax.swing.JScrollPane scrollable(javax.swing.JComponent body) {
        WidthTracker tracker = new WidthTracker();
        tracker.add(body, BorderLayout.CENTER);
        javax.swing.JScrollPane scroll = new javax.swing.JScrollPane(tracker,
                javax.swing.JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                javax.swing.JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        UITheme.styleScrollPane(scroll, UITheme.PAGE);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        return scroll;
    }

    /**
     * Name: WidthTracker
     * Purpose: Panel that always matches the width of the scroll pane, so
     * wide rows (KPI cards, charts) shrink to fit instead of being cut
     * off on the right.
     */
    private static final class WidthTracker extends JPanel implements javax.swing.Scrollable {
        private static final long serialVersionUID = 1L;

        WidthTracker() {
            super(new BorderLayout());
            setOpaque(false);
        }

        @Override
        public java.awt.Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(java.awt.Rectangle r, int orientation, int direction) {
            return 18;
        }

        @Override
        public int getScrollableBlockIncrement(java.awt.Rectangle r, int orientation, int direction) {
            return Math.max(18, r.height - 40);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return getParent() != null && getParent().getHeight() > getPreferredSize().height;
        }
    }

    /**
     * Name: run
     * Purpose: Runs a business action, saves and refreshes on success, and
     * shows the error message otherwise.
     *
     * @param title title for an error dialog
     * @param action the action
     * @return true if it succeeded
     */
    protected boolean run(String title, Runnable action) {
        try {
            action.run();
            getNavigator().dataChanged();
            return true;
        } catch (RuntimeException exception) {
            AppDialog.showError(this, title, exception.getMessage() == null
                    ? exception.toString() : exception.getMessage());
            return false;
        }
    }

    /**
     * Name: can
     * Purpose: Tells whether the signed-in user has a permission.
     *
     * @param permission the permission
     * @return true if allowed
     */
    protected boolean can(UserAccount.Permission permission) {
        return getSystem().can(permission);
    }

    /**
     * Name: isSelfService
     * Purpose: Tells whether the signed-in user is an employee using
     * self-service.
     *
     * @return true for the EMPLOYEE role
     */
    protected boolean isSelfService() {
        UserAccount u = getSystem().getCurrentUser();
        return u != null && u.getRole() == HrTypes.Role.EMPLOYEE;
    }

    /**
     * Name: gate
     * Purpose: Shows a component only while the user has at least one of
     * the permissions. The business classes check the permission again.
     *
     * @param component the component
     * @param permissions any of these is enough
     * @param <C> component type
     * @return the same component
     */
    protected <C extends JComponent> C gate(C component, UserAccount.Permission... permissions) {
        gates.put(component, permissions);
        return component;
    }

    /**
     * Name: updateGates
     * Purpose: Shows or hides the gated components. Called each time the
     * page is shown, so a permission change works without a restart.
     */
    final void updateGates() {
        for (java.util.Map.Entry<JComponent, UserAccount.Permission[]> g : gates.entrySet()) {
            boolean allowed = false;
            for (UserAccount.Permission p : g.getValue()) {
                allowed |= can(p);
            }
            g.getKey().setVisible(allowed && !PreviewMode.isActive());
        }
    }

    /**
     * Name: setTitle
     * Purpose: Changes the page title.
     *
     * @param title new title
     */
    protected void setTitle(String title) {
        titleLabel.setText(title);
    }

    /** @return the page title */
    String getTitleText() {
        return titleLabel.getText();
    }

    /**
     * Name: focusSearch
     * Purpose: Moves to the search box on the screen and selects its text.
     *
     * @return false if the page has no search box
     */
    boolean focusSearch() {
        javax.swing.text.JTextComponent box = findSearch(this);
        if (box == null) {
            return false;
        }
        box.requestFocusInWindow();
        box.selectAll();
        return true;
    }

    private static javax.swing.text.JTextComponent findSearch(java.awt.Container parent) {
        for (java.awt.Component c : parent.getComponents()) {
            if (!c.isVisible()) {
                continue; // a hidden tab
            }
            if (c instanceof javax.swing.text.JTextComponent
                    && ((JComponent) c).getClientProperty(SEARCH_FIELD) != null) {
                return (javax.swing.text.JTextComponent) c;
            }
            if (c instanceof java.awt.Container) {
                javax.swing.text.JTextComponent found = findSearch((java.awt.Container) c);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    /**
     * Name: startNewRecord
     * Purpose: Presses the page's "add" button, if the user can see it.
     *
     * @return false if there is no such button
     */
    boolean startNewRecord() {
        for (java.awt.Component c : actions.getComponents()) {
            if (c instanceof JButton && c.isVisible() && c.isEnabled()
                    && ((JButton) c).getClientProperty(NEW_RECORD) != null) {
                ((JButton) c).doClick();
                return true;
            }
        }
        return false;
    }

    /**
     * Name: clearActions
     * Purpose: Removes the header buttons (for pages that change them by role).
     */
    protected void clearActions() {
        actions.removeAll();
        actions.revalidate();
        actions.repaint();
    }
}
