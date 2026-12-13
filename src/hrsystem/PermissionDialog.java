package hrsystem;

import hrsystem.UserAccount.Permission;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

/**
 * Name: PermissionDialog
 * Purpose: GUI class - edits the role and the individual permissions of
 * one account. Permissions are shown as a table of modules and actions.
 * Anything given on top of the role can have a last day. The rules are in
 * AccountManager; this class only collects the choices.
 *
 * @author Hussain Alaskari
 * @version 5.0
 */
public class PermissionDialog extends ModalDialog {

    private static final long serialVersionUID = 1L;

    private static final String[] ACTIONS = {"View", "Create", "Edit / Manage", "Delete", "Approve / Decide", "Export"};

    /** Modules and the permission behind each action (null = no such action). */
    private static final Object[][] MODULES = {
        {"Employees & departments", Permission.VIEW_EMPLOYEES, Permission.ADD_EMPLOYEES, Permission.EDIT_EMPLOYEES,
            Permission.DELETE_EMPLOYEES, null, null},
        {"Documents, contracts & offboarding", Permission.VIEW_DOCUMENTS, null, Permission.MANAGE_RECORDS, null, null, null},
        {"Salary & payroll", Permission.VIEW_SALARY, null, Permission.MANAGE_PAYROLL, null, Permission.APPROVE_PAYROLL, null},
        {"Leave", null, null, Permission.MANAGE_LEAVE, null, Permission.APPROVE_LEAVE, null},
        {"Attendance", Permission.VIEW_ATTENDANCE, null, Permission.MANAGE_ATTENDANCE, null, null, null},
        {"Discipline", null, null, Permission.MANAGE_DISCIPLINE, null, Permission.DECIDE_DISCIPLINE, null},
        {"Complaints", null, null, Permission.INVESTIGATE, null, Permission.MANAGE_COMPLAINTS, null},
        {"Letters & certificates", null, Permission.ISSUE_LETTERS, null, null, null, null},
        {"Fleet & fuel cards", null, null, Permission.MANAGE_FLEET, null, null, null},
        {"Policies & legal rules", null, null, Permission.MANAGE_POLICIES, null, null, null},
        {"Users & permissions", null, null, Permission.MANAGE_USERS, null, null, null},
        {"Audit log", Permission.VIEW_AUDIT, null, null, null, null, null},
        {"Company settings", null, null, Permission.MANAGE_SETTINGS, null, null, null},
        {"Backups", null, null, Permission.MANAGE_BACKUPS, null, null, null},
        {"News, awards & feedback", null, Permission.PUBLISH_NEWS, null, null, null, null},
        {"Tables & reports", null, null, null, null, null, Permission.EXPORT}};

    /** Permissions that need an extra confirmation. */
    private static final Set<Permission> SENSITIVE = EnumSet.of(Permission.VIEW_SALARY, Permission.MANAGE_PAYROLL,
            Permission.APPROVE_PAYROLL, Permission.DELETE_EMPLOYEES, Permission.DECIDE_DISCIPLINE,
            Permission.MANAGE_COMPLAINTS, Permission.MANAGE_USERS, Permission.MANAGE_SETTINGS, Permission.MANAGE_BACKUPS);

    private final transient AccountManager manager;
    private final transient UserAccount account;
    private final JComboBox<HrTypes.Role> role = new JComboBox<>(HrTypes.Role.values());
    private final Map<Permission, JCheckBox> boxes = new EnumMap<>(Permission.class);
    private final Map<Permission, DatePicker> dates = new EnumMap<>(Permission.class);
    private final JPanel extras = new JPanel();
    private final JLabel summary = UITheme.label(" ", Font.BOLD, 13, UITheme.TEXT);
    private final JTextField reason = new JTextField();
    private final JLabel error = UITheme.errorLabel();

