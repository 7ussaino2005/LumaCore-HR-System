package hrsystem;

import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;
import javax.swing.plaf.basic.BasicTabbedPaneUI;

/**
 * Name: FlatTabs
 * Purpose: Large, flat tabs. The open tab has a coloured line, and a tab
 * changes colour under the mouse. The area below is only as tall as the open
 * tab needs, so a short tab does not show a big empty box.
 *
 * @author Hussain Alaskari
 * @version 6.2
 */
final class FlatTabs extends JTabbedPane {

    private static final long serialVersionUID = 1L;

    /** Height of the row of tabs. */
    static final int HEIGHT = 48;

    /**
     * Name: FlatTabs Constructor
     * Purpose: Creates the tabs.
     */
    FlatTabs() {
        setFont(UITheme.font(Font.BOLD, 14));
        setOpaque(false);
        setRequestFocusEnabled(false); // the focus frame is only for the Tab key
        setCursor(Cursor.getDefaultCursor());
        addChangeListener(e -> {
            revalidate();
            repaint();
        });
    }

    /** The tab titles in the chosen language. */
    @Override
    public String getTitleAt(int index) {
        return Lang.tr(super.getTitleAt(index));
    }

    @Override
    public void updateUI() {
        setUI(new Look());
    }

    @Override
    public Dimension getPreferredSize() {
        Component open = getSelectedComponent();
        Dimension all = super.getPreferredSize();
        if (open == null || getTabCount() == 0) {
            return all;
        }
        Rectangle last = getUI().getTabBounds(this, getTabCount() - 1);
        int tabs = last == null ? HEIGHT : Math.max(HEIGHT, last.y + last.height);
        return new Dimension(all.width, tabs + open.getPreferredSize().height + Look.SPACE);
    }

    /**
     * Name: showBody
     * Purpose: Scrolls the page until the content of the open tab can be
     * seen, so a click on a tab always has a visible result.
     */
    void showBody() {
        SwingUtilities.invokeLater(() -> {
            int wanted = Math.min(getHeight(), HEIGHT + 420);
            scrollRectToVisible(new Rectangle(0, 0, getWidth(), wanted));
        });
    }

    /** Draws the tabs. */
    private static final class Look extends BasicTabbedPaneUI {

        static final int SPACE = 10;

        @Override
        protected void installDefaults() {
            super.installDefaults();
            tabInsets = new Insets(0, 18, 0, 18);
            selectedTabPadInsets = new Insets(0, 0, 0, 0);
            tabAreaInsets = new Insets(0, 0, 0, 0);
            contentBorderInsets = new Insets(SPACE, 0, 0, 0);
        }

        @Override
        protected int calculateTabHeight(int placement, int index, int fontHeight) {
            return HEIGHT;
        }

        /** Many tabs move closer together, so they stay in one row. */
        @Override
        protected int calculateTabWidth(int placement, int index, FontMetrics metrics) {
            int text = 0;
            for (int i = 0; i < tabPane.getTabCount(); i++) {
                text += metrics.stringWidth(tabPane.getTitleAt(i)) + 1;
            }
            int space = 18;
            if (tabPane.getWidth() > 0) {
                space = Math.max(6, Math.min(18, (tabPane.getWidth() - 4 - text) / (2 * tabPane.getTabCount())));
            }
            return metrics.stringWidth(tabPane.getTitleAt(index)) + 2 * space;
        }

        @Override
        protected int getTabLabelShiftY(int placement, int index, boolean selected) {
            return 0;
        }

        @Override
        protected int getTabLabelShiftX(int placement, int index, boolean selected) {
            return 0;
        }

        @Override
        protected int getTabRunOverlay(int placement) {
            return 0;
        }

        @Override
        protected boolean shouldPadTabRun(int placement, int run) {
            return false;
        }

        @Override
        protected boolean shouldRotateTabRuns(int placement) {
            return false;
        }

        @Override
        protected void setRolloverTab(int index) {
            int old = getRolloverTab();
            super.setRolloverTab(index);
            if (old != index && tabPane != null) {
                tabPane.setCursor(Cursor.getPredefinedCursor(index >= 0 ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
                tabPane.repaint();
            }
        }

        @Override
        protected void paintTabBackground(Graphics g, int placement, int index, int x, int y, int w, int h,
                boolean selected) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (selected || getRolloverTab() == index) {
                g2.setColor(selected ? UITheme.SURFACE : UITheme.ROW_HOVER);
                g2.fillRoundRect(x, y + 2, w, h - 2, 12, 12);
                g2.fillRect(x, y + h - 12, w, 12);
            }
            if (selected) {
                g2.setColor(UITheme.LINK);
                g2.fillRect(x, y + h - 4, w, 4);
            }
            g2.dispose();
        }

        @Override
        protected void paintText(Graphics g, int placement, Font font, FontMetrics metrics, int index, String title,
                Rectangle text, boolean selected) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setFont(font);
            g2.setColor(selected || getRolloverTab() == index ? UITheme.TEXT : UITheme.TEXT_MUTED);
            g2.drawString(title, text.x, text.y + metrics.getAscent());
            g2.dispose();
        }

        @Override
        protected void paintTabBorder(Graphics g, int placement, int index, int x, int y, int w, int h,
                boolean selected) {
            // the line under the row is enough
        }

        @Override
        protected void paintFocusIndicator(Graphics g, int placement, Rectangle[] rects, int index, Rectangle icon,
                Rectangle text, boolean selected) {
            if (selected && tabPane.isFocusOwner()) {
                g.setColor(UITheme.TEXT_MUTED);
                g.drawRoundRect(rects[index].x + 5, rects[index].y + 7, rects[index].width - 11,
                        rects[index].height - 17, 8, 8);
            }
        }

        @Override
        protected void paintContentBorder(Graphics g, int placement, int selected) {
            int y = calculateTabAreaHeight(placement, runCount, maxTabHeight);
            g.setColor(UITheme.BORDER);
            g.fillRect(0, y - 1, tabPane.getWidth(), 1);
            if (selected >= 0 && rects[selected].y + rects[selected].height >= y) {
                g.setColor(UITheme.LINK);
                g.fillRect(rects[selected].x, y - 1, rects[selected].width, 1);
            }
        }
    }
}
