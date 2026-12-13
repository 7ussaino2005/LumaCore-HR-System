package hrsystem;

import java.awt.BorderLayout;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.filechooser.FileNameExtensionFilter;

/**
 * Name: ComplaintsPanel
 * Purpose: GUI class for the confidential "Complaints &amp; Employee
 * Relations" module. Employees see "My Complaints": they write a draft,
 * attach evidence, sign with their typed name and submit, then follow the
 * status, add statements, withdraw or appeal. Case handlers and
 * investigators see the cases they are allowed to handle (the rules are
 * in {@link ComplaintManager}) and move them through assessment,
 * investigation, decision and appeal. Opening a case file is recorded in
 * its access log.
 *
 * @author Hussain Alaskari
 * @version 4.0
 */
public class ComplaintsPanel extends PagePanel {

    private static final long serialVersionUID = 1L;

    private final DataTable<Complaint> table = new DataTable<>(62, "Search complaints...");

    /**
     * Name: ComplaintsPanel Constructor
     *
     * @param navigator page navigator
     */
    public ComplaintsPanel(PageNavigator navigator) {
        super(navigator, "Complaints");
        JButton add = actionButton("New Complaint", SidebarIcon.PLUS, UITheme.ButtonStyle.PRIMARY);
        add.addActionListener(e -> newComplaint());
        addAction(add);
        JButton reminders = actionButton("Reminders", SidebarIcon.ALERT, UITheme.ButtonStyle.SECONDARY);
        reminders.addActionListener(e -> showReminders());
        addAction(reminders);

        table.setNoun("complaints").setSearch(c -> ref(c) + " " + c.getSubject() + " " + c.getCategory());
        table.textColumn("Reference", 150, this::ref, c -> c.getSubmittedAt() == null ? "Not submitted"
                : HrDates.format(c.getSubmittedAt().toLocalDate()), Comparator.comparing(Complaint::getId));
        table.textColumn("Subject", 270, Complaint::getSubject,
                c -> c.getCategory() == null ? "" : c.getCategory().toString(), Comparator.comparing(Complaint::getSubject));
        table.textColumn("About", 210, c -> c.getAgainstType() == null ? "-" : c.getAgainstType().toString(),
                c -> manager().respondentText(c), null);
        table.column("Status", 200, (t, r, c) -> StyledTable.badgeCell(t, r, status(c)),
                Comparator.comparing(Complaint::getStatus), c -> c.getStatus().toString());
        table.column("Priority", 100, (t, r, c) -> StyledTable.badgeCell(t, r, priority(c)),
                Comparator.comparing(Complaint::getPriority), c -> c.getPriority().toString());
        table.textColumn("Investigation", 190, c -> c.getInvestigator() == null ? "-" : c.getInvestigator(),
                c -> c.getInvestigationDue() == null ? "" : "Due " + HrDates.format(c.getInvestigationDue())
                + (c.isOverdue() ? "  •  OVERDUE" : ""), null);
        table.addFilter("All Statuses", Arrays.asList(Complaint.Status.values()), (c, s) -> c.getStatus() == s);
        table.onClick(this::openCase);
        getContent().add(table, BorderLayout.CENTER);
    }

    private ComplaintManager manager() {
        return new ComplaintManager(getSystem());
    }

    private String ref(Complaint c) {
        return c.getReference() == null ? "Draft #" + c.getId() : c.getReference();
    }

    private static StyledTable.Badge status(Complaint c) {
        switch (c.getStatus()) {
            case DRAFT:
                return Badges.of("Draft", Badges.GREY);
            case SUBMITTED:
            case AWAITING_ASSESSMENT:
                return Badges.of(c.getStatus().toString(), Badges.BLUE);
            case DECISION_ISSUED:
            case PENDING_DECISION:
                return Badges.of(c.getStatus().toString(), Badges.PURPLE);
            case APPEAL_SUBMITTED:
            case APPEAL_UNDER_REVIEW:
                return Badges.of(c.getStatus().toString(), Badges.RED);
            case RESOLVED:
                return Badges.of("Resolved", Badges.GREEN);
            case CLOSED:
            case ARCHIVED:
                return Badges.of(c.getStatus().toString(), Badges.GREY);
            default:
                return Badges.of(c.getStatus().toString(), c.isOverdue() ? Badges.RED : Badges.AMBER);
        }
    }

