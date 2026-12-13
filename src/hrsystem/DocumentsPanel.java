package hrsystem;

import java.awt.BorderLayout;
import java.awt.Font;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import javax.swing.JButton;

/**
 * Name: DocumentsPanel
 * Purpose: GUI class for document and contract expiry tracking: all CPR,
 * passport, work permit, residence permit, licence and other documents
 * with days to expiry and colour-coded urgency (configurable 90/60/30/7
 * day alerts), contract expiries and probation endings, renewal and
 * contract actions.
 *
 * @author Hussain Alaskari
 * @version 3.0
 */
public class DocumentsPanel extends PagePanel {

    private static final long serialVersionUID = 1L;

    /** One document row (employee + document). */
    private static final class Row {
        final Employee employee;
        final HrRecords.EmployeeDocument document;

        Row(Employee employee, HrRecords.EmployeeDocument document) {
            this.employee = employee;
            this.document = document;
        }

        long days() {
            return document.getExpiryDate() == null ? Long.MAX_VALUE : document.daysToExpiry();
        }
    }

    private final DataTable<Row> documents = new DataTable<>(58, "Search by employee, document or number...");
    private final DataTable<Employee> contracts = new DataTable<>(58, "Search employees...");

    /**
     * Name: DocumentsPanel Constructor
     * Purpose: Builds the page.
     *
     * @param navigator page navigator
     */
    public DocumentsPanel(PageNavigator navigator) {
        super(navigator, "Documents & Contract Expiry");
        JButton alerts = actionButton("Alert Settings", SidebarIcon.ALERT, UITheme.ButtonStyle.SECONDARY);
        alerts.addActionListener(e -> alertSettings());
        addAction(gate(alerts, UserAccount.Permission.MANAGE_POLICIES));
        JButton add = actionButton("Add Document", SidebarIcon.PLUS, UITheme.ButtonStyle.PRIMARY);
        add.addActionListener(e -> addDocument(null));
        addAction(gate(add, UserAccount.Permission.MANAGE_RECORDS));

        documents.setNoun("documents").setSearch(r -> r.employee.getFullName() + " " + r.document.getType().getLabel()
                + " " + r.document.getNumber());
        documents.textColumn("Employee", 220, r -> r.employee.getFullName(), r -> r.employee.getFormattedId() + "  •  "
                + (r.employee.getProfile().getNationality() == null ? "Nationality not set" : r.employee.getProfile().getNationality().getLabel()), Comparator.comparing(r -> r.employee.getFullName()));
        documents.textColumn("Document", 190, r -> r.document.getType().getLabel(), r -> r.document.getNumber(),
                Comparator.comparing(r -> r.document.getType()));
        documents.textColumn("Expiry Date", 140, r -> HrDates.format(r.document.getExpiryDate()),
                r -> "Issued " + HrDates.format(r.document.getIssueDate()), Comparator.comparingLong(Row::days));
        documents.column("Status", 140, (t, i, r) -> StyledTable.badgeCell(t, i, Badges.expiry(r.days())),
                Comparator.comparingLong(Row::days), r -> r.days() == Long.MAX_VALUE ? "No expiry"
                : r.days() < 0 ? "Expired" : r.days() + " days");
        documents.textColumn("Notes", 220, r -> r.document.getNotes().isEmpty() ? "-" : r.document.getNotes(), null, null);
        documents.addFilter("All Types", Arrays.asList(HrTypes.DocumentType.values()), (r, t) -> r.document.getType() == t);
        documents.addFilter("Any Expiry", Arrays.asList("Expired", "Within 7 days", "Within 30 days", "Within 60 days",
                "Within 90 days"), (r, w) -> {
                    long d = r.days();
                    switch (w) {
                        case "Expired":
                            return d < 0;
                        case "Within 7 days":
                            return d >= 0 && d <= 7;
                        case "Within 30 days":
                            return d >= 0 && d <= 30;
                        case "Within 60 days":
                            return d >= 0 && d <= 60;
                        default:
                            return d >= 0 && d <= 90;
                    }
                });
        documents.onClick(this::documentActions);
        gate(documents.addFooterButton("Export CSV", SidebarIcon.FILE, () -> Exporter.exportCsv(this, getSystem(),
                "Document expiry", documents.exportRows())), UserAccount.Permission.EXPORT);

        contracts.setNoun("contracts").setSearch(e -> e.getFullName() + " " + e.getFormattedId());
        contracts.textColumn("Employee", 220, Employee::getFullName, Employee::getFormattedId,
                Comparator.comparing(Employee::getFullName));
        contracts.textColumn("Contract", 170, e -> c(e) == null ? "No contract" : c(e).getType().getLabel(),
                e -> c(e) == null ? null : "From " + HrDates.format(c(e).getStartDate()), null);
        contracts.column("Ends", 150, (t, i, e) -> c(e) == null || c(e).getEndDate() == null
                ? StyledTable.badgeCell(t, i, Badges.of(c(e) == null ? "Missing" : "Indefinite", c(e) == null ? Badges.RED
                : Badges.GREEN)) : StyledTable.badgeCell(t, i, Badges.expiry(c(e).daysToExpiry())),
                Comparator.comparingLong(e -> c(e) == null ? Long.MIN_VALUE : c(e).daysToExpiry()),
                e -> c(e) == null || c(e).getEndDate() == null ? "-" : HrDates.format(c(e).getEndDate()));
        contracts.textColumn("Probation", 170, e -> c(e) == null || c(e).getProbationEnd() == null ? "-"
                : (c(e).isInProbation(HrDates.today()) ? "Until " : "Ended ") + HrDates.format(c(e).getProbationEnd()),
                e -> c(e) == null ? null : c(e).getProbationMonths() + " month(s), notice " + c(e).getNoticeDays() + " days", null);
        contracts.textColumn("Amendments", 120, e -> c(e) == null ? "-" : String.valueOf(c(e).getAmendments().size()),
                null, null);
        contracts.addFilter("All Contracts", Arrays.asList("Fixed term", "Indefinite", "Ending within 90 days",
                "In probation", "Missing"), (e, f) -> {
                    Contract c = c(e);
                    switch (f) {
                        case "Fixed term":
                            return c != null && c.getType() == HrTypes.ContractType.FIXED_TERM;
                        case "Indefinite":
                            return c != null && c.getType() == HrTypes.ContractType.INDEFINITE;
                        case "Ending within 90 days":
                            return c != null && c.getEndDate() != null && c.daysToExpiry() <= 90;
                        case "In probation":
                            return c != null && c.isInProbation(HrDates.today());
                        default:
                            return c == null;
                    }
                });
        contracts.onClick(e -> getNavigator().showEmployeeProfile(e, "Contract"));
        gate(contracts.addFooterButton("Export CSV", SidebarIcon.FILE, () -> Exporter.exportCsv(this, getSystem(),
                "Contracts", contracts.exportRows())), UserAccount.Permission.EXPORT);

        FlatTabs tabs = new FlatTabs();
        tabs.addTab("Documents", documents);
        tabs.addTab("Contracts & Probation", contracts);
        getContent().add(tabs, BorderLayout.CENTER);
    }

