package hrsystem;

import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;

/**
 * Name: RoleDashboards
 * Purpose: GUI class - builds the dashboard of each specialist role. Each
 * method chooses the figures, lists and shortcuts that role works with;
 * HomeDashboardPanel shows the result. Only data the user is allowed to
 * see is read: lists are limited to the user's department or cases by the
 * business classes.
 *
 * @author Hussain Alaskari
 * @version 5.0
 */
final class RoleDashboards {

    private static final Color VIOLET = new Color(109, 40, 217);
    private static final Color AMBER = new Color(180, 83, 9);
    private static final Color TEAL = new Color(15, 118, 110);
    private static final Color SLATE = new Color(71, 85, 105);

    private final HomeDashboardPanel page;
    private final HrSystem system;
    private final DashboardStats stats;

    /**
     * Name: RoleDashboards Constructor
     * Purpose: Prepares the builder for one refresh of the page.
     *
     * @param page the dashboard page
     */
    RoleDashboards(HomeDashboardPanel page) {
        this.page = page;
        this.system = page.getSystem();
        this.stats = new DashboardStats(system);
    }

    // ---- Roles ------------------------------------------------------------

    /**
     * System Administrator: the whole company. First the workforce and pay
     * (the same figures as HR), then what needs attention, then accounts
     * and security.
     */
    void administrator() {
        page.setTitle("Admin Dashboard");
        action("Users & Access", SidebarIcon.USERS, true, "users");
        action("Employees", SidebarIcon.EMPLOYEES, false, "employees");
        action("Backup & Recovery", SidebarIcon.DATABASE, false, "backup");
        AccountManager.Stats a = new AccountManager(system).getStats();
        LocalDateTime week = LocalDateTime.now().minusDays(7);
        int failed = count("LOGIN_FAILED", week);
        int denied = count("DENIED", week);
        int closed = a.count(UserAccount.Status.LOCKED) + a.count(UserAccount.Status.SUSPENDED);
        int custom = 0;
        int temporary = 0;
        Map<HrTypes.Role, Integer> roles = new LinkedHashMap<>();
        for (UserAccount u : system.getUsers()) {
            custom += u.hasCustomPermissions() ? 1 : 0;
            temporary += u.getExpiries().isEmpty() ? 0 : 1;
            roles.merge(u.getRole(), 1, Integer::sum);
        }
        BackupManager.Info backup = BackupManager.latest();
        page.addHeading("Workforce and Pay");
        page.addCards(page.keyFigures(stats));
        page.add(page.workforceCharts(stats));
        page.add(row(page.nationalitiesCard(stats), page.departmentPayCard(stats)));
        page.addHeading("Today");
        page.add(row(page.attentionCard(), page.upcomingCard(stats), page.activityCard(stats)));
        page.addHeading("Accounts and Security");
        page.addCards(cards(
                card("Registered Accounts", SidebarIcon.USERS, UITheme.PRIMARY, a.getAccounts(),
                        a.count(UserAccount.Status.ACTIVE) + " active", null, "users"),
                card("Employees Without Account", SidebarIcon.EMPLOYEES, AMBER, a.getWithoutAccount(),
                        "of " + a.getEmployees() + " employees", null, "users"),
                card("Locked or Suspended", SidebarIcon.LOCK, UITheme.DANGER, closed,
                        a.count(UserAccount.Status.INACTIVE) + " inactive", null, "users"),
                card("Failed Sign-ins", SidebarIcon.SHIELD, SLATE, failed, "last 7 days, " + denied + " refused actions",
                        failed + denied > 0 ? AMBER : UITheme.SUCCESS, "audit"),
                card("Custom Permissions", SidebarIcon.CHECK, VIOLET, custom, temporary + " with an end date", null, "users"),
                card("Audit Entries Today", SidebarIcon.LIST, TEAL, count(null, HrDates.today().atStartOfDay()),
                        system.getAuditLog().size() + " in total", null, "audit"),
                card("Last Backup", SidebarIcon.DATABASE, UITheme.SUCCESS, backup == null ? "None"
                        : HrDates.format(backup.getCreated().toLocalDate()), backup == null ? "Create one now"
                        : "every " + system.getCompany().getAutoBackupDays() + " day(s)", null, "backup"),
                card("Departments", SidebarIcon.DEPARTMENTS, UITheme.PRIMARY, system.getDepartments().size(),
                        stats.getHeadcount() + " employees", null, "departments")));
        Charts.DonutChart donut = new Charts.DonutChart();
        List<Charts.Item> states = new ArrayList<>();
        Color[] tones = {UITheme.SUCCESS, SLATE, new Color(217, 119, 6), UITheme.DANGER};
        for (UserAccount.Status s : UserAccount.Status.values()) {
            states.add(new Charts.Item(s.getLabel(), a.count(s), tones[s.ordinal()], s + ": " + a.count(s)));
        }
        donut.setItems(states);
        donut.setCentre(String.valueOf(a.getAccounts()), "accounts");
        donut.onClick(i -> page.open("users"));
        Charts.BarChart byRole = new Charts.BarChart(150);
        List<Charts.Item> items = new ArrayList<>();
        for (Map.Entry<HrTypes.Role, Integer> r : roles.entrySet()) {
            items.add(new Charts.Item(r.getKey().getLabel(), r.getValue(), RoleTheme.of(r.getKey()).getAccent(),
                    r.getKey() + ": " + r.getValue()));
        }
        byRole.setItems(items);
        byRole.onClick(i -> page.open("users"));
        page.add(row(PagePanel.card("Account Status", donut), PagePanel.card("Accounts by Role", byRole),
                PagePanel.card("Security Alerts", audit(6, "No failed sign-ins or refused actions.", "LOGIN_FAILED",
                        "DENIED"))));
        page.add(row(PagePanel.card("Account and Permission Changes", audit(6, "No account changes yet.", "PERMISSIONS",
                        "ACCOUNT_STATUS", "ACCOUNTS", "PASSWORD", "PREVIEW_START")),
                PagePanel.card("Administration Tools", links("users", "Users & access", "Accounts, roles and privileges",
                        "audit", "Audit log", "Who did what and when", "company", "Company settings",
                        "Letterhead, time-out, backup schedule", "backup", "Backup & recovery",
                        "Create, verify and restore backups", "policies", "Policies", "Legal rules and holidays"))));
    }