    private static StyledTable.Badge priority(Complaint c) {
        switch (c.getPriority()) {
            case URGENT:
                return Badges.of("Urgent", Badges.RED);
            case HIGH:
                return Badges.of("High", Badges.AMBER);
            case LOW:
                return Badges.of("Low", Badges.GREY);
            default:
                return Badges.of("Normal", Badges.BLUE);
        }
    }

    @Override
    protected boolean isSelfService() {
        return PageAccess.isPersonal(getSystem(), "complaints");
    }

    @Override
    public void refresh() {
        setTitle(isSelfService() ? "My Complaints" : "Complaints & Investigations");
        table.setRows(manager().getVisible());
    }

    // ------------------------------------------------------------------
    // Writing and submitting
    // ------------------------------------------------------------------

    private List<Employee> employed() {
        List<Employee> list = new ArrayList<>();
        for (Employee e : getSystem().getEmployees()) {
            if (e.getStatus() == null || e.getStatus().isEmployed()) {
                list.add(e);
            }
        }
        list.sort(Comparator.comparing(Employee::getFullName));
        return list;
    }

    private void newComplaint() {
        UserAccount u = getSystem().getCurrentUser();
        int complainant = u == null ? 0 : u.getEmployeeId();
        if (complainant <= 0 || (can(UserAccount.Permission.MANAGE_COMPLAINTS) && !isSelfService()
                && AppDialog.confirm(this, "New Complaint", "Are you recording a complaint on behalf of an employee "
                + "who reported it to you?\n\nChoose \"On Behalf\" to pick the employee, or Cancel to write your "
                + "own complaint.", "On Behalf", false, null, null))) {
            if (!can(UserAccount.Permission.MANAGE_COMPLAINTS)) {
                AppDialog.showError(this, "New Complaint", "Your account is not linked to an employee record, so "
                        + "a complaint cannot be made from it. Ask the administrator to link it.");
                return;
            }
            Employee e = AppDialog.choose(this, "New Complaint", "Who is making the complaint?", employed(),
                    "Choose the employee...", "Continue");
            if (e == null) {
                return;
            }
            complainant = e.getEmployeeId();
        }
        int id = complainant;
        Complaint[] made = new Complaint[1];
        if (!run("New Complaint", () -> made[0] = manager().createDraft(id))) {
            return;
        }
        if (editDraft(made[0])) {
            offerSubmit(made[0]);
        }
    }

    private boolean editDraft(Complaint c) {
        List<Employee> people = employed();
        people.removeIf(e -> e.getEmployeeId() == c.getComplainantId());
        Employee current = c.getRespondentId() > 0 ? getSystem().findEmployee(c.getRespondentId()) : null;
        FormDialog f = new FormDialog(this, (c.getReference() == null ? "Complaint Draft #" + c.getId()
                : c.getReference()) + " - " + manager().complainantText(c), 640);
        f.note("Your complaint is confidential. Only the people who handle it can see it, and the person you "
                + "complain about can never open it. Retaliation against anyone who complains in good faith is "
                + "not allowed. Your draft is saved and can be finished later.")
                .combo("cat", "Category", Arrays.asList(Complaint.Category.values()), c.getCategory())
                .combo("conf", "Confidentiality", Arrays.asList(Complaint.Confidentiality.values()),
                        c.getConfidentiality() == null ? Complaint.Confidentiality.STANDARD : c.getConfidentiality())
                .wideText("subj", "Subject", c.getSubject(), "A short title, e.g. \"Shouting in team meetings\"")
                .combo("party", "Who is the complaint about?", Arrays.asList(Complaint.Party.values()), c.getAgainstType())
                .combo("resp", "Employee (if an employee)", people, current)
                .text("rname", "Or name the person", c.getRespondentName(), "If not in the employee list")
                .date("date", "Incident date", c.getIncidentDate() == null ? HrDates.today() : c.getIncidentDate())
                .text("time", "Time (optional)", c.getIncidentTime(), "e.g. 14:30")
                .text("loc", "Location", c.getLocation(), "Where it happened")
                .bigArea("desc", "What happened?", c.getDescription(),
                        "Describe the facts in order: what was said or done, by whom, and how it affected you.")
                .area("prev", "Previous related incidents (optional)", c.getPreviousIncidents(), "")
                .area("wit", "Witnesses (optional)", c.getWitnesses(), "Names of anyone who saw or heard it")
                .area("res", "What outcome are you asking for?", c.getRequestedResolution(), "")
                .onSave("Save Draft", null, form -> {
                    Employee resp = form.getChoice("resp");
                    String time = form.getText("time");
                    if (!time.isEmpty()) {
                        HrDates.parseTime(time);
                    }
                    manager().saveDraft(c, form.getChoice("cat"), form.getText("subj"), form.getChoice("party"),
                            resp == null ? 0 : resp.getEmployeeId(), form.getText("rname"), form.getDate("date"), time,
                            form.getText("loc"), form.getText("desc"), form.getText("prev"), form.getText("wit"),
                            form.getText("res"), form.getChoice("conf"));
                });
        boolean saved = f.open();
        getNavigator().dataChanged();
        return saved;
    }

