package hrsystem;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Name: AlertCenter
 * Purpose: Business-logic class that gathers everything needing HR
 * attention: expiring documents (configurable 90/60/30/7-day alerts),
 * contract expiry, probation ending, pending approvals, absence warnings
 * (Art. 107(4)), disciplinary deadlines, overdue leave settlement
 * (Art. 59(c)), retirement age (Art. 115), payroll due dates and legal
 * rules that still need manual review.
 *
 * @author Hussain Alaskari
 * @version 3.0
 */
public class AlertCenter {

    /** Alert severity. */
    public enum Severity {
        /** Overdue or expired. */
        CRITICAL("Critical"),
        /** Due soon. */
        WARNING("Warning"),
        /** For information. */
        INFO("Info");

        private final String label;

        Severity(String label) {
            this.label = label;
        }

        /** @return display label */
        public String getLabel() {
            return label;
        }
    }

    /**
     * Name: Alert
     * Purpose: One notification.
     */
    public static class Alert {
        private final Severity severity;
        private final String category;
        private final String title;
        private final String detail;
        private final String page;
        private final int employeeId;
        private final LocalDate date;

        Alert(Severity severity, String category, String title, String detail, String page,
                int employeeId, LocalDate date) {
            this.severity = severity;
            this.category = category;
            this.title = title;
            this.detail = detail;
            this.page = page;
            this.employeeId = employeeId;
            this.date = date;
        }

        /** @return severity */
        public Severity getSeverity() {
            return severity;
        }

        /** @return category, e.g. "Documents" */
        public String getCategory() {
            return category;
        }

        /** @return short title */
        public String getTitle() {
            return title;
        }

        /** @return detail */
        public String getDetail() {
            return detail;
        }

        /** @return page key that shows the matching records */
        public String getPage() {
            return page;
        }

        /** @return employee concerned, or 0 */
        public int getEmployeeId() {
            return employeeId;
        }

        /** @return relevant date, or null */
        public LocalDate getDate() {
            return date;
        }
    }

    /** Page keys used by the user interface. */
    public static final String PAGE_EMPLOYEES = "employees";
    /** Leave page key. */
    public static final String PAGE_LEAVE = "leave";
    /** Attendance page key. */
    public static final String PAGE_ATTENDANCE = "attendance";
    /** Payroll page key. */
    public static final String PAGE_PAYROLL = "payroll";
    /** Discipline page key. */
    public static final String PAGE_DISCIPLINE = "discipline";
    /** Documents page key. */
    public static final String PAGE_DOCUMENTS = "documents";
    /** Offboarding page key. */
    public static final String PAGE_OFFBOARDING = "offboarding";
    /** Policies page key. */
    public static final String PAGE_POLICIES = "policies";

    private final HrSystem system;
    private final PolicySettings policy;

    /**
     * Name: AlertCenter Constructor
     * Purpose: Creates the alert center for a system.
     *
     * @param system the HR system
     */
    public AlertCenter(HrSystem system) {
        if (system == null) {
            throw new NullPointerException("System cannot be null.");
        }
        this.system = system;
        this.policy = system.getPolicy();
    }

    /**
     * Name: severityFor
     * Purpose: Maps days to expiry to a severity using the configured
     * alert thresholds.
     *
     * @param days days left (negative if expired)
     * @return severity, or null if outside the alert window
     */
    public Severity severityFor(long days) {
        int[] t = policy.getDocumentAlertDays();
        int smallest = t.length == 0 ? 7 : t[t.length - 1];
        int second = t.length > 2 ? t[t.length - 2] : smallest;
        if (days < 0 || days <= smallest) {
            return Severity.CRITICAL;
        }
        if (days <= second) {
            return Severity.WARNING;
        }
        if (days <= policy.getMaxAlertDays()) {
            return Severity.INFO;
        }
        return null;
    }

