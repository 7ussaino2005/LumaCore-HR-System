package hrsystem;

import java.awt.BorderLayout;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.filechooser.FileNameExtensionFilter;

/**
 * Name: LettersPanel
 * Purpose: GUI class for "Letters &amp; Certificates". HR prepares salary,
 * employment and experience certificates, no-objection certificates and
 * salary-transfer letters in English, Arabic or both, checks a DRAFT
 * preview, and issues the numbered letter (read-only PDF and Word copies
 * in the letter register). Employees see their own letters and can
 * request new ones.
 *
 * @author Hussain Alaskari
 * @version 4.0
 */
public class LettersPanel extends PagePanel {

    private static final long serialVersionUID = 1L;

    private final DataTable<IssuedLetter> table = new DataTable<>(62, "Search letters...");
    private final JButton issue;
    private final JButton requests;
    private final JButton verify;

    /**
     * Name: LettersPanel Constructor
     *
     * @param navigator page navigator
     */
    public LettersPanel(PageNavigator navigator) {
        super(navigator, "Letters & Certificates");
        issue = actionButton("Issue Letter", SidebarIcon.PLUS, UITheme.ButtonStyle.PRIMARY);
        issue.addActionListener(e -> issueLetter(null));
        addAction(issue);
        requests = actionButton("Requests", SidebarIcon.LIST, UITheme.ButtonStyle.SECONDARY);
        requests.addActionListener(e -> showRequests());
        addAction(requests);
        verify = actionButton("Verify a PDF", SidebarIcon.CHECK, UITheme.ButtonStyle.SECONDARY);
        verify.setToolTipText("Check whether a PDF someone sends back is an unchanged letter from the register");
        verify.addActionListener(e -> verifyFile());
        addAction(verify);

        table.setNoun("letters").setSearch(l -> l.getReference() + " " + l.getType() + " " + name(l.getEmployeeId())
                + " " + l.getAddressedTo());
        table.textColumn("Reference", 160, IssuedLetter::getReference, l -> l.getLanguage().toString(),
                Comparator.comparing(IssuedLetter::getIssuedAt));
        table.textColumn("Letter", 230, l -> l.getType().toString(), IssuedLetter::getSummary,
                Comparator.comparing(l -> l.getType().toString()));
        table.textColumn("Employee", 200, l -> name(l.getEmployeeId()), l -> {
            Employee e = getSystem().findEmployee(l.getEmployeeId());
            return e == null ? "" : e.getFormattedId();
        }, Comparator.comparing(l -> name(l.getEmployeeId())));
        table.textColumn("Addressed to", 230, IssuedLetter::getAddressedTo, IssuedLetter::getPurpose, null);
        table.textColumn("Issued", 160, l -> HrDates.format(l.getIssuedAt().toLocalDate()), IssuedLetter::getIssuedBy,
                Comparator.comparing(IssuedLetter::getIssuedAt));
        table.column("Status", 110, (t, r, l) -> StyledTable.badgeCell(t, r, l.isRevoked()
                ? Badges.of("Revoked", Badges.RED) : Badges.of("Valid", Badges.GREEN)),
                Comparator.comparing(IssuedLetter::isRevoked), l -> l.isRevoked() ? "Revoked" : "Valid");
        table.addFilter("All Letter Types", Arrays.asList(IssuedLetter.Type.values()), (l, t) -> l.getType() == t);
        table.onClick(this::openLetter);
        gate(table.addFooterButton("Export CSV", SidebarIcon.FILE, () -> Exporter.exportCsv(this, getSystem(),
                "Letter register", table.exportRows())), UserAccount.Permission.EXPORT);
        getContent().add(table, BorderLayout.CENTER);
    }

    private LetterManager manager() {
        return new LetterManager(getSystem());
    }

    private String name(int employeeId) {
        Employee e = getSystem().findEmployee(employeeId);
        return e == null ? "(deleted)" : e.getFullName();
    }

    @Override
    protected boolean isSelfService() {
        return PageAccess.isPersonal(getSystem(), "letters");
    }

