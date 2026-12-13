package hrsystem;

import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import javax.swing.JButton;

/**
 * Name: DisciplinePanel
 * Purpose: GUI class for disciplinary cases and grievances. Each case
 * moves through the lawful steps - written notice, investigation with the
 * worker's defence, decision from the closed list of penalties, written
 * notification and acknowledgement, grievance, and lifting - and the
 * business layer blocks any step that breaks Arts. 75-80.
 *
 * @author Hussain Alaskari
 * @version 3.0
 */
public class DisciplinePanel extends PagePanel {

    private static final long serialVersionUID = 1L;

    private final DataTable<DisciplinaryCase> table = new DataTable<>(62, "Search cases...");

    /**
     * Name: DisciplinePanel Constructor
     * Purpose: Builds the page.
     *
     * @param navigator page navigator
     */
    public DisciplinePanel(PageNavigator navigator) {
        super(navigator, "Discipline & Grievances");
        JButton add = actionButton("Open Case", SidebarIcon.PLUS, UITheme.ButtonStyle.PRIMARY);
        add.addActionListener(e -> openCase());
        addAction(add);
        JButton lift = actionButton("Lift Expired Penalties", SidebarIcon.REFRESH, UITheme.ButtonStyle.SECONDARY);
        lift.setToolTipText("Lift warnings after 6 months and other penalties after 12 months (Art. 77)");
        lift.addActionListener(e -> run("Lift Penalties", () -> {
            int n = new DisciplineManager(getSystem()).liftDuePenalties();
            AppDialog.showMessage(this, "Lift Penalties", n + " penalty(ies) lifted.", AppDialog.Kind.SUCCESS);
        }));
        addAction(lift);

        table.setNoun("cases").setSearch(c -> c.getFormattedId() + " " + name(c) + " " + c.getViolation());
        table.textColumn("Case", 110, DisciplinaryCase::getFormattedId, c -> HrDates.format(c.getDiscoveredDate()),
                Comparator.comparing(DisciplinaryCase::getCaseId));
        table.textColumn("Employee", 200, this::name, c -> {
            Employee e = getSystem().findEmployee(c.getEmployeeId());
            return e == null ? "" : e.getFormattedId();
        }, Comparator.comparing(this::name));
        table.textColumn("Violation", 280, DisciplinaryCase::getViolation,
                c -> "Incident " + HrDates.format(c.getIncidentDate()) + (c.isCriminalOffence() ? "  •  criminal" : ""),
                null);
        table.column("Status", 170, (t, r, c) -> StyledTable.badgeCell(t, r, Badges.caseStatus(c.getStatus())),
                Comparator.comparing(DisciplinaryCase::getStatus), c -> c.getStatus().getLabel());
        table.textColumn("Penalty", 200, c -> c.getPenalty() == null ? "-" : c.getPenalty().getLabel()
                + (c.getDeductionDays() > 0 ? " (" + c.getDeductionDays() + " d)" : ""),
                c -> c.getPenalty() == null ? null : c.getPenalty().getArticle(), null);
        table.textColumn("Next step", 230, this::nextStep, null, null);
        table.addFilter("All Statuses", Arrays.asList(HrTypes.CaseStatus.values()), (c, s) -> c.getStatus() == s);
        table.onClick(this::openActions);
        gate(table.addFooterButton("Export CSV", SidebarIcon.FILE, () -> Exporter.exportCsv(this, getSystem(),
                "Disciplinary cases", table.exportRows())), UserAccount.Permission.EXPORT);
        getContent().add(table, BorderLayout.CENTER);
    }

    private String name(DisciplinaryCase c) {
        Employee e = getSystem().findEmployee(c.getEmployeeId());
        return e == null ? "(deleted)" : e.getFullName();
    }

