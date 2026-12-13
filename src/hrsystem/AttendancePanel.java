package hrsystem;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * Name: AttendancePanel
 * Purpose: GUI class for attendance: the daily register (status, times,
 * lateness, overtime and compliance flags per employee), recording and
 * bulk "mark present", the monthly summary with overtime and premium
 * hours, and Art. 107(4) absence warnings.
 *
 * @author Hussain Alaskari
 * @version 3.0
 */
public class AttendancePanel extends PagePanel {

    private static final long serialVersionUID = 1L;

    private final DataTable<Employee> day = new DataTable<>(58, "Search employees...");
    private final DataTable<Employee> month = new DataTable<>(58, "Search employees...");
    private final DataTable<Employee> absence = new DataTable<>(58, null);
    private final JLabel dateLabel = UITheme.label("", Font.BOLD, 16, UITheme.TEXT);
    private final JLabel dayInfo = UITheme.label("", Font.PLAIN, 13, UITheme.TEXT_MUTED);
    private final java.util.Map<Integer, AttendanceRecord> dayCache = new java.util.HashMap<>();
    private final java.util.Map<Integer, AttendanceManager.MonthSummary> monthCache = new java.util.HashMap<>();
    private LocalDate date = HrDates.today();
    private YearMonth selectedMonth = YearMonth.from(HrDates.today());

