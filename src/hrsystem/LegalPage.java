package hrsystem;

import hrsystem.UserAccount.Permission;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;

/**
 * Name: LegalPage
 * Purpose: Presentation-domain page "Legal Records" with the thirteen legal
 * topics: a list of topics on the left and the records of the chosen topic
 * on the right. Employees without staff permissions only see their own
 * privacy requests. All rules are checked in LegalManager.
 *
 * @author Hussain Alaskari
 * @version 7.0
 */
public class LegalPage extends PagePanel {

    private static final long serialVersionUID = 1L;

    private final JPanel topics = HomeDashboardPanel.vlist();
    private final JPanel right = new JPanel(new BorderLayout(0, 12));
    private LegalTopic topic = LegalTopic.INJURY;
    private DataTable<LegalManager.Row> table;

    /**
     * Name: LegalPage Constructor
     * Purpose: Builds the page.
     *
     * @param navigator the dashboard
     */
    public LegalPage(PageNavigator navigator) {
        super(navigator, "Legal Records");
        right.setOpaque(false);
        if (manager().mayOpenAny()) {
            JPanel left = new JPanel(new BorderLayout());
            left.setOpaque(false);
            left.setPreferredSize(new Dimension(300, 100));
            left.add(card("Topics", scrollable(topics)), BorderLayout.CENTER);
            getContent().add(left, BorderLayout.LINE_START);
            if (can(Permission.MANAGE_USERS)) {
                JButton roles = actionButton("Salary Makers and Checkers", SidebarIcon.USERS,
                        UITheme.ButtonStyle.SECONDARY);
                roles.addActionListener(e -> payRoles());
                addAction(roles);
            }
        } else {
            setTitle("My Data Requests");
            topic = LegalTopic.PRIVACY;
            JButton add = actionButton("New Request", SidebarIcon.PLUS, UITheme.ButtonStyle.PRIMARY);
            add.addActionListener(e -> run("New Request", this::ownRequest));
            addAction(add);
        }
        getContent().add(right, BorderLayout.CENTER);
    }

    private LegalManager manager() {
        return new LegalManager(getSystem());
    }

    @Override
    public void refresh() {
        LegalManager m = manager();
        if (m.mayOpenAny()) {
            topics.removeAll();
            for (LegalTopic t : LegalTopic.values()) {
                if (m.mayOpen(t)) {
                    int open = m.countOpen(t);
                    JPanel row = HomeDashboardPanel.listRow(Badges.of(String.valueOf(open), open == 0 ? Badges.GREEN
                            : Badges.AMBER), t.getTitle(), t.getLaw(), () -> show(t));
                    if (t == topic) {
                        row.setOpaque(true);
                        row.setBackground(UITheme.SURFACE_MUTED);
                    }
                    topics.add(row);
                }
            }
            if (!m.mayOpen(topic)) {
                topic = m.mayOpen(LegalTopic.INJURY) ? LegalTopic.INJURY : LegalTopic.LATE_PAY;
            }
            topics.revalidate();
            topics.repaint();
        }
        buildTable();
    }

    private void show(LegalTopic chosen) {
        topic = chosen;
        refresh();
    }

    /** Builds the table of the chosen topic afresh, so its columns fit the topic. */
    private void buildTable() {
        LegalManager m = manager();
        boolean own = !m.mayOpenAny();
        right.removeAll();
        table = new DataTable<>(52, "Search...");
        table.setNoun("records").setSearch(r -> r.name + " " + String.join(" ", r.cells));
        if (!own) {
            table.textColumn("Employee", 190, r -> r.name, null, Comparator.comparing(r -> r.name));
        }
        table.textColumn(topic.getHeading(0), 260, r -> r.cells[0], null, null);
        table.textColumn(topic.getHeading(1), 200, r -> r.cells[1], null, null);
        table.textColumn(topic.getHeading(2), 170, r -> r.cells[2], null, null);
        table.column("Status", 110, (t, i, r) -> StyledTable.badgeCell(t, i, Badges.of(r.status.toString(),
                r.status == LegalRecord.Status.DONE ? Badges.GREEN : r.status == LegalRecord.Status.OVERDUE
                ? Badges.RED : Badges.AMBER)), Comparator.comparing(r -> r.status), r -> r.status.toString());
        table.addFilter("All statuses", Arrays.asList(LegalRecord.Status.values()), (r, s) -> r.status == s);
        table.onClick(this::open);
        if (!own && topic.canAdd()) {
            table.addFooterButton("Add", SidebarIcon.PLUS, () -> run("Add", this::add));
        }
        if (!own && topic == LegalTopic.MIDDAY) {
            table.addFooterButton("Outdoor Workers", SidebarIcon.USERS, () -> run("Outdoor Workers", this::outdoor));
        }
        if (!own && can(Permission.EXPORT)) {
            table.addFooterButton("Export (CSV)", SidebarIcon.FILE, () -> Exporter.exportCsv(this, getSystem(),
                    topic.getTitle(), table.exportRows()));
        }
        table.setRows(own ? m.getOwnRequests() : m.getRows(topic));
        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.setBorder(BorderFactory.createEmptyBorder(0, 2, 0, 2));
        head.add(UITheme.label(own ? "Your requests about your own personal data." : topic.getLaw(), Font.PLAIN, 13,
                UITheme.TEXT_MUTED), BorderLayout.CENTER);
        if (topic == LegalTopic.PRIVACY || topic == LegalTopic.LATE_PAY) {
            head.add(UITheme.label(topic == LegalTopic.PRIVACY ? "Answer time is a company target: Pending Legal Verification"
                    : "Rate reading of Art. 40(c): Pending Legal Verification", Font.ITALIC, 12, UITheme.TEXT_MUTED),
                    BorderLayout.SOUTH);
        }
        right.add(head, BorderLayout.NORTH);
        right.add(table, BorderLayout.CENTER);
        right.revalidate();
        right.repaint();
    }

