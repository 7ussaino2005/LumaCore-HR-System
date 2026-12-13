package hrsystem;

import hrsystem.UserAccount.Permission;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * Name: EmployeeRecordPanel
 * Purpose: GUI class - the full HR file of one employee: personal data,
 * job and allowances, contract and renewal, training, reviews, equipment,
 * salary advances and history. It is shown on the employee page and saves
 * through EmployeeRecordsManager, which checks every permission again.
 *
 * @author Hussain Alaskari
 * @version 6.0
 */
final class EmployeeRecordPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final PageNavigator navigator;
    private final FlatTabs tabs = new FlatTabs();
    private Employee employee;

    /**
     * Name: EmployeeRecordPanel Constructor
     *
     * @param navigator page navigator
     */
    EmployeeRecordPanel(PageNavigator navigator) {
        super(new BorderLayout());
        this.navigator = navigator;
        setOpaque(false);
        add(tabs, BorderLayout.NORTH);
        EasyClick.onEvery(tabs, e -> {
            if (e.getY() < FlatTabs.HEIGHT * 2) {
                tabs.showBody();
            }
        });
    }

    private HrSystem system() {
        return navigator.getSystem();
    }

    private EmployeeRecordsManager records() {
        return new EmployeeRecordsManager(system());
    }

    private static String text(String s) {
        return s == null || s.isEmpty() ? "Not recorded" : s;
    }

    /**
     * Name: show
     * Purpose: Shows the file of an employee, if the user may see it.
     *
     * @param e the employee, or null
     */
    void show(Employee e) {
        boolean other = employee != e;
        employee = e;
        int tab = other ? 0 : tabs.getSelectedIndex();
        tabs.removeAll();
        boolean own = e != null && system().getCurrentUser() != null
                && system().getCurrentUser().getEmployeeId() == e.getEmployeeId();
        boolean staff = e != null && system().isInScope(e.getEmployeeId())
                && (system().can(Permission.MANAGE_RECORDS) || system().can(Permission.EDIT_EMPLOYEES));
        setVisible(own || staff);
        if (!own && !staff) {
            return;
        }
        boolean edit = system().can(Permission.EDIT_EMPLOYEES) && staff;
        boolean pay = PageAccess.maySeePay(system(), e);
        EmployeeProfile p = e.getProfile();
        personal(p, edit);
        job(p, edit, pay);
        contract(p, edit);
        training(p, edit);
        reviews(p, edit);
        assets(p, edit);
        if (pay) {
            advances(p);
        }
        history(p);
        if (tab >= 0 && tab < tabs.getTabCount()) {
            tabs.setSelectedIndex(tab);
        }
    }

    private void tab(String title, Component body, JButton... buttons) {
        JPanel page = new JPanel(new BorderLayout());
        page.setBackground(UITheme.SURFACE);
        page.setBorder(BorderFactory.createEmptyBorder(6, 12, 10, 12));
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4));
        bar.setOpaque(false);
        for (JButton b : buttons) {
            if (b != null) {
                bar.add(b);
            }
        }
        if (bar.getComponentCount() > 0) {
            page.add(bar, BorderLayout.NORTH);
        }
        page.add(body, BorderLayout.CENTER);
        tabs.addTab(title, page);
    }

    private static JButton button(boolean show, String text, Runnable action) {
        if (!show) {
            return null;
        }
        JButton b = UITheme.button(text, UITheme.ButtonStyle.SECONDARY);
        b.addActionListener(e -> action.run());
        return b;
    }

    private JPanel rows() {
        JPanel p = HomeDashboardPanel.vlist();
        p.setBorder(BorderFactory.createEmptyBorder(4, 18, 12, 18));
        return p;
    }

    private static JPanel orEmpty(JPanel list, String text) {
        if (list.getComponentCount() == 0) {
            JLabel icon = new JLabel(SidebarIcon.of(SidebarIcon.FILE, UITheme.PLACEHOLDER, 34));
            JLabel note = UITheme.label(text, Font.PLAIN, 14, UITheme.TEXT_MUTED);
            icon.setAlignmentX(CENTER_ALIGNMENT);
            note.setAlignmentX(CENTER_ALIGNMENT);
            note.setBorder(BorderFactory.createEmptyBorder(8, 0, 20, 0));
            list.add(icon);
            list.add(note);
        }
        return list;
    }

    private void open(FormDialog f) {
        if (f.open()) {
            navigator.dataChanged();
        }
    }

    private int id() {
        return employee.getEmployeeId();
    }

    private FormDialog form(String title) {
        return new FormDialog(this, title + " - " + employee.getFullName(), 620);
    }

    // ---- Tabs -------------------------------------------------------------

    private void personal(EmployeeProfile p, boolean edit) {
        tab("Personal", PagePanel.detailGrid(4, "CPR number", text(p.getCpr()), "Date of birth",
                HrDates.format(p.getDateOfBirth()), "Nationality", p.getNationality() == null ? "Not recorded"
                : p.getNationality().getLabel() + (p.getCountryOfNationality().isEmpty()
                || p.getCountryOfNationality().equals(p.getNationality().getLabel()) ? "" : " - "
                + p.getCountryOfNationality()), "Phone", text(p.getPhone()), "E-mail", text(p.getEmail()), "Bank",
                text(p.getBankName()), "IBAN", text(p.getIban()), "Emergency contact", p.getEmergencyName().isEmpty()
                ? "Not recorded" : p.getEmergencyName() + " (" + p.getEmergencyRelation() + ") " + p.getEmergencyPhone()),
                button(edit, "Edit Personal Data", () -> open(form("Personal Data")
                        .text("cpr", "CPR number", p.getCpr(), "9 digits").date("dob", "Date of birth", p.getDateOfBirth())
                        .combo("nat", "Nationality", Arrays.asList(HrTypes.Nationality.values()), p.getNationality())
                        .text("country", "Country", p.getCountryOfNationality(), "")
                        .combo("faith", "Muslim provisions (Hajj and Ramadan hours)", Arrays.asList("Not recorded", "Yes",
                                "No"), p.getMuslimProvisions() == null ? "Not recorded" : p.getMuslimProvisions() ? "Yes" : "No")
                        .onSave("Save", null, f -> records().updatePersonal(id(), f.getText("cpr"), f.getOptionalDate("dob"),
                                f.getChoice("nat"), f.getText("country"), "Not recorded".equals(f.getChoice("faith")) ? null
                                : "Yes".equals(f.getChoice("faith")))))),
                button(edit, "Edit Contact and Bank", () -> open(form("Contact and Bank")
                        .text("phone", "Phone", p.getPhone(), "+973 ...").text("email", "E-mail", p.getEmail(), "")
                        .text("bank", "Bank", p.getBankName(), "").text("iban", "IBAN", p.getIban(), "BH..")
                        .section("Emergency contact").text("en", "Name", p.getEmergencyName(), "")
                        .text("er", "Relation", p.getEmergencyRelation(), "").text("ep", "Phone", p.getEmergencyPhone(), "")
                        .onSave("Save", null, f -> records().updateContact(id(), f.getText("phone"), f.getText("email"),
                                f.getText("bank"), f.getText("iban"), f.getText("en"), f.getText("er"), f.getText("ep"))))));
    }

    private void job(EmployeeProfile p, boolean edit, boolean pay) {
        List<String> facts = new ArrayList<>(Arrays.asList("Job title", text(p.getJobTitle()), "Start date",
                HrDates.format(p.getHireDate()), "Status", p.getStatus().getLabel(), "Service", p.getHireDate() == null
                ? "-" : HrDates.describeService(p.getHireDate(), HrDates.today())));
        if (pay) {
            facts.addAll(Arrays.asList("Monthly gross pay", money(employee.getMonthlyGross()), "Housing allowance",
                    money(p.getHousingAllowance()), "Transport allowance", money(p.getTransportAllowance()),
                    "Social and other allowances", money(p.getSocialAllowance() + p.getOtherAllowance())));
        }
        tab("Job & Pay", PagePanel.detailGrid(4, facts.toArray(new String[0])),
                button(edit && pay, "Edit Job and Allowances", () -> open(form("Job and Allowances")
                        .text("job", "Job title", p.getJobTitle(), "").date("hire", "Start date", p.getHireDate())
                        .section("Monthly allowances (BD)").number("h", "Housing", p.getHousingAllowance())
                        .number("t", "Transport", p.getTransportAllowance()).number("s", "Social", p.getSocialAllowance())
                        .number("o", "Other", p.getOtherAllowance())
                        .wideText("why", "Reason for a pay change", "", "e.g. yearly review")
                        .onSave("Save", null, f -> records().updateEmployment(id(), f.getText("job"), f.getOptionalDate("hire"),
                                f.getNumber("h"), f.getNumber("t"), f.getNumber("s"), f.getNumber("o"), f.getText("why"))))),
                button(edit && employee.getStatus().isEmployed(), "Change Status", () -> {
                    List<HrTypes.EmploymentStatus> all = new ArrayList<>(Arrays.asList(HrTypes.EmploymentStatus.values()));
                    all.removeIf(s -> !s.isEmployed());
                    open(form("Change Status").combo("s", "Status", all, p.getStatus()).wideText("why", "Reason", "", "")
                            .onSave("Save", null, f -> records().changeStatus(id(), f.getChoice("s"), f.getText("why"))));
                }));
    }

    private static String money(double v) {
        return "BD " + PayrollManager.money(v);
    }

    private void contract(EmployeeProfile p, boolean edit) {
        Contract c = p.getContract();
        JPanel body = c == null ? orEmpty(rows(), "No contract is recorded yet.") : PagePanel.detailGrid(4,
                "Type", c.getType().getLabel(), "Job title", text(c.getJobTitle()), "Start", HrDates.format(c.getStartDate()),
                "End", c.getEndDate() == null ? "No end date" : HrDates.format(c.getEndDate()) + " (" + c.daysToExpiry()
                + " days)", "Probation", c.getProbationMonths() + " months, until " + HrDates.format(c.getProbationEnd()),
                "Notice", c.getNoticeDays() + " days", "Changes", c.getAmendments().isEmpty() ? "None"
                : c.getAmendments().get(c.getAmendments().size() - 1).getDescription(), "", "");
        tab("Contract", body, button(edit, c == null ? "Add Contract" : "Edit Contract", () -> open(form("Contract")
                .combo("type", "Type", Arrays.asList(HrTypes.ContractType.values()), c == null ? null : c.getType())
                .text("job", "Job title", c == null ? p.getJobTitle() : c.getJobTitle(), "")
                .date("from", "Start date", c == null ? p.getHireDate() : c.getStartDate())
                .date("to", "End date (fixed term only)", c == null ? null : c.getEndDate())
                .number("prob", "Probation (months)", c == null ? 3 : c.getProbationMonths())
                .number("notice", "Notice (days)", c == null ? 30 : c.getNoticeDays())
                .note("The legal limits of Labour Law 36/2012 are checked when you save.")
                .onSave("Save", null, f -> {
                    if (f.getChoice("type") == null) {
                        throw new IllegalArgumentException("Choose the contract type.");
                    }
                    records().saveContract(id(), f.getChoice("type"), f.getDate("from"), f.getOptionalDate("to"),
                            f.getInt("prob"), f.getInt("notice"), f.getText("job"));
                }))), button(edit && c != null && c.getEndDate() != null, "Renew Contract", () -> open(form("Renew Contract")
                .note("The contract ends on " + HrDates.format(c.getEndDate()) + ". If the total time is longer than the "
                        + "legal limit, the program changes it to a contract without an end date (Art. 98).")
                .date("to", "New end date", c.getEndDate().plusYears(1))
                .onSave("Renew", "Contract renewed", f -> records().renewContract(id(), f.getDate("to"))))));
    }

    private void training(EmployeeProfile p, boolean edit) {
        JPanel l = rows();
        for (HrRecords.TrainingRecord t : p.getTrainings()) {
            l.add(HomeDashboardPanel.listRow(t.getCertificateExpiry() == null ? Badges.of("Completed", Badges.GREEN)
                    : Badges.expiry(HrDates.daysUntil(t.getCertificateExpiry())), t.getCourse(), t.getProvider() + ", "
                    + HrDates.format(t.getCompleted()) + (t.getCertificateExpiry() == null ? "" : ", certificate until "
                    + HrDates.format(t.getCertificateExpiry())), null));
        }
        tab("Training", orEmpty(l, "No training is recorded."), button(edit, "Add Training", () -> open(form("Add Training")
                .text("c", "Course", "", "").text("p", "Provider", "", "").date("d", "Completed on", HrDates.today())
                .date("x", "Certificate valid until (optional)", null).onSave("Save", null, f -> records().addTraining(id(),
                        f.getText("c"), f.getText("p"), f.getDate("d"), f.getOptionalDate("x"))))));
    }

    private void reviews(EmployeeProfile p, boolean edit) {
        JPanel l = rows();
        for (HrRecords.PerformanceReview r : p.getReviews()) {
            l.add(HomeDashboardPanel.listRow(Badges.of(r.getRating() + " of 5", r.getRating() >= 4 ? Badges.GREEN
                    : r.getRating() == 3 ? Badges.BLUE : Badges.AMBER), r.getRatingText() + " - " + r.getComments(),
                    HrDates.format(r.getDate()) + ", " + r.getReviewer(), null));
        }
        tab("Reviews", orEmpty(l, "No performance review is recorded."), button(edit, "Add Review", () -> open(
                form("Performance Review").date("d", "Date", HrDates.today())
                        .combo("r", "Rating (5 is the best)", Arrays.asList(5, 4, 3, 2, 1), 3)
                        .area("c", "Comments", "", "Facts and goals. The employee can read this.")
                        .onSave("Save", null, f -> records().addReview(id(), f.getDate("d"), f.<Integer>getChoice("r"),
                                f.getText("c"))))));
    }

    private void assets(EmployeeProfile p, boolean edit) {
        JPanel l = rows();
        for (HrRecords.AssetAssignment a : p.getAssets()) {
            l.add(HomeDashboardPanel.listRow(a.isReturned() ? Badges.of("Returned", Badges.GREY)
                    : Badges.of("In use", Badges.BLUE), a.getAsset() + (a.getSerial().isEmpty() ? "" : " - "
                    + a.getSerial()), "Issued " + HrDates.format(a.getAssignedDate()) + (a.isReturned() ? ", returned "
                    + HrDates.format(a.getReturnedDate()) + " " + a.getCondition() : edit ? " - click to return it" : ""),
                    a.isReturned() || !edit ? null : () -> open(form("Return " + a.getAsset())
                    .date("d", "Returned on", HrDates.today()).text("c", "Condition", "", "e.g. good")
                    .onSave("Save", null, f -> records().returnAsset(id(), a, f.getDate("d"), f.getText("c"))))));
        }
        tab("Equipment", orEmpty(l, "No equipment is recorded."), button(edit, "Give Equipment", () -> open(
                form("Give Equipment").text("a", "Item", "", "e.g. laptop").text("s", "Serial number", "", "")
                        .date("d", "Date", HrDates.today()).onSave("Save", null, f -> records().assignAsset(id(),
                                f.getText("a"), f.getText("s"), f.getDate("d"))))));
    }

    private void advances(EmployeeProfile p) {
        JPanel l = rows();
        for (HrRecords.SalaryAdvance a : p.getAdvances()) {
            l.add(HomeDashboardPanel.listRow(a.getOutstanding() > 0 ? Badges.of("Open", Badges.AMBER)
                    : Badges.of("Repaid", Badges.GREEN), (a.isHousingLoan() ? "Housing loan " : "Salary advance ")
                    + money(a.getAmount()), HrDates.format(a.getDate()) + ", " + money(a.getMonthlyInstalment())
                    + " a month, " + money(a.getOutstanding()) + " left", null));
        }
        tab("Advances", orEmpty(l, "No salary advance is recorded."), button(system().can(Permission.MANAGE_PAYROLL),
                "New Advance", () -> advance(this, navigator, employee)));
    }

    /**
     * Name: advance
     * Purpose: Opens the form for a salary advance or a housing loan. The
     * payroll takes the instalments back every month.
     *
     * @param parent parent component
     * @param navigator page navigator
     * @param employee the employee, or null to choose one in the form
     */
    static void advance(Component parent, PageNavigator navigator, Employee employee) {
        List<Employee> people = new ArrayList<>();
        for (Employee e : navigator.getSystem().getEmployeesInScope()) {
            if (e.getStatus().isEmployed() && (employee == null || e == employee)) {
                people.add(e);
            }
        }
        people.sort(Comparator.comparing(Employee::getFullName));
        FormDialog f = new FormDialog(parent, "New Salary Advance", 600);
        f.combo("who", "Employee", people, employee).date("d", "Date", HrDates.today())
                .number("a", "Amount (BD)", 0).number("m", "Monthly instalment (BD)", 0)
                .check("h", "This is a housing loan", false).check("c", "The employee agreed in writing", false)
                .note("No interest is allowed, and the monthly deduction has a legal limit (Art. 44 of Law 36/2012).")
                .onSave("Save Advance", "The advance was saved", form -> {
                    Employee e = form.getChoice("who");
                    if (e == null) {
                        throw new IllegalArgumentException("Choose the employee.");
                    }
                    new EmployeeRecordsManager(navigator.getSystem()).addAdvance(e.getEmployeeId(), form.getDate("d"),
                            form.getNumber("a"), form.getNumber("m"), form.isChecked("h"), form.isChecked("c"));
                });
        if (f.open()) {
            navigator.dataChanged();
        }
    }

    private void history(EmployeeProfile p) {
        JPanel l = rows();
        List<HrRecords.TimelineEvent> events = new ArrayList<>(p.getTimeline());
        events.sort(Comparator.comparing(HrRecords.TimelineEvent::getTime).reversed());
        for (int i = 0; i < Math.min(15, events.size()); i++) {
            HrRecords.TimelineEvent t = events.get(i);
            l.add(HomeDashboardPanel.listRow(Badges.of(t.getCategory(), Badges.TEAL), t.getDescription(),
                    HrDates.format(t.getTime()) + ", " + t.getUser(), null));
        }
        tab("History", orEmpty(l, "Nothing has been recorded yet."));
    }
}
