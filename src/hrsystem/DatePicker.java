package hrsystem;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

/**
 * Name: DatePicker
 * Purpose: GUI class - a date field with a calendar pop-up, used for
 * date of birth, join date, leave dates and every other date in the
 * system. The user can type dd/mm/yyyy or pick a day from the
 * calendar. Days outside the allowed range (for example future dates
 * for a date of birth) are disabled. Built with plain Swing, so no
 * extra library is needed.
 *
 * @author Hussain Alaskari
 * @version 3.1
 */
public class DatePicker extends JPanel {

    private static final long serialVersionUID = 1L;

    private final JTextField field = new JTextField();
    private final JButton button = new JButton(new CalendarIcon());
    private final JPopupMenu popup = new JPopupMenu();
    private final JComboBox<String> monthCombo = new JComboBox<>();
    private final JComboBox<Integer> yearCombo = new JComboBox<>();
    private final JPanel days = new JPanel(new GridLayout(0, 7, 2, 2));
    private LocalDate min;
    private LocalDate max;
    private boolean updating;

    /**
     * Name: DatePicker Constructor
     * Purpose: Creates the picker.
     *
     * @param value initial date, or null for empty
     */
    public DatePicker(LocalDate value) {
        super(new BorderLayout(6, 0));
        setOpaque(false);
        UITheme.styleTextField(field, "dd/mm/yyyy", null);
        field.setPreferredSize(new Dimension(170, 44));
        setDate(value);
        UITheme.styleButton(button, UITheme.ButtonStyle.SECONDARY);
        button.setPreferredSize(new Dimension(48, 44));
        button.setToolTipText("Choose a date from the calendar");
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.addActionListener(e -> openCalendar());
        add(field, BorderLayout.CENTER);
        add(button, BorderLayout.EAST);
        buildPopup();
    }

    /**
     * Name: setRange
     * Purpose: Limits the dates that can be picked.
     *
     * @param earliest earliest allowed date, or null
     * @param latest latest allowed date, or null
     * @return this picker
     */
    public DatePicker setRange(LocalDate earliest, LocalDate latest) {
        this.min = earliest;
        this.max = latest;
        return this;
    }

    /** @return the text field (FormDialog reads its text) */
    public JTextField getField() {
        return field;
    }

    /**
     * Name: getDate
     * Purpose: Reads the date typed or picked.
     *
     * @return the date, or null when empty
     * @throws IllegalArgumentException if the text is not a valid date
     */
    public LocalDate getDate() {
        String t = field.getText().trim();
        return t.isEmpty() ? null : HrDates.parse(t);
    }

    /**
     * Name: setDate
     * Purpose: Shows a date in the field.
     *
     * @param date the date, or null to clear
     */
    public final void setDate(LocalDate date) {
        field.setText(date == null ? "" : HrDates.formatInput(date));
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        field.setEnabled(enabled);
        button.setEnabled(enabled);
    }

