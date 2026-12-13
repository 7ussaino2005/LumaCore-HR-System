package hrsystem;

import java.awt.BorderLayout;
import java.awt.Font;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import javax.swing.JButton;

/**
 * Name: LeavePanel
 * Purpose: GUI class for the leave module: all requests with filters,
 * the approval queue, leave balances, new requests (validated against the
 * Labour Law), approval / rejection with reasons, cancellation, leave
 * encashment and export. Self-service users see only their own leave.
 *
 * @author Hussain Alaskari
 * @version 3.0
 */
public class LeavePanel extends PagePanel {

    private static final long serialVersionUID = 1L;

    private final DataTable<LeaveRequest> requests = new DataTable<>(62,
            "Search by employee, type or request number...");
    private final DataTable<Employee> balances = new DataTable<>(58, "Search employees...");
    private final FlatTabs tabs = new FlatTabs();
    private final JButton standIn = actionButton("Stand-in", SidebarIcon.USERS, UITheme.ButtonStyle.SECONDARY);

    /**
     * Name: LeavePanel Constructor
     * Purpose: Builds the page.
     *
     * @param navigator page navigator
     */
    public LeavePanel(PageNavigator navigator) {
        super(navigator, "Leave Management");
        JButton add = actionButton("New Request", SidebarIcon.PLUS, UITheme.ButtonStyle.PRIMARY);
        add.addActionListener(e -> newRequest(null));
        addAction(add);
        standIn.setToolTipText("Choose a colleague who approves leave while you are away");
        standIn.addActionListener(e -> chooseStandIn());
        addAction(standIn);
        JButton calendar = actionButton("Calendar", SidebarIcon.CALENDAR, UITheme.ButtonStyle.SECONDARY);
        calendar.setToolTipText("See who is away in the calendar");
        calendar.addActionListener(e -> getNavigator().navigate("calendar"));
        addAction(calendar);

        requests.setNoun("requests").setSearch(r -> r.getFormattedId() + " " + name(r.getEmployeeId())
                + " " + r.getType().getLabel());
        requests.textColumn("Request", 110, LeaveRequest::getFormattedId,
                r -> HrDates.format(r.getRequestedAt().toLocalDate()), Comparator.comparing(LeaveRequest::getRequestId));
        requests.column("Employee", 230, (t, row, r) -> {
            Employee e = getSystem().findEmployee(r.getEmployeeId());
            return StyledTable.textCell(t, row, null, name(r.getEmployeeId()),
                    e == null ? "" : deptName(e), UITheme.TEXT);
        }, Comparator.comparing(r -> name(r.getEmployeeId())), r -> name(r.getEmployeeId()));
        requests.column("Type", 200, (t, row, r) -> StyledTable.badgeCell(t, row,
                Badges.of(r.getType().getLabel(), r.getType().isPaid() ? Badges.BLUE : Badges.GREY)),
                Comparator.comparing(LeaveRequest::getType), r -> r.getType().getLabel());
        requests.textColumn("Dates", 200, r -> HrDates.format(r.getStartDate()) + " - "
                + HrDates.format(r.getEndDate()), r -> LegalRule.format(r.getDays()) + " day(s)  •  "
                + r.getType().getArticle(), Comparator.comparing(LeaveRequest::getStartDate));
        requests.column("Status", 120, (t, row, r) -> StyledTable.badgeCell(t, row,
                Badges.approval(r.getStatus())), Comparator.comparing(LeaveRequest::getStatus),
                r -> r.getStatus().getLabel());
        requests.textColumn("Decision", 180, r -> r.getDecidedBy() == null ? "-" : r.getDecidedBy(),
                r -> r.getDecisionNote(), null);
        requests.addFilter("All Statuses", Arrays.asList(HrTypes.ApprovalStatus.values()),
                (r, s) -> r.getStatus() == s);
        requests.addFilter("All Types", Arrays.asList(HrTypes.LeaveType.values()), (r, s) -> r.getType() == s);
        requests.onClick(this::openRequest);
        gate(requests.addFooterButton("Export CSV", SidebarIcon.FILE, () -> Exporter.exportCsv(this,
                getSystem(), "Leave requests", requests.exportRows())), UserAccount.Permission.EXPORT);

        balances.setNoun("employees").setSearch(e -> e.getFullName() + " " + e.getFormattedId());
        balances.textColumn("Employee", 240, Employee::getFullName, this::deptName,
                Comparator.comparing(Employee::getFullName));
        balances.textColumn("Annual Accrued", 150, e -> LegalRule.format(bal(e).getAccrued()),
                e -> "2.5 days per month (Art. 58)", null);
        balances.textColumn("Taken / Paid out", 150, e -> LegalRule.format(bal(e).getTaken()) + " / "
                + LegalRule.format(bal(e).getEncashed()), null, null);
        balances.column("Remaining", 130, (t, row, e) -> {
            double r = bal(e).getRemaining();
            return StyledTable.badgeCell(t, row, Badges.of(LegalRule.format(r) + " days",
                    r < 0 ? Badges.RED : r > 45 ? Badges.AMBER : Badges.GREEN));
        }, Comparator.comparingDouble(e -> bal(e).getRemaining()), e -> LegalRule.format(bal(e).getRemaining()));
        balances.textColumn("Sick (this year)", 150, e -> LegalRule.format(new LeaveManager(getSystem())
                .daysUsed(e.getEmployeeId(), HrTypes.LeaveType.SICK, HrDates.today().getYear(), false, null))
                + " / 55 days", e -> "15 full, 20 half, 20 unpaid (Art. 65)", null);
        balances.onClick(this::openBalance);
        gate(balances.addFooterButton("Export CSV", SidebarIcon.FILE, () -> Exporter.exportCsv(this,
                getSystem(), "Leave balances", balances.exportRows())), UserAccount.Permission.EXPORT);

        tabs.addTab("Requests", requests);
        tabs.addTab("Balances", balances);
        getContent().add(tabs, BorderLayout.CENTER);
    }

