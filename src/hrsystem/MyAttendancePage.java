package hrsystem;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;

/**
 * Name: MyAttendancePage
 * Purpose: GUI class - the signed-in employee's own attendance by month.
 * It is read-only: a correction goes through HR.
 *
 * @author Hussain Alaskari
 * @version 6.0
 */
public class MyAttendancePage extends PagePanel {

    private static final long serialVersionUID = 1L;

    private YearMonth month = YearMonth.from(HrDates.today());
    private final DataTable<AttendanceRecord> table = table();
    private final StatCard present = new StatCard("Present", SidebarIcon.CHECK, UITheme.SUCCESS, null);
    private final StatCard absent = new StatCard("Absent", SidebarIcon.ALERT, UITheme.DANGER, null);
    private final StatCard late = new StatCard("Late", SidebarIcon.CLOCK, new java.awt.Color(217, 119, 6), null);
    private final StatCard overtime = new StatCard("Overtime", SidebarIcon.PLUS, new java.awt.Color(13, 148, 136), null);

    /**
     * Name: MyAttendancePage Constructor
     * Purpose: Builds the page.
     *
     * @param navigator page navigator
     */
    public MyAttendancePage(PageNavigator navigator) {
        super(navigator, "My Attendance");
        JButton before = UITheme.button("Earlier month", UITheme.ButtonStyle.SECONDARY);
        before.addActionListener(e -> move(-1));
        addAction(before);
        JButton next = UITheme.button("Later month", UITheme.ButtonStyle.SECONDARY);
        next.addActionListener(e -> move(1));
        addAction(next);
        JButton wrong = UITheme.button("Something Is Wrong", UITheme.ButtonStyle.PRIMARY);
        wrong.addActionListener(e -> getNavigator().navigate("feedback"));
        wrong.setToolTipText("Send a message to HR about your attendance");
        addAction(wrong);
        JPanel top = new JPanel(new GridLayout(1, 4, 16, 0));
        top.setOpaque(false);
        top.setBorder(BorderFactory.createEmptyBorder(0, 0, 16, 0));
        top.add(present);
        top.add(absent);
        top.add(late);
        top.add(overtime);
        getContent().add(top, BorderLayout.NORTH);
        getContent().add(table, BorderLayout.CENTER);
    }

    /** Builds a read-only attendance table, also used on the profile page. */
    static DataTable<AttendanceRecord> table() {
        DataTable<AttendanceRecord> t = new DataTable<>(46, null);
        t.setNoun("days");
        t.textColumn("Date", 170, r -> HrDates.format(r.getDate()), null, null);
        t.column("Status", 170, (s, i, r) -> StyledTable.badgeCell(s, i, Badges.attendance(r.getStatus())), null,
                r -> r.getStatus().getLabel());
        t.textColumn("In", 110, r -> r.getCheckIn() == null ? "-" : r.getCheckIn().toString(), null, null);
        t.textColumn("Out", 110, r -> r.getCheckOut() == null ? "-" : r.getCheckOut().toString(), null, null);
        t.textColumn("Note", 420, r -> r.getNote() == null || r.getNote().isEmpty() ? "-" : r.getNote(), null, null);
        return t;
    }

    private void move(int step) {
        YearMonth to = month.plusMonths(step);
        if (!to.isAfter(YearMonth.from(HrDates.today()))) {
            month = to;
            refresh();
        }
    }

    @Override
    public void refresh() {
        UserAccount me = getSystem().getCurrentUser();
        if (me == null || getSystem().findEmployee(me.getEmployeeId()) == null) {
            return;
        }
        AttendanceManager a = new AttendanceManager(getSystem());
        AttendanceManager.MonthSummary s = a.summarise(me.getEmployeeId(), month);
        present.setValue(s.getPresent() + " days", s.getAttendanceRate() + "% attendance", null);
        absent.setValue(String.valueOf(s.getAbsent()), s.getExcused() + " excused", null);
        late.setValue(s.getLateDays() + " days", s.getLateMinutes() + " minutes", null);
        overtime.setValue(LegalRule.format(s.getOvertimeDayHours() + s.getOvertimeNightHours()) + " h",
                "day and night together", null);
        List<AttendanceRecord> rows = new ArrayList<>(a.recordsFor(me.getEmployeeId(), month));
        rows.sort(java.util.Comparator.comparing(AttendanceRecord::getDate).reversed());
        table.setRows(rows);
        setTitle("My Attendance  •  " + month.getMonth().toString().charAt(0)
                + month.getMonth().toString().substring(1).toLowerCase(java.util.Locale.ROOT) + " " + month.getYear());
    }
}