    /** HR Officer: the daily HR work list. */
    void hrOfficer() {
        page.setTitle("HR Daily Work  -  " + HrDates.format(HrDates.today()));
        action("Employees", SidebarIcon.EMPLOYEES, true, "employees");
        action("Leave Request", SidebarIcon.PLUS, false, "leave");
        int[] att = stats.getAttendanceToday();
        page.addCards(cards(
                card("Active Employees", SidebarIcon.EMPLOYEES, UITheme.PRIMARY, stats.getHeadcount(),
                        stats.getInactiveCount() + " separated", null, "employees"),
                card("Pending Leave", SidebarIcon.CALENDAR, AMBER, stats.getPendingApprovals(),
                        stats.getOnLeaveToday().size() + " on leave today", null, "leave"),
                card("Attendance To Record", SidebarIcon.CLOCK, TEAL, att[3], att[0] + " present, " + att[1] + " absent",
                        null, "attendance"),
                card("Letter Requests", SidebarIcon.ENVELOPE, VIOLET, new LetterManager(system).pendingCount(),
                        "waiting to be issued", null, "letters"),
                card("Documents Expiring", SidebarIcon.FILE, UITheme.DANGER, stats.countExpiring("Documents"),
                        "inside the alert period", null, "documents"),
                card("Contracts Ending", SidebarIcon.FILE, UITheme.DANGER, stats.countExpiring("Contracts"),
                        stats.countExpiring("Probation") + " probation ending", null, "documents"),
                card("Open Discipline Cases", SidebarIcon.ALERT, SLATE, stats.getOpenDisciplinaryCount(),
                        "follow the legal deadlines", null, "discipline"),
                card("Offboarding", SidebarIcon.LOGOUT, SLATE, stats.getOpenOffboardingCount(), "in progress", null,
                        "offboarding")));
        page.add(row(PagePanel.card("Expiring Documents and Contracts", alerts(7, new AlertCenter(system).documentAlerts())),
                PagePanel.card("Leave Requests Waiting", pendingLeave(7)),
                PagePanel.card("On Leave Today", awayToday())));
        page.add(row(PagePanel.card("Today's Tasks", alerts(6, null)), PagePanel.card("Upcoming Holidays", holidays(6)),
                PagePanel.card("Employment Status", statusDonut())));
    }

