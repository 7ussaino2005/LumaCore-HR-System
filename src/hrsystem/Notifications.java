package hrsystem;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Name: Notifications
 * Purpose: Business-domain class that collects everything the signed-in
 * user should know: work alerts, answers to own requests, news, payslips,
 * documents and account security. Nothing is stored twice: the list is
 * built from the real records, and only "read" and the switched-off
 * categories are saved in the user's preferences.
 *
 * @author Hussain Alaskari
 * @version 6.0
 */
public class Notifications {

    /** Categories a user can switch off. Security stays on. */
    static final List<String> CATEGORIES = Collections.unmodifiableList(Arrays.asList("Requests", "News", "Events",
            "Payroll", "Documents", "Attendance", "Recognition", "Policies", "Work alerts"));

    /** Category that cannot be switched off. */
    static final String SECURITY = "Security";

    /** One notification. */
    static final class Item {
        final String key;
        final String category;
        final String title;
        final String detail;
        final String page;
        final int employeeId;
        final LocalDateTime time;
        final AlertCenter.Severity severity;

        Item(String key, String category, String title, String detail, String page, int employeeId,
                LocalDateTime time, AlertCenter.Severity severity) {
            this.key = key;
            this.category = category;
            this.title = title;
            this.detail = detail;
            this.page = page;
            this.employeeId = employeeId;
            this.time = time;
            this.severity = severity;
        }
    }

    private final HrSystem system;
    private final UserAccount me;
    private final List<Item> items = new ArrayList<>();

    /**
     * Name: Notifications Constructor
     * Purpose: Collects the notifications of the signed-in user.
     *
     * @param system the HR system
     */
    public Notifications(HrSystem system) {
        this.system = system;
        this.me = system.getCurrentUser();
        if (me == null) {
            return;
        }
        collectNews();
        collectPersonal();
        collectSecurity();
        if (me.getRole() != HrTypes.Role.EMPLOYEE || system.can(UserAccount.Permission.APPROVE_LEAVE)) {
            for (AlertCenter.Alert a : new AlertCenter(system).getAlerts()) {
                add("A|" + a.getCategory() + "|" + a.getTitle() + "|" + a.getDate(), "Work alerts", a.getTitle(),
                        a.getDetail(), a.getPage(), a.getEmployeeId(), null, a.getSeverity());
            }
        }
        items.removeIf(i -> me.getPreferences().getMutedCategories().contains(i.category));
        items.sort(Comparator.comparing((Item i) -> isRead(i)).thenComparing(i -> i.severity)
                .thenComparing(i -> i.time, Comparator.nullsLast(Comparator.reverseOrder())));
    }

    private void add(String key, String category, String title, String detail, String page, int employeeId,
            LocalDateTime time, AlertCenter.Severity severity) {
        items.add(new Item(key, category, title, detail, page, employeeId, time, severity));
    }

    private void collectNews() {
        WorkspaceManager w = new WorkspaceManager(system);
        LocalDate today = HrDates.today();
        for (Workspace.Announcement a : w.getAnnouncements()) {
            AlertCenter.Severity s = a.priority == Workspace.Priority.URGENT ? AlertCenter.Severity.CRITICAL
                    : a.priority == Workspace.Priority.IMPORTANT ? AlertCenter.Severity.WARNING
                    : AlertCenter.Severity.INFO;
            add("N|" + a.id, "News", a.title, a.type + " from " + a.author, "news", 0, a.published, s);
            if (a.eventDate != null && !a.eventDate.isBefore(today) && !a.eventDate.isAfter(today.plusDays(7))) {
                add("E|" + a.id, "Events", a.title, HrDates.format(a.eventDate) + (a.eventTime == null ? ""
                        : " at " + a.eventTime), "calendar", 0, a.published, AlertCenter.Severity.INFO);
            }
        }
        if (!w.hasAcceptedPolicies(me)) {
            add("Y|" + (system.workspace().policyPublished == null ? "first" : system.workspace().policyPublished),
                    "Policies", "Please read and accept the company policies", "Open Policies and confirm that you read them",
                    "policies", 0, system.workspace().policyPublished, AlertCenter.Severity.INFO);
        }
        if (system.can(UserAccount.Permission.MANAGE_POLICIES)) {
            for (String rule : w.getDueReviews()) {
                LegalRule r = system.getPolicy().getRule(rule);
                add("U|" + rule + "|" + w.getRuleReview(r), "Policies", "Check this legal rule again: " + r.getName(),
                        "The review date has come", "policies", 0, null, AlertCenter.Severity.WARNING);
            }
        }
        for (Workspace.Feedback f : w.getFeedback()) {
            if (f.username.equals(me.getUsername()) && f.answered != null) {
                add("F|" + f.id + "|" + f.answered, "Requests", "Your feedback was answered: " + f.subject,
                        f.state + " - " + f.answer, "feedback", 0, f.answered, AlertCenter.Severity.INFO);
            } else if (f.state == Workspace.State.NEW && !f.username.equals(me.getUsername())) {
                add("G|" + f.id, "Requests", "New feedback: " + f.subject, f.type + " from " + w.senderOf(f), "feedback",
                        0, f.sent, AlertCenter.Severity.INFO);
            }
        }
        for (Workspace.ContactRequest r : w.getContactRequests()) {
            if (r.employeeId != me.getEmployeeId() && r.state == Workspace.State.NEW) {
                Employee e = system.findEmployee(r.employeeId);
                add("C|" + r.id, "Requests", "Contact or bank change: " + (e == null ? "" : e.getFullName()),
                        "Waiting for your decision", "approvals", r.employeeId, r.sent, AlertCenter.Severity.WARNING);
            }
        }
    }