    private List<Employee> people() {
        List<Employee> people = new ArrayList<>();
        for (Employee e : getSystem().getEmployeesInScope()) {
            if (e.getStatus().isEmployed()) {
                people.add(e);
            }
        }
        people.sort(Comparator.comparing(Employee::getFullName));
        return people;
    }

    private static LocalDateTime at(FormDialog f, String dateKey, String timeKey) {
        return f.getDate(dateKey).atTime(f.getTime(timeKey));
    }

    // ---- Adding ------------------------------------------------------------------------

    private void add() {
        LegalManager m = manager();
        List<Employee> people = people();
        Employee first = people.isEmpty() ? null : people.get(0);
        FormDialog f = new FormDialog(this, topic.getTitle(), 600);
        switch (topic) {
            case INJURY:
                f.combo("emp", "Employee", people, first).date("date", "Date known", HrDates.today())
                        .time("time", "Time known", LocalTime.of(9, 0)).text("place", "Place", "", "Where it happened")
                        .area("desc", "What happened and why", "", "")
                        .text("treat", "Treatment given", "", "First aid, hospital...")
                        .check("death", "The employee died", false)
                        .note("Art. 86: tell the police, the Ministry of Labour and the Ministry of Health within 24 hours.")
                        .onSave("Save", null, form -> m.addInjury(form.getChoice("emp"), at(form, "date", "time"),
                                form.getText("place"), form.getText("desc"), form.getText("treat"),
                                form.isChecked("death")));
                break;
            case MEDICAL:
                f.combo("emp", "Employee", people, first)
                        .combo("type", "Type of check", Arrays.asList(LegalRecord.MedicalCheck.TYPES),
                                LegalRecord.MedicalCheck.TYPES[0])
                        .date("date", "Date", HrDates.today()).text("clinic", "Clinic or doctor", "", "")
                        .combo("result", "Result", Arrays.asList(LegalRecord.MedicalCheck.RESULTS),
                                LegalRecord.MedicalCheck.RESULTS[0])
                        .text("limits", "Limits at work (if any)", "", "For example: no lifting")
                        .date("next", "Next check (optional)", null)
                        .note("Art. 171: only fitness for work is recorded here, never the illness itself.")
                        .onSave("Save", null, form -> m.addMedical(form.getChoice("emp"), form.getChoice("type"),
                                form.getDate("date"), form.getText("clinic"), form.getChoice("result"),
                                form.getText("limits"), form.getOptionalDate("next")));
                break;
            case PRIVACY:
                f.combo("emp", "Employee", people, first)
                        .combo("type", "Request", Arrays.asList(LegalRecord.PrivacyRequest.TYPES),
                                LegalRecord.PrivacyRequest.TYPES[0])
                        .area("text", "Details", "", "")
                        .onSave("Save", null, form -> m.addPrivacyRequest(form.getChoice("emp"), form.getChoice("type"),
                                form.getText("text")));
                break;
            case BREACH:
                f.date("date", "Date found", HrDates.today()).time("time", "Time found", LocalTime.of(9, 0))
                        .area("desc", "What happened", "", "Which data, how it was lost or seen")
                        .number("people", "Number of people affected", 1)
                        .note("Report to the Personal Data Protection Authority within 72 hours.")
                        .onSave("Save", null, form -> m.addBreach(at(form, "date", "time"), form.getText("desc"),
                                form.getInt("people")));
                break;
            case UNPAID:
                f.combo("emp", "Employee", people, first)
                        .text("month", "Salary month (YYYY-MM)", YearMonth.from(HrDates.today()).toString(), "")
                        .number("amount", "Amount not paid (BD)", 0)
                        .combo("reason", "Reason", Arrays.asList(LegalRecord.UnpaidSalary.REASONS),
                                LegalRecord.UnpaidSalary.REASONS[0])
                        .area("proof", "Proof or explanation", "", "Document name, letter, bank message...")
                        .onSave("Save", null, form -> m.addUnpaid(form.getChoice("emp"),
                                YearMonth.parse(form.getText("month").trim()), form.getNumber("amount"),
                                form.getChoice("reason"), form.getText("proof")));
                break;
            case BREAKS:
                f.combo("emp", "Employee", people, first).date("birth", "Date of birth of the child", HrDates.today())
                        .time("first", "First break", LocalTime.of(10, 0)).time("second", "Second break", LocalTime.of(14, 0))
                        .note("Art. 35: two breaks of at least one hour until six months, then two half-hour breaks "
                                + "until one year. They are paid and may be joined.")
                        .onSave("Save", null, form -> m.addBreaks(form.getChoice("emp"), form.getDate("birth"),
                                form.getTime("first"), form.getTime("second")));
                break;
            case SAFETY:
                f.combo("emp", "Employee", people, first).text("hazard", "Hazard explained", "", "")
                        .text("equipment", "Protective equipment given", "", "")
                        .date("trained", "Training date (optional)", null)
                        .onSave("Save", null, form -> m.addSafety(form.getChoice("emp"), form.getText("hazard"),
                                form.getText("equipment"), form.getOptionalDate("trained")));
                break;
            case WORK_RULES:
                f.text("title", "Rules or penalty list", "", "").date("sent", "Sent to the Ministry on", HrDates.today())
                        .note("Art. 74: with no answer within one month the rules count as approved.")
                        .onSave("Save", null, form -> m.addWorkRules(form.getText("title"), form.getDate("sent")));
                break;
            case NON_COMPETE:
                f.combo("emp", "Employee", people, first).date("signed", "Signed on", HrDates.today())
                        .number("months", "Months after leaving (at most 12)", 6)
                        .text("work", "Type of work covered", "", "").text("place", "Place covered", "", "")
                        .note("Art. 73: not enforceable if the employer ended the contract without the worker's fault.")
                        .onSave("Save", null, form -> m.addNonCompete(form.getChoice("emp"), form.getDate("signed"),
                                form.getInt("months"), form.getText("work"), form.getText("place")));
                break;
            default:
                return;
        }
        if (f.open()) {
            getNavigator().dataChanged();
        }
    }

