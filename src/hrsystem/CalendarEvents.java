package hrsystem;

import hrsystem.UserAccount.Permission;
import java.awt.Color;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Name: CalendarEvents
 * Purpose: Business-domain class that collects the dates a user may see:
 * public holidays, leave, meetings, events, training, work anniversaries,
 * birthdays of people who share them, document expiry and pay dates. The
 * dates come from the real records and are never stored twice.
 *
 * @author Hussain Alaskari
 * @version 6.0
 */
final class CalendarEvents {

    /** Categories with their colours. */
    static final Map<String, Color[]> CATEGORIES = new LinkedHashMap<>();

    static {
        CATEGORIES.put("Public holiday", Badges.RED);
        CATEGORIES.put("Leave", Badges.PURPLE);
        CATEGORIES.put("Meeting or event", Badges.BLUE);
        CATEGORIES.put("Training", Badges.TEAL);
        CATEGORIES.put("Anniversary", Badges.GREEN);
        CATEGORIES.put("Birthday", Badges.GREEN);
        CATEGORIES.put("Document expiry", Badges.AMBER);
        CATEGORIES.put("Payroll", Badges.GREY);
    }

    /** One date in the calendar. */
    static final class Entry {
        final LocalDate date;
        final String category;
        final String title;
        final String detail;
        final String page;

        Entry(LocalDate date, String category, String title, String detail, String page) {
            this.date = date;
            this.category = category;
            this.title = title;
            this.detail = detail;
            this.page = page;
        }
    }

    private final HrSystem system;

    /**
     * Name: CalendarEvents Constructor
     *
     * @param system the HR system
     */
    CalendarEvents(HrSystem system) {
        this.system = system;
    }

    /**
     * Name: between
     * Purpose: Returns all entries of a period that the user may see.
     *
     * @param from first day
     * @param to last day
     * @return the entries, sorted by date
     */
    List<Entry> between(LocalDate from, LocalDate to) {
        List<Entry> list = new ArrayList<>();
        UserAccount me = system.getCurrentUser();
        int own = me == null ? 0 : me.getEmployeeId();
        for (PublicHoliday h : system.getPolicy().getHolidays()) {
            add(list, from, to, h.getDate(), "Public holiday", h.getName(), h.isConfirmed() ? "Public holiday"
                    : "Expected date, to be confirmed", "policies");
        }
        boolean team = system.can(Permission.APPROVE_LEAVE) || system.can(Permission.MANAGE_LEAVE);
        for (LeaveRequest r : system.getLeaveRequests()) {
            boolean mine = r.getEmployeeId() == own;
            boolean waiting = r.getStatus() == HrTypes.ApprovalStatus.PENDING;
            if (!waiting && r.getStatus() != HrTypes.ApprovalStatus.APPROVED
                    || !mine && !(team && system.isInScope(r.getEmployeeId()))) {
                continue;
            }
            LocalDate d = r.getStartDate().isBefore(from) ? from : r.getStartDate();
            for (; !d.isAfter(r.getEndDate()) && !d.isAfter(to); d = d.plusDays(1)) {
                // colleagues see who is away; the reason stays on the leave page
                add(list, from, to, d, "Leave", mine ? "My leave" : name(r.getEmployeeId()), waiting
                        ? "Waiting for approval" : "Approved leave", "leave");
            }
        }
        for (Workspace.Announcement a : new WorkspaceManager(system).getAnnouncements()) {
            add(list, from, to, a.eventDate, a.type == Workspace.NewsType.TRAINING ? "Training" : "Meeting or event",
                    (a.eventTime == null ? "" : a.eventTime + " ") + a.title, a.type.toString(), "news");
        }
        for (Employee e : system.getEmployees()) {
            LocalDate hired = e.getProfile().getHireDate();
            if (!e.getStatus().isEmployed()) {
                continue;
            }
            for (int year = from.getYear(); hired != null && year <= to.getYear(); year++) {
                int years = year - hired.getYear();
                // the whole company sees round years; everyone sees the own one
                if (years == 1 || years > 0 && (years % 5 == 0 || e.getEmployeeId() == own)) {
                    add(list, from, to, hired.withYear(year), "Anniversary", e.getFullName() + ": " + years
                            + (years == 1 ? " year" : " years"), "Work anniversary", "recognition");
                }
            }
            if (e.getEmployeeId() == own || system.can(Permission.MANAGE_RECORDS) && system.isInScope(e.getEmployeeId())) {
                for (HrRecords.EmployeeDocument d : e.getProfile().getDocuments()) {
                    add(list, from, to, d.getExpiryDate(), "Document expiry", (e.getEmployeeId() == own ? "My "
                            : e.getFullName() + ": ") + d.getType().getLabel(), "Document expires",
                            e.getEmployeeId() == own ? "profile" : "documents");
                }
            }
        }
        list.addAll(birthdays(from, to));
        for (PayrollRun run : system.getPayrollRuns()) {
            if (system.can(Permission.MANAGE_PAYROLL) || system.can(Permission.APPROVE_PAYROLL)) {
                add(list, from, to, run.getWpsDueDate(), "Payroll", "WPS due for " + run.getMonth(),
                        run.getStatus().getLabel(), "payroll");
            } else if (run.findPayslip(own) != null) {
                add(list, from, to, run.getPaidDate(), "Payroll", "Salary paid for " + run.getMonth(), "Payslip available",
                        "payroll");
            }
        }
        list.sort(Comparator.comparing((Entry e) -> e.date).thenComparing(e -> new ArrayList<>(CATEGORIES.keySet()).indexOf(e.category)));
        return list;
    }

