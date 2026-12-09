package hrsystem;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableModel;

/**
 * Name: StyledTable
 * Purpose: Application-domain table component styled like the design:
 * tall rows separated by thin lines, a light grey header with small
 * grey captions, a highlight on the row under the mouse and a hand
 * cursor because rows can be clicked to open details. It also
 * provides the coloured "badge" labels used inside cells.
 *
 * @author Hussain Alaskari
 * @version 2.0
 */
public class StyledTable extends JTable {

    private static final long serialVersionUID = 1L;

    /** Index of the row under the mouse, or -1. */
    private int hoverRow = -1;

    /** Column currently sorted, or -1. */
    private int sortColumn = -1;

    /** True when the sorted column is in ascending order. */
    private boolean sortAscending = true;

    /**
     * Name: StyledTable Constructor
     * Purpose: Creates a styled, read-only table for a model.
     *
     * @param model the table model
     * @param rowHeight height of each row in pixels
     */
    public StyledTable(TableModel model, int rowHeight) {
        super(model);
        setRowHeight(rowHeight);
        setShowVerticalLines(false);
        setShowHorizontalLines(true);
        setGridColor(UITheme.BORDER);
        setIntercellSpacing(new Dimension(0, 1));
        setFillsViewportHeight(true);
        setBackground(UITheme.SURFACE);
        setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        setRowSelectionAllowed(true);
        setFocusable(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        getTableHeader().setReorderingAllowed(false);
        getTableHeader().setResizingAllowed(false);

        JTableHeader header = getTableHeader();
        header.setPreferredSize(new Dimension(10, 52));
        header.setBackground(UITheme.SURFACE_MUTED);
        header.setDefaultRenderer(new HeaderRenderer());
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.BORDER));

