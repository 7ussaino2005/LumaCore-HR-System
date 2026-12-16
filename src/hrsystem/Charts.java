package hrsystem;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Arc2D;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import javax.swing.JComponent;

/**
 * Name: Charts
 * Purpose: GUI class with lightweight chart components drawn with Java2D
 * (no external libraries): horizontal bar chart, donut chart and column
 * chart. Every chart shows a tooltip with the exact value and can report
 * clicks so dashboard charts open the matching records.
 *
 * @author Hussain Alaskari
 * @version 3.0
 */
public final class Charts {

    private Charts() {
    }

    /**
     * Name: Item
     * Purpose: One value in a chart.
     */
    public static final class Item {
        final String label;
        final double value;
        final Color color;
        final String tooltip;

        /**
         * Name: Item Constructor
         * Purpose: Creates a chart value.
         *
         * @param label label
         * @param value value
         * @param color colour
         * @param tooltip tooltip text
         */
        public Item(String label, double value, Color color, String tooltip) {
            this.label = label;
            this.value = value;
            this.color = color;
            this.tooltip = tooltip;
        }
    }

    /** Base class with shared painting set-up and click handling. */
    abstract static class Base extends JComponent {
        private static final long serialVersionUID = 1L;
        protected final List<Item> items = new ArrayList<>();
        protected IntConsumer clickHandler;
        protected int hover = -1;

        Base() {
            setFont(UITheme.font(Font.PLAIN, 12));
            MouseAdapter m = new MouseAdapter() {
                @Override
                public void mouseMoved(MouseEvent e) {
                    int i = indexAt(e.getX(), e.getY());
                    if (i != hover) {
                        hover = i;
                        setToolTipText(i >= 0 ? items.get(i).tooltip : null);
                        setCursor(Cursor.getPredefinedCursor(i >= 0 && clickHandler != null
                                ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
                        repaint();
                    }
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hover = -1;
                    repaint();
                }
            };
            EasyClick.on(this, e -> {
                int i = indexAt(e.getX(), e.getY());
                if (i >= 0 && clickHandler != null) {
                    clickHandler.accept(i);
                }
            });
            addMouseListener(m);
            addMouseMotionListener(m);
        }

        /**
         * Name: setItems
         * Purpose: Replaces the values.
         *
         * @param list the values
         */
        public void setItems(List<Item> list) {
            items.clear();
            items.addAll(list);
            repaint();
        }

        /**
         * Name: onClick
         * Purpose: Sets the handler that receives the clicked index.
         *
         * @param handler the handler
         */
        public void onClick(IntConsumer handler) {
            this.clickHandler = handler;
        }

        abstract int indexAt(int x, int y);

        static Graphics2D smooth(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            return g2;
        }

        static String shorten(String text, FontMetrics fm, int width) {
            if (fm.stringWidth(text) <= width) {
                return text;
            }
            String t = text;
            while (t.length() > 1 && fm.stringWidth(t + "...") > width) {
                t = t.substring(0, t.length() - 1);
            }
            return t + "...";
        }
    }

    /**
     * Name: BarChart
     * Purpose: Horizontal bars with labels and values.
     */
    public static final class BarChart extends Base {
        private static final long serialVersionUID = 1L;
        private static final int ROW = 30;
        private final int labelWidth;
        private boolean money;

        /**
         * Name: BarChart Constructor
         * Purpose: Creates a bar chart.
         *
         * @param labelWidth width reserved for labels
         */
        public BarChart(int labelWidth) {
            this.labelWidth = labelWidth;
        }

        /**
         * Name: setMoney
         * Purpose: Shows the values as thousands of dinars, e.g. "BD 298k".
         *
         * @param money true for amounts of money
         */
        public void setMoney(boolean money) {
            this.money = money;
            repaint();
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(360, Math.max(60, items.size() * ROW + 8));
        }

        @Override
        int indexAt(int x, int y) {
            int i = (y - 4) / ROW;
            return i >= 0 && i < items.size() ? i : -1;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g);
            double max = 0;
            for (Item it : items) {
                max = Math.max(max, it.value);
            }
            FontMetrics fm = g2.getFontMetrics(getFont());
            int valueWidth = 70;
            int barArea = Math.max(20, getWidth() - labelWidth - valueWidth - 10);
            for (int i = 0; i < items.size(); i++) {
                Item it = items.get(i);
                int y = 4 + i * ROW;
                g2.setColor(i == hover ? UITheme.TEXT : UITheme.TEXT);
                g2.setFont(getFont());
                g2.drawString(shorten(Lang.tr(it.label), fm, labelWidth - 12), 0, y + 18);
                g2.setColor(UITheme.NEUTRAL_SOFT);
                g2.fillRoundRect(labelWidth, y + 6, barArea, 16, 8, 8);
                int w = max <= 0 ? 0 : (int) Math.round(barArea * it.value / max);
                g2.setColor(i == hover ? it.color.darker() : it.color);
                g2.fillRoundRect(labelWidth, y + 6, Math.max(w, it.value > 0 ? 6 : 0), 16, 8, 8);
                g2.setColor(UITheme.TEXT);
                g2.setFont(UITheme.font(Font.BOLD, 12));
                g2.drawString(money ? String.format("BD %,.0fk", it.value / 1000) : LegalRule.format(it.value), labelWidth + barArea + 10, y + 18);
            }
            g2.dispose();
        }
    }

