package hrsystem;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.LayoutManager;
import java.awt.Rectangle;
import javax.swing.AbstractButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Scrollable;

/**
 * Name: NavPanel
 * Purpose: Application-domain panel with the menu items of the sidebar,
 * one below the other. Headings are labels; everything else is a button.
 * When the sidebar is collapsed only the icons are shown and a heading
 * becomes a small gap. The panel can be scrolled if a user has more items
 * than the window has room for.
 *
 * @author Hussain Alaskari
 * @version 6.0
 */
final class NavPanel extends JPanel implements Scrollable {

    private static final long serialVersionUID = 1L;

    private static final int ITEM = 44;
    private static final int SMALL_ITEM = 40;
    private static final int HEADING = 34;
    private static final int GAP = 2;

    private final boolean fixed;
    private boolean collapsed;

    /**
     * Name: NavPanel Constructor
     * Purpose: Creates an empty menu.
     *
     * @param fixed true if the items always have the small height
     */
    NavPanel(boolean fixed) {
        super();
        this.fixed = fixed;
        setOpaque(false);
        setLayout(new Stack());
    }

    /**
     * Name: setCollapsed
     * Purpose: Switches between icons with text and icons only.
     *
     * @param value true for icons only
     */
    void setCollapsed(boolean value) {
        collapsed = value;
        revalidate();
        repaint();
    }

    private final class Stack implements LayoutManager {

        @Override
        public void addLayoutComponent(String name, Component comp) {
            // not needed
        }

        @Override
        public void removeLayoutComponent(Component comp) {
            // not needed
        }

        private int arrange(Container parent, boolean place) {
            if (fixed) {
                return run(parent, SMALL_ITEM, place);
            }
            int available = getParent() == null ? 0 : getParent().getHeight();
            int height = run(parent, ITEM, false);
            int item = height > available ? SMALL_ITEM : ITEM;
            return run(parent, item, place);
        }

        private int run(Container parent, int item, boolean place) {
            int y = 4;
            int width = parent.getWidth();
            for (Component c : parent.getComponents()) {
                if (!c.isVisible()) {
                    continue;
                }
                boolean heading = c instanceof JLabel;
                int h = heading ? collapsed ? 10 : HEADING : item;
                if (place) {
                    c.setBounds(8, y, width - 16, heading && collapsed ? 0 : h);
                    if (c instanceof AbstractButton) {
                        AbstractButton b = (AbstractButton) c;
                        b.setIconTextGap(collapsed ? 60 : 14);
                    }
                }
                y += h + GAP;
            }
            return y + 4;
        }

        @Override
        public Dimension preferredLayoutSize(Container parent) {
            return new Dimension(100, arrange(parent, false));
        }

        @Override
        public Dimension minimumLayoutSize(Container parent) {
            return new Dimension(40, 40);
        }

        @Override
        public void layoutContainer(Container parent) {
            arrange(parent, true);
        }
    }

    @Override
    public Dimension getPreferredScrollableViewportSize() {
        return getPreferredSize();
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
        return ITEM;
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
        return visibleRect.height - ITEM;
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
        return true;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
        return false;
    }
}