    private LeaveManager.LeaveBalance bal(Employee e) {
        return new LeaveManager(getSystem()).getAnnualBalance(e, HrDates.today());
    }

    private String name(int id) {
        Employee e = getSystem().findEmployee(id);
        return e == null ? "EMP-" + id + " (deleted)" : e.getFullName();
    }

    private String deptName(Employee e) {
        Department d = getSystem().getDepartmentOf(e);
        return e.getFormattedId() + (d == null ? "" : "  •  " + d.getName());
    }

    @Override
    protected boolean isSelfService() {
        return PageAccess.isPersonal(getSystem(), "leave");
    }

    @Override
    public void refresh() {
        standIn.setVisible(getSystem().getCurrentUser() != null
                && getSystem().getCurrentUser().getRole() == HrTypes.Role.DEPARTMENT_MANAGER);
        List<LeaveRequest> list = new ArrayList<>();
        UserAccount u = getSystem().getCurrentUser();
        for (LeaveRequest r : getSystem().getLeaveRequests()) {
            if (isSelfService() ? r.getEmployeeId() == u.getEmployeeId()
                    : getSystem().isInScope(r.getEmployeeId())) {
                list.add(r);
            }
        }
        list.sort(Comparator.comparing(LeaveRequest::getRequestId).reversed());
        requests.setRows(list);
        List<Employee> emps = new ArrayList<>();
        for (Employee e : getSystem().getEmployeesInScope()) {
            if (e.getStatus().isEmployed() && (!isSelfService() || e.getEmployeeId() == u.getEmployeeId())) {
                emps.add(e);
            }
        }
        balances.setRows(emps);
        setTitle(isSelfService() ? "My Leave" : "Leave Management  •  "
                + new LeaveManager(getSystem()).getPending().size() + " pending");
    }