    /** Payroll Officer: runs, totals and pay tasks. */
    void payrollOfficer() {
        page.setTitle("Payroll");
        action("Open Payroll", SidebarIcon.PAYROLL, true, "payroll");
        action("Fortnightly Report", SidebarIcon.FILE, false, "payrollReport");
        PayrollManager pm = new PayrollManager(system);
        YearMonth month = YearMonth.from(HrDates.today());
        PayrollRun run = pm.findRun(month);
        double[] pay = stats.getMonthlyPayroll();
        int drafts = 0;
        int unpaid = 0;
        JPanel runs = HomeDashboardPanel.vlist();
        List<PayrollRun> all = new ArrayList<>(system.getPayrollRuns());
        all.sort(Comparator.comparing(PayrollRun::getMonth).reversed());
        for (PayrollRun r : all) {
            drafts += r.getStatus() == HrTypes.PayrollStatus.DRAFT ? 1 : 0;
            unpaid += r.getStatus() == HrTypes.PayrollStatus.APPROVED ? 1 : 0;
            if (runs.getComponentCount() < 6) {
                runs.add(HomeDashboardPanel.listRow(Badges.payroll(r.getStatus()), String.valueOf(r.getMonth()),
                        "Net BD " + money(r.getTotalNet()) + ", prepared by " + r.getCreatedBy(),
                        () -> page.open("payroll")));
            }
        }
        empty(runs, "No payroll run has been prepared yet.");
        page.addCards(cards(
                card("Payroll This Month", SidebarIcon.PAYROLL, UITheme.PRIMARY, "BD " + String.format("%,.0f", pay[0]),
                        pay[1] > 0 ? "net pay of the run" : "estimated gross", null, "payroll"),
                card("Status of " + month, SidebarIcon.CLOCK, AMBER, run == null ? "Not prepared"
                        : run.getStatus().getLabel(), run == null ? "Prepare the draft" : "WPS due "
                        + HrDates.format(run.getWpsDueDate()), null, "payroll"),
                card("Drafts to Approve", SidebarIcon.CHECK, VIOLET, drafts, "by a second person", null, "payroll"),
                card("Approved, Not Paid", SidebarIcon.ALERT, UITheme.DANGER, unpaid, "mark as paid after transfer", null,
                        "payroll"),
                card("Employees on Payroll", SidebarIcon.EMPLOYEES, SLATE, stats.getHeadcount(),
                        system.getDepartments().size() + " departments", null, "employees"),
                card("Fortnightly Total", SidebarIcon.FILE, TEAL, "BD " + String.format("%,.0f",
                        system.getCompanyFortnightlyTotal()), "from the pay scale", null, "payrollReport"),
                card("Letter Requests", SidebarIcon.ENVELOPE, VIOLET, new LetterManager(system).pendingCount(),
                        "salary certificates", null, "letters"),
                card("Attendance Rate", SidebarIcon.CLOCK, TEAL, stats.getMonthAttendanceRate() + "%", "this month", null,
                        "attendance")));
        Charts.BarChart byDept = new Charts.BarChart(150);
        List<Charts.Item> items = new ArrayList<>();
        for (Map.Entry<Department, Double> d : stats.getPayrollByDepartment().entrySet()) {
            items.add(new Charts.Item(d.getKey().getName(), Math.round(d.getValue()),
                    Badges.color(d.getKey().getColorHex()), d.getKey().getName() + ": BD " + money(d.getValue())));
        }
        byDept.setItems(items);
        page.add(row(page.trendCard(stats), PagePanel.card("Monthly Pay by Department (BD)", byDept)));
        page.add(row(PagePanel.card("Payroll Runs", runs), PagePanel.card("Needs Attention", alerts(6, null)),
                PagePanel.card("Upcoming Holidays", holidays(5))));
    }