    /** An employee asks about their own data. */
    private void ownRequest() {
        UserAccount me = getSystem().getCurrentUser();
        Employee e = me == null ? null : getSystem().findEmployee(me.getEmployeeId());
        if (e == null) {
            throw new IllegalStateException("Your account is not linked to an employee file.");
        }
        FormDialog f = new FormDialog(this, "New Request", 560);
        f.combo("type", "Request", Arrays.asList(LegalRecord.PrivacyRequest.TYPES), LegalRecord.PrivacyRequest.TYPES[0])
                .area("text", "Details", "", "")
                .onSave("Send", "Your request was recorded.", form -> manager().addPrivacyRequest(e,
                        form.getChoice("type"), form.getText("text")));
        if (f.open()) {
            getNavigator().dataChanged();
        }
    }

    // ---- Opening a record --------------------------------------------------------------------

    private void open(LegalManager.Row row) {
        LegalManager m = manager();
        if (row.record == null) {
            if (topic == LegalTopic.CONTRACT) {
                contract(row);
            } else if (topic == LegalTopic.MIDDAY) {
                AppDialog.showMessage(this, topic.getTitle(), row.name + " worked " + row.cells[2]
                        + " minutes in the midday ban on " + row.cells[0] + ". Move outdoor work to the morning or evening.",
                        null);
            }
            return;
        }
        if (!m.mayOpenAny()) {
            AppDialog.showMessage(this, row.cells[0], row.cells[1].equals("-") ? "Not answered yet. Answer expected before "
                    + row.cells[2] + "." : "Answer: " + row.cells[1], null);
            return;
        }
        FormDialog f = new FormDialog(this, topic.getTitle() + " - " + row.name, 600);
        LegalRecord r = row.record;
        if (r instanceof LegalRecord.Injury) {
            injury(f, (LegalRecord.Injury) r);
        } else if (r instanceof LegalRecord.MedicalCheck) {
            LegalRecord.MedicalCheck c = (LegalRecord.MedicalCheck) r;
            m.recordMedicalView(c);
            f.note(c.type + ", " + HrDates.format(c.date) + ", " + c.clinic + "\n" + c.result
                    + (c.limits.isEmpty() ? "" : ": " + c.limits) + "\nNext check: " + LegalRecord.text(c.next));
            f.onSave("Close", null, form -> { });
        } else if (r instanceof LegalRecord.PrivacyRequest) {
            LegalRecord.PrivacyRequest p = (LegalRecord.PrivacyRequest) r;
            f.note(p.type + ": " + p.text).area("answer", "Answer to the employee", p.answer, "")
                    .onSave("Save Answer", null, form -> m.answerPrivacy(p, form.getText("answer")));
        } else if (r instanceof LegalRecord.Breach) {
            LegalRecord.Breach b = (LegalRecord.Breach) r;
            f.note(b.description + "\nFound " + HrDates.format(b.found) + ", report before "
                    + HrDates.format(b.getDeadline()));
            if (b.reported == null) {
                f.date("date", "Reported on", HrDates.today()).time("time", "Reported at", LocalTime.now().withSecond(0))
                        .area("outcome", "What was done", "", "Who was told, how the data was protected")
                        .onSave("Save Report", null, form -> m.reportBreach(b, at(form, "date", "time"),
                                form.getText("outcome")));
            } else {
                f.note("Reported " + HrDates.format(b.reported) + ": " + b.outcome).onSave("Close", null, form -> { });
            }
        } else if (r instanceof LegalRecord.UnpaidSalary) {
            LegalRecord.UnpaidSalary u = (LegalRecord.UnpaidSalary) r;
            f.note(u.month + ": " + PayScale.formatMonthly(u.amount) + " not paid. " + u.reason + "\n" + u.proof)
                    .date("solved", "Paid or settled on", u.solved == null ? HrDates.today() : u.solved)
                    .onSave("Mark Solved", null, form -> m.solveUnpaid(u, form.getDate("solved")));
        } else if (r instanceof LegalRecord.NursingBreak) {
            LegalRecord.NursingBreak n = (LegalRecord.NursingBreak) r;
            f.note("Child born " + HrDates.format(n.birth) + ". Breaks at " + n.first + " and " + n.second
                    + ". Each break today: " + n.getMinutes(HrDates.today()) + " minutes, counted as working time.")
                    .onSave("Close", null, form -> { });
        } else if (r instanceof LegalRecord.Safety) {
            LegalRecord.Safety s = (LegalRecord.Safety) r;
            f.note(s.hazard + "\nEquipment: " + s.equipment).date("trained", "Training date", HrDates.today())
                    .onSave("Save Training", null, form -> m.setTrained(s, form.getDate("trained")));
        } else if (r instanceof LegalRecord.WorkRules) {
            LegalRecord.WorkRules w = (LegalRecord.WorkRules) r;
            f.note(w.title + ", sent " + HrDates.format(w.sent))
                    .combo("answer", "Answer of the Ministry", Arrays.asList(LegalRecord.WorkRules.ANSWERS), w.answer)
                    .date("displayed", "Displayed at work on", w.displayed == null ? HrDates.today() : w.displayed)
                    .onSave("Save", null, form -> m.updateWorkRules(w, form.getChoice("answer"),
                            form.getOptionalDate("displayed")));
        } else if (r instanceof LegalRecord.NonCompete) {
            LegalRecord.NonCompete n = (LegalRecord.NonCompete) r;
            f.note(n.work + " in " + n.place + ", " + n.months + " months, signed " + HrDates.format(n.signed))
                    .date("left", "Last working day", n.left == null ? HrDates.today() : n.left)
                    .onSave("Save", null, form -> m.setLeft(n, form.getDate("left")));
        }
        if (f.open()) {
            getNavigator().dataChanged();
        }
    }