    /**
     * Name: newRequest
     * Purpose: Opens the leave request form.
     *
     * @param employee pre-selected employee, or null
     */
    void newRequest(Employee employee) {
        HrSystem system = getSystem();
        List<Employee> people = new ArrayList<>();
        for (Employee e : system.getEmployeesInScope()) {
            if (e.getStatus().isEmployed() && (!isSelfService()
                    || e.getEmployeeId() == system.getCurrentUser().getEmployeeId())) {
                people.add(e);
            }
        }
        people.sort(Comparator.comparing(Employee::getFullName));
        if (people.isEmpty()) {
            AppDialog.showError(this, "New Leave Request", "There are no employees to request leave for.");
            return;
        }
        FormDialog f = new FormDialog(this, "New Leave Request", 560);
        f.combo("emp", "Employee", people, employee != null ? employee : people.get(0))
                .combo("type", "Leave type", Arrays.asList(HrTypes.LeaveType.values()), HrTypes.LeaveType.ANNUAL)
                .date("from", "First day", HrDates.today().plusDays(1))
                .date("to", "Last day", HrDates.today().plusDays(1))
                .wideText("att", "Medical certificate / attachment reference", "", "Required for sick leave")
                .area("reason", "Reason", "", "Optional")
                .note("Annual leave accrues at 2.5 days per month (Art. 58); emergency leave is max 2 days at a time "
                        + "and 6 a year (Art. 59(b)); sick leave needs 3 months' service and a certificate (Art. 65); "
                        + "Hajj leave is 14 working days once after 5 years (Art. 67). The system checks these rules.")
                .onSave("Submit Request", "Leave request submitted", form -> {
                    Employee e = form.getChoice("emp");
                    new LeaveManager(system).submit(e.getEmployeeId(), form.getChoice("type"),
                            form.getDate("from"), form.getDate("to"), form.getText("reason"), form.getText("att"));
                });
        if (f.open()) {
            getNavigator().dataChanged();
        }
    }

    private void openRequest(LeaveRequest r) {
        HrSystem system = getSystem();
        Employee e = system.findEmployee(r.getEmployeeId());
        StringBuilder sb = new StringBuilder();
        sb.append(r.getType().getLabel()).append(" (").append(r.getType().getArticle()).append(")\n")
                .append(HrDates.format(r.getStartDate())).append(" - ").append(HrDates.format(r.getEndDate()))
                .append(", ").append(LegalRule.format(r.getDays())).append(" chargeable day(s)\n")
                .append("Status: ").append(r.getStatus().getLabel()).append("\n");
        if (!r.getReason().isEmpty()) {
            sb.append("Reason: ").append(r.getReason()).append("\n");
        }
        if (!r.getAttachment().isEmpty()) {
            sb.append("Attachment: ").append(r.getAttachment()).append("\n");
        }
        if (e != null && (r.getType() == HrTypes.LeaveType.ANNUAL || r.getType() == HrTypes.LeaveType.EMERGENCY)) {
            sb.append("Annual balance: ").append(LegalRule.format(bal(e).getRemaining())).append(" days\n");
        }
        sb.append("\nHistory:\n");
        for (String h : r.getHistory()) {
            sb.append("  ").append(h).append("\n");
        }
        if (r.getStatus() == HrTypes.ApprovalStatus.PENDING && can(UserAccount.Permission.APPROVE_LEAVE)) {
            String choice = AppDialog.choose(this, r.getFormattedId() + " - " + name(r.getEmployeeId()),
                    sb.toString(), Arrays.asList("Approve", "Reject", "Cancel request"), "Choose an action...", "Continue");
            if ("Approve".equals(choice)) {
                run("Approve Leave", () -> new LeaveManager(system).decide(r, true, ""));
            } else if ("Reject".equals(choice)) {
                FormDialog f = new FormDialog(this, "Reject " + r.getFormattedId(), 520);
                f.area("note", "Reason for rejection", "", "Required - the employee will see this")
                        .onSave("Reject", null, form -> new LeaveManager(system).decide(r, false, form.getText("note")));
                if (f.open()) {
                    getNavigator().dataChanged();
                }
            } else if ("Cancel request".equals(choice)) {
                run("Cancel Leave", () -> new LeaveManager(system).cancel(r, "Cancelled by HR"));
            }
        } else if (r.isActive() && (isSelfService() || can(UserAccount.Permission.MANAGE_LEAVE))
                && r.getStartDate().isAfter(HrDates.today())) {
            if (AppDialog.confirm(this, r.getFormattedId(), sb + "\nCancel this request?", "Cancel Request",
                    true, null, null)) {
                run("Cancel Leave", () -> new LeaveManager(system).cancel(r, "Cancelled"));
            }
        } else {
            AppDialog.showMessage(this, r.getFormattedId() + " - " + name(r.getEmployeeId()), sb.toString(),
                    AppDialog.Kind.INFO);
        }
    }