    /**
     * Name: PermissionDialog Constructor
     * Purpose: Builds the editor with the current access of the account.
     *
     * @param parent parent component
     * @param manager account rules
     * @param account the account to change
     */
    public PermissionDialog(Component parent, AccountManager manager, UserAccount account) {
        super(SwingUtilities.getWindowAncestor(parent), "Role & Permissions - " + account.getDisplayName(), 940);
        this.manager = manager;
        this.account = account;
        int row = 0;
        JPanel top = new JPanel(new BorderLayout(12, 0));
        top.setOpaque(false);
        top.add(fieldLabel("Primary role"), BorderLayout.WEST);
        UITheme.styleComboBox(role, "Choose a role");
        role.setSelectedItem(account.getRole());
        role.setPreferredSize(new Dimension(280, 42));
        top.add(role, BorderLayout.CENTER);
        JButton defaults = UITheme.button("Restore Role Defaults", UITheme.ButtonStyle.SECONDARY);
        defaults.addActionListener(e -> select(UserAccount.permissions(chosenRole())));
        top.add(defaults, BorderLayout.EAST);
        addRow(top, row++, 0);
        addRow(matrix(), row++, 12);
        addRow(summary, row++, 10);
        extras.setOpaque(false);
        extras.setLayout(new BoxLayout(extras, BoxLayout.Y_AXIS));
        addRow(extras, row++, 6);
        addRow(fieldLabel("Reason for the change (kept in the audit log)"), row++, 10);
        UITheme.styleTextField(reason, "e.g. Covers attendance while the supervisor is on leave", null);
        reason.setPreferredSize(new Dimension(200, 42));
        addRow(reason, row++, 6);
        addRow(error, row, 8);

        Set<Permission> current = account.getEffectivePermissions();
        // a temporary permission that has ended stays unticked
        for (Map.Entry<Permission, JCheckBox> b : boxes.entrySet()) {
            b.getValue().setSelected(current.contains(b.getKey()));
            b.getValue().addActionListener(e -> update());
        }
        for (Map.Entry<Permission, LocalDate> d : account.getExpiries().entrySet()) {
            if (current.contains(d.getKey())) {
                dates.put(d.getKey(), picker(d.getValue()));
            }
        }
        role.addActionListener(e -> select(UserAccount.permissions(chosenRole())));
        update();

        JButton cancel = UITheme.button("Cancel", UITheme.ButtonStyle.SECONDARY);
        cancel.addActionListener(e -> dispose());
        JButton save = UITheme.button("Save Access", UITheme.ButtonStyle.PRIMARY);
        save.addActionListener(e -> save());
        addFooterButton(cancel);
        addFooterButton(save);
    }

    private HrTypes.Role chosenRole() {
        return (HrTypes.Role) role.getSelectedItem();
    }

    private static DatePicker picker(LocalDate value) {
        DatePicker p = new DatePicker(value);
        p.setPreferredSize(new Dimension(180, 42));
        return p;
    }

    private JPanel matrix() {
        JPanel grid = new JPanel();
        grid.setOpaque(false);
        grid.setLayout(new BoxLayout(grid, BoxLayout.Y_AXIS));
        grid.setBorder(BorderFactory.createLineBorder(UITheme.BORDER));
        JPanel head = line(UITheme.SURFACE_MUTED);
        head.add(cellLabel("Module", Font.BOLD, SwingConstants.LEFT));
        JPanel headCells = new JPanel(new GridLayout(1, ACTIONS.length));
        headCells.setOpaque(false);
        for (String a : ACTIONS) {
            headCells.add(cellLabel(a, Font.BOLD, SwingConstants.CENTER));
        }
        head.add(headCells);
        grid.add(head);
        for (int i = 0; i < MODULES.length; i++) {
            JPanel r = line(i % 2 == 0 ? UITheme.SURFACE : UITheme.SURFACE_MUTED);
            r.add(cellLabel((String) MODULES[i][0], Font.PLAIN, SwingConstants.LEFT));
            JPanel cells = new JPanel(new GridLayout(1, ACTIONS.length));
            cells.setOpaque(false);
            for (int j = 1; j <= ACTIONS.length; j++) {
                Permission p = (Permission) MODULES[i][j];
                if (p == null) {
                    cells.add(cellLabel("-", Font.PLAIN, SwingConstants.CENTER));
                } else {
                    JCheckBox box = new JCheckBox();
                    UITheme.styleCheck(box);
                    box.setHorizontalAlignment(SwingConstants.CENTER);
                    box.setToolTipText(p.getLabel());
                    box.getAccessibleContext().setAccessibleName(p.getLabel());
                    boxes.put(p, box);
                    cells.add(box);
                }
            }
            r.add(cells);
            grid.add(r);
        }
        return grid;
    }

    /** One table line: a fixed module column and a flexible action area. */
    private static JPanel line(Color fill) {
        JPanel p = new JPanel(new BorderLayout()) {
            private static final long serialVersionUID = 1L;

            @Override
            public Component add(Component c) {
                super.add(c, getComponentCount() == 0 ? BorderLayout.WEST : BorderLayout.CENTER);
                return c;
            }
        };
        p.setBackground(fill);
        p.setPreferredSize(new Dimension(860, 34));
        return p;
    }