    private void injury(FormDialog f, LegalRecord.Injury i) {
        LegalManager m = manager();
        StringBuilder sb = new StringBuilder(i.description).append("\nKnown ").append(HrDates.format(i.known))
                .append(", report before ").append(HrDates.format(i.getDeadline()));
        List<String> waiting = new ArrayList<>();
        for (String office : LegalRecord.Injury.OFFICES) {
            LocalDateTime time = i.reported.get(office);
            if (time == null) {
                waiting.add(office);
            } else {
                sb.append("\n").append(office).append(": ").append(HrDates.format(time));
            }
        }
        f.note(sb.toString());
        if (!waiting.isEmpty()) {
            f.combo("office", "Office informed", waiting, waiting.get(0)).date("date", "Date", HrDates.today())
                    .time("time", "Time", LocalTime.now().withSecond(0))
                    .text("ref", "Reference number (optional)", "", "")
                    .onSave("Save Report", null, form -> m.reportInjury(i, form.getChoice("office"),
                            at(form, "date", "time"), form.getText("ref")));
        } else {
            f.onSave("Close", null, form -> { });
        }
        JButton pdf = UITheme.button("Report Form (PDF)", UITheme.ButtonStyle.SECONDARY);
        pdf.addActionListener(e -> openPdf(() -> m.buildInjuryReport(i)));
        f.addFooterButton(pdf);
    }