    private void openBalance(Employee e) {
        LeaveManager lm = new LeaveManager(getSystem());
        StringBuilder sb = new StringBuilder();
        for (String[] row : lm.getEntitlementSummary(e, HrDates.today().getYear())) {
            sb.append(row[0]).append(": entitlement ").append(row[1]).append("; used ").append(row[2])
                    .append("; remaining ").append(row[3]).append("\n");
        }
        if (e.getProfile().getLeaveSettledUntil() != null) {
            sb.append("\nLeave settled up to ").append(HrDates.format(e.getProfile().getLeaveSettledUntil()));
        }
        List<String> options = new ArrayList<>(Arrays.asList("New leave request"));
        if (can(UserAccount.Permission.MANAGE_PAYROLL) && !isSelfService()) {
            options.add("Pay out (encash) leave balance");
        }
        String choice = AppDialog.choose(this, "Leave Entitlements - " + e.getFullName(), sb.toString(),
                options, "Choose an action...", "Continue");
        if ("New leave request".equals(choice)) {
            newRequest(e);
        } else if (choice != null) {
            LeaveManager.LeaveBalance b = lm.getAnnualBalance(e, HrDates.today());
            FormDialog f = new FormDialog(this, "Encash Leave - " + e.getFullName(), 520);
            f.number("days", "Days to pay out", Math.max(0, Math.floor(b.getAvailable())))
                    .note("Art. 59(c): the leave balance must be settled at least every two years. Paid at the "
                            + "Art. 47 wage (basic + social allowance) / 30 per day. Available: "
                            + LegalRule.format(b.getAvailable()) + " days.")
                    .onSave("Pay Out", null, form -> {
                        double amount = new EmployeeRecordsManager(getSystem()).encashLeave(e.getEmployeeId(),
                                form.getNumber("days"));
                        AppDialog.showMessage(this, "Leave Encashed", "Amount payable: BD "
                                + PayrollManager.money(amount), AppDialog.Kind.SUCCESS);
                    });
            if (f.open()) {
                getNavigator().dataChanged();
            }
        }
    }

    /** Lets a department manager name a colleague for an absence. */
    private void chooseStandIn() {
        WorkspaceManager w = new WorkspaceManager(getSystem());
        Workspace.StandIn now = w.getMyStandIn();
        if (now != null) {
            if (AppDialog.confirm(this, "Stand-in", now.standIn + " approves leave for your department from "
                    + HrDates.format(now.from) + " to " + HrDates.format(now.to) + ".", "End It Now", true, null, null)) {
                run("Stand-in", w::endStandIn);
            }
            return;
        }
        UserAccount me = getSystem().getCurrentUser();
        java.util.List<UserAccount> team = new java.util.ArrayList<>();
        for (UserAccount u : getSystem().getUsers()) {
            if (u != me && u.isActive() && getSystem().findEmployee(u.getEmployeeId()) != null
                    && getSystem().isInScope(u.getEmployeeId())) {
                team.add(u);
            }
        }
        FormDialog f = new FormDialog(this, "Choose a Stand-in", 540);
        f.note("This colleague can approve leave for your department only during these dates. It is written in the audit log.")
                .combo("who", "Colleague", team, null).date("from", "From", HrDates.today())
                .date("to", "Until", HrDates.today().plusDays(7)).onSave("Save", null, form -> {
                    if (form.getChoice("who") == null) {
                        throw new IllegalArgumentException("Choose a colleague.");
                    }
                    w.setStandIn(form.getChoice("who"), form.getDate("from"), form.getDate("to"));
                });
        if (f.open()) {
            getNavigator().dataChanged();
        }
    }
}