    /**
     * Name: birthdays
     * Purpose: Returns birthdays of people who share them with everyone.
     * The age is never shown.
     *
     * @param from first day
     * @param to last day
     * @return the entries
     */
    List<Entry> birthdays(LocalDate from, LocalDate to) {
        List<Entry> list = new ArrayList<>();
        WorkspaceManager w = new WorkspaceManager(system);
        for (UserAccount u : system.getUsers()) {
            Employee e = system.findEmployee(u.getEmployeeId());
            if (e == null || !e.getStatus().isEmployed() || e.getProfile().getDateOfBirth() == null
                    || !w.maySee(u, UserProfile.Part.BIRTHDAY)) {
                continue;
            }
            for (int year = from.getYear(); year <= to.getYear(); year++) {
                add(list, from, to, e.getProfile().getDateOfBirth().withYear(year), "Birthday", e.getFullName(),
                        "Birthday", "people");
            }
        }
        list.sort(Comparator.comparing(e -> e.date));
        return list;
    }

    /**
     * Name: awayTogether
     * Purpose: Counts colleagues of the same department who have approved
     * leave on at least one day of a request.
     *
     * @param system the HR system
     * @param r the request
     * @return number of colleagues
     */
    static int awayTogether(HrSystem system, LeaveRequest r) {
        Employee e = system.findEmployee(r.getEmployeeId());
        Department d = e == null ? null : system.getDepartmentOf(e);
        java.util.Set<Integer> away = new java.util.HashSet<>();
        for (LeaveRequest other : system.getLeaveRequests()) {
            if (d != null && other.getEmployeeId() != r.getEmployeeId()
                    && other.getStatus() == HrTypes.ApprovalStatus.APPROVED
                    && !other.getEndDate().isBefore(r.getStartDate()) && !other.getStartDate().isAfter(r.getEndDate())) {
                Employee o = system.findEmployee(other.getEmployeeId());
                if (o != null && d.hasEmployee(o)) {
                    away.add(other.getEmployeeId());
                }
            }
        }
        return away.size();
    }

    private String name(int id) {
        Employee e = system.findEmployee(id);
        return e == null ? "EMP-" + id : e.getFullName();
    }

    private static void add(List<Entry> list, LocalDate from, LocalDate to, LocalDate date, String category,
            String title, String detail, String page) {
        if (date != null && !date.isBefore(from) && !date.isAfter(to)) {
            list.add(new Entry(date, category, title, detail, page));
        }
    }
}