    /** Department Manager: only the manager's own department. */
    void departmentManager() {
        List<Department> mine = system.getDepartmentsInScope();
        if (mine.isEmpty()) {
            page.setTitle("My Department");
            page.add(PagePanel.card(null, text("Your account is not linked to an employee in a department. "
                    + "Ask the administrator to link it.")));
            return;
        }
        Department d = mine.get(0);
        page.setTitle(d.getName());
        action("Leave Requests", SidebarIcon.CALENDAR, true, "leave");
        action("Attendance", SidebarIcon.CLOCK, false, "attendance");
        int[] att = stats.getAttendanceToday();
        page.addCards(cards(
                card("My Team", SidebarIcon.EMPLOYEES, UITheme.PRIMARY, stats.getHeadcount(), d.getLocation(), null,
                        "employees"),
                card("Waiting for Approval", SidebarIcon.CHECK, AMBER, stats.getPendingApprovals(), "leave requests", null,
                        "leave"),
                card("Present Today", SidebarIcon.CLOCK, UITheme.SUCCESS, att[0], att[2] + " late, " + att[1] + " absent",
                        null, "attendance"),
                card("On Leave Today", SidebarIcon.CALENDAR, VIOLET, stats.getOnLeaveToday().size(),
                        att[3] + " not recorded", null, "leave")));
        Charts.DonutChart today = new Charts.DonutChart();
        List<Charts.Item> items = new ArrayList<>();
        items.add(new Charts.Item("Present", att[0], UITheme.SUCCESS, "Present: " + att[0]));
        items.add(new Charts.Item("Absent", att[1], UITheme.DANGER, "Absent: " + att[1]));
        items.add(new Charts.Item("On leave", stats.getOnLeaveToday().size(), VIOLET, "On leave"));
        items.add(new Charts.Item("Not recorded", att[3], new Color(156, 163, 175), "Not recorded: " + att[3]));
        today.setItems(items);
        today.setCentre(String.valueOf(stats.getHeadcount()), "team");
        today.onClick(i -> page.open("attendance"));
        page.add(row(PagePanel.card("Leave Requests Waiting", pendingLeave(7)),
                PagePanel.card("Team Attendance Today", today), PagePanel.card("Away in the Next 14 Days", awaySoon())));
        page.add(row(PagePanel.card("Needs Attention", alerts(6, null)), PagePanel.card("Upcoming Holidays", holidays(5))));
    }