    private void collectPersonal() {
        Employee e = system.findEmployee(me.getEmployeeId());
        if (e == null) {
            return;
        }
        int id = e.getEmployeeId();
        LocalDate today = HrDates.today();
        for (LeaveRequest r : new LeaveManager(system).requestsOf(id)) {
            if (r.getStatus() == HrTypes.ApprovalStatus.APPROVED || r.getStatus() == HrTypes.ApprovalStatus.REJECTED) {
                add("L|" + r.getRequestId() + "|" + r.getStatus(), "Requests", r.getType().getLabel() + " "
                        + r.getStatus().getLabel().toLowerCase(java.util.Locale.ROOT), HrDates.format(r.getStartDate())
                        + " - " + HrDates.format(r.getEndDate()), "leave", id, r.getDecidedAt(),
                        r.getStatus() == HrTypes.ApprovalStatus.REJECTED ? AlertCenter.Severity.WARNING
                        : AlertCenter.Severity.INFO);
            }
        }
        for (Workspace.ContactRequest r : system.workspace().contactRequests) {
            if (r.employeeId == id && r.decided != null) {
                add("D|" + r.id, "Requests", "Your contact or bank change was " + (r.state == Workspace.State.DONE
                        ? "approved" : "declined"), r.note.isEmpty() ? "Decided by " + r.decidedBy : r.note, "profile", id,
                        r.decided, AlertCenter.Severity.INFO);
            }
        }
        for (IssuedLetter.Request r : new LetterManager(system).getVisibleRequests()) {
            if (r.getEmployeeId() == id && r.getStatus() != IssuedLetter.RequestStatus.PENDING) {
                add("R|" + r.getId() + "|" + r.getStatus(), "Requests", "Letter request " + r.getStatus(),
                        String.valueOf(r.getType()), "letters", id, r.getDecidedAt(), AlertCenter.Severity.INFO);
            }
        }
        for (PayrollRun run : system.getPayrollRuns()) {
            if (run.getStatus() != HrTypes.PayrollStatus.DRAFT && run.findPayslip(id) != null) {
                add("P|" + run.getMonth(), "Payroll", "Payslip for " + run.getMonth() + " is ready",
                        run.getPaidDate() == null ? "Approved" : "Paid on " + HrDates.format(run.getPaidDate()), "payroll",
                        id, run.getApprovedAt(), AlertCenter.Severity.INFO);
            }
        }
        for (HrRecords.EmployeeDocument d : e.getProfile().getDocuments()) {
            if (d.getExpiryDate() != null && d.daysToExpiry() <= 60) {
                add("X|" + d.getType() + "|" + d.getExpiryDate(), "Documents", "Your " + d.getType().getLabel()
                        + (d.isExpired() ? " has expired" : " expires soon"), HrDates.format(d.getExpiryDate()), "profile", id,
                        null, d.daysToExpiry() <= 14 ? AlertCenter.Severity.CRITICAL : AlertCenter.Severity.WARNING);
            }
        }
        AttendanceManager att = new AttendanceManager(system);
        for (int i = 0; i < 14; i++) {
            AttendanceRecord r = att.find(id, today.minusDays(i));
            if (r != null && r.getStatus() == HrTypes.AttendanceStatus.ABSENT) {
                add("T|" + today.minusDays(i), "Attendance", "You were recorded as absent", HrDates.format(
                        today.minusDays(i)) + " - contact HR if this is wrong", "myAttendance", id, null,
                        AlertCenter.Severity.WARNING);
            }
        }
        for (Workspace.Recognition r : system.workspace().recognitions) {
            if (r.employeeId == id) {
                add("W|" + r.id, "Recognition", "You received: " + r.award, "From " + r.from + " - " + r.message,
                        "recognition", id, r.date.atStartOfDay(), AlertCenter.Severity.INFO);
            }
        }
    }

    private void collectSecurity() {
        LocalDateTime recent = LocalDateTime.now().minusDays(14);
        if (me.getLastFailedLogin() != null && me.getLastFailedLogin().isAfter(recent)) {
            add("S|" + me.getLastFailedLogin(), SECURITY, "Wrong password used for your account", HrDates.format(
                    me.getLastFailedLogin()) + " - change your password if this was not you", "settings", 0,
                    me.getLastFailedLogin(), AlertCenter.Severity.WARNING);
        }
        if (me.getPasswordChangedAt() != null && me.getPasswordChangedAt().isAfter(recent)) {
            add("K|" + me.getPasswordChangedAt(), SECURITY, "Your password was changed", HrDates.format(
                    me.getPasswordChangedAt()), "settings", 0, me.getPasswordChangedAt(), AlertCenter.Severity.INFO);
        }
    }

    /** @return all notifications, unread first */
    List<Item> getItems() {
        return new ArrayList<>(items);
    }

    boolean isRead(Item item) {
        return me != null && me.getPreferences().isRead(item.key);
    }

    /** @return number of unread notifications */
    int getUnread() {
        int n = 0;
        for (Item i : items) {
            n += isRead(i) ? 0 : 1;
        }
        return n;
    }

    /**
     * Name: setRead
     * Purpose: Marks a notification as read or unread for this user.
     *
     * @param item the notification
     * @param read true for read
     */
    void setRead(Item item, boolean read) {
        if (me == null || PreviewMode.isActive()) {
            return;
        }
        me.getPreferences().setRead(item.key, read);
        if (read && item.key.startsWith("N|")) {
            for (Workspace.Announcement a : system.workspace().announcements) {
                if (item.key.equals("N|" + a.id)) {
                    a.readBy.add(me.getUsername());
                }
            }
        }
    }
}