    /**
     * Name: AttendancePanel Constructor
     * Purpose: Builds the page.
     *
     * @param navigator page navigator
     */
    public AttendancePanel(PageNavigator navigator) {
        super(navigator, "Attendance");
        JButton markAll = actionButton("Mark Unrecorded Present", SidebarIcon.CHECK, UITheme.ButtonStyle.PRIMARY);
        markAll.setToolTipText("Record standard working hours for everyone with no record on this date");
        markAll.addActionListener(e -> markAllPresent());
        addAction(gate(markAll, UserAccount.Permission.MANAGE_ATTENDANCE));

        // Day register
        day.setNoun("employees").setSearch(e -> e.getFullName() + " " + e.getFormattedId() + " " + dept(e));
        day.column("Employee", 230, (t, r, e) -> StyledTable.textCell(t, r, null, e.getFullName(),
                e.getFormattedId() + "  •  " + dept(e), UITheme.TEXT),
                Comparator.comparing(Employee::getFullName), Employee::getFullName);
        day.column("Status", 170, (t, r, e) -> {
            AttendanceRecord rec = rec(e);
            LeaveRequest leave = new LeaveManager(getSystem()).getLeaveOn(e.getEmployeeId(), date);
            if (rec != null) {
                return StyledTable.badgeCell(t, r, Badges.attendance(rec.getStatus()));
            }
            if (leave != null) {
                return StyledTable.badgeCell(t, r, Badges.of(leave.getType().getLabel(), Badges.PURPLE));
            }
            return StyledTable.badgeCell(t, r, Badges.of(getSystem().getPolicy().isWorkingDay(date)
                    ? "Not recorded" : "Day off", Badges.GREY));
        }, null, e -> statusText(e));
        day.textColumn("Check-in / out", 130, e -> {
            AttendanceRecord rec = rec(e);
            return rec == null || rec.getCheckIn() == null ? "-" : rec.getCheckIn() + " - " + rec.getCheckOut();
        }, e -> {
            AttendanceRecord rec = rec(e);
            return rec == null || rec.getCheckIn() == null ? null
                    : LegalRule.format(att().analyse(rec).getWorkedHours()) + " h worked";
        }, null);
        day.column("Late / Early", 130, (t, r, e) -> {
            AttendanceRecord rec = rec(e);
            if (rec == null) {
                return StyledTable.textCell(t, r, null, "-", null, UITheme.TEXT_MUTED);
            }
            AttendanceManager.DayResult d = att().analyse(rec);
            if (d.getLateMinutes() == 0 && d.getEarlyMinutes() == 0) {
                return StyledTable.badgeCell(t, r, Badges.of("On time", Badges.GREEN));
            }
            List<StyledTable.Badge> b = new ArrayList<>();
            if (d.getLateMinutes() > 0) {
                b.add(Badges.of(d.getLateMinutes() + "m late", Badges.AMBER));
            }
            if (d.getEarlyMinutes() > 0) {
                b.add(Badges.of(d.getEarlyMinutes() + "m early", Badges.AMBER));
            }
            return StyledTable.badgeCell(t, r, b.toArray(new StyledTable.Badge[0]));
        }, null, null);
        day.textColumn("Overtime / Premium", 160, e -> {
            AttendanceRecord rec = rec(e);
            if (rec == null) {
                return "-";
            }
            AttendanceManager.DayResult d = att().analyse(rec);
            double premium = d.getRestDayHours() + d.getHolidayHours();
            if (premium > 0) {
                return LegalRule.format(premium) + " h at +150%";
            }
            double ot = d.getOvertimeDayHours() + d.getOvertimeNightHours();
            return ot > 0 ? LegalRule.format(ot) + " h OT" : "-";
        }, e -> {
            AttendanceRecord rec = rec(e);
            return rec == null || att().analyse(rec).getFlags().isEmpty() ? null : "Compliance flag";
        }, null);
        day.addFilter("All", Arrays.asList("Not recorded", "Present", "Absent", "Late", "Overtime"),
                (e, f) -> statusText(e).startsWith(f) || (f.equals("Late") && isLate(e))
                || (f.equals("Overtime") && hasOvertime(e)));
        day.onClick(this::record);
        gate(day.addFooterButton("Export CSV", SidebarIcon.FILE, () -> Exporter.exportCsv(this, getSystem(),
                "Attendance " + date, day.exportRows())), UserAccount.Permission.EXPORT);

        JPanel dayPage = new JPanel(new BorderLayout(0, 12));
        dayPage.setOpaque(false);
        JPanel nav = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        nav.setOpaque(false);
        JButton prev = UITheme.button("<  Previous", UITheme.ButtonStyle.OUTLINE);
        prev.addActionListener(e -> setDate(date.minusDays(1)));
        JButton next = UITheme.button("Next  >", UITheme.ButtonStyle.OUTLINE);
        next.addActionListener(e -> setDate(date.plusDays(1)));
        JButton today = UITheme.button("Today", UITheme.ButtonStyle.OUTLINE);
        today.addActionListener(e -> setDate(HrDates.today()));
        JButton pick = UITheme.button("Go to date...", UITheme.ButtonStyle.OUTLINE);
        pick.addActionListener(e -> pickDate());
        for (JButton b : new JButton[] {prev, today, next, pick}) {
            b.setPreferredSize(new Dimension(b.getPreferredSize().width + 10, 44));
            nav.add(b);
        }
        nav.add(dateLabel);
        nav.add(dayInfo);
        dayPage.add(nav, BorderLayout.NORTH);
        dayPage.add(day, BorderLayout.CENTER);

        // Month summary
        month.setNoun("employees").setSearch(e -> e.getFullName() + " " + dept(e));
        month.textColumn("Employee", 220, Employee::getFullName, this::dept, Comparator.comparing(Employee::getFullName));
        month.textColumn("Present / Absent", 140, e -> sum(e).getPresent() + " / " + sum(e).getAbsent(),
                e -> sum(e).getExcused() + " excused  •  " + sum(e).getAttendanceRate() + "%",
                Comparator.comparingInt(e -> sum(e).getAbsent()));
        month.textColumn("Late", 110, e -> sum(e).getLateDays() + " day(s)", e -> sum(e).getLateMinutes() + " min",
                Comparator.comparingLong(e -> sum(e).getLateMinutes()));
        month.textColumn("Overtime", 140, e -> LegalRule.format(sum(e).getOvertimeDayHours()
                + sum(e).getOvertimeNightHours()) + " h", e -> LegalRule.format(sum(e).getOvertimeNightHours())
                + " h night (Art. 54)", Comparator.comparingDouble(e -> sum(e).getOvertimeDayHours()
                + sum(e).getOvertimeNightHours()));
        month.textColumn("Rest day / Holiday", 150, e -> LegalRule.format(sum(e).getRestDayHours()) + " / "
                + LegalRule.format(sum(e).getHolidayHours()) + " h", e -> LegalRule.format(sum(e).getCompensatoryHours())
                + " h as day off", null);
        month.column("Flags", 160, (t, r, e) -> sum(e).getFlags().isEmpty()
                ? StyledTable.badgeCell(t, r, Badges.of("Compliant", Badges.GREEN))
                : StyledTable.badgeCell(t, r, Badges.of(sum(e).getFlags().size() + " flag(s)", Badges.RED)),
                Comparator.comparingInt(e -> sum(e).getFlags().size()), e -> String.join(" | ", sum(e).getFlags()));
        month.onClick(this::showMonth);
        gate(month.addFooterButton("Export CSV", SidebarIcon.FILE, () -> Exporter.exportCsv(this, getSystem(),
                "Attendance summary " + selectedMonth, month.exportRows())), UserAccount.Permission.EXPORT);
        JButton prevMonth = month.addFooterButton("Previous month", SidebarIcon.ARROW_LEFT, () -> {
            selectedMonth = selectedMonth.minusMonths(1);
            refresh();
        });
        prevMonth.setToolTipText("Show the previous month");
        month.addFooterButton("Current month", SidebarIcon.REFRESH, () -> {
            selectedMonth = YearMonth.from(HrDates.today());
            refresh();
        });

        // Absence warnings
        absence.setNoun("employees at an Art. 107(4) threshold");
        absence.textColumn("Employee", 240, Employee::getFullName, this::dept, null);
        absence.textColumn("Unexcused absences (year)", 200, e -> {
            int[] c = att().absenceCounts(e.getEmployeeId(), HrDates.today().getYear());
            return c[0] + " total, longest run " + c[1];
        }, null, null);
        absence.textColumn("Required action", 520, e -> att().absenceWarning(e.getEmployeeId(),
                HrDates.today().getYear()), null, null);
        absence.onClick(e -> getNavigator().showEmployeeProfile(e, "Attendance"));

        FlatTabs tabs = new FlatTabs();
        tabs.addTab("Daily Register", dayPage);
        tabs.addTab("Monthly Summary", month);
        tabs.addTab("Absence Warnings", absence);
        getContent().add(tabs, BorderLayout.CENTER);
    }