    /**
     * Name: documentAlerts
     * Purpose: Lists documents, contracts and probation periods inside the
     * alert window.
     *
     * @return alerts, most urgent first
     */
    public List<Alert> documentAlerts() {
        List<Alert> list = new ArrayList<>();
        for (Employee e : system.getEmployeesInScope()) {
            EmployeeProfile p = e.getProfile();
            if (!p.getStatus().isEmployed()) {
                continue;
            }
            for (HrRecords.EmployeeDocument d : p.getDocuments()) {
                if (d.getExpiryDate() == null) {
                    continue;
                }
                long days = d.daysToExpiry();
                Severity s = severityFor(days);
                if (s != null) {
                    list.add(new Alert(s, "Documents", d.getType().getLabel() + " - " + e.getFullName(),
                            days < 0 ? "Expired " + (-days) + " day(s) ago (" + HrDates.format(d.getExpiryDate()) + ")"
                            : "Expires in " + days + " day(s) on " + HrDates.format(d.getExpiryDate()),
                            PAGE_DOCUMENTS, e.getEmployeeId(), d.getExpiryDate()));
                }
            }
            Contract c = p.getContract();
            if (c != null && c.getEndDate() != null) {
                long days = c.daysToExpiry();
                Severity s = severityFor(days);
                if (s != null) {
                    list.add(new Alert(s, "Contracts", "Contract - " + e.getFullName(),
                            days < 0 ? "Fixed-term contract ended " + HrDates.format(c.getEndDate())
                            + " but the employee is still working: it is treated as renewed (Art. 98)."
                            : "Ends in " + days + " day(s) on " + HrDates.format(c.getEndDate())
                            + " - renew, convert or give notice", PAGE_DOCUMENTS, e.getEmployeeId(), c.getEndDate()));
                }
            }
            if (c != null && c.isInProbation(HrDates.today())) {
                LocalDate end = c.getProbationEnd();
                long days = HrDates.daysUntil(end);
                if (days <= 30) {
                    list.add(new Alert(days <= 7 ? Severity.WARNING : Severity.INFO, "Probation",
                            "Probation ending - " + e.getFullName(), "Ends " + HrDates.format(end)
                            + " (" + days + " days) - confirm or end employment (Art. 21)",
                            PAGE_EMPLOYEES, e.getEmployeeId(), end));
                }
            }
        }
        sort(list);
        return list;
    }

    /**
     * Name: getAlerts
     * Purpose: Returns every current alert.
     *
     * @return alerts, most urgent first
     */
    public List<Alert> getAlerts() {
        List<Alert> list = new ArrayList<>(documentAlerts());
        LocalDate today = HrDates.today();
        LeaveManager leave = new LeaveManager(system);
        int pending = leave.getPending().size();
        if (pending > 0 && system.can(UserAccount.Permission.APPROVE_LEAVE)) {
            list.add(new Alert(Severity.WARNING, "Approvals", pending + " leave request(s) awaiting approval",
                    "Oldest submitted " + HrDates.format(leave.getPending().get(0).getRequestedAt()),
                    PAGE_LEAVE, 0, null));
        }
        AttendanceManager att = new AttendanceManager(system);
        int settleYears = policy.intValue(PolicySettings.LEAVE_SETTLE_YEARS);
        int retirement = policy.intValue(PolicySettings.RETIREMENT_AGE);
        for (Employee e : system.getEmployeesInScope()) {
            EmployeeProfile p = e.getProfile();
            if (!p.getStatus().isEmployed()) {
                continue;
            }
            String absence = att.absenceWarning(e.getEmployeeId(), today.getYear());
            if (absence != null) {
                list.add(new Alert(Severity.WARNING, "Attendance", "Absence - " + e.getFullName(), absence,
                        PAGE_ATTENDANCE, e.getEmployeeId(), null));
            }
            LocalDate since = p.getLeaveSettledUntil() != null ? p.getLeaveSettledUntil() : p.getHireDate();
            if (since != null && since.plusYears(settleYears).isBefore(today)
                    && leave.getAnnualBalance(e, today).getRemaining() > 0) {
                list.add(new Alert(Severity.WARNING, "Leave", "Leave settlement due - " + e.getFullName(),
                        "Leave balance not settled for " + settleYears + " years (Art. 59(c))",
                        PAGE_LEAVE, e.getEmployeeId(), null));
            }
            if (p.getDateOfBirth() != null) {
                LocalDate sixty = p.getDateOfBirth().plusYears(retirement);
                long days = HrDates.daysUntil(sixty);
                if (days <= 90) {
                    list.add(new Alert(days < 0 ? Severity.WARNING : Severity.INFO, "Retirement",
                            "Retirement age - " + e.getFullName(), "Reaches " + retirement + " on "
                            + HrDates.format(sixty) + " (Art. 115)", PAGE_EMPLOYEES, e.getEmployeeId(), sixty));
                }
            }
            if (p.getHireDate() == null || p.getContract() == null) {
                // completeness is shown on the profile; not an alert
                continue;
            }
            if (p.getContract().exceedsFixedTermLimit(policy)) {
                list.add(new Alert(Severity.WARNING, "Contracts", "Fixed-term limit - " + e.getFullName(),
                        "Fixed-term service exceeds " + policy.intValue(PolicySettings.FIXED_TERM_MAX_YEARS)
                        + " years: the contract must be treated as indefinite (Art. 98)",
                        PAGE_DOCUMENTS, e.getEmployeeId(), null));
            }
        }
        for (String s : new DisciplineManager(system).getDeadlineWarnings()) {
            list.add(new Alert(s.contains("OVERDUE") ? Severity.CRITICAL : Severity.WARNING, "Discipline",
                    "Disciplinary deadline", s, PAGE_DISCIPLINE, 0, null));
        }
        for (OffboardingCase c : system.getOffboardingCases()) {
            if (c.getStage() == OffboardingCase.Stage.IN_PROGRESS
                    || c.getStage() == OffboardingCase.Stage.SETTLEMENT_READY) {
                Employee e = system.findEmployee(c.getEmployeeId());
                long days = HrDates.daysUntil(c.getLastWorkingDay());
                if (days <= 14) {
                    list.add(new Alert(days < 0 ? Severity.CRITICAL : Severity.WARNING, "Offboarding",
                            c.getFormattedId() + (e == null ? "" : " - " + e.getFullName()),
                            "Last working day " + HrDates.format(c.getLastWorkingDay()) + "; clearance "
                            + c.getClearedCount() + "/" + c.getChecklist().size()
                            + (c.getSettlement() == null ? "; settlement not calculated" : ""),
                            PAGE_OFFBOARDING, c.getEmployeeId(), c.getLastWorkingDay()));
                }
            }
        }
        if (system.can(UserAccount.Permission.MANAGE_PAYROLL)) {
            YearMonth previous = YearMonth.from(today).minusMonths(1);
            PayrollRun run = new PayrollManager(system).findRun(previous);
            if (!system.getEmployees().isEmpty() && (run == null || run.getStatus() != HrTypes.PayrollStatus.PAID)) {
                list.add(new Alert(Severity.WARNING, "Payroll", "Payroll for " + previous + " not paid",
                        "Monthly wages must be paid at least once a month (Art. 40(b)(1)) and through WPS",
                        PAGE_PAYROLL, 0, previous.atEndOfMonth()));
            }
        }
        int review = policy.countNeedingReview();
        if (review > 0 && system.can(UserAccount.Permission.MANAGE_POLICIES)) {
            list.add(new Alert(Severity.INFO, "Legal", review + " legal setting(s) need manual review",
                    "Rates or rules that could not be confirmed from official sources", PAGE_POLICIES, 0, null));
        }
        moduleAlerts(list);
        sort(list);
        return list;
    }