    private void offerSubmit(Complaint c) {
        List<String> problems = manager().validate(c);
        String msg = problems.isEmpty() ? "Your draft is complete. You can attach evidence first, or submit now."
                : "The draft was saved. Before it can be submitted:\n- " + String.join("\n- ", problems);
        List<String> options = new ArrayList<>();
        if (problems.isEmpty()) {
            options.add("Submit now");
        }
        options.add("Attach evidence");
        options.add("Keep as draft");
        String choice = AppDialog.choose(this, "Draft Saved", msg, options, "What next?", "Continue");
        if ("Submit now".equals(choice)) {
            submit(c);
        } else if ("Attach evidence".equals(choice)) {
            attach(c);
        }
    }

    private void submit(Complaint c) {
        List<String> problems = manager().validate(c);
        if (!problems.isEmpty()) {
            AppDialog.showError(this, "Not Ready", "Complete the draft first:\n- " + String.join("\n- ", problems));
            return;
        }
        Employee e = getSystem().findEmployee(c.getComplainantId());
        FormDialog f = new FormDialog(this, "Sign and Submit", 560);
        String[] ref = new String[1];
        f.note("Once submitted, the complaint cannot be edited; you can still add statements and evidence. "
                + "A reference number and a receipt will be given.")
                .check("decl", "I declare that the information in this complaint is true and accurate to the best "
                        + "of my knowledge.", false)
                .wideText("sig", "Type your full name to sign", "", e == null ? "" : e.getFullName())
                .onSave("Submit Complaint", null, form -> ref[0] = manager().submit(c, form.getText("sig"),
                        form.isChecked("decl")));
        if (!f.open()) {
            return;
        }
        getNavigator().dataChanged();
        if (AppDialog.confirm(this, "Complaint Submitted", "Your complaint was submitted with reference " + ref[0]
                + ".\n\nWould you like to open the receipt?", "Open Receipt", false, null, null)) {
            openDoc(c, true);
        }
    }