    /** Investigation Officer: only the cases assigned to this user. */
    void investigationOfficer() {
        page.setTitle("My Investigations");
        action("Open My Cases", SidebarIcon.CHAT, true, "complaints");
        ComplaintManager cm = new ComplaintManager(system);
        List<Complaint> open = new ArrayList<>();
        int closed = 0;
        int overdue = 0;
        int soon = 0;
        int tasks = 0;
        JPanel taskList = HomeDashboardPanel.vlist();
        LocalDate today = HrDates.today();
        for (Complaint c : cm.getVisible()) {
            if (!cm.isInvestigator(c)) {
                continue;
            }
            if (c.getStatus().compareTo(Complaint.Status.INVESTIGATION_COMPLETED) >= 0) {
                closed++;
                continue;
            }
            open.add(c);
            overdue += c.isOverdue() ? 1 : 0;
            LocalDate due = c.getInvestigationDue();
            soon += due != null && !due.isBefore(today) && !due.isAfter(today.plusDays(7)) ? 1 : 0;
            for (Complaint.Task t : c.getTasks()) {
                if (!t.isDone()) {
                    tasks++;
                    if (taskList.getComponentCount() < 7) {
                        taskList.add(HomeDashboardPanel.listRow(Badges.expiry(HrDates.daysUntil(t.getDue())),
                                t.getDescription(), c.getReference(), () -> page.open("complaints")));
                    }
                }
            }
        }
        page.addCards(cards(
                card("Open Cases", SidebarIcon.CHAT, UITheme.PRIMARY, open.size(), "assigned to me", null, "complaints"),
                card("Due in 7 Days", SidebarIcon.CALENDAR, AMBER, soon, "investigation deadline", null, "complaints"),
                card("Overdue", SidebarIcon.ALERT, UITheme.DANGER, overdue, overdue == 0 ? "All on time" : "Act now",
                        overdue == 0 ? UITheme.SUCCESS : UITheme.DANGER, "complaints"),
                card("Findings Submitted", SidebarIcon.CHECK, UITheme.SUCCESS, closed, "cases", null, "complaints")));
        JPanel cases = HomeDashboardPanel.vlist();
        open.sort(Comparator.comparing(Complaint::getInvestigationDue, Comparator.nullsLast(Comparator.naturalOrder())));
        for (Complaint c : open.subList(0, Math.min(8, open.size()))) {
            cases.add(HomeDashboardPanel.listRow(Badges.expiry(c.getInvestigationDue() == null ? 999
                    : HrDates.daysUntil(c.getInvestigationDue())), c.getReference() + " - " + c.getStatus(),
                    "Deadline " + HrDates.format(c.getInvestigationDue()) + ", " + c.getStatements().size()
                    + " statement(s), " + c.getTasks().size() + " task(s)", () -> page.open("complaints")));
        }
        empty(cases, "No investigation is assigned to you at the moment.");
        empty(taskList, "No open tasks.");
        page.add(row(PagePanel.card("Case Progress and Deadlines", cases),
                PagePanel.card("Open Tasks (" + tasks + ")", taskList)));
        page.add(row(PagePanel.card("Steps of a Fair Investigation", text("1. Declare any conflict of interest.<br>"
                + "2. Hear the complainant and the witnesses.<br>3. Hear the respondent - findings cannot be submitted "
                + "before that.<br>4. Check the evidence with Verify.<br>5. Write the findings. The decision is made by "
                + "someone else.")), PagePanel.card("Upcoming Holidays", holidays(4))));
    }

