package hrsystem;

import java.awt.BorderLayout;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * Name: AdminPanels
 * Purpose: Holds the Audit Log page (read-only, filterable).
 *
 * @author Hussain Alaskari
 * @version 3.0
 */
public final class AdminPanels {

    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm");
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");

    private AdminPanels() {
    }

    /** Read-only audit log viewer. */
    public static class AuditPanel extends PagePanel {
        private static final long serialVersionUID = 1L;
        private final DataTable<AuditEntry> table = new DataTable<>(48, "Search user, record or details...");
        private final DatePicker from = new DatePicker(null);
        private final DatePicker to = new DatePicker(null);

        /**
         * Name: AuditPanel Constructor
         * Purpose: Builds the page.
         *
         * @param navigator page navigator
         */
        public AuditPanel(PageNavigator navigator) {
            super(navigator, "Audit Log");
            table.setNoun("entries").setSearch(a -> a.getUser() + " " + a.getAction() + " " + a.getRecord() + " "
                    + a.getDetails());
            table.column("Time", 150, (t, i, a) -> StyledTable.textCell(t, i, null, HrDates.format(a.getTime().toLocalDate()),
                    a.getTime().format(CLOCK), UITheme.TEXT), Comparator.comparing(AuditEntry::getTime),
                    a -> a.getTime().format(STAMP));
            table.textColumn("User", 190, AuditEntry::getUser, null, Comparator.comparing(AuditEntry::getUser));
            table.column("Action", 190, (t, i, a) -> StyledTable.badgeCell(t, i, Badges.of(a.getAction(),
                    a.getAction().contains("FAIL") || a.getAction().equals("DELETE") || a.getAction().equals("DENIED") ? Badges.RED
                    : a.getAction().equals("LOGIN") ? Badges.GREY : Badges.BLUE)),
                    Comparator.comparing(AuditEntry::getAction), AuditEntry::getAction);
            table.textColumn("Record", 200, AuditEntry::getRecord, null, Comparator.comparing(AuditEntry::getRecord));
            table.textColumn("Details", 520, AuditEntry::getDetails, null, null);
            table.addFilter("All Actions", Arrays.asList("LOGIN", "LOGIN_FAILED", "LOGOUT", "CREATE", "UPDATE",
                    "DELETE", "APPROVE", "EXPORT", "DENIED", "ACCESS", "PASSWORD", "PERMISSIONS", "COMPLAINT_SUBMIT",
                    "ASSIGN", "INVESTIGATION", "EVIDENCE_UPLOAD", "LETTER_ISSUE", "LETTER_REVOKE", "ACCOUNTS", "ACCOUNT_STATUS", "PREVIEW_START",
                    "PREVIEW_END", "FLEET_ASSIGN",
                    "FLEET_RETURN", "BACKUP", "RESTORE", "SETTINGS", "ATTENDANCE_BULK"), (a, s) -> a.getAction().equals(s));
            for (DatePicker picker : new DatePicker[] {from, to}) {
                table.addToolbarComponent(UITheme.label(picker == from ? "From" : "To", java.awt.Font.PLAIN, 13,
                        UITheme.TEXT_MUTED));
                picker.setPreferredSize(new java.awt.Dimension(165, 44));
                table.addToolbarComponent(picker);
                picker.getField().getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
                    @Override
                    public void insertUpdate(javax.swing.event.DocumentEvent e) {
                        refresh();
                    }

                    @Override
                    public void removeUpdate(javax.swing.event.DocumentEvent e) {
                        refresh();
                    }

                    @Override
                    public void changedUpdate(javax.swing.event.DocumentEvent e) {
                        refresh();
                    }
                });
            }
            gate(table.addFooterButton("Export CSV", SidebarIcon.FILE, () -> Exporter.exportCsv(this, getSystem(),
                    "Audit log", table.exportRows())), UserAccount.Permission.EXPORT);
            getContent().add(table, BorderLayout.CENTER);
        }

        @Override
        public void refresh() {
            java.time.LocalDate first = dateOf(from);
            java.time.LocalDate last = dateOf(to);
            List<AuditEntry> rows = new ArrayList<>();
            for (AuditEntry a : getSystem().getAuditLog()) { // newest first
                java.time.LocalDate day = a.getTime().toLocalDate();
                if ((first == null || !day.isBefore(first)) && (last == null || !day.isAfter(last))) {
                    rows.add(a);
                }
            }
            table.setRows(rows);
        }

        /** Returns the date, or null while it is empty or still being typed. */
        private static java.time.LocalDate dateOf(DatePicker picker) {
            try {
                return picker.getDate();
            } catch (IllegalArgumentException unfinished) {
                return null;
            }
        }
    }
}