    /**
     * Name: DonutChart
     * Purpose: Donut chart with a centre caption and a legend.
     */
    public static final class DonutChart extends Base {
        private static final long serialVersionUID = 1L;
        private String centreValue = "";
        private String centreLabel = "";

        /**
         * Name: setCentre
         * Purpose: Sets the text in the middle of the donut.
         *
         * @param value large text
         * @param label small text
         */
        public void setCentre(String value, String label) {
            this.centreValue = value;
            this.centreLabel = label;
            repaint();
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(320, 170);
        }

        private int diameter() {
            // leave at least 200 px for the legend so names are not cut off
            return Math.max(92, Math.min(Math.min(getHeight() - 10, 160), getWidth() - 205));
        }

        @Override
        int indexAt(int x, int y) {
            int s = diameter();
            int cx = 5 + s / 2;
            int cy = 5 + s / 2;
            double dx = x - cx;
            double dy = y - cy;
            double r = Math.sqrt(dx * dx + dy * dy);
            if (r <= s / 2.0 && r >= s / 2.0 - 26) {
                double angle = Math.toDegrees(Math.atan2(-dy, dx));
                double start = 90;
                double total = total();
                for (int i = 0; i < items.size(); i++) {
                    double extent = total <= 0 ? 0 : 360.0 * items.get(i).value / total;
                    double a = ((start - angle) % 360 + 360) % 360;
                    if (a <= extent) {
                        return i;
                    }
                    start -= extent;
                }
            }
            int legendX = s + 26;
            if (x >= legendX) {
                int i = (y - 14) / 26;
                return i >= 0 && i < items.size() ? i : -1;
            }
            return -1;
        }

        private double total() {
            double t = 0;
            for (Item it : items) {
                t += it.value;
            }
            return t;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g);
            int s = diameter();
            double total = total();
            double start = 90;
            g2.setStroke(new BasicStroke(1f));
            if (total <= 0) {
                g2.setColor(UITheme.BORDER);
                g2.fillOval(5, 5, s, s);
            }
            for (int i = 0; i < items.size(); i++) {
                Item it = items.get(i);
                double extent = total <= 0 ? 0 : 360.0 * it.value / total;
                g2.setColor(i == hover ? it.color.darker() : it.color);
                g2.fill(new Arc2D.Double(5, 5, s, s, start, -extent, Arc2D.PIE));
                start -= extent;
            }
            g2.setColor(UITheme.SURFACE);
            int ring = Math.max(16, s / 6);
            g2.fillOval(5 + ring, 5 + ring, s - 2 * ring, s - 2 * ring);
            g2.setColor(UITheme.TEXT);
            g2.setFont(UITheme.font(Font.BOLD, s >= 150 ? 20 : 16));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(centreValue, 5 + (s - fm.stringWidth(centreValue)) / 2, 5 + s / 2 + 4);
            g2.setFont(UITheme.font(Font.PLAIN, s >= 150 ? 11 : 10));
            fm = g2.getFontMetrics();
            g2.setColor(UITheme.TEXT_MUTED);
            g2.drawString(Lang.tr(centreLabel), 5 + (s - fm.stringWidth(Lang.tr(centreLabel))) / 2, 5 + s / 2 + 20);
            int lx = s + 26;
            boolean narrow = getWidth() - lx < 170; // no room for the percentage
            g2.setFont(getFont());
            fm = g2.getFontMetrics();
            for (int i = 0; i < items.size(); i++) {
                Item it = items.get(i);
                int y = 14 + i * 26;
                g2.setColor(it.color);
                g2.fillRoundRect(lx, y, 12, 12, 4, 4);
                g2.setColor(i == hover ? UITheme.TEXT : UITheme.TEXT);
                String pct = total <= 0 ? "0%" : Math.round(it.value * 100 / total) + "%";
                g2.drawString(shorten(Lang.tr(it.label), fm, getWidth() - lx - (narrow ? 58 : 90)), lx + 20, y + 11);
                g2.setFont(UITheme.font(Font.BOLD, 12));
                g2.drawString(LegalRule.format(it.value) + (narrow ? "" : "  " + pct),
                        getWidth() - (narrow ? 32 : 70), y + 11);
                g2.setFont(getFont());
            }
            g2.dispose();
        }
    }