    private static Contract c(Employee e) {
        return e.getProfile().getContract();
    }

    @Override
    public void refresh() {
        List<Row> rows = new ArrayList<>();
        List<Employee> employed = new ArrayList<>();
        for (Employee e : getSystem().getEmployeesInScope()) {
            if (!e.getStatus().isEmployed()) {
                continue;
            }
            employed.add(e);
            for (HrRecords.EmployeeDocument d : e.getProfile().getDocuments()) {
                rows.add(new Row(e, d));
            }
        }
        rows.sort(Comparator.comparingLong(Row::days));
        documents.setRows(rows);
        employed.sort(Comparator.comparingLong(e -> c(e) == null ? Long.MIN_VALUE : c(e).daysToExpiry()));
        contracts.setRows(employed);
        int[] t = getSystem().getPolicy().getDocumentAlertDays();
        StringBuilder sb = new StringBuilder();
        for (int d : t) {
            sb.append(sb.length() == 0 ? "" : "/").append(d);
        }
        setTitle("Documents & Contract Expiry  •  alerts at " + sb + " days");
    }

    /**
     * Name: addDocument
     * Purpose: Opens the add-document form.
     *
     * @param employee pre-selected employee, or null
     */
    void addDocument(Employee employee) {
        List<Employee> people = new ArrayList<>();
        for (Employee e : getSystem().getEmployeesInScope()) {
            if (e.getStatus().isEmployed()) {
                people.add(e);
            }
        }
        people.sort(Comparator.comparing(Employee::getFullName));
        FormDialog f = new FormDialog(this, "Add Document", 560);
        f.combo("emp", "Employee", people, employee)
                .combo("type", "Document type", Arrays.asList(HrTypes.DocumentType.values()), HrTypes.DocumentType.PASSPORT)
                .text("no", "Document number", "", "")
                .text("att", "Scanned copy (file path / reference)", "", "Optional")
                .date("issue", "Issue date", null)
                .date("exp", "Expiry date", null)
                .area("notes", "Notes", "", "")
                .onSave("Add", null, form -> {
                    Employee e = form.getChoice("emp");
                    if (e == null) {
                        throw new IllegalArgumentException("Choose the employee.");
                    }
                    new EmployeeRecordsManager(getSystem()).addDocument(e.getEmployeeId(),
                            new HrRecords.EmployeeDocument(form.getChoice("type"), form.getText("no"),
                                    form.getOptionalDate("issue"), form.getOptionalDate("exp"), form.getText("att"),
                                    form.getText("notes")));
                });
        if (f.open()) {
            getNavigator().dataChanged();
        }
    }