    private void attach(Complaint c) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Choose an evidence file");
        chooser.setFileFilter(new FileNameExtensionFilter("PDF, Word, text and images (max 10 MB)",
                ComplaintManager.ALLOWED_TYPES.toArray(new String[0])));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        try {
            ComplaintManager.checkAttachment(file);
        } catch (IOException | RuntimeException ex) {
            AppDialog.showError(this, "Evidence", ex.getMessage());
            return;
        }
        FormDialog f = new FormDialog(this, "Attach " + file.getName(), 520);
        f.note("A read-only copy is stored with its SHA-256 fingerprint, so any later change to it can be detected.")
                .wideText("d", "What does this file show?", "", "e.g. screenshot of the message of 3 May")
                .onSave("Attach", null, form -> {
                    try {
                        manager().attach(c, file, form.getText("d"));
                    } catch (IOException ex) {
                        throw new UncheckedIOException(ex.getMessage(), ex);
                    }
                });
        if (f.open()) {
            getNavigator().dataChanged();
        }
    }

    private void openDoc(Complaint c, boolean receipt) {
        try {
            DocumentExport.open(manager().toDocument(c, receipt), getSystem().getCompany(), DocumentExport.Format.PDF);
            if (c.getStatus() != Complaint.Status.DRAFT) {
                manager().recordAccess(c, receipt ? "Opened receipt (PDF)" : "Opened complaint form (PDF)");
                getNavigator().dataChanged();
            }
        } catch (IOException | RuntimeException ex) {
            AppDialog.showError(this, "Document", ex.getMessage());
        }
    }

    private void showReminders() {
        List<String> list = manager().getReminders();
        if (list.isEmpty()) {
            AppDialog.showMessage(this, "Reminders", "Nothing is waiting for you.", AppDialog.Kind.SUCCESS);
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (String r : list) {
            String[] p = r.split("\\|", 2);
            sb.append("OVERDUE".equals(p[0]) ? "! " : "- ").append(p[1]).append('\n');
        }
        AppDialog.showMessage(this, "Reminders (" + list.size() + ")", sb.toString(), AppDialog.Kind.WARNING);
    }

    // ------------------------------------------------------------------
    // Case actions
    // ------------------------------------------------------------------

    private void openCase(Complaint c) {
        ComplaintManager m = manager();
        boolean mine = m.isComplainant(c);
        boolean manage = m.mayManage(c) && !mine;
        boolean investigator = m.isInvestigator(c);
        boolean staff = manage || investigator;
        Complaint.Status s = c.getStatus();
        List<String> options = new ArrayList<>();
        if (s == Complaint.Status.DRAFT) {
            options.addAll(Arrays.asList("Edit draft", "Attach evidence", "Sign and submit", "Preview form (PDF)",
                    "Delete draft"));
        } else {
            options.add("View case file");
            if (mine) {
                options.add("Open receipt (PDF)");
                if (s.isOpen()) {
                    options.add("Add a statement");
                    options.add("Attach evidence");
                }
                if (s == Complaint.Status.DECISION_ISSUED) {
                    options.add("Appeal the decision");
                }
                if (s.isOpen() && s.ordinal() < Complaint.Status.DECISION_ISSUED.ordinal()) {
                    options.add("Withdraw complaint");
                }
            }
            if (manage && (s == Complaint.Status.SUBMITTED || s == Complaint.Status.AWAITING_ASSESSMENT)) {
                options.add("Initial assessment");
            }
            if (manage && s == Complaint.Status.UNDER_REVIEW) {
                options.add("Assign investigator");
                options.add("Resolve without investigation");
            }
            if (staff && s == Complaint.Status.INVESTIGATOR_ASSIGNED) {
                options.add("Start investigation");
            }
            if (manage && c.getInvestigator() != null && s.isOpen()
                    && s.ordinal() < Complaint.Status.INVESTIGATION_COMPLETED.ordinal()) {
                options.add("Re-assign investigator");
            }
            boolean investigating = s == Complaint.Status.IN_PROGRESS || s == Complaint.Status.AWAITING_RESPONSE
                    || s == Complaint.Status.AWAITING_WITNESS || s == Complaint.Status.PENDING_EVIDENCE;
            if (staff && investigating) {
                options.addAll(Arrays.asList("Change investigation status", "Record statement / interview",
                        "Record respondent informed", "Add task", "Complete a task", "Attach evidence",
                        "Link related cases"));
                if (s == Complaint.Status.IN_PROGRESS) {
                    options.add("Complete investigation");
                }
            }
            if (investigator && s.isOpen() && c.getInvestigationDue() != null
                    && s.compareTo(Complaint.Status.INVESTIGATION_COMPLETED) < 0) {
                options.add("Ask for more time");
            }
            if (manage && !investigator && c.getRequestedDue() != null) {
                options.add("Decide extra time");
            }
            if (staff) {
                options.add("Case timeline");
                options.add("Add internal note");
                if (!c.getEvidence().isEmpty()) {
                    options.add("Open evidence file");
                    options.add("Verify evidence integrity");
                }
                options.add("Investigation report (PDF)");
            }
            if (manage && s == Complaint.Status.PENDING_DECISION) {
                options.add("Issue decision");
                options.add("Return for investigation");
            }
            if (manage && s == Complaint.Status.APPEAL_SUBMITTED) {
                options.add("Start appeal review");
            }
            if (manage && s == Complaint.Status.APPEAL_UNDER_REVIEW) {
                options.add("Decide appeal");
            }
            if (manage && (s == Complaint.Status.DECISION_ISSUED || s == Complaint.Status.RESOLVED)) {
                options.add(s == Complaint.Status.RESOLVED ? "Close case" : "Resolve / close case");
            }
            if (manage && s == Complaint.Status.CLOSED) {
                options.add("Archive case");
            }
        }
        String summary = ref(c) + " - " + c.getSubject() + "\nStatus: " + s + (staff ? "    Priority: "
                + c.getPriority() : "") + (c.getInvestigator() != null && staff ? "\nInvestigator: "
                + c.getInvestigator() + ", due " + HrDates.format(c.getInvestigationDue())
                + (c.isOverdue() ? " (OVERDUE)" : "") : "") + (c.getAppealDeadline() != null && mine
                && s == Complaint.Status.DECISION_ISSUED ? "\nAppeal possible until "
                + HrDates.format(c.getAppealDeadline()) : "") + (c.isSensitiveRoute() && staff
                ? "\nHandled through the alternative reporting route." : "");
        String choice = AppDialog.choose(this, ref(c), summary, options, "Choose an action...", "Continue");
        if (choice != null) {
            act(c, choice);
        }
    }

    private void act(Complaint c, String choice) {
        ComplaintManager m = manager();
        FormDialog f = new FormDialog(this, choice + " - " + ref(c), 600);
        switch (choice) {
            case "Edit draft":
                if (editDraft(c)) {
                    offerSubmit(c);
                }
                return;
            case "Attach evidence":
                attach(c);
                return;
            case "Sign and submit":
                submit(c);
                return;
            case "Preview form (PDF)":
                openDoc(c, false);
                return;
            case "Open receipt (PDF)":
                openDoc(c, true);
                return;
            case "Delete draft":
                AppDialog.confirm(this, "Delete Draft", "Delete this unsubmitted draft and its attached files?",
                        "Delete", true, () -> m.deleteDraft(c), "Draft deleted");
                getNavigator().dataChanged();
                return;
            case "View case file":
                m.recordAccess(c, "Viewed case file");
                getNavigator().dataChanged();
                DocumentViewer.show(this, ref(c) + " - Case File", m.caseFileText(c), () -> m.toDocument(c, false),
                        getSystem().getCompany(), a -> {
                            m.recordAccess(c, a + " (case file)");
                            getNavigator().dataChanged();
                        });
                return;
            case "Investigation report (PDF)":
                m.recordAccess(c, "Viewed investigation report");
                getNavigator().dataChanged();
                DocumentViewer.show(this, ref(c) + " - Investigation Report", m.toInvestigationReport(c).toPlainText(),
                        () -> m.toInvestigationReport(c), getSystem().getCompany(), a -> {
                            m.recordAccess(c, a + " (investigation report)");
                            getNavigator().dataChanged();
                        });
                return;
            case "Case timeline":
                List<String> lines = new ArrayList<>();
                for (Complaint.Entry h : c.getHistory()) {
                    lines.add(HrDates.format(h.getTime()) + "   " + h.getUser() + "\n      " + h.getText());
                }
                m.recordAccess(c, "Viewed timeline");
                getNavigator().dataChanged();
                new DocumentTextDialog(this, ref(c) + " - Timeline", lines.isEmpty() ? "Nothing has been recorded yet."
                        : String.join("\n\n", lines)).open();
                return;
            case "Ask for more time":
                f.note("The present deadline is " + HrDates.format(c.getInvestigationDue()) + ". A case manager decides.")
                        .date("d", "New deadline", c.getInvestigationDue().plusDays(7))
                        .area("t", "Reason", "", "Why is more time needed?")
                        .onSave("Send Request", null, form -> m.requestMoreTime(c, form.getDate("d"), form.getText("t")));
                break;
            case "Decide extra time":
                f.note("The investigator asks for time until " + HrDates.format(c.getRequestedDue()) + ": "
                        + c.getRequestedReason()).combo("d", "Decision", Arrays.asList("Approve", "Refuse"), "Approve")
                        .area("t", "Note", "", "").onSave("Save Decision", null, form -> m.decideMoreTime(c,
                        "Approve".equals(form.getChoice("d")), form.getText("t")));
                break;
            case "Open evidence file":
                Complaint.Evidence ev = AppDialog.choose(this, "Open Evidence", "Choose the file to open "
                        + "(a read-only copy).", c.getEvidence(), "Choose a file...", "Open");
                if (ev != null) {
                    try {
                        AppFiles.open(m.evidenceFile(ev));
                        m.recordAccess(c, "Opened evidence " + ev.getOriginalName());
                        getNavigator().dataChanged();
                    } catch (IOException ex) {
                        AppDialog.showError(this, "Open Evidence", ex.getMessage());
                    }
                }
                return;
            case "Verify evidence integrity":
                StringBuilder sb = new StringBuilder();
                for (Complaint.Evidence e : c.getEvidence()) {
                    sb.append(m.verifyEvidence(c, e)).append('\n');
                }
                m.recordAccess(c, "Verified evidence integrity");
                getNavigator().dataChanged();
                AppDialog.showMessage(this, "Evidence Integrity", sb.toString(),
                        sb.indexOf("CHANGED") >= 0 || sb.indexOf("MISSING") >= 0 ? AppDialog.Kind.ERROR
                        : AppDialog.Kind.SUCCESS);
                return;
            case "Add a statement":
                f.bigArea("t", "Your statement", "", "Add new facts or correct something. The original complaint is kept.")
                        .onSave("Add Statement", null, form -> m.addComplainantStatement(c, form.getText("t")));
                break;
            case "Appeal the decision":
                f.note("Appeal possible until " + HrDates.format(c.getAppealDeadline()) + ".")
                        .bigArea("t", "Grounds of your appeal", "", "Explain why the decision should be reviewed")
                        .onSave("Lodge Appeal", null, form -> m.appeal(c, form.getText("t")));
                break;
            case "Withdraw complaint":
                f.note("The complaint will be closed. The record is kept.")
                        .area("t", "Reason (optional details)", "", "")
                        .onSave("Withdraw", null, form -> m.withdraw(c, form.getText("t").isEmpty()
                                ? "No reason given" : form.getText("t")));
                break;
            case "Initial assessment":
                f.combo("to", "Next step", Arrays.asList(Complaint.Status.UNDER_REVIEW,
                        Complaint.Status.AWAITING_ASSESSMENT, Complaint.Status.CLOSED), Complaint.Status.UNDER_REVIEW)
                        .combo("p", "Priority", Arrays.asList(Complaint.Priority.values()), c.getPriority())
                        .area("n", "Assessment note", "", "Required when closing without investigation")
                        .onSave("Save", null, form -> m.assess(c, form.getChoice("to"), form.getChoice("p"),
                                form.getText("n")));
                break;
            case "Assign investigator":
            case "Re-assign investigator":
                f.note("The investigator must not be a party to the complaint and must not report to, or be related "
                        + "to, either party.")
                        .combo("u", "Investigator", m.getPossibleInvestigators(c), null)
                        .date("due", "Investigation deadline", c.getInvestigationDue() == null
                                ? HrDates.today().plusDays(ComplaintManager.DEFAULT_INVESTIGATION_DAYS)
                                : c.getInvestigationDue())
                        .check("nc", "The investigator declared no conflict of interest", false)
                        .onSave("Assign", null, form -> m.assignInvestigator(c, form.getChoice("u"),
                                form.getDate("due"), form.isChecked("nc")));
                break;
            case "Resolve without investigation":
            case "Resolve / close case":
                f.combo("to", "New status", Arrays.asList(Complaint.Status.RESOLVED, Complaint.Status.CLOSED),
                        Complaint.Status.RESOLVED)
                        .area("n", "Note", "", "e.g. resolved informally with both parties' agreement")
                        .onSave("Save", null, form -> m.changeStatus(c, form.getChoice("to"), form.getText("n")));
                break;
            case "Close case":
            case "Archive case":
                f.area("n", "Note", "", "")
                        .onSave("Save", null, form -> m.changeStatus(c, "Close case".equals(choice)
                                ? Complaint.Status.CLOSED : Complaint.Status.ARCHIVED, form.getText("n")));
                break;
            case "Start investigation":
                run(choice, () -> m.startInvestigation(c));
                return;
            case "Change investigation status":
                f.combo("to", "Status", Arrays.asList(Complaint.Status.IN_PROGRESS, Complaint.Status.AWAITING_RESPONSE,
                        Complaint.Status.AWAITING_WITNESS, Complaint.Status.PENDING_EVIDENCE), null)
                        .area("n", "Note", "", "")
                        .onSave("Save", null, form -> m.setInvestigationStatus(c, form.getChoice("to"), form.getText("n")));
                break;
            case "Record statement / interview":
                f.combo("type", "Type", Arrays.asList(Complaint.StatementType.RESPONDENT_RESPONSE,
                        Complaint.StatementType.WITNESS_STATEMENT, Complaint.StatementType.INTERVIEW_MINUTES), null)
                        .text("who", "Given by", "", "Name and position")
                        .date("d", "Date", HrDates.today())
                        .bigArea("t", "Statement / minutes", "", "")
                        .onSave("Record", null, form -> m.addStatement(c, form.getChoice("type"), form.getText("who"),
                                form.getDate("d"), form.getText("t")));
                break;
            case "Record respondent informed":
                f.note("Due process: the employee complained against must be told of the allegations (not shown the "
                        + "full complaint file) and given a fair chance to respond.")
                        .area("t", "How and when were they informed?", "", "e.g. letter handed over on 4 May, reply by 11 May")
                        .onSave("Record", null, form -> m.informRespondent(c, form.getText("t")));
                break;
            case "Add task":
                f.wideText("t", "Task", "", "e.g. interview the witness")
                        .date("d", "Deadline", HrDates.today().plusDays(5))
                        .text("o", "Owner (optional)", "", "")
                        .onSave("Add", null, form -> m.addTask(c, form.getText("t"), form.getDate("d"), form.getText("o")));
                break;
            case "Complete a task":
                List<Complaint.Task> open = new ArrayList<>();
                for (Complaint.Task t : c.getTasks()) {
                    if (!t.isDone()) {
                        open.add(t);
                    }
                }
                Complaint.Task t = AppDialog.choose(this, choice, "Choose the task that is done.", open,
                        "Choose a task...", "Mark Done");
                if (t != null) {
                    run(choice, () -> m.completeTask(c, t));
                }
                return;
            case "Link related cases":
                f.wideText("r", "Related references", c.getRelatedReferences(), "e.g. CMP/2026/003, DC-0004")
                        .onSave("Save", null, form -> m.setRelatedReferences(c, form.getText("r")));
                break;
            case "Add internal note":
                f.note("Internal notes are confidential and are never shown to the complainant.")
                        .area("t", "Note", "", "")
                        .onSave("Add Note", null, form -> m.addNote(c, form.getText("t")));
                break;
            case "Complete investigation":
                f.note("Findings are about facts. A finding is not a penalty: any disciplinary action must follow the "
                        + "Discipline module (written notice and a hearing, Labour Law Arts. 75-78).")
                        .combo("o", "Outcome", Arrays.asList(Complaint.Outcome.values()), null)
                        .bigArea("f", "Findings and reasons", "", "What was established, based on which evidence")
                        .area("r", "Recommendation (optional)", "", "")
                        .onSave("Complete", null, form -> m.completeInvestigation(c, form.getText("f"),
                                form.getChoice("o"), form.getText("r")));
                break;
            case "Issue decision":
                f.note("For fairness, the investigator cannot issue the decision. The complainant may appeal within "
                        + ComplaintManager.APPEAL_DAYS + " days (company policy).")
                        .bigArea("d", "Decision and reasons", "", "")
                        .onSave("Issue Decision", null, form -> m.issueDecision(c, form.getText("d")));
                break;
            case "Return for investigation":
                f.area("r", "What needs more investigation?", "", "")
                        .onSave("Return", null, form -> m.returnForInvestigation(c, form.getText("r")));
                break;
            case "Start appeal review":
                run(choice, () -> m.reviewAppeal(c));
                return;
            case "Decide appeal":
                f.bigArea("o", "Appeal decision and reasons", "", "")
                        .onSave("Decide", null, form -> m.decideAppeal(c, form.getText("o")));
                break;
            default:
                return;
        }
        if (f.open()) {
            getNavigator().dataChanged();
        }
    }
}