    @Override
    public void refresh() {
        boolean staff = can(UserAccount.Permission.ISSUE_LETTERS) && !isSelfService();
        setTitle(staff ? "Letters & Certificates" : "My Letters");
        issue.setText(staff ? "Issue Letter" : "Request Letter");
        issue.setPreferredSize(new java.awt.Dimension(170, 46));
        requests.setPreferredSize(new java.awt.Dimension(170, 46));
        verify.setVisible(staff);
        int pending = 0;
        for (IssuedLetter.Request r : manager().getVisibleRequests()) {
            if (r.getStatus() == IssuedLetter.RequestStatus.PENDING) {
                pending++;
            }
        }
        requests.setText(staff ? "Requests" + (pending > 0 ? " (" + pending + ")" : "") : "My Requests");
        table.setRows(manager().getVisibleLetters());
    }

    private List<Employee> employees() {
        List<Employee> list = new ArrayList<>();
        for (Employee e : getSystem().getEmployeesInScope()) {
            if (getSystem().isInScope(e.getEmployeeId())) {
                list.add(e);
            }
        }
        list.sort(Comparator.comparing(Employee::getFullName));
        return list;
    }

    private void issueLetter(IssuedLetter.Request from) {
        boolean staff = can(UserAccount.Permission.ISSUE_LETTERS) && !isSelfService();
        if (!staff) {
            requestLetter();
            return;
        }
        Employee preset = from == null ? null : getSystem().findEmployee(from.getEmployeeId());
        FormDialog f = new FormDialog(this, from == null ? "Issue Letter" : "Issue Requested Letter", 600);
        Object[] values = new Object[5];
        f.combo("emp", "Employee", employees(), preset)
                .combo("type", "Letter", Arrays.asList(IssuedLetter.Type.values()),
                        from == null ? IssuedLetter.Type.SALARY_CERTIFICATE : from.getType())
                .combo("lang", "Language", Arrays.asList(IssuedLetter.Language.values()),
                        from == null ? IssuedLetter.Language.BILINGUAL : from.getLanguage())
                .wideText("to", "Addressed to", from == null || from.getAddressedTo().isEmpty()
                        ? "To Whom It May Concern" : from.getAddressedTo(), "e.g. the bank or embassy")
                .wideText("purpose", "Purpose", from == null ? "" : from.getPurpose(),
                        "e.g. personal loan application / travel to the UK")
                .note("The letter states facts from the employee record only. A DRAFT preview opens first; the "
                        + "reference number is given only when you confirm. Issued letters are kept read-only "
                        + "with a SHA-256 fingerprint and cannot be deleted, only revoked.")
                .onSave("Preview", null, form -> {
                    Employee e = form.getChoice("emp");
                    if (e == null) {
                        throw new IllegalArgumentException("Choose the employee.");
                    }
                    values[0] = e;
                    values[1] = form.getChoice("type");
                    values[2] = form.getChoice("lang");
                    values[3] = form.getText("to");
                    values[4] = form.getText("purpose");
                    try {
                        DocumentExport.open(manager().preview((IssuedLetter.Type) values[1], e.getEmployeeId(),
                                (String) values[3], (String) values[4], (IssuedLetter.Language) values[2]),
                                getSystem().getCompany(), DocumentExport.Format.PDF);
                    } catch (IOException ex) {
                        throw new IllegalStateException("The preview could not be opened: " + ex.getMessage());
                    }
                });
        if (!f.open()) {
            return;
        }
        Employee e = (Employee) values[0];
        if (!AppDialog.confirm(this, "Issue Letter", "Check the DRAFT preview that was opened.\n\nIssue the "
                + values[1] + " for " + e.getFullName() + " now? It will receive the next reference number.",
                "Issue Letter", false, null, null)) {
            return;
        }
        IssuedLetter[] made = new IssuedLetter[1];
        boolean ok = run("Issue Letter", () -> {
            try {
                if (from != null) {
                    made[0] = manager().fulfil(from, (IssuedLetter.Type) values[1], (String) values[3],
                            (String) values[4], (IssuedLetter.Language) values[2]);
                } else {
                    made[0] = manager().issue((IssuedLetter.Type) values[1], e.getEmployeeId(), (String) values[3],
                            (String) values[4], (IssuedLetter.Language) values[2]);
                }
            } catch (IOException ex) {
                throw new IllegalStateException("The letter files could not be written: " + ex.getMessage());
            }
        });
        if (ok && AppDialog.confirm(this, "Letter Issued", made[0].getReference() + " was issued and added to the "
                + "letter register.\n\nOpen the PDF now?", "Open PDF", false, null, null)) {
            open(made[0], false);
        }
    }

