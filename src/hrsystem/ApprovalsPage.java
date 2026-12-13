package hrsystem;

import hrsystem.UserAccount.Permission;
import java.awt.BorderLayout;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import javax.swing.JButton;

/**
 * Name: ApprovalsPage
 * Purpose: GUI class - everything that waits for the decision of the
 * signed-in user in one list: leave, payroll, contact changes and letter
 * requests. It also prepares the monthly HR summary.
 *
 * @author Hussain Alaskari
 * @version 6.0
 */
public class ApprovalsPage extends PagePanel {

    private static final long serialVersionUID = 1L;

    /** One waiting decision. */
    private static final class Row {
        final String type;
        final String title;
        final String detail;
        final LocalDate since;
        final Runnable open;

        Row(String type, String title, String detail, LocalDate since, Runnable open) {
            this.type = type;
            this.title = title;
            this.detail = detail;
            this.since = since;
            this.open = open;
        }
    }

    private final DataTable<Row> table = new DataTable<>(56, "Search requests...");

    /**
     * Name: ApprovalsPage Constructor
     * Purpose: Builds the page.
     *
     * @param navigator page navigator
     */
    public ApprovalsPage(PageNavigator navigator) {
        super(navigator, "Approvals");
        JButton summary = actionButton("Monthly HR Summary", SidebarIcon.FILE, UITheme.ButtonStyle.SECONDARY);
        summary.addActionListener(e -> summary());
        addAction(gate(summary, Permission.EXPORT));
        table.setNoun("requests").setSearch(r -> r.type + " " + r.title + " " + r.detail);
        table.column("Type", 180, (t, i, r) -> StyledTable.badgeCell(t, i, Badges.of(r.type, Badges.BLUE)), null, r -> r.type);
        table.textColumn("Request", 560, r -> r.title, r -> r.detail, null);
        table.textColumn("Waiting since", 160, r -> HrDates.format(r.since), null, null);
        table.addFilter("All Types", Arrays.asList("Leave", "Payroll", "Contact or bank", "Letter"),
                (r, t) -> r.type.equals(t));
        table.onClick(r -> r.open.run());
        getContent().add(table, BorderLayout.CENTER);
    }

    /**
     * Name: count
     * Purpose: Counts the decisions the signed-in user can take.
     *
     * @param system the HR system
     * @return the number
     */
    static int count(HrSystem system) {
        int n = 0;
        UserAccount me = system.getCurrentUser();
        int own = me == null ? 0 : me.getEmployeeId();
        if (system.can(Permission.APPROVE_LEAVE)) {
            for (LeaveRequest r : new LeaveManager(system).getPending()) {
                n += r.getEmployeeId() == own ? 0 : 1;
            }
        }
        if (system.can(Permission.APPROVE_PAYROLL)) {
            for (PayrollRun r : system.getPayrollRuns()) {
                n += r.getStatus() == HrTypes.PayrollStatus.DRAFT && (me == null || !r.wasEditedBy(me)) ? 1 : 0;
            }
        }
        if (system.can(Permission.MANAGE_RECORDS)) {
            for (Workspace.ContactRequest r : new WorkspaceManager(system).getContactRequests()) {
                n += r.state == Workspace.State.NEW && r.employeeId != own ? 1 : 0;
            }
        }
        return n + (system.can(Permission.ISSUE_LETTERS) ? new LetterManager(system).pendingCount() : 0);
    }

    @Override
    public void refresh() {
        HrSystem s = getSystem();
        int own = s.getCurrentUser() == null ? 0 : s.getCurrentUser().getEmployeeId();
        List<Row> rows = new ArrayList<>();
        if (can(Permission.APPROVE_LEAVE)) {
            for (LeaveRequest r : new LeaveManager(s).getPending()) {
                if (r.getEmployeeId() != own) {
                    rows.add(new Row("Leave", name(r.getEmployeeId()) + " - " + r.getType().getLabel(),
                            HrDates.format(r.getStartDate()) + " - " + HrDates.format(r.getEndDate()) + ", "
                            + LegalRule.format(r.getDays()) + " day(s)" + overlap(r), r.getRequestedAt().toLocalDate(),
                            () -> decideLeave(r)));
                }
            }
        }
        if (can(Permission.APPROVE_PAYROLL)) {
            for (PayrollRun r : s.getPayrollRuns()) {
                if (r.getStatus() == HrTypes.PayrollStatus.DRAFT && (s.getCurrentUser() == null
                        || !r.wasEditedBy(s.getCurrentUser()))) {
                    rows.add(new Row("Payroll", "Payroll " + r.getMonth(), "Net BD " + PayrollManager.money(r.getTotalNet())
                            + ", prepared by " + r.getCreatedBy(), r.getCreatedAt().toLocalDate(),
                            () -> getNavigator().navigate("payroll")));
                }
            }
        }
        if (can(Permission.MANAGE_RECORDS)) {
            for (Workspace.ContactRequest r : new WorkspaceManager(s).getContactRequests()) {
                if (r.state == Workspace.State.NEW && r.employeeId != own) {
                    rows.add(new Row("Contact or bank", name(r.employeeId), changes(r), r.sent.toLocalDate(),
                            () -> decideContact(r)));
                }
            }
        }
        if (can(Permission.ISSUE_LETTERS)) {
            for (IssuedLetter.Request r : new LetterManager(s).getVisibleRequests()) {
                if (r.getStatus() == IssuedLetter.RequestStatus.PENDING) {
                    rows.add(new Row("Letter", name(r.getEmployeeId()) + " - " + r.getType(), r.getPurpose(),
                            r.getRequestedAt().toLocalDate(), () -> getNavigator().navigate("letters")));
                }
            }
        }
        table.setRows(rows);
        setTitle("Approvals  •  " + rows.size() + " waiting");
    }