    /** Compliance Officer: legal rules, expiring requirements and audit. */
    void complianceOfficer() {
        page.setTitle("Compliance");
        action("Policies & Legal Rules", SidebarIcon.BOOK, true, "policies");
        action("Audit Log", SidebarIcon.SHIELD, false, "audit");
        PolicySettings policy = system.getPolicy();
        int changed = 0;
        JPanel review = HomeDashboardPanel.vlist();
        for (LegalRule r : policy.getRules()) {
            changed += r.isCustomised() ? 1 : 0;
            if (r.getVerification() != HrTypes.Verification.VERIFIED && review.getComponentCount() < 7) {
                review.add(HomeDashboardPanel.listRow(Badges.verification(r.getVerification()), r.getName(),
                        r.getArticle() + "  -  " + r.getReviewNote(), () -> page.open("policies")));
            }
        }
        empty(review, "Every rule has been verified.");
        LocalDateTime month = LocalDateTime.now().minusDays(30);
        page.addCards(cards(
                card("Legal Rules", SidebarIcon.BOOK, UITheme.PRIMARY, policy.getRules().size(), changed
                        + " changed by the company", null, "policies"),
                card("Rules To Verify", SidebarIcon.ALERT, AMBER, policy.countNeedingReview(),
                        "not confirmed officially", null, "policies"),
                card("Documents Expiring", SidebarIcon.FILE, UITheme.DANGER, stats.countExpiring("Documents"),
                        "CPR, passports, permits", null, "documents"),
                card("Contracts Ending", SidebarIcon.FILE, UITheme.DANGER, stats.countExpiring("Contracts"),
                        stats.countExpiring("Probation") + " probation ending", null, "documents"),
                card("Bahrainisation", SidebarIcon.PIN, TEAL, stats.getBahrainisationRate() + "%", "target "
                        + LegalRule.format(stats.getBahrainisationTarget()) + "% (to be verified)", null, "employees"),
                card("Refused Actions", SidebarIcon.SHIELD, SLATE, count("DENIED", month), "last 30 days", null, "audit"),
                card("Data Exports", SidebarIcon.LIST, VIOLET, count("EXPORT", month), "last 30 days", null, "audit"),
                card("Access Changes", SidebarIcon.LOCK, SLATE, count("PERMISSIONS", month), "last 30 days", null,
                        "audit")));
        page.add(row(PagePanel.card("Rules Waiting for Verification", review),
                PagePanel.card("Expiring Requirements", alerts(7, new AlertCenter(system).documentAlerts())),
                PagePanel.card("Compliance Events", audit(7, "No events recorded.", "DENIED", "EXPORT", "PERMISSIONS",
                        "SETTINGS"))));
        page.add(row(PagePanel.card("Needs Attention", alerts(5, null)), PagePanel.card("Upcoming Holidays", holidays(5))));
    }

    /** Read-Only Auditor: monitoring without any action button. */
    void auditor() {
        page.setTitle("Audit and Monitoring (read-only)");
        LocalDateTime month = LocalDateTime.now().minusDays(30);
        Map<String, Integer> actions = new LinkedHashMap<>();
        for (AuditEntry a : system.getAuditLog()) {
            if (a.getTime().isAfter(month)) {
                actions.merge(a.getAction(), 1, Integer::sum);
            }
        }
        page.addCards(cards(
                card("Audit Entries", SidebarIcon.SHIELD, UITheme.PRIMARY, system.getAuditLog().size(),
                        count(null, HrDates.today().atStartOfDay()) + " today", null, "audit"),
                card("Failed Sign-ins", SidebarIcon.LOCK, UITheme.DANGER, count("LOGIN_FAILED", month), "last 30 days",
                        null, "audit"),
                card("Deletions", SidebarIcon.TRASH, AMBER, count("DELETE", month), "last 30 days", null, "audit"),
                card("Access Changes", SidebarIcon.USERS, VIOLET, count("PERMISSIONS", month), "last 30 days", null,
                        "audit"),
                card("Employee Records", SidebarIcon.EMPLOYEES, UITheme.PRIMARY, system.getEmployees().size(),
                        stats.getInactiveCount() + " separated", null, "employees"),
                card("Departments", SidebarIcon.DEPARTMENTS, SLATE, system.getDepartments().size(), "view only", null,
                        "departments"),
                card("Documents Expiring", SidebarIcon.FILE, TEAL, stats.countExpiring("Documents"), "view only", null,
                        "documents"),
                card("Attendance Rate", SidebarIcon.CLOCK, TEAL, stats.getMonthAttendanceRate() + "%", "this month", null,
                        "attendance")));
        List<Map.Entry<String, Integer>> sorted = new ArrayList<>(actions.entrySet());
        sorted.sort((a, b) -> b.getValue() - a.getValue());
        List<Charts.Item> items = new ArrayList<>();
        for (Map.Entry<String, Integer> a : sorted.subList(0, Math.min(9, sorted.size()))) {
            items.add(new Charts.Item(a.getKey(), a.getValue(), UITheme.ACCENT, a.getKey() + ": " + a.getValue()));
        }
        Charts.BarChart chart = new Charts.BarChart(150);
        chart.setItems(items);
        chart.onClick(i -> page.open("audit"));
        page.add(row(PagePanel.card("Recorded Actions, Last 30 Days", chart),
                PagePanel.card("Security Events", audit(7, "No failed sign-ins or refused actions.", "LOGIN_FAILED",
                        "DENIED", "ACCOUNT_STATUS", "PERMISSIONS", "PREVIEW_START")),
                PagePanel.card("Deletions and Exports", audit(7, "No deletions or exports recorded.", "DELETE", "EXPORT",
                        "LETTER_REVOKE", "RESTORE"))));
    }

