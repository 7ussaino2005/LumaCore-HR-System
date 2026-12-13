package hrsystem;

import hrsystem.Workspace.Finding;
import hrsystem.Workspace.State;
import java.awt.BorderLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import javax.swing.JButton;

/**
 * Name: FindingsPage
 * Purpose: GUI class - problems noted by an auditor and the answers of the
 * responsible manager, and the audit report as a PDF. Writing a finding
 * does not change any HR record.
 *
 * @author Hussain Alaskari
 * @version 6.0
 */
public class FindingsPage extends PagePanel {

    private static final long serialVersionUID = 1L;

    private final DataTable<Finding> table = new DataTable<>(58, "Search findings...");

    /**
     * Name: FindingsPage Constructor
     * Purpose: Builds the page.
     *
     * @param navigator page navigator
     */
    public FindingsPage(PageNavigator navigator) {
        super(navigator, "Audit Findings");
        JButton add = actionButton("New Finding", SidebarIcon.PLUS, UITheme.ButtonStyle.PRIMARY);
        add.addActionListener(e -> add());
        addAction(add);
        JButton report = actionButton("Audit Report (PDF)", SidebarIcon.FILE, UITheme.ButtonStyle.SECONDARY);
        report.addActionListener(e -> report());
        addAction(report);
        table.setNoun("findings").setSearch(f -> f.area + " " + f.text + " " + f.author);
        table.textColumn("Finding", 440, f -> f.text, f -> f.area, null);
        table.column("Level", 110, (t, i, f) -> StyledTable.badgeCell(t, i, Badges.of(f.level, "High".equals(f.level)
                ? Badges.RED : "Medium".equals(f.level) ? Badges.AMBER : Badges.GREY)), null, f -> f.level);
        table.textColumn("Written by", 170, f -> f.author, f -> HrDates.format(f.date), null);
        table.column("Status", 120, (t, i, f) -> StyledTable.badgeCell(t, i, FeedbackPage.badge(f.state)), null,
                f -> f.state.toString());
        table.textColumn("Response", 300, f -> f.response.isEmpty() ? "-" : f.response, null, null);
        table.onClick(this::open);
        getContent().add(table, BorderLayout.CENTER);
    }

    private WorkspaceManager manager() {
        return new WorkspaceManager(getSystem());
    }

    private void add() {
        FormDialog f = new FormDialog(this, "New Audit Finding", 560);
        f.combo("area", "Area", Arrays.asList("Accounts and access", "Payroll", "Leave and attendance", "Documents",
                "Complaints", "Backups", "Other"), "Accounts and access")
                .combo("level", "Level", Arrays.asList("Low", "Medium", "High"), "Medium")
                .area("text", "What did you find?", "", "Describe the facts. Do not include confidential details.")
                .onSave("Save", null, form -> manager().addFinding(form.getChoice("area"), form.getChoice("level"),
                        form.getText("text")));
        if (f.open()) {
            getNavigator().dataChanged();
        }
    }

    private void open(Finding f) {
        FormDialog d = new FormDialog(this, f.area + " - " + f.level, 560);
        d.note(f.text).combo("state", "Status", Arrays.asList(State.values()), f.state)
                .area("text", "Response of the responsible manager", f.response, "What will be done and by when?")
                .onSave("Save Response", null, form -> manager().answerFinding(f, form.getChoice("state"),
                        form.getText("text")));
        if (d.open()) {
            getNavigator().dataChanged();
        }
    }

    /** Writes a summary of the last 30 days for the auditor's own use. */
    private void report() {
        Exporter.exportOwnPdf(this, getSystem(), "Audit report " + HrDates.today(), buildReport());
    }

    @Override
    public void refresh() {
        table.setRows(manager().getFindings());
    }

    /** Builds the audit report of the last 30 days. */
    Exporter.Pdf buildReport() {
        LocalDate from = HrDates.today().minusDays(30);
        Map<String, Integer> actions = new TreeMap<>();
        List<String> refused = new ArrayList<>();
        for (AuditEntry a : getSystem().getAuditLog()) {
            if (!a.getTime().toLocalDate().isBefore(from)) {
                actions.merge(a.getAction(), 1, Integer::sum);
                if ((a.getAction().equals("DENIED") || a.getAction().equals("LOGIN_FAILED")) && refused.size() < 25) {
                    refused.add(HrDates.format(a.getTime()) + "  " + a.getUser() + "  " + a.getRecord() + "  "
                            + a.getDetails());
                }
            }
        }
        Exporter.Pdf pdf = new Exporter.Pdf("Audit report", false);
        pdf.heading("Audit report " + HrDates.format(from) + " - " + HrDates.format(HrDates.today()));
        pdf.paragraph("Prepared by " + getSystem().getCurrentUserName() + " from the audit log of the HR system.");
        pdf.heading("Recorded actions");
        for (Map.Entry<String, Integer> a : actions.entrySet()) {
            pdf.paragraph(a.getKey() + ": " + a.getValue());
        }
        pdf.heading("Refused actions and failed sign-ins (latest 25)");
        pdf.paragraph(refused.isEmpty() ? "None." : String.join("\n", refused));
        pdf.heading("Findings");
        for (Finding f : manager().getFindings()) {
            pdf.paragraph(HrDates.format(f.date) + "  [" + f.level + ", " + f.state + "]  " + f.area + ": " + f.text
                    + (f.response.isEmpty() ? "" : "\nResponse: " + f.response));
        }
        getSystem().require(UserAccount.Permission.VIEW_AUDIT);
        return pdf;
    }
}