    private void requestLetter() {
        UserAccount u = getSystem().getCurrentUser();
        if (u == null || u.getEmployeeId() <= 0) {
            AppDialog.showError(this, "Request Letter", "Your account is not linked to an employee record.");
            return;
        }
        FormDialog f = new FormDialog(this, "Request a Letter", 560);
        f.combo("type", "Letter", Arrays.asList(IssuedLetter.Type.values()), IssuedLetter.Type.SALARY_CERTIFICATE)
                .combo("lang", "Language", Arrays.asList(IssuedLetter.Language.values()), IssuedLetter.Language.BILINGUAL)
                .wideText("to", "Addressed to", "To Whom It May Concern", "e.g. the bank or embassy")
                .wideText("purpose", "Purpose", "", "Why you need the letter")
                .onSave("Send Request", "Your request was sent to HR.", form -> manager().request(u.getEmployeeId(),
                        form.getChoice("type"), form.getText("to"), form.getText("purpose"), form.getChoice("lang")));
        f.open();
        getNavigator().dataChanged();
    }

    private void showRequests() {
        boolean staff = can(UserAccount.Permission.ISSUE_LETTERS) && !isSelfService();
        List<IssuedLetter.Request> all = manager().getVisibleRequests();
        if (!staff) {
            if (all.isEmpty()) {
                AppDialog.showMessage(this, "My Requests", "You have not requested any letters yet.", AppDialog.Kind.INFO);
                return;
            }
            List<String> rows = new ArrayList<>();
            List<IssuedLetter.Request> pending = new ArrayList<>();
            for (IssuedLetter.Request r : all) {
                rows.add(HrDates.format(r.getRequestedAt().toLocalDate()) + "  " + r.getType() + " - " + r.getStatus()
                        + (r.getLetterReference() == null ? "" : " (" + r.getLetterReference() + ")")
                        + (r.getNote().isEmpty() ? "" : ": " + r.getNote()));
                if (r.getStatus() == IssuedLetter.RequestStatus.PENDING) {
                    pending.add(r);
                }
            }
            if (pending.isEmpty()) {
                AppDialog.showMessage(this, "My Requests", String.join("\n", rows), AppDialog.Kind.INFO);
                return;
            }
            IssuedLetter.Request r = AppDialog.choose(this, "My Requests", String.join("\n", rows)
                    + "\n\nYou can cancel a request that is still pending.", pending, "Choose a request to cancel...",
                    "Cancel Request");
            if (r != null) {
                run("Cancel Request", () -> manager().cancel(r));
            }
            return;
        }
        List<IssuedLetter.Request> pending = new ArrayList<>();
        for (IssuedLetter.Request r : all) {
            if (r.getStatus() == IssuedLetter.RequestStatus.PENDING) {
                pending.add(r);
            }
        }
        if (pending.isEmpty()) {
            AppDialog.showMessage(this, "Letter Requests", "No requests are waiting.", AppDialog.Kind.SUCCESS);
            return;
        }
        List<String> labels = new ArrayList<>();
        for (IssuedLetter.Request r : pending) {
            labels.add("REQ-" + r.getId() + "  " + name(r.getEmployeeId()) + " - " + r.getType() + " ("
                    + HrDates.format(r.getRequestedAt().toLocalDate()) + ")");
        }
        String label = AppDialog.choose(this, "Letter Requests", pending.size() + " request(s) waiting.", labels,
                "Choose a request...", "Open");
        if (label == null) {
            return;
        }
        IssuedLetter.Request r = pending.get(labels.indexOf(label));
        String action = AppDialog.choose(this, "REQ-" + r.getId(), name(r.getEmployeeId()) + " asked for a "
                + r.getType() + " (" + r.getLanguage() + ")\nAddressed to: " + r.getAddressedTo() + "\nPurpose: "
                + r.getPurpose(), Arrays.asList("Prepare and issue", "Reject"), "Choose...", "Continue");
        if ("Prepare and issue".equals(action)) {
            issueLetter(r);
        } else if ("Reject".equals(action)) {
            FormDialog f = new FormDialog(this, "Reject Request", 520);
            f.area("why", "Reason (shown to the employee)", "", "")
                    .onSave("Reject", null, form -> manager().reject(r, form.getText("why")));
            if (f.open()) {
                getNavigator().dataChanged();
            }
        }
    }