    // ---- Building blocks ---------------------------------------------------

    private void action(String text, int icon, boolean primary, String key) {
        if (PageAccess.mayOpen(system, key)) {
            JButton b = PagePanel.actionButton(text, icon, primary ? UITheme.ButtonStyle.PRIMARY
                    : UITheme.ButtonStyle.SECONDARY);
            b.addActionListener(e -> page.open(key));
            page.addAction(b);
        }
    }

    private StatCard card(String caption, int icon, Color color, Object value, String hint, Color hintColor, String key) {
        boolean allowed = PageAccess.mayOpen(system, key);
        StatCard c = new StatCard(caption, icon, color, allowed ? () -> page.open(key) : null);
        c.setValue(String.valueOf(value), hint, hintColor);
        return c;
    }

    private static JPanel cards(StatCard... cards) {
        JPanel p = new JPanel(new GridLayout(0, 4, 16, 16));
        p.setOpaque(false);
        for (StatCard c : cards) {
            p.add(c);
        }
        return p;
    }

    private static JPanel row(JComponent... parts) {
        JPanel p = new JPanel(new GridLayout(1, parts.length, 16, 0));
        p.setOpaque(false);
        for (JComponent c : parts) {
            p.add(c);
        }
        return p;
    }

    private static JComponent text(String html) {
        javax.swing.JLabel label = UITheme.label("<html>" + html + "</html>", Font.PLAIN, 13, UITheme.TEXT);
        label.setVerticalAlignment(javax.swing.SwingConstants.TOP);
        return label;
    }

    private static void empty(JPanel list, String message) {
        if (list.getComponentCount() == 0) {
            list.add(UITheme.label("<html>" + message + "</html>", Font.PLAIN, 13, UITheme.TEXT_MUTED));
        }
    }

    private static String money(double v) {
        return String.format("%,.3f", v);
    }

    private int count(String action, LocalDateTime since) {
        int n = 0;
        for (AuditEntry a : system.getAuditLog()) {
            if ((action == null || a.getAction().equals(action)) && a.getTime().isAfter(since)) {
                n++;
            }
        }
        return n;
    }

    private JPanel audit(int max, String none, String... actions) {
        JPanel list = HomeDashboardPanel.vlist();
        List<String> wanted = java.util.Arrays.asList(actions);
        for (AuditEntry a : system.getAuditLog()) {
            if (wanted.contains(a.getAction())) {
                list.add(HomeDashboardPanel.listRow(Badges.of(a.getAction().replace("ACCOUNT_", "").replace("_START", "").replace('_', ' '),
                        HomeDashboardPanel.actionTone(a.getAction())), a.getRecord(), a.getDetails() + "  -  " + a.getUser()
                        + ", " + HrDates.format(a.getTime()), () -> page.open("audit")));
                if (list.getComponentCount() >= max) {
                    break;
                }
            }
        }
        empty(list, none);
        return list;
    }

    private JPanel alerts(int max, List<AlertCenter.Alert> only) {
        List<AlertCenter.Alert> all = only == null ? new AlertCenter(system).getAlerts() : only;
        JPanel list = HomeDashboardPanel.vlist();
        for (AlertCenter.Alert a : all.subList(0, Math.min(max, all.size()))) {
            list.add(HomeDashboardPanel.listRow(Badges.severity(a.getSeverity()), a.getTitle(), a.getDetail(),
                    () -> page.openAlert(a)));
        }
        empty(list, "Nothing to do - everything is up to date.");
        return list;
    }

