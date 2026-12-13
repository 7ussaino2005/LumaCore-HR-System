package hrsystem;

import hrsystem.CalendarEvents.Entry;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * Name: CalendarPage
 * Purpose: GUI class - the company calendar by month, week or day. The
 * week starts on Sunday, as usual in Bahrain. Categories can be hidden.
 *
 * @author Hussain Alaskari
 * @version 6.0
 */
public class CalendarPage extends PagePanel {

    private static final long serialVersionUID = 1L;

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);

    private enum View { MONTH, WEEK, DAY }

    private View view = View.MONTH;
    private LocalDate date = HrDates.today();
    private final JLabel period = UITheme.label("", Font.BOLD, 17, UITheme.TEXT);
    private final CardPanel sheet = new CardPanel(new BorderLayout());
    private final List<JCheckBox> filters = new ArrayList<>();
    private final List<JButton> views = new ArrayList<>();

    /**
     * Name: CalendarPage Constructor
     * Purpose: Builds the page.
     *
     * @param navigator page navigator
     */
    public CalendarPage(PageNavigator navigator) {
        super(navigator, "Calendar");
        for (View v : View.values()) {
            String text = v.name().charAt(0) + v.name().substring(1).toLowerCase(Locale.ROOT);
            JButton b = UITheme.button(text, UITheme.ButtonStyle.SECONDARY);
            b.addActionListener(e -> show(v, date));
            views.add(b);
            addAction(b);
        }
        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        left.setOpaque(false);
        left.add(button("<", "Earlier", () -> move(-1)));
        left.add(button("Today", "Go to today", () -> show(view, HrDates.today())));
        left.add(button(">", "Later", () -> move(1)));
        left.add(period);
        bar.add(left, BorderLayout.WEST);
        JPanel legend = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        legend.setOpaque(false);
        for (Map.Entry<String, Color[]> c : CalendarEvents.CATEGORIES.entrySet()) {
            JCheckBox box = new JCheckBox(c.getKey(), true);
            UITheme.styleCheck(box);
            box.setFont(UITheme.font(Font.PLAIN, 12));
            box.addActionListener(e -> refresh());
            filters.add(box);
            legend.add(box);
        }
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(bar, BorderLayout.NORTH);
        top.add(legend, BorderLayout.SOUTH);
        getContent().add(top, BorderLayout.NORTH);
        sheet.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        getContent().add(sheet, BorderLayout.CENTER);
    }

    private static JButton button(String text, String tip, Runnable action) {
        JButton b = UITheme.button(text, UITheme.ButtonStyle.SECONDARY);
        b.setToolTipText(tip);
        b.getAccessibleContext().setAccessibleName(tip);
        b.setPreferredSize(new Dimension("Today".equals(text) ? 92 : 52, 44));
        b.addActionListener(e -> action.run());
        return b;
    }

    private void move(int step) {
        show(view, view == View.MONTH ? date.plusMonths(step) : view == View.WEEK ? date.plusWeeks(step)
                : date.plusDays(step));
    }

    private void show(View v, LocalDate day) {
        view = v;
        date = day;
        refresh();
    }

    private static LocalDate sunday(LocalDate d) {
        return d.minusDays(d.getDayOfWeek().getValue() % 7);
    }

    @Override
    public void refresh() {
        for (int i = 0; i < views.size(); i++) {
            UITheme.styleButton(views.get(i), View.values()[i] == view ? UITheme.ButtonStyle.PRIMARY
                    : UITheme.ButtonStyle.SECONDARY);
        }
        LocalDate from = view == View.DAY ? date : view == View.WEEK ? sunday(date) : sunday(date.withDayOfMonth(1));
        LocalDate last = date.withDayOfMonth(date.lengthOfMonth());
        LocalDate to = view == View.DAY ? date : view == View.WEEK ? from.plusDays(6) : sunday(last).plusDays(6);
        period.setText("   " + (view == View.MONTH ? date.format(MONTH) : view == View.DAY ? date.format(DAY)
                : HrDates.format(from) + " - " + HrDates.format(to)));
        List<Entry> list = new CalendarEvents(getSystem()).between(from, to);
        list.removeIf(e -> !isShown(e.category));
        sheet.removeAll();
        sheet.add(view == View.DAY ? list(list) : grid(from, to, list), BorderLayout.CENTER);
        sheet.revalidate();
        sheet.repaint();
    }

    private boolean isShown(String category) {
        for (JCheckBox b : filters) {
            if (b.getText().equals(category)) {
                return b.isSelected();
            }
        }
        return true;
    }

    private JComponent grid(LocalDate from, LocalDate to, List<Entry> list) {
        JPanel head = new JPanel(new GridLayout(1, 7, 4, 0));
        head.setOpaque(false);
        for (int i = 0; i < 7; i++) {
            DayOfWeek d = DayOfWeek.of(i == 0 ? 7 : i);
            JLabel l = UITheme.label(d.getDisplayName(TextStyle.SHORT, Locale.ENGLISH), Font.BOLD, 12, UITheme.TEXT_MUTED);
            l.setBorder(BorderFactory.createEmptyBorder(4, 8, 6, 0));
            head.add(l);
        }
        JPanel days = new JPanel(new GridLayout(0, 7, 4, 4));
        days.setOpaque(false);
        int max = view == View.WEEK ? 14 : 3;
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            days.add(cell(d, list, max));
        }
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.add(head, BorderLayout.NORTH);
        p.add(days, BorderLayout.CENTER);
        return p;
    }

    private JComponent cell(LocalDate d, List<Entry> list, int max) {
        JPanel c = new JPanel(new GridLayout(0, 1, 0, 2));
        boolean today = d.equals(HrDates.today());
        boolean other = view == View.MONTH && d.getMonthValue() != date.getMonthValue();
        c.setBackground(today ? UITheme.PRIMARY_SOFT : other ? UITheme.SURFACE : UITheme.SURFACE_MUTED);
        c.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(today ? UITheme.ACCENT
                : UITheme.BORDER), BorderFactory.createEmptyBorder(3, 6, 4, 6)));
        c.add(UITheme.label(String.valueOf(d.getDayOfMonth()), today ? Font.BOLD : Font.PLAIN, 12, other
                ? UITheme.PLACEHOLDER : UITheme.TEXT));
        List<Entry> day = new ArrayList<>();
        for (Entry e : list) {
            if (e.date.equals(d)) {
                day.add(e);
            }
        }
        StringBuilder tip = new StringBuilder("<html><b>" + d.format(DAY) + "</b>");
        for (int i = 0; i < day.size(); i++) {
            Entry e = day.get(i);
            if (i < 20) {
                tip.append("<br>").append(ModalDialog.escape(e.category + ": " + e.title));
            }
            if (i < (day.size() > max ? max - 1 : max)) {
                JLabel l = UITheme.label(e.title, Font.PLAIN, 11, CalendarEvents.CATEGORIES.get(e.category)[1]);
                l.setOpaque(true);
                l.setBackground(CalendarEvents.CATEGORIES.get(e.category)[0]);
                l.setBorder(BorderFactory.createEmptyBorder(1, 5, 1, 3));
                c.add(l);
            }
        }
        if (day.size() > max) {
            c.add(UITheme.label("+ " + (day.size() - max + 1) + " more", Font.BOLD, 11, UITheme.LINK));
        }
        for (int i = c.getComponentCount(); i < max + 1; i++) {
            c.add(new JLabel());
        }
        c.setToolTipText(tip + "</html>");
        c.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        EasyClick.highlight(c);
        EasyClick.on(c, e -> {
            show(View.DAY, d);
        });
        return c;
    }

    private JComponent list(List<Entry> list) {
        JPanel p = HomeDashboardPanel.vlist();
        p.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
        for (Entry e : list) {
            p.add(HomeDashboardPanel.listRow(Badges.of(e.category, CalendarEvents.CATEGORIES.get(e.category)), e.title,
                    e.detail, PageAccess.mayOpen(getSystem(), e.page) ? () -> getNavigator().navigate(e.page) : null));
        }
        if (list.isEmpty()) {
            p.add(UITheme.label("Nothing is planned on this day.", Font.PLAIN, 14, UITheme.TEXT_MUTED));
        }
        return scrollable(p);
    }
}