    private void documentActions(Row r) {
        String choice = AppDialog.choose(this, r.document.getType().getLabel() + " - " + r.employee.getFullName(),
                "Number: " + r.document.getNumber() + "\nIssued: " + HrDates.format(r.document.getIssueDate())
                + "\nExpires: " + HrDates.format(r.document.getExpiryDate()) + "\nCopy: "
                + (r.document.getAttachment().isEmpty() ? "-" : r.document.getAttachment()),
                Arrays.asList("Renew / update", "Remove", "Open employee profile"), "Choose an action...", "Continue");
        if ("Renew / update".equals(choice)) {
            editDocument(this, getSystem(), r.employee, r.document);
            getNavigator().dataChanged();
        } else if ("Remove".equals(choice)) {
            if (AppDialog.confirm(this, "Remove Document", "Remove this " + r.document.getType().getLabel()
                    + " record?", "Remove", true, null, null)) {
                run("Remove Document", () -> new EmployeeRecordsManager(getSystem())
                        .removeDocument(r.employee.getEmployeeId(), r.document));
            }
        } else if (choice != null) {
            getNavigator().showEmployeeProfile(r.employee, "Documents");
        }
    }

    /**
     * Name: editDocument
     * Purpose: Shows the renew/update form for a document.
     *
     * @param parent parent component
     * @param system the system
     * @param e the employee
     * @param d the document
     */
    static void editDocument(java.awt.Component parent, HrSystem system, Employee e, HrRecords.EmployeeDocument d) {
        FormDialog f = new FormDialog(parent, "Update " + d.getType().getLabel(), 540);
        f.text("no", "Document number", d.getNumber(), "")
                .text("att", "Scanned copy", d.getAttachment(), "Optional")
                .date("issue", "Issue date", d.getIssueDate())
                .date("exp", "Expiry date", d.getExpiryDate())
                .area("notes", "Notes", d.getNotes(), "")
                .onSave("Save", null, form -> new EmployeeRecordsManager(system).updateDocument(e.getEmployeeId(), d,
                        form.getText("no"), form.getOptionalDate("issue"), form.getOptionalDate("exp"),
                        form.getText("att"), form.getText("notes")));
        f.open();
    }

    private void alertSettings() {
        if (!can(UserAccount.Permission.MANAGE_POLICIES)) {
            AppDialog.showError(this, "Alert Settings", "Only HR managers and administrators can change alert settings.");
            return;
        }
        int[] t = getSystem().getPolicy().getDocumentAlertDays();
        StringBuilder sb = new StringBuilder();
        for (int d : t) {
            sb.append(sb.length() == 0 ? "" : ", ").append(d);
        }
        FormDialog f = new FormDialog(this, "Document Alert Settings", 480);
        f.wideText("days", "Alert before expiry (days, comma separated)", sb.toString(), "90, 60, 30, 7")
                .note("The largest value is when an alert first appears; the smallest marks it as critical.")
                .onSave("Save", null, form -> {
                    String[] parts = form.getText("days").split("[,\\s]+");
                    int[] days = new int[parts.length];
                    for (int i = 0; i < parts.length; i++) {
                        try {
                            days[i] = Integer.parseInt(parts[i].trim());
                        } catch (NumberFormatException ex) {
                            throw new IllegalArgumentException("Enter whole numbers separated by commas.");
                        }
                    }
                    getSystem().getPolicy().setDocumentAlertDays(days);
                    getSystem().audit("UPDATE", "POLICY", "Document alert days set to " + form.getText("days"));
                });
        if (f.open()) {
            getNavigator().dataChanged();
        }
    }
}