    /**
     * Name: moduleAlerts
     * Purpose: Alerts from the version 4 modules. Complaint alerts carry
     * only the reference number, never confidential details.
     *
     * @param list the list to add to
     */
    private void moduleAlerts(List<Alert> list) {
        for (String r : new ComplaintManager(system).getReminders()) {
            String[] p = r.split("\\|", 2);
            list.add(new Alert("OVERDUE".equals(p[0]) ? Severity.CRITICAL : Severity.WARNING, "Complaints", p[1],
                    "Open the Complaints page to act on this case", "complaints", 0, null));
        }
        if (system.can(UserAccount.Permission.MANAGE_USERS)) {
            if (system.countAdmins() <= 1) {
                list.add(new Alert(Severity.WARNING, "Accounts", "Only one System Administrator can sign in",
                        "A lost password could not be reset. Add a second one with Add User.",
                        "users", 0, null));
            }
            int missing = new AccountManager(system).getEmployeesWithoutAccount().size();
            if (missing > 0) {
                list.add(new Alert(Severity.INFO, "Accounts", missing + " employee(s) without an account",
                        "Use Create Accounts on the Users & Access page", "users", 0, null));
            }
        }
        if (system.can(UserAccount.Permission.ISSUE_LETTERS)) {
            int pending = new LetterManager(system).pendingCount();
            if (pending > 0) {
                list.add(new Alert(Severity.INFO, "Letters", pending + " letter request(s) waiting",
                        "Employees asked HR for letters or certificates", "letters", 0, null));
            }
        }
        for (String overdue : new LegalManager(system).getOverdue()) {
            list.add(new Alert(Severity.CRITICAL, "Legal", overdue, "The legal deadline has passed. Open Legal Records.",
                    "legal", 0, null));
        }
        if (system.can(UserAccount.Permission.MANAGE_FLEET)) {
            for (String a : new FleetManager(system).getAlerts()) {
                String[] p = a.split("\\|");
                list.add(new Alert("HIGH".equals(p[0]) ? Severity.CRITICAL : Severity.WARNING, "Fleet", p[1],
                        "Fleet & Fuel Cards", "fleet", Integer.parseInt(p[3]), null));
            }
        }
        if (system.can(UserAccount.Permission.MANAGE_BACKUPS) && system.getCompany() != null) {
            BackupManager.Info last = BackupManager.latest();
            int days = Math.max(7, system.getCompany().getAutoBackupDays() * 3);
            if (last == null || last.getCreated().isBefore(HrDates.now().minusDays(days))) {
                list.add(new Alert(Severity.WARNING, "Backup", last == null ? "No backup has been made yet"
                        : "Last backup was on " + HrDates.format(last.getCreated().toLocalDate()),
                        "Create a backup and keep a copy on another device", "backup", 0, null));
            }
        }
    }

    private static void sort(List<Alert> list) {
        list.sort(Comparator.comparing(Alert::getSeverity)
                .thenComparing(a -> a.getDate() == null ? LocalDate.MAX : a.getDate()));
    }
}
