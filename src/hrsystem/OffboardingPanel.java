package hrsystem;

import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import javax.swing.JButton;

/**
 * Name: OffboardingPanel
 * Purpose: GUI class for resignations and terminations: legal checks
 * when the separation is started, the clearance checklist (assets,
 * access, finance), the final settlement (end-of-service, leave balance,
 * notice pay, compensation, loans) with its due date, completion,
 * withdrawal and the employment certificate.
 *
 * @author Hussain Alaskari
 * @version 3.0
 */
public class OffboardingPanel extends PagePanel {

    private static final long serialVersionUID = 1L;

    private final DataTable<OffboardingCase> table = new DataTable<>(62, "Search separations...");

    /**
     * Name: OffboardingPanel Constructor
     * Purpose: Builds the page.
     *
     * @param navigator page navigator
     */
    public OffboardingPanel(PageNavigator navigator) {
        super(navigator, "Offboarding & Final Settlement");
        JButton add = actionButton("Start Separation", SidebarIcon.PLUS, UITheme.ButtonStyle.PRIMARY);
        add.addActionListener(e -> start(null));
        addAction(add);
        table.setNoun("cases").setSearch(c -> c.getFormattedId() + " " + name(c) + " " + c.getType().getLabel());
        table.textColumn("Case", 110, OffboardingCase::getFormattedId, c -> HrDates.format(c.getNoticeDate()),
                Comparator.comparing(OffboardingCase::getCaseId));
        table.textColumn("Employee", 210, this::name, c -> c.getReason(), Comparator.comparing(this::name));
        table.textColumn("Type", 230, c -> c.getType().getLabel(), c -> c.getSummaryGround() > 0
                ? "Art. 107(" + c.getSummaryGround() + ")" : c.isNoticeServed() ? "Notice served" : "Notice not served", null);
        table.textColumn("Last Day", 130, c -> HrDates.format(c.getLastWorkingDay()),
                c -> HrDates.daysUntil(c.getLastWorkingDay()) >= 0 ? HrDates.daysUntil(c.getLastWorkingDay()) + " days left"
                : "passed", Comparator.comparing(OffboardingCase::getLastWorkingDay));
        table.textColumn("Clearance", 110, c -> c.getClearedCount() + " / " + c.getChecklist().size(), null, null);
        table.textColumn("Settlement", 150, c -> c.getSettlement() == null ? "-" : can(UserAccount.Permission.VIEW_SALARY)
                ? "BD " + PayrollManager.money(c.getSettlement().getTotal()) : "Confidential",
                c -> c.getSettlement() == null ? null : "Due " + HrDates.format(c.getSettlement().getDueDate()), null);
        table.column("Stage", 150, (t, r, c) -> StyledTable.badgeCell(t, r, Badges.stage(c.getStage())),
                Comparator.comparing(OffboardingCase::getStage), c -> c.getStage().getLabel());
        table.addFilter("All Stages", Arrays.asList(OffboardingCase.Stage.values()), (c, s) -> c.getStage() == s);
        table.onClick(this::actions);
        gate(table.addFooterButton("Export CSV", SidebarIcon.FILE, () -> Exporter.exportCsv(this, getSystem(),
                "Offboarding cases", table.exportRows())), UserAccount.Permission.EXPORT);
        getContent().add(table, BorderLayout.CENTER);
    }

    private String name(OffboardingCase c) {
        Employee e = getSystem().findEmployee(c.getEmployeeId());
        return e == null ? "(deleted)" : e.getFullName();
    }

    @Override
    public void refresh() {
        List<OffboardingCase> list = new ArrayList<>(getSystem().getOffboardingCases());
        list.sort(Comparator.comparing(OffboardingCase::getCaseId).reversed());
        table.setRows(list);
    }