    private String nextStep(DisciplinaryCase c) {
        DisciplineManager dm = new DisciplineManager(getSystem());
        switch (c.getStatus()) {
            case OPEN:
                return "Give written notice (Art. 76(a))";
            case INVESTIGATION:
                return c.getInvestigationDate() == null ? "Hold investigation & hear defence"
                        : c.getProvenDate() == null ? "Close - not proven" : "Decide within 15 days (Art. 78(7))";
            case DECIDED:
                if (c.getEmployeeNotifiedDate() == null) {
                    return "Notify decision in writing";
                }
                return "Lifts " + HrDates.format(dm.getLiftDate(c)) + " (Art. 77)";
            case GRIEVANCE:
                return "Decide on grievance";
            default:
                return "-";
        }
    }

    @Override
    public void refresh() {
        List<DisciplinaryCase> list = new ArrayList<>(getSystem().getDisciplinaryCases());
        list.sort(Comparator.comparing(DisciplinaryCase::getCaseId).reversed());
        table.setRows(list);
    }

    private void openCase() {
        List<Employee> people = new ArrayList<>();
        for (Employee e : getSystem().getEmployeesInScope()) {
            if (e.getStatus().isEmployed()) {
                people.add(e);
            }
        }
        people.sort(Comparator.comparing(Employee::getFullName));
        FormDialog f = new FormDialog(this, "Open Disciplinary Case", 580);
        f.combo("emp", "Employee", people, null)
                .wideText("v", "Alleged violation", "", "Describe the act")
                .date("inc", "Incident date", HrDates.today())
                .date("disc", "Date the employer learned of it", HrDates.today())
                .check("work", "The act is connected with work (Art. 78(1))", true)
                .check("crim", "The act is a criminal offence (Art. 78(6) time limit does not apply)", false)
                .note("Safeguards enforced: no case for an act known more than 30 days (Art. 78(6)); written "
                        + "notice and a hearing before any penalty (Art. 76); penalty within 15 days of proof "
                        + "(Art. 78(7)); only the Art. 75 penalties; no fines.")
                .onSave("Open Case", "Case opened", form -> {
                    Employee e = form.getChoice("emp");
                    if (e == null) {
                        throw new IllegalArgumentException("Choose the employee.");
                    }
                    new DisciplineManager(getSystem()).open(e.getEmployeeId(), form.getText("v"),
                            form.getDate("inc"), form.getDate("disc"), form.isChecked("work"), form.isChecked("crim"));
                });
        if (f.open()) {
            getNavigator().dataChanged();
        }
    }