    private String name(int employeeId) {
        Employee e = system.findEmployee(employeeId);
        return e == null ? "EMP-" + employeeId : e.getFullName();
    }

    private JPanel pendingLeave(int max) {
        JPanel list = HomeDashboardPanel.vlist();
        for (LeaveRequest r : new LeaveManager(system).getPending()) {
            if (system.isInScope(r.getEmployeeId()) && list.getComponentCount() < max) {
                list.add(HomeDashboardPanel.listRow(Badges.approval(r.getStatus()), name(r.getEmployeeId()),
                        r.getType().getLabel() + ", " + HrDates.format(r.getStartDate()) + " - "
                        + HrDates.format(r.getEndDate()), () -> page.open("leave")));
            }
        }
        empty(list, "No leave request is waiting.");
        return list;
    }

    private JPanel awayToday() {
        JPanel list = HomeDashboardPanel.vlist();
        for (Employee e : stats.getOnLeaveToday()) {
            LeaveRequest r = new LeaveManager(system).getLeaveOn(e.getEmployeeId(), HrDates.today());
            if (r != null && list.getComponentCount() < 7) {
                list.add(HomeDashboardPanel.listRow(Badges.of(r.getType().getLabel(), Badges.PURPLE), e.getFullName(),
                        "Back after " + HrDates.format(r.getEndDate()), () -> page.open("leave")));
            }
        }
        empty(list, "Nobody is on leave today.");
        return list;
    }

    private JPanel awaySoon() {
        JPanel list = HomeDashboardPanel.vlist();
        LocalDate today = HrDates.today();
        for (LeaveRequest r : system.getLeaveRequests()) {
            if (r.getStatus() == HrTypes.ApprovalStatus.APPROVED && system.isInScope(r.getEmployeeId())
                    && !r.getEndDate().isBefore(today) && !r.getStartDate().isAfter(today.plusDays(14))
                    && list.getComponentCount() < 7) {
                list.add(HomeDashboardPanel.listRow(Badges.of(r.getType().getLabel(), Badges.PURPLE),
                        name(r.getEmployeeId()), HrDates.format(r.getStartDate()) + " - " + HrDates.format(r.getEndDate()),
                        () -> page.open("leave")));
            }
        }
        empty(list, "Nobody in your team has approved leave in this period.");
        return list;
    }

    private JPanel holidays(int max) {
        JPanel list = HomeDashboardPanel.vlist();
        for (PublicHoliday h : stats.getUpcomingHolidays(max)) {
            list.add(HomeDashboardPanel.listRow(Badges.of(h.isConfirmed() ? "Holiday" : "Expected", h.isConfirmed()
                    ? Badges.RED : Badges.AMBER), h.getName(), HrDates.format(h.getDate())
                    + (h.isConfirmed() ? "" : " - date to be confirmed"), () -> page.open("policies")));
        }
        empty(list, "No holiday is recorded.");
        return list;
    }

    private JComponent statusDonut() {
        Charts.DonutChart status = new Charts.DonutChart();
        List<Charts.Item> items = new ArrayList<>();
        for (Map.Entry<HrTypes.EmploymentStatus, Integer> e : stats.getStatusCounts().entrySet()) {
            items.add(new Charts.Item(e.getKey().getLabel(), e.getValue(), Badges.tone(e.getKey())[1],
                    e.getKey().getLabel() + ": " + e.getValue()));
        }
        status.setItems(items);
        status.setCentre(String.valueOf(stats.getHeadcount()), "employed");
        return status;
    }

    private JPanel links(String... parts) {
        JPanel list = HomeDashboardPanel.vlist();
        for (int i = 0; i + 2 < parts.length; i += 3) {
            String key = parts[i];
            if (PageAccess.mayOpen(system, key)) {
                list.add(HomeDashboardPanel.listRow(Badges.of("Open", Badges.GREY), parts[i + 1], parts[i + 2],
                        () -> page.open(key)));
            }
        }
        return list;
    }
}