    private AttendanceManager att() {
        return new AttendanceManager(getSystem());
    }

    private AttendanceManager.MonthSummary sum(Employee e) {
        AttendanceManager.MonthSummary s = monthCache.get(e.getEmployeeId());
        if (s == null) {
            s = att().summarise(e.getEmployeeId(), selectedMonth);
            monthCache.put(e.getEmployeeId(), s);
        }
        return s;
    }

    private AttendanceRecord rec(Employee e) {
        return dayCache.get(e.getEmployeeId());
    }

    private void rebuildCaches() {
        dayCache.clear();
        monthCache.clear();
        for (AttendanceRecord r : getSystem().getAttendance()) {
            if (r.getDate().equals(date)) {
                dayCache.put(r.getEmployeeId(), r);
            }
        }
    }

    private String dept(Employee e) {
        Department d = getSystem().getDepartmentOf(e);
        return d == null ? "Unassigned" : d.getName();
    }

    private String statusText(Employee e) {
        AttendanceRecord rec = rec(e);
        return rec == null ? "Not recorded" : rec.getStatus().getLabel();
    }

    private boolean isLate(Employee e) {
        AttendanceRecord rec = rec(e);
        return rec != null && att().analyse(rec).getLateMinutes() > 0;
    }

    private boolean hasOvertime(Employee e) {
        AttendanceRecord rec = rec(e);
        if (rec == null) {
            return false;
        }
        AttendanceManager.DayResult d = att().analyse(rec);
        return d.getOvertimeDayHours() + d.getOvertimeNightHours() + d.getRestDayHours() + d.getHolidayHours() > 0;
    }