    /**
     * Name: start
     * Purpose: Opens the separation form.
     *
     * @param employee pre-selected employee, or null
     */
    void start(Employee employee) {
        HrSystem system = getSystem();
        List<Employee> people = new ArrayList<>();
        for (Employee e : system.getEmployeesInScope()) {
            if (e.getStatus().isEmployed()) {
                people.add(e);
            }
        }
        people.sort(Comparator.comparing(Employee::getFullName));
        List<Integer> grounds = new ArrayList<>();
        for (int i = 0; i <= 11; i++) {
            grounds.add(i);
        }
        FormDialog f = new FormDialog(this, "Start Separation", 600);
        f.combo("emp", "Employee", people, employee)
                .combo("type", "Separation type", Arrays.asList(HrTypes.SeparationType.values()),
                        HrTypes.SeparationType.RESIGNATION)
                .date("notice", "Notice / decision date", HrDates.today())
                .date("last", "Last working day", HrDates.today().plusDays(30))
                .date("ministry", "Ministry told on (closure or downsizing only)", null)
                .combo("ground", "Art. 107 ground (summary dismissal only)", grounds, 0)
                .check("served", "Notice period is worked or honoured", true)
                .check("arb", "Termination is arbitrary (Arts. 104-105) - adds 50% compensation", false)
                .area("reason", "Reason / details", "", "")
                .note("Notice is at least 30 days (Art. 99) and 1 day in probation (Art. 21(b)). No termination "
                        + "during leave (Art. 102) or maternity leave (Art. 33). Art. 107 grounds: 1 false identity, 2 "
                        + "serious loss, 3 safety breach, 4 absence, 5 essential duties, 6 secrets, 7 conviction, "
                        + "8 intoxication, 9 assault, 10 strike rules, 11 unfit for work.")
                .onSave("Check & Start", null, form -> {
                    Employee e = form.getChoice("emp");
                    if (e == null) {
                        throw new IllegalArgumentException("Choose the employee.");
                    }
                    OffboardingManager om = new OffboardingManager(system);
                    HrTypes.SeparationType type = form.getChoice("type");
                    int ground = form.<Integer>getChoice("ground");
                    if (type == HrTypes.SeparationType.CLOSURE) {
                        OffboardingManager.checkClosure(form.getOptionalDate("ministry"), form.getDate("notice"));
                    }
                    List<String> warnings = om.check(e, type, form.getDate("notice"), form.getDate("last"), ground,
                            form.isChecked("served"));
                    if (!warnings.isEmpty() && !AppDialog.confirm(this, "Legal Checks", String.join("\n\n", warnings)
                            + "\n\nStart the separation?", "Start", true, null, null)) {
                        throw new IllegalArgumentException("Not started - review the points above.");
                    }
                    if (type == HrTypes.SeparationType.CLOSURE) {
                        om.startClosure(e.getEmployeeId(), form.getOptionalDate("ministry"), form.getDate("notice"),
                                form.getDate("last"), form.getText("reason"), form.isChecked("served"));
                        return;
                    }
                    om.start(e.getEmployeeId(), type, form.getDate("notice"), form.getDate("last"), form.getText("reason"),
                            ground, form.isChecked("served"), form.isChecked("arb"));
                });
        if (f.open()) {
            getNavigator().dataChanged();
        }
    }