    private String name(int id) {
        Employee e = getSystem().findEmployee(id);
        return e == null ? "EMP-" + id : e.getFullName();
    }

    /** Tells how many colleagues of the same department are away then. */
    private String overlap(LeaveRequest r) {
        int n = CalendarEvents.awayTogether(getSystem(), r);
        return n == 0 ? "" : "  -  " + n + " colleague(s) of the department away at the same time";
    }

    private void decideLeave(LeaveRequest r) {
        FormDialog f = new FormDialog(this, "Leave - " + name(r.getEmployeeId()), 540);
        f.note(r.getType().getLabel() + ", " + HrDates.format(r.getStartDate()) + " - " + HrDates.format(r.getEndDate())
                + ", " + LegalRule.format(r.getDays()) + " day(s)." + overlap(r) + (r.getReason().isEmpty() ? ""
                : " Reason: " + r.getReason()))
                .combo("d", "Decision", Arrays.asList("Approve", "Reject"), "Approve")
                .area("note", "Note", "", "Required for a rejection")
                .onSave("Save Decision", null, form -> new LeaveManager(getSystem()).decide(r,
                        "Approve".equals(form.getChoice("d")), form.getText("note")));
        if (f.open()) {
            getNavigator().dataChanged();
        }
    }

    private String changes(Workspace.ContactRequest r) {
        Employee e = getSystem().findEmployee(r.employeeId);
        if (e == null) {
            return "";
        }
        EmployeeProfile p = e.getProfile();
        List<String> c = new ArrayList<>();
        add(c, "Phone", p.getPhone(), r.phone);
        add(c, "E-mail", p.getEmail(), r.email);
        add(c, "Bank", p.getBankName(), r.bank);
        add(c, "IBAN", p.getIban(), r.iban);
        return String.join(";  ", c);
    }

    private static void add(List<String> list, String what, String old, String now) {
        if (!old.equals(now)) {
            list.add(what + ": " + (old.isEmpty() ? "empty" : old) + " -> " + (now.isEmpty() ? "empty" : now));
        }
    }

    private void decideContact(Workspace.ContactRequest r) {
        FormDialog f = new FormDialog(this, "Contact or Bank Change - " + name(r.employeeId), 580);
        f.note(changes(r)).note("Check a new IBAN with the employee in person or by a known phone number before approving.")
                .combo("d", "Decision", Arrays.asList("Approve", "Decline"), "Approve")
                .area("note", "Note", "", "Required when you decline")
                .onSave("Save Decision", null, form -> new WorkspaceManager(getSystem()).decideContactRequest(r,
                        "Approve".equals(form.getChoice("d")), form.getText("note")));
        if (f.open()) {
            getNavigator().dataChanged();
        }
    }

    /** One page with the figures of the last month. */
    private void summary() {
        Exporter.exportPdf(this, getSystem(), "HR summary " + YearMonth.now(), buildSummary());
    }

    /** Builds the HR summary of this month. */
    Exporter.Pdf buildSummary() {
        HrSystem s = getSystem();
        DashboardStats st = new DashboardStats(s);
        YearMonth month = YearMonth.from(HrDates.today());
        int approved = 0;
        double days = 0;
        for (LeaveRequest r : s.getLeaveRequests()) {
            if (r.getStatus() == HrTypes.ApprovalStatus.APPROVED && s.isInScope(r.getEmployeeId())
                    && YearMonth.from(r.getStartDate()).equals(month)) {
                approved++;
                days += r.getDays();
            }
        }
        int joined = 0;
        for (Employee e : s.getEmployeesInScope()) {
            LocalDate hired = e.getProfile().getHireDate();
            joined += hired != null && YearMonth.from(hired).equals(month) ? 1 : 0;
        }
        Exporter.Pdf pdf = new Exporter.Pdf("Monthly HR summary", false);
        pdf.heading("HR summary - " + month);
        pdf.paragraph("Employees: " + st.getHeadcount() + "\nJoined this month: " + joined + "\nSeparations in progress: "
                + st.getOpenOffboardingCount() + "\nBahrainisation: " + st.getBahrainisationRate() + "%");
        pdf.heading("Attendance and leave");
        pdf.paragraph("Attendance rate: " + st.getMonthAttendanceRate() + "%\nApproved leave starting this month: " + approved
                + " request(s), " + LegalRule.format(days) + " day(s)\nRequests waiting: " + st.getPendingApprovals());
        pdf.heading("Documents");
        pdf.paragraph("Documents expiring: " + st.countExpiring("Documents") + "\nContracts ending: "
                + st.countExpiring("Contracts"));
        pdf.heading("Employees by department");
        for (Map.Entry<Department, Integer> d : st.getDepartmentCounts().entrySet()) {
            if (s.getDepartmentsInScope().contains(d.getKey())) {
                pdf.paragraph(d.getKey().getName() + ": " + d.getValue());
            }
        }
        return pdf;
    }
}