    private void setDate(LocalDate d) {
        if (d.isAfter(HrDates.today())) {
            AppDialog.showMessage(this, "Attendance", "Attendance cannot be recorded for future dates.",
                    AppDialog.Kind.INFO);
            return;
        }
        date = d;
        refresh();
    }

    private void pickDate() {
        FormDialog f = new FormDialog(this, "Go to Date", 420);
        f.date("d", "Date", date).onSave("Go", null, form -> {
            LocalDate d = form.getDate("d");
            if (d.isAfter(HrDates.today())) {
                throw new IllegalArgumentException("Choose today or a past date.");
            }
            date = d;
        });
        if (f.open()) {
            refresh();
        }
    }

    @Override
    public void refresh() {
        rebuildCaches();
        List<Employee> emps = new ArrayList<>();
        for (Employee e : getSystem().getEmployeesInScope()) {
            if (e.getStatus().isEmployed() || (e.getProfile().getSeparationDate() != null
                    && !e.getProfile().getSeparationDate().isBefore(date))) {
                emps.add(e);
            }
        }
        emps.sort(Comparator.comparing(Employee::getFullName));
        PolicySettings p = getSystem().getPolicy();
        dateLabel.setText("   " + date.getDayOfWeek().toString().charAt(0)
                + date.getDayOfWeek().toString().substring(1).toLowerCase() + ", " + HrDates.format(date));
        PublicHoliday h = p.findHoliday(date);
        boolean ramadan = p.isRamadan(date);
        dayInfo.setText(h != null ? "  Public holiday: " + h.getName() + " (work paid at +150%, Art. 64)"
                : p.isDayOff(date) ? "  Weekly rest day (work paid at +150% or a day off, Art. 57)"
                : "  Working day " + p.getWorkStart() + " - " + p.getWorkEnd()
                + (ramadan ? "  •  Ramadan: 6 h for Muslim workers (Art. 51(b))" : ""));
        day.setRows(emps);
        List<Employee> employed = new ArrayList<>();
        List<Employee> warned = new ArrayList<>();
        for (Employee e : emps) {
            if (e.getStatus().isEmployed()) {
                employed.add(e);
                if (att().absenceWarning(e.getEmployeeId(), HrDates.today().getYear()) != null) {
                    warned.add(e);
                }
            }
        }
        month.setRows(employed);
        absence.setRows(warned);
        setTitle("Attendance  •  " + selectedMonth.getMonth().toString().charAt(0)
                + selectedMonth.getMonth().toString().substring(1).toLowerCase() + " " + selectedMonth.getYear());
    }

    private void record(Employee e) {
        if (!can(UserAccount.Permission.MANAGE_ATTENDANCE)) {
            AppDialog.showError(this, "Attendance", "You do not have permission to record attendance.");
            return;
        }
        AttendanceRecord rec = rec(e);
        PolicySettings p = getSystem().getPolicy();
        FormDialog f = new FormDialog(this, "Attendance - " + e.getFullName() + " - " + HrDates.format(date), 560);
        f.combo("status", "Status", Arrays.asList(HrTypes.AttendanceStatus.values()),
                rec == null ? HrTypes.AttendanceStatus.PRESENT : rec.getStatus())
                .text("note", "Note", rec == null ? "" : rec.getNote(), "Optional")
                .time("in", "Check-in", rec == null ? p.getWorkStart() : rec.getCheckIn())
                .time("out", "Check-out", rec == null ? p.getWorkEnd() : rec.getCheckOut())
                .check("comp", "Worker chose a replacement day off instead of the 150% premium (Arts. 57(b), 64)",
                        rec != null && rec.isCompensatoryDayChosen())
                .note("Late arrival is counted after a " + p.intValue(PolicySettings.LATE_GRACE_MINUTES)
                        + "-minute grace period. A 30-minute break is deducted when the span exceeds 6 hours "
                        + "(Art. 52). Overtime is paid at +25% (day) or +50% (night) (Art. 54).")
                .onSave("Save", null, form -> {
                    List<String> warnings = att().record(e.getEmployeeId(), date, form.getChoice("status"),
                            form.getTime("in"), form.getTime("out"), form.getText("note"), form.isChecked("comp"));
                    if (!warnings.isEmpty()) {
                        AppDialog.showMessage(this, "Compliance Check", String.join("\n", warnings),
                                AppDialog.Kind.WARNING);
                    }
                });
        if (f.open()) {
            getNavigator().dataChanged();
        }
    }