    private void contract(LegalManager.Row row) {
        Employee e = getSystem().findEmployee(row.employeeId);
        if (e == null) {
            return;
        }
        List<String> missing = manager().missingInContract(e);
        List<String> options = Arrays.asList("Contract in Arabic (PDF)", "Contract in Arabic and English (PDF)",
                "Open employee profile");
        String choice = AppDialog.choose(this, e.getFullName(), missing.isEmpty() ? "All details required by Art. 20 "
                + "are recorded." : "Still missing: " + String.join(", ", missing) + ". The document stays a draft.",
                options, "Choose an action...", "Continue");
        if (choice == null) {
            return;
        }
        if (choice.equals("Open employee profile")) {
            getNavigator().openProfile(e);
        } else {
            openPdf(() -> manager().buildContract(e, choice.contains("English")));
        }
    }

    /** Builds a document and opens it as a PDF, showing any problem. */
    private void openPdf(java.util.function.Supplier<OfficialDocument> document) {
        try {
            DocumentExport.open(document.get(), getSystem().getCompany(), DocumentExport.Format.PDF);
            getNavigator().dataChanged();
        } catch (IOException | RuntimeException ex) {
            AppDialog.showError(this, "Document", ex.getMessage());
        }
    }

    // ---- Settings of the page --------------------------------------------------------------------

    private void outdoor() {
        LegalManager m = manager();
        FormDialog f = new FormDialog(this, "Outdoor Workers", 560);
        f.note("Mark the employees who work outdoors. Their attendance between 12:00 and 16:00 from 15 June to "
                + "31 August is listed.");
        List<Employee> people = people();
        for (Employee e : people) {
            f.check("e" + e.getEmployeeId(), e.getFullName(), m.isOutdoor(e.getEmployeeId()));
        }
        f.onSave("Save", null, form -> {
            for (Employee e : people) {
                boolean now = form.isChecked("e" + e.getEmployeeId());
                if (now != m.isOutdoor(e.getEmployeeId())) {
                    m.setOutdoor(e, now);
                }
            }
        });
        if (f.open()) {
            getNavigator().dataChanged();
        }
    }

    private void payRoles() {
        LegalManager m = manager();
        List<UserAccount> users = new ArrayList<>();
        for (UserAccount u : getSystem().getUsers()) {
            if (u.isActive() && (u.can(Permission.MANAGE_PAYROLL) || u.can(Permission.APPROVE_PAYROLL))) {
                users.add(u);
            }
        }
        FormDialog f = new FormDialog(this, "Salary Makers and Checkers", 600);
        f.note("Choose who prepares salaries (makers) and who approves them (checkers), at most five people in total. "
                + "Nobody may do both. Leave everything empty to let the normal permissions decide.");
        f.section("Prepare salaries");
        for (UserAccount u : users) {
            f.check("m" + u.getUsername(), u.getDisplayName() + " (" + u.getUsername() + ")",
                    m.isPayMaker(u.getUsername()));
        }
        f.section("Approve salaries");
        for (UserAccount u : users) {
            f.check("c" + u.getUsername(), u.getDisplayName() + " (" + u.getUsername() + ")",
                    m.isPayChecker(u.getUsername()));
        }
        f.onSave("Save", null, form -> {
            List<String> makers = new ArrayList<>();
            List<String> checkers = new ArrayList<>();
            for (UserAccount u : users) {
                if (form.isChecked("m" + u.getUsername())) {
                    makers.add(u.getUsername());
                }
                if (form.isChecked("c" + u.getUsername())) {
                    checkers.add(u.getUsername());
                }
            }
            m.setPayRoles(makers, checkers);
        });
        if (f.open()) {
            getNavigator().dataChanged();
        }
    }
}
