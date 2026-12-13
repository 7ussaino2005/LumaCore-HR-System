package hrsystem;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

/**
 * Name: AccountProfileDialog
 * Purpose: GUI class - the profile of one account: identity, status,
 * sign-in dates, effective permissions and history, with buttons for
 * every action an administrator may take. The chosen action is returned
 * to AccessPanel, which carries it out.
 *
 * @author Hussain Alaskari
 * @version 5.0
 */
public class AccountProfileDialog extends ModalDialog {

    private static final long serialVersionUID = 1L;

    /** Actions offered by the profile. */
    enum Action {
        /** Open the read-only preview. */
        VIEW_AS,
        /** Edit role and permissions. */
        ACCESS,
        /** Change the status. */
        STATUS,
        /** Reset the password. */
        PASSWORD,
        /** Edit name and linked employee. */
        DETAILS,
        /** Delete the account. */
        DELETE
    }

    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm");

    private Action action;

    /**
     * Name: AccountProfileDialog Constructor
     * Purpose: Builds the profile.
     *
     * @param parent parent component
     * @param system the HR system
     * @param account the account
     */
    public AccountProfileDialog(Component parent, HrSystem system, UserAccount account) {
        super(SwingUtilities.getWindowAncestor(parent), "Account Profile", 900);
        Employee e = system.findEmployee(account.getEmployeeId());
        Department d = e == null ? null : system.getDepartmentOf(e);
        int row = 0;

        JPanel head = new JPanel(new BorderLayout(16, 0));
        head.setOpaque(false);
        head.add(new JLabel(AvatarPainter.of(account, account.getDisplayName(), 56)), BorderLayout.WEST);
        head.add(new JLabel("<html><span style='font-size:15px'><b>" + escape(account.getDisplayName())
                + "</b></span><br><span style='color:" + UITheme.html(UITheme.TEXT_MUTED) + "'>" + escape(account.getUsername()) + "  |  "
                + account.getRole().getLabel() + "</span></html>"), BorderLayout.CENTER);
        JPanel badge = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 14));
        badge.setOpaque(false);
        badge.add(badge(account.getStatus()));
        head.add(badge, BorderLayout.EAST);
        addRow(head, row++, 0);

        addRow(PagePanel.detailGrid(
                "Employee", e == null ? "Not linked to an employee" : e.getFullName() + " (" + e.getFormattedId() + ")",
                "Department", d == null ? "-" : d.getName(),
                "Employment status", e == null ? "-" : e.getStatus().getLabel(),
                "Account created", time(account.getCreatedAt(), "Before version 4 (not recorded)"),
                "Last sign-in", time(account.getLastLogin(), "Never"),
                "Last failed sign-in", time(account.getLastFailedLogin(), "None"),
                "Password changed", time(account.getPasswordChangedAt(), "Not recorded"),
                "First sign-in", account.isMustChangePassword() ? "Must choose a new password" : "Nothing pending"),
                row++, 14);

        addRow(UITheme.label("Effective permissions", Font.BOLD, 14, UITheme.TEXT), row++, 8);
        addRow(text(permissionText(account), 104), row++, 6);
        addRow(UITheme.label("Account and permission history", Font.BOLD, 14, UITheme.TEXT), row++, 14);
        addRow(text(historyText(new AccountManager(system).getHistory(account)), 120), row, 6);

        button("View as User", UITheme.ButtonStyle.PRIMARY, Action.VIEW_AS);
        button("Role & Permissions", UITheme.ButtonStyle.PRIMARY, Action.ACCESS);
        button("Status", UITheme.ButtonStyle.SECONDARY, Action.STATUS);
        button("Reset Password", UITheme.ButtonStyle.SECONDARY, Action.PASSWORD);
        button("Edit", UITheme.ButtonStyle.SECONDARY, Action.DETAILS);
        button("Delete", UITheme.ButtonStyle.DANGER, Action.DELETE);
    }

    /** @return the action the administrator chose, or null */
    Action getAction() {
        return action;
    }

    private void button(String text, UITheme.ButtonStyle style, Action a) {
        JButton b = UITheme.button(text, style);
        b.addActionListener(e -> {
            action = a;
            dispose();
        });
        addFooterButton(b);
    }

    private static String time(LocalDateTime t, String none) {
        return t == null ? none : t.format(STAMP);
    }

    /**
     * Name: badge
     * Purpose: Returns the coloured label of a status.
     *
     * @param s the status
     * @return the badge
     */
    static StyledTable.Badge badge(UserAccount.Status s) {
        switch (s) {
            case ACTIVE:
                return Badges.of(s.getLabel(), Badges.GREEN);
            case SUSPENDED:
                return Badges.of(s.getLabel(), Badges.AMBER);
            case LOCKED:
                return Badges.of(s.getLabel(), Badges.RED);
            case INACTIVE:
            default:
                return Badges.of(s.getLabel(), Badges.GREY);
        }
    }

    private static String permissionText(UserAccount u) {
        Set<UserAccount.Permission> set = u.getEffectivePermissions();
        List<String> names = new ArrayList<>();
        Set<UserAccount.Permission> base = UserAccount.permissions(u.getRole());
        for (UserAccount.Permission p : set) {
            LocalDate last = u.getExpiries().get(p);
            names.add(p + (base.contains(p) ? "" : last == null ? " (extra)" : " (extra, until "
                    + HrDates.format(last) + ")"));
        }
        StringBuilder sb = new StringBuilder(set.size() + " of " + UserAccount.Permission.values().length + ": ");
        sb.append(names.isEmpty() ? "own records only (self-service)" : String.join(", ", names));
        if (!u.getRevoked().isEmpty()) {
            sb.append("\nRemoved from the role: ").append(u.getRevoked().toString().replaceAll("[\\[\\]]", ""));
        }
        for (Map.Entry<UserAccount.Permission, LocalDate> d : u.getExpiries().entrySet()) {
            if (!set.contains(d.getKey())) {
                sb.append("\nEnded: ").append(d.getKey()).append(" (last day ").append(HrDates.format(d.getValue()))
                        .append(")");
            }
        }
        return sb.toString();
    }

    private static String historyText(List<AuditEntry> history) {
        StringBuilder sb = new StringBuilder();
        for (AuditEntry a : history) {
            sb.append(a.getTime().format(STAMP)).append("   ").append(a.getAction()).append("   ")
                    .append(a.getDetails()).append("   (by ").append(a.getUser()).append(")\n");
        }
        return sb.length() == 0 ? "No history recorded." : sb.toString().trim();
    }

    private static JScrollPane text(String value, int height) {
        JTextArea area = new JTextArea(value);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(UITheme.font(Font.PLAIN, 13));
        area.setForeground(UITheme.TEXT);
        area.setBackground(UITheme.SURFACE_MUTED);
        area.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        area.setCaretPosition(0);
        JScrollPane scroll = new JScrollPane(area);
        UITheme.styleScrollPane(scroll, UITheme.SURFACE_MUTED);
        scroll.setBorder(BorderFactory.createLineBorder(UITheme.BORDER));
        scroll.setPreferredSize(new Dimension(820, height));
        return scroll;
    }
}