    private void actions(OffboardingCase c) {
        OffboardingManager om = new OffboardingManager(getSystem());
        Employee e = getSystem().findEmployee(c.getEmployeeId());
        StringBuilder sb = new StringBuilder();
        sb.append(c.getType().getLabel()).append(", last working day ").append(HrDates.format(c.getLastWorkingDay()))
                .append("\nStage: ").append(c.getStage().getLabel()).append("\n\nClearance:\n");
        for (HrRecords.ClearanceItem item : c.getChecklist()) {
            sb.append(item.isCleared() ? "  [x] " : "  [ ] ").append(item.getItem())
                    .append(item.isCleared() ? " - " + item.getClearedBy() : "").append("\n");
        }
        boolean open = c.getStage() == OffboardingCase.Stage.IN_PROGRESS
                || c.getStage() == OffboardingCase.Stage.SETTLEMENT_READY;
        List<String> options = new ArrayList<>();
        if (open) {
            options.add("Update clearance checklist");
            if (can(UserAccount.Permission.VIEW_SALARY)) {
                options.add("Calculate final settlement");
            }
            if (c.getSettlement() != null) {
                options.add("Complete separation");
            }
            options.add("Withdraw");
        }
        if (c.getSettlement() != null && can(UserAccount.Permission.VIEW_SALARY)) {
            options.add("View / export settlement");
        }
        if (e != null) {
            options.add("Employment certificate");
            options.add("Open employee profile");
        }
        String choice = AppDialog.choose(this, c.getFormattedId() + " - " + name(c), sb.toString(), options,
                "Choose an action...", "Continue");
        if (choice == null) {
            return;
        }
        switch (choice) {
            case "Update clearance checklist": {
                FormDialog f = new FormDialog(this, "Clearance - " + name(c), 520);
                for (int i = 0; i < c.getChecklist().size(); i++) {
                    f.check("c" + i, c.getChecklist().get(i).getItem(), c.getChecklist().get(i).isCleared());
                }
                if (e != null && e.getProfile().getUnreturnedAssets() > 0) {
                    f.note(e.getProfile().getUnreturnedAssets() + " asset(s) still assigned in the employee file.");
                }
                f.onSave("Save", null, form -> {
                    for (int i = 0; i < c.getChecklist().size(); i++) {
                        if (form.isChecked("c" + i) != c.getChecklist().get(i).isCleared()) {
                            om.setCleared(c, i, form.isChecked("c" + i));
                        }
                    }
                });
                if (f.open()) {
                    getNavigator().dataChanged();
                }
                break;
            }
            case "Calculate final settlement":
                if (run("Final Settlement", () -> om.saveSettlement(c))) {
                    showSettlement(c);
                }
                break;
            case "View / export settlement":
                showSettlement(c);
                break;
            case "Complete separation":
                if (AppDialog.confirm(this, "Complete Separation", "Mark " + name(c) + " as separated on "
                        + HrDates.format(c.getLastWorkingDay()) + "? Pending leave is cancelled and the leave balance "
                        + "is recorded as settled.", "Complete", true, null, null)) {
                    run("Complete Separation", () -> om.complete(c));
                }
                break;
            case "Withdraw": {
                FormDialog f = new FormDialog(this, "Withdraw " + c.getFormattedId(), 480);
                f.area("r", "Reason", "", "e.g. resignation withdrawn with employer's agreement")
                        .onSave("Withdraw", null, form -> om.withdraw(c, form.getText("r")));
                if (f.open()) {
                    getNavigator().dataChanged();
                }
                break;
            }
            case "Employment certificate":
                certificate(e);
                break;
            default:
                getNavigator().showEmployeeDetails(e);
                break;
        }
    }

    private void showSettlement(OffboardingCase c) {
        FinalSettlement s = c.getSettlement();
        StringBuilder sb = new StringBuilder();
        sb.append("Service: ").append(LegalRule.format(s.getServiceYears())).append(" years   Wage base (Art. 47): BD ")
                .append(PayrollManager.money(s.getWageBase())).append("\n\n");
        for (FinalSettlement.Line l : s.getLines()) {
            sb.append(l.getItem()).append(": BD ").append(PayrollManager.money(l.getAmount())).append("\n    ")
                    .append(l.getBasis()).append("\n");
        }
        sb.append("\nTOTAL PAYABLE: BD ").append(PayrollManager.money(s.getTotal())).append("\nDue by: ")
                .append(HrDates.format(s.getDueDate())).append("\n");
        if (!s.getWarnings().isEmpty()) {
            sb.append("\nPlease check:\n");
            for (String w : s.getWarnings()) {
                sb.append("  - ").append(w).append("\n");
            }
        }
        if (AppDialog.confirm(this, "Final Settlement - " + name(c), sb.toString(), "Export PDF", false, null, null)) {
            Exporter.Pdf pdf = new Exporter.Pdf("Final Settlement " + c.getFormattedId(), false);
            pdf.heading("Final Settlement - " + name(c)).paragraph(sb.toString());
            Exporter.exportPdf(this, getSystem(), "Final settlement " + name(c), pdf);
        }
    }

    /**
     * Name: certificate
     * Purpose: Generates and optionally exports an employment certificate.
     *
     * @param e the employee
     */
    void certificate(Employee e) {
        FormDialog f = new FormDialog(this, "Employment Certificate", 460);
        f.check("sal", "Include monthly salary (only at the employee's request)", false)
                .onSave("Generate", null, form -> { });
        if (!f.open()) {
            return;
        }
        boolean salary = f.isChecked("sal") && can(UserAccount.Permission.VIEW_SALARY);
        String text = new OffboardingManager(getSystem()).certificate(e, salary);
        getNavigator().dataChanged();
        if (AppDialog.confirm(this, "Employment Certificate", text, "Export PDF", false, null, null)) {
            Exporter.Pdf pdf = new Exporter.Pdf("Employment Certificate", false);
            pdf.heading("Employment Certificate").paragraph(text);
            Exporter.exportPdf(this, getSystem(), "Certificate " + e.getFullName(), pdf);
        }
    }
}