    /**
     * Name: ColumnChart
     * Purpose: Vertical columns (e.g. monthly payroll trend).
     */
    public static final class ColumnChart extends Base {
        private static final long serialVersionUID = 1L;
        private boolean zoom;

        /**
         * Name: setZoom
         * Purpose: Starts the value axis just below the smallest bar, so
         * small differences between months are easy to see.
         *
         * @param zoom true to zoom
         */
        public void setZoom(boolean zoom) {
            this.zoom = zoom;
            repaint();
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(320, 170);
        }

        private int slot() {
            return items.isEmpty() ? 1 : Math.max(1, getWidth() / items.size());
        }

        @Override
        int indexAt(int x, int y) {
            int i = x / slot();
            return i >= 0 && i < items.size() ? i : -1;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g);
            double max = 0;
            double min = Double.MAX_VALUE;
            for (Item it : items) {
                max = Math.max(max, it.value);
                if (it.value > 0) {
                    min = Math.min(min, it.value);
                }
            }
            // zoomed scale: start the axis just below the smallest value so
            // small month-to-month differences are visible
            double base = 0;
            if (zoom && min < max && min != Double.MAX_VALUE) {
                base = Math.max(0, min - (max - min) * 0.6);
            }
            int slot = slot();
            int bottom = getHeight() - 22;
            int top = 18;
            g2.setColor(UITheme.BORDER);
            g2.drawLine(0, bottom, getWidth(), bottom);
            FontMetrics fm = g2.getFontMetrics(getFont());
            for (int i = 0; i < items.size(); i++) {
                Item it = items.get(i);
                int h = max <= 0 || it.value <= 0 ? 0
                        : (int) Math.round(12 + (bottom - top - 12) * (it.value - base) / (max - base));
                int w = Math.min(46, slot - 16);
                int x = i * slot + (slot - w) / 2;
                g2.setColor(i == hover ? it.color.darker() : it.color);
                g2.fillRoundRect(x, bottom - h, w, h, 8, 8);
                g2.fillRect(x, bottom - Math.min(h, 4), w, Math.min(h, 4));
                g2.setColor(UITheme.TEXT_MUTED);
                g2.setFont(getFont());
                String label = shorten(Lang.tr(it.label), fm, slot - 4);
                if (i == 0 && base > 0 && bottom - h > 40) {
                    g2.setFont(UITheme.font(Font.PLAIN, 10));
                    g2.drawString("axis from " + String.format("%,dk", Math.round(base / 1000)), 2, 10);
                    g2.setFont(getFont());
                }
                g2.drawString(label, i * slot + (slot - fm.stringWidth(label)) / 2, getHeight() - 5);
                if (it.value > 0) {
                    String v = it.value >= 1000 ? String.format("%,dk", Math.round(it.value / 1000)) : LegalRule.format(it.value);
                    g2.setColor(UITheme.TEXT);
                    g2.setFont(UITheme.font(Font.BOLD, 11));
                    g2.drawString(v, i * slot + (slot - g2.getFontMetrics().stringWidth(v)) / 2,
                            bottom - h - 5);
                }
            }
            g2.dispose();
        }
    }
}