        MouseAdapter hover = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int row = rowAtPoint(e.getPoint());
                if (row != hoverRow) {
                    hoverRow = row;
                    repaint();
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hoverRow = -1;
                repaint();
            }
        };
        addMouseListener(hover);
        addMouseMotionListener(hover);
    }

    /**
     * Name: isCellEditable
     * Purpose: Makes every cell read-only.
     *
     * @param row the row
     * @param column the column
     * @return always false
     */
    @Override
    public boolean isCellEditable(int row, int column) {
        return false;
    }

    /**
     * Name: getRowBackground
     * Purpose: Returns the background colour a cell renderer should use
     * for a row (highlighted when hovered).
     *
     * @param row the row
     * @return the colour
     */
    public Color getRowBackground(int row) {
        return row == hoverRow ? UITheme.ROW_HOVER : UITheme.SURFACE;
    }

    /**
     * Name: setSortIndicator
     * Purpose: Records which column is sorted so the header can draw a
     * small arrow next to its caption.
     *
     * @param column the sorted column, or -1
     * @param ascending true for ascending order
     */
    public void setSortIndicator(int column, boolean ascending) {
        this.sortColumn = column;
        this.sortAscending = ascending;
        getTableHeader().repaint();
    }

    /** Renderer for the light grey table header. */
    private final class HeaderRenderer extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(table,
                    value, false, false, row, column);
            label.setFont(UITheme.font(Font.PLAIN, 13));
            label.setForeground(UITheme.TEXT_MUTED);
            label.setBackground(UITheme.SURFACE_MUTED);
            label.setOpaque(true);
            label.setBorder(BorderFactory.createEmptyBorder(0, 30, 0, 10));
            label.setIcon(column == sortColumn ? new ChevronIcon(sortAscending) : null);
            label.setHorizontalTextPosition(LEFT);
            label.setIconTextGap(10);
            return label;
        }
    }

    /** Small chevron drawn beside the sorted column caption. */
    private static final class ChevronIcon implements javax.swing.Icon {
        private final boolean up;

        ChevronIcon(boolean up) {
            this.up = up;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(UITheme.TEXT_MUTED);
            g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND,
                    BasicStroke.JOIN_ROUND));
            if (up) {
                g2.drawLine(x, y + 7, x + 5, y + 2);
                g2.drawLine(x + 5, y + 2, x + 10, y + 7);
            } else {
                g2.drawLine(x, y + 2, x + 5, y + 7);
                g2.drawLine(x + 5, y + 7, x + 10, y + 2);
            }
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return 11;
        }

        @Override
        public int getIconHeight() {
            return 10;
        }
    }

    // ---- Cell helpers -----------------------------------------------------

    /**
     * Name: textCell
     * Purpose: Creates a cell showing a main line and an optional grey
     * second line, with an optional icon on the left.
     *
     * @param table the table
     * @param row the row (for the hover colour)
     * @param icon icon or null
     * @param main main text
     * @param secondary second line or null
     * @param mainColor colour of the main text
     * @return the cell component
     */
    public static JLabel textCell(StyledTable table, int row, javax.swing.Icon icon,
            String main, String secondary, Color mainColor) {
        String html = "<html><div style='color:" + hex(mainColor) + "'><nobr>"
                + ModalDialog.escape(main) + "</nobr></div>"
                + (secondary == null ? "" : "<div style='color:#6B7280;margin-top:3px'><nobr>"
                + ModalDialog.escape(secondary) + "</nobr></div>") + "</html>";
        JLabel label = new JLabel(html, icon, javax.swing.SwingConstants.LEFT);
        label.setFont(UITheme.font(Font.PLAIN, 14));
        label.setIconTextGap(18);
        label.setOpaque(true);
        label.setBackground(table.getRowBackground(row));
        label.setBorder(BorderFactory.createEmptyBorder(0, 30, 0, 10));
        return label;
    }

    /**
     * Name: badgeCell
     * Purpose: Creates a cell holding one or more coloured badges.
     *
     * @param table the table
     * @param row the row (for the hover colour)
     * @param badges the badges to show
     * @return the cell component
     */
    public static JComponent badgeCell(StyledTable table, int row, Badge... badges) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0)) {
            private static final long serialVersionUID = 1L;

            @Override
            public void doLayout() {
                super.doLayout();
                int y = Math.max(0, (getHeight() - 26) / 2);
                for (Component child : getComponents()) {
                    child.setLocation(child.getX(), y);
                }
            }
        };
        panel.setBackground(table.getRowBackground(row));
        panel.setBorder(BorderFactory.createEmptyBorder(0, 30, 0, 10));
        for (Badge badge : badges) {
            panel.add(badge);
            panel.add(javax.swing.Box.createHorizontalStrut(6));
        }
        return panel;
    }

    /**
     * Name: hex
     * Purpose: Converts a colour to an HTML hex string.
     *
     * @param color the colour
     * @return e.g. "#111827"
     */
    private static String hex(Color color) {
        return String.format("#%02x%02x%02x", color.getRed(), color.getGreen(),
                color.getBlue());
    }

    /**
     * Name: Badge
     * Purpose: Small rounded "pill" label, e.g. the green department
     * name badge or the blue "Head" badge.
     */
    public static final class Badge extends JComponent {
        private static final long serialVersionUID = 1L;
        private final String text;
        private final Color background;
        private final Color foreground;

        /**
         * Name: Badge Constructor
         * Purpose: Creates a badge.
         *
         * @param text badge text
         * @param background fill colour
         * @param foreground text colour
         */
        public Badge(String text, Color background, Color foreground) {
            this.text = text;
            this.background = background;
            this.foreground = foreground;
            setFont(UITheme.font(Font.BOLD, 12));
            FontMetrics fm = getFontMetrics(getFont());
            setPreferredSize(new Dimension(fm.stringWidth(text) + 26, 26));
            setSize(getPreferredSize());
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setColor(background);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
            g2.setColor(foreground);
            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(text, (getWidth() - fm.stringWidth(text)) / 2,
                    (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }
}