    private void markAllPresent() {
        PolicySettings p = getSystem().getPolicy();
        if (!p.isWorkingDay(date)) {
            AppDialog.showError(this, "Mark Present", HrDates.format(date) + " is not a working day.");
            return;
        }
        List<Employee> todo = new ArrayList<>();
        LeaveManager lm = new LeaveManager(getSystem());
        for (Employee e : day.getVisibleRows()) {
            if (e.getStatus().isEmployed() && rec(e) == null && getSystem().isInScope(e.getEmployeeId())
                    && lm.getLeaveOn(e.getEmployeeId(), date) == null
                    && (e.getProfile().getHireDate() == null || !date.isBefore(e.getProfile().getHireDate()))) {
                todo.add(e);
            }
        }
        if (todo.isEmpty()) {
            AppDialog.showMessage(this, "Mark Present", "Everyone shown already has a record for this date.",
                    AppDialog.Kind.INFO);
            return;
        }
        FormDialog f = new FormDialog(this, "Mark Present", 560);
        f.note("Record " + todo.size() + " employee(s) as present on " + HrDates.format(date)
                + " with standard hours (" + p.getWorkStart() + " - " + p.getWorkEnd() + "). Bulk entries change "
                + "pay-relevant records, so a reason is required and is kept on each record and in the audit log.")
                .wideText("why", "Reason", "", "e.g. fingerprint machine down - presence confirmed by supervisors")
                .onSave("Mark Present", null, form -> {
                    String why = form.getText("why");
                    if (why.length() < 10) {
                        throw new IllegalArgumentException("Give a clear reason (at least 10 characters).");
                    }
                    for (Employee e : todo) {
                        LocalTime end = att().isRamadanHours(e, date) ? p.getWorkStart().plusHours(6) : p.getWorkEnd();
                        att().record(e.getEmployeeId(), date, HrTypes.AttendanceStatus.PRESENT, p.getWorkStart(), end,
                                "Bulk entry: " + why, false);
                    }
                    getSystem().audit("ATTENDANCE_BULK", HrDates.format(date), todo.size()
                            + " employee(s) marked present. Reason: " + why);
                });
        if (f.open()) {
            getNavigator().dataChanged();
        }
    }

    private void showMonth(Employee e) {
        AttendanceManager.MonthSummary s = sum(e);
        StringBuilder sb = new StringBuilder();
        sb.append(selectedMonth).append(": ").append(s.getPresent()).append(" present, ").append(s.getAbsent())
                .append(" absent, ").append(s.getExcused()).append(" excused of ").append(s.getScheduledDays())
                .append(" working days.\nLate: ").append(s.getLateDays()).append(" day(s), ").append(s.getLateMinutes())
                .append(" minutes. Early departure: ").append(s.getEarlyMinutes()).append(" minutes.\n")
                .append("Overtime: ").append(LegalRule.format(s.getOvertimeDayHours())).append(" h day, ")
                .append(LegalRule.format(s.getOvertimeNightHours())).append(" h night.\n");
        if (!s.getFlags().isEmpty()) {
            sb.append("\nCompliance flags:\n");
            for (String flag : s.getFlags()) {
                sb.append("  • ").append(flag).append("\n");
            }
        }
        if (AppDialog.confirm(this, "Attendance - " + e.getFullName(), sb.toString(), "Open Profile", false,
                null, null)) {
            getNavigator().showEmployeeProfile(e, "Attendance");
        }
    }
}