    private static JLabel cellLabel(String text, int style, int align) {
        JLabel l = UITheme.label(text, style, 12, "-".equals(text) ? UITheme.PLACEHOLDER : UITheme.TEXT);
        l.setHorizontalAlignment(align);
        if (align == SwingConstants.LEFT) {
            l.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 0));
            l.setPreferredSize(new Dimension(250, 34));
        }
        return l;
    }

    private Set<Permission> chosen() {
        EnumSet<Permission> set = EnumSet.noneOf(Permission.class);
        for (Map.Entry<Permission, JCheckBox> b : boxes.entrySet()) {
            if (b.getValue().isSelected()) {
                set.add(b.getKey());
            }
        }
        return set;
    }

    private void select(Set<Permission> wanted) {
        for (Map.Entry<Permission, JCheckBox> b : boxes.entrySet()) {
            b.getValue().setSelected(wanted.contains(b.getKey()));
        }
        update();
    }

    /** Redraws the summary and the list of temporary permissions. */
    private void update() {
        boolean admin = chosenRole() == HrTypes.Role.ADMIN;
        Set<Permission> base = UserAccount.permissions(chosenRole());
        for (Map.Entry<Permission, JCheckBox> b : boxes.entrySet()) {
            b.getValue().setEnabled(!admin);
        }
        Set<Permission> wanted = chosen();
        EnumSet<Permission> added = EnumSet.noneOf(Permission.class);
        added.addAll(wanted);
        added.removeAll(base);
        EnumSet<Permission> removed = EnumSet.noneOf(Permission.class);
        removed.addAll(base);
        removed.removeAll(wanted);
        dates.keySet().retainAll(added);
        summary.setText("Effective access: " + wanted.size() + " of " + Permission.values().length + " permissions  -  "
                + added.size() + " extra, " + removed.size() + " removed from the role"
                + (admin ? "  (an administrator always has every permission)" : ""));
        extras.removeAll();
        if (!added.isEmpty()) {
            extras.add(note(chosenRole() == HrTypes.Role.EMPLOYEE || chosenRole() == HrTypes.Role.DEPARTMENT_MANAGER
                    ? "Extra permissions apply to the user's own department. Leave the last day empty for no end date."
                    : "Extra permissions. Leave the last day empty for no end date."));
            for (Permission p : added) {
                DatePicker d = dates.get(p);
                if (d == null) {
                    d = picker(null);
                    dates.put(p, d);
                }
                JPanel r = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 2));
                r.setOpaque(false);
                r.setAlignmentX(LEFT_ALIGNMENT);
                JLabel name = UITheme.label(p.getLabel(), Font.PLAIN, 13, UITheme.TEXT);
                name.setPreferredSize(new Dimension(330, 30));
                r.add(name);
                r.add(UITheme.label("Last day", Font.PLAIN, 13, UITheme.TEXT_MUTED));
                r.add(d);
                extras.add(r);
            }
        }
        extras.add(Box.createVerticalStrut(2));
        extras.revalidate();
        if (isShowing()) {
            fitToScreen();
        }
    }

    private static JLabel note(String text) {
        JLabel l = UITheme.label(text, Font.PLAIN, 12, UITheme.TEXT_MUTED);
        l.setAlignmentX(LEFT_ALIGNMENT);
        return l;
    }

    private void save() {
        try {
            Map<Permission, LocalDate> lastDays = new EnumMap<>(Permission.class);
            for (Map.Entry<Permission, DatePicker> d : dates.entrySet()) {
                String typed = d.getValue().getField().getText().trim();
                LocalDate day = d.getValue().getDate();
                if (day == null && !typed.isEmpty()) {
                    throw new IllegalArgumentException("The last day for \"" + d.getKey() + "\" is not a valid date.");
                }
                if (day != null) {
                    lastDays.put(d.getKey(), day);
                }
            }
            Set<Permission> wanted = chosen();
            EnumSet<Permission> risky = EnumSet.noneOf(Permission.class);
            risky.addAll(wanted);
            risky.removeAll(account.getEffectivePermissions());
            risky.retainAll(SENSITIVE);
            if ((!risky.isEmpty() || chosenRole() != account.getRole())
                    && !AppDialog.confirm(this, "Confirm Access Change", (chosenRole() == account.getRole() ? ""
                    : "The role changes from " + account.getRole() + " to " + chosenRole() + ".\n")
                    + (risky.isEmpty() ? "" : "Sensitive permissions will be added:\n- "
                    + risky.toString().replace("[", "").replace("]", "").replace(", ", "\n- ") + "\n")
                    + "\nApply this to " + account.getDisplayName() + "?", "Apply", true, null, null)) {
                return;
            }
            manager.setAccess(account, chosenRole(), wanted, lastDays, reason.getText());
            setConfirmed(true);
            dispose();
        } catch (RuntimeException exception) {
            UITheme.showError(error, exception.getMessage() == null ? exception.toString() : exception.getMessage());
            fitToScreen();
        }
    }
}
