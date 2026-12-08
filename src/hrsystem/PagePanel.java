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

    /** Object used to move between screens and report changes. */
    private final PageNavigator navigator;

    /** Title label at the top of the page. */
    private final JLabel titleLabel;

    /** Right-hand side of the title row, for action buttons. */
    private final JPanel actions;

    /** Main content area below the title row. */
    private final JPanel content;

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
        header.add(titleLabel, BorderLayout.WEST);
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
                || style == UITheme.ButtonStyle.OUTLINE ? UITheme.TEXT : Color.WHITE;
        if (style == UITheme.ButtonStyle.LINK) {
            iconColor = UITheme.TEXT_MUTED;
        }
        button.setIcon(SidebarIcon.of(iconType, iconColor, 20));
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
        JPanel grid = new JPanel(new GridLayout(0, 2, 40, 26));
        grid.setOpaque(false);
        grid.setBorder(BorderFactory.createEmptyBorder(26, 30, 30, 30));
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
}