    private void openLetter(IssuedLetter l) {
        boolean staff = can(UserAccount.Permission.ISSUE_LETTERS) && !isSelfService();
        List<String> options = new ArrayList<>(Arrays.asList("Open PDF", "Open Word copy", "Verify integrity",
                "Copy reference"));
        if (staff) {
            options.add("Show in folder");
            if (!l.isRevoked()) {
                options.add("Revoke letter");
            }
        }
        String info = l.getReference() + " - " + l.getType() + "\n" + name(l.getEmployeeId()) + "\nAddressed to: "
                + l.getAddressedTo() + (l.getPurpose().isEmpty() ? "" : "\nPurpose: " + l.getPurpose())
                + "\nIssued " + HrDates.format(l.getIssuedAt()) + " by " + l.getIssuedBy()
                + "\nSHA-256: " + l.getSha256()
                + (l.isRevoked() ? "\n\nREVOKED by " + l.getRevokedBy() + ": " + l.getRevokedReason() : "");
        String choice = AppDialog.choose(this, l.getReference(), info, options, "Choose an action...", "Continue");
        if (choice == null) {
            return;
        }
        switch (choice) {
            case "Open PDF":
                open(l, false);
                break;
            case "Open Word copy":
                open(l, true);
                break;
            case "Verify integrity":
                String result = manager().verify(l);
                AppDialog.showMessage(this, "Verify " + l.getReference(), result,
                        result.startsWith("Intact") ? AppDialog.Kind.SUCCESS : AppDialog.Kind.ERROR);
                break;
            case "Copy reference":
                Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(l.getReference()), null);
                break;
            case "Show in folder":
                DocumentExport.reveal(manager().file(l, false));
                break;
            default:
                FormDialog f = new FormDialog(this, "Revoke " + l.getReference(), 520);
                f.note("The letter stays in the register marked as revoked. Tell the recipient if it was already sent.")
                        .area("why", "Reason", "", "e.g. wrong salary amount - replaced by a new letter")
                        .onSave("Revoke", null, form -> manager().revoke(l, form.getText("why")));
                if (f.open()) {
                    getNavigator().dataChanged();
                }
                break;
        }
    }

    private void open(IssuedLetter l, boolean word) {
        try {
            File f = manager().file(l, word);
            if (!f.isFile()) {
                throw new IOException("The stored file was not found: " + f.getAbsolutePath());
            }
            AppFiles.open(f);
        } catch (IOException | RuntimeException ex) {
            AppDialog.showError(this, "Open Letter", ex.getMessage());
        }
    }

    private void verifyFile() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Choose the PDF to check");
        chooser.setFileFilter(new FileNameExtensionFilter("PDF files", "pdf"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try {
            IssuedLetter l = manager().verifyFile(chooser.getSelectedFile());
            if (l == null) {
                AppDialog.showMessage(this, "Verify a PDF", "This file does NOT match any letter in the register. "
                        + "It may have been changed, or it was not issued by this system.", AppDialog.Kind.ERROR);
            } else {
                AppDialog.showMessage(this, "Verify a PDF", "Genuine and unchanged: " + l.getReference() + " - "
                        + l.getType() + " for " + name(l.getEmployeeId()) + ", issued "
                        + HrDates.format(l.getIssuedAt()) + (l.isRevoked() ? "\n\nNOTE: this letter was REVOKED: "
                        + l.getRevokedReason() : ""), l.isRevoked() ? AppDialog.Kind.WARNING : AppDialog.Kind.SUCCESS);
            }
        } catch (IOException | RuntimeException ex) {
            AppDialog.showError(this, "Verify a PDF", ex.getMessage());
        }
    }
}