    private void buildPopup() {
        for (java.time.Month m : java.time.Month.values()) {
            monthCombo.addItem(m.getDisplayName(TextStyle.FULL, Locale.ENGLISH));
        }
        monthCombo.setFont(UITheme.font(Font.PLAIN, 13));
        yearCombo.setFont(UITheme.font(Font.PLAIN, 13));
        monthCombo.setMaximumRowCount(12);
        yearCombo.setMaximumRowCount(15);
        JButton prev = navButton("\u2039", -1);
        JButton next = navButton("\u203A", 1);
        JPanel header = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 0));
        header.setOpaque(false);
        header.add(prev);
        header.add(monthCombo);
        header.add(yearCombo);
        header.add(next);
        monthCombo.addActionListener(e -> {
            if (!updating) {
                showMonth(selectedMonth());
            }
        });
        yearCombo.addActionListener(e -> {
            if (!updating) {
                showMonth(selectedMonth());
            }
        });
        days.setOpaque(false);

        JButton today = UITheme.button("Today", UITheme.ButtonStyle.SECONDARY);
        today.addActionListener(e -> pick(HrDates.today()));
        JButton clear = UITheme.button("Clear", UITheme.ButtonStyle.SECONDARY);
        clear.addActionListener(e -> {
            field.setText("");
            popup.setVisible(false);
        });
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        footer.setOpaque(false);
        footer.add(clear);
        footer.add(today);

        JPanel body = new JPanel(new BorderLayout(0, 8));
        body.setBackground(UITheme.SURFACE);
        body.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        body.add(header, BorderLayout.NORTH);
        body.add(days, BorderLayout.CENTER);
        body.add(footer, BorderLayout.SOUTH);
        popup.setBorder(BorderFactory.createLineBorder(UITheme.INPUT_BORDER));
        popup.add(body);
    }

    private JButton navButton(String text, int delta) {
        JButton b = UITheme.button(text, UITheme.ButtonStyle.SECONDARY);
        b.setBorder(BorderFactory.createEmptyBorder(2, 2, 2, 2));
        b.setPreferredSize(new Dimension(44, 40));
        b.setToolTipText(delta < 0 ? "Previous month" : "Next month");
        b.addActionListener(e -> showMonth(selectedMonth().plusMonths(delta)));
        return b;
    }

    private YearMonth selectedMonth() {
        Integer year = (Integer) yearCombo.getSelectedItem();
        return YearMonth.of(year == null ? HrDates.today().getYear() : year, monthCombo.getSelectedIndex() + 1);
    }

    /**
     * Name: openCalendar
     * Purpose: Shows the calendar under the field, opened at the date
     * already entered (or today / the nearest allowed date).
     */
    private void openCalendar() {
        LocalDate start;
        try {
            start = getDate();
        } catch (IllegalArgumentException e) {
            start = null;
        }
        if (start == null) {
            start = HrDates.today();
            if (max != null && start.isAfter(max)) {
                start = max;
            }
            if (min != null && start.isBefore(min)) {
                start = min;
            }
        }
        showMonth(YearMonth.from(start));
        popup.show(this, 0, getHeight() + 2);
    }

    private void showMonth(YearMonth month) {
        updating = true;
        int from = (min == null ? HrDates.today().getYear() - 100 : min.getYear());
        int to = (max == null ? HrDates.today().getYear() + 10 : max.getYear());
        from = Math.min(from, month.getYear());
        to = Math.max(to, month.getYear());
        yearCombo.removeAllItems();
        for (int y = to; y >= from; y--) {
            yearCombo.addItem(y);
        }
        yearCombo.setSelectedItem(month.getYear());
        monthCombo.setSelectedIndex(month.getMonthValue() - 1);
        updating = false;

        days.removeAll();
        for (int i = 0; i < 7; i++) {
            DayOfWeek d = DayOfWeek.SATURDAY.plus(i);
            JLabel l = new JLabel(d.getDisplayName(TextStyle.SHORT, Locale.ENGLISH), SwingConstants.CENTER);
            l.setFont(UITheme.font(Font.BOLD, 12));
            l.setForeground(d == DayOfWeek.FRIDAY || d == DayOfWeek.SATURDAY ? UITheme.DANGER
                    : UITheme.TEXT_MUTED);
            days.add(l);
        }
        LocalDate first = month.atDay(1);
        int blanks = (first.getDayOfWeek().getValue() - DayOfWeek.SATURDAY.getValue() + 7) % 7;
        for (int i = 0; i < blanks; i++) {
            days.add(new JLabel());
        }
        LocalDate selected;
        try {
            selected = getDate();
        } catch (IllegalArgumentException e) {
            selected = null;
        }
        for (int d = 1; d <= month.lengthOfMonth(); d++) {
            LocalDate date = month.atDay(d);
            JButton b = new JButton(String.valueOf(d));
            b.setFont(UITheme.font(date.equals(HrDates.today()) ? Font.BOLD : Font.PLAIN, 13));
            b.setFocusPainted(false);
            b.setBorder(BorderFactory.createEmptyBorder(6, 0, 6, 0));
            b.setPreferredSize(new Dimension(44, 40));
            boolean allowed = (min == null || !date.isBefore(min)) && (max == null || !date.isAfter(max));
            b.setEnabled(allowed);
            boolean isSelected = date.equals(selected);
            b.setOpaque(true);
            b.setContentAreaFilled(true);
            b.setBackground(isSelected ? UITheme.PRIMARY : date.equals(HrDates.today())
                    ? UITheme.PRIMARY_SOFT : UITheme.SURFACE);
            b.setForeground(isSelected ? UITheme.ON_PRIMARY : UITheme.TEXT);
            if (allowed) {
                b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                b.addActionListener(e -> pick(date));
            }
            days.add(b);
        }
        days.revalidate();
        days.repaint();
        popup.pack();
    }

    private void pick(LocalDate date) {
        if ((min != null && date.isBefore(min)) || (max != null && date.isAfter(max))) {
            return;
        }
        setDate(date);
        popup.setVisible(false);
        field.requestFocusInWindow();
    }

    /**
     * Name: getCalendarPanel
     * Purpose: Opens the calendar for a month without showing it on
     * screen (used to take report screenshots).
     *
     * @param month the month to show
     * @return the calendar component
     */
    public Component getCalendarPanel(YearMonth month) {
        showMonth(month);
        return popup.getComponent(0);
    }

    /** Small calendar icon drawn with Java 2D. */
    private static final class CalendarIcon implements Icon {
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(c.isEnabled() ? UITheme.PRIMARY : UITheme.TEXT_MUTED);
            g2.setStroke(new BasicStroke(1.6f));
            g2.drawRoundRect(x + 1, y + 3, 16, 14, 4, 4);
            g2.drawLine(x + 1, y + 7, x + 17, y + 7);
            g2.drawLine(x + 5, y + 1, x + 5, y + 4);
            g2.drawLine(x + 13, y + 1, x + 13, y + 4);
            for (int r = 0; r < 2; r++) {
                for (int col = 0; col < 3; col++) {
                    g2.fillRect(x + 4 + col * 4, y + 10 + r * 3, 2, 2);
                }
            }
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return 19;
        }

        @Override
        public int getIconHeight() {
            return 19;
        }
    }
}