    private void openActions(DisciplinaryCase c) {
        DisciplineManager dm = new DisciplineManager(getSystem());
        StringBuilder sb = new StringBuilder();
        sb.append(c.getViolation()).append("\nStatus: ").append(c.getStatus().getLabel());
        if (c.getEmployeeStatement() != null && !c.getEmployeeStatement().isEmpty()) {
            sb.append("\nWorker's statement: ").append(c.getEmployeeStatement());
        }
        if (c.getFindings() != null && !c.getFindings().isEmpty()) {
            sb.append("\nFindings: ").append(c.getFindings());
        }
        if (!c.getEvidence().isEmpty()) {
            sb.append("\nEvidence: ").append(String.join("; ", c.getEvidence()));
        }
        java.time.LocalDate deadline = dm.getGrievanceDeadline(c);
        if (deadline != null && c.getStatus() == HrTypes.CaseStatus.DECIDED) {
            sb.append("\nGrievance deadline: ").append(HrDates.format(deadline)).append(" (Art. 76(d))");
        }
        sb.append("\n\nHistory:\n");
        for (String h : c.getHistory()) {
            sb.append("  ").append(h).append("\n");
        }
        List<String> options = new ArrayList<>();
        switch (c.getStatus()) {
            case OPEN:
                options.add("Record written notice");
                break;
            case INVESTIGATION:
                options.add("Record investigation & defence");
                if (c.getProvenDate() != null) {
                    options.add("Issue decision");
                }
                options.add("Close without action");
                break;
            case DECIDED:
                if (c.getEmployeeNotifiedDate() == null) {
                    options.add("Record decision notified");
                } else {
                    options.add("Record grievance");
                }
                break;
            case GRIEVANCE:
                options.add("Decide on grievance");
                break;
            default:
                break;
        }
        options.add("Add evidence");
        String choice = AppDialog.choose(this, c.getFormattedId() + " - " + name(c), sb.toString(), options,
                "Choose an action...", "Continue");
        if (choice == null) {
            return;
        }
        FormDialog f = new FormDialog(this, choice + " - " + c.getFormattedId(), 560);
        switch (choice) {
            case "Record written notice":
                f.date("d", "Date written notice given", HrDates.today())
                        .onSave("Save", null, form -> dm.notifyAllegation(c, form.getDate("d")));
                break;
            case "Record investigation & defence":
                f.date("d", "Investigation date", HrDates.today())
                        .text("inv", "Investigator", "", "Name and position")
                        .check("lvl", "Investigator is senior to the worker", true)
                        .check("oral", "Oral investigation (only for warnings)", false)
                        .area("st", "Worker's statement / defence", "", "Required")
                        .area("fi", "Findings", "", "")
                        .check("pr", "Violation proven", true)
                        .date("pd", "Date proven", HrDates.today())
                        .onSave("Save", null, form -> dm.recordInvestigation(c, form.getDate("d"), form.getText("inv"),
                                form.isChecked("lvl"), form.isChecked("oral"), form.getText("st"), form.getText("fi"),
                                form.isChecked("pr") ? form.getDate("pd") : null));
                break;
            case "Issue decision":
                f.combo("p", "Penalty (Art. 75)", Arrays.asList(HrTypes.PenaltyType.values()),
                        HrTypes.PenaltyType.WRITTEN_WARNING)
                        .number("days", "Suspension days (suspension only)", 0)
                        .date("d", "Decision date", HrDates.today())
                        .area("r", "Reasons", "", "Required")
                        .note("Suspension with deduction: max 5 days per violation and per month, 30 days a year "
                                + "(Arts. 75(4), 78(5)). Dismissal must also follow Art. 107 through Offboarding.")
                        .onSave("Issue Decision", null, form -> {
                            List<String> w = dm.decide(c, form.getChoice("p"), form.getInt("days"), form.getDate("d"),
                                    form.getText("r"));
                            if (!w.isEmpty()) {
                                AppDialog.showMessage(this, "Please Note", String.join("\n\n", w), AppDialog.Kind.WARNING);
                            }
                        });
                break;
            case "Close without action":
                f.area("r", "Reason", "", "").onSave("Close Case", null, form -> dm.closeNoAction(c, form.getText("r")));
                break;
            case "Record decision notified":
                f.date("d", "Date the worker received the decision", HrDates.today())
                        .check("ack", "Worker signed the acknowledgement", true)
                        .onSave("Save", null, form -> dm.recordDecisionNotified(c, form.getDate("d"), form.isChecked("ack")));
                break;
            case "Record grievance":
                f.date("d", "Grievance date", HrDates.today()).area("t", "Grievance", "", "Required")
                        .onSave("Save", null, form -> dm.fileGrievance(c, form.getDate("d"), form.getText("t")));
                break;
            case "Decide on grievance":
                f.check("up", "Reject the grievance (penalty stands)", true).area("o", "Outcome", "", "Required")
                        .onSave("Save", null, form -> dm.resolveGrievance(c, form.isChecked("up"), form.getText("o")));
                break;
            default:
                f.wideText("ev", "Evidence", "", "e.g. CCTV extract ref. 123")
                        .onSave("Add", null, form -> {
                            getSystem().require(UserAccount.Permission.MANAGE_DISCIPLINE);
                            c.addEvidence(form.getText("ev"));
                        });
                break;
        }
        if (f.open()) {
            getNavigator().dataChanged();
        }
    }
}
