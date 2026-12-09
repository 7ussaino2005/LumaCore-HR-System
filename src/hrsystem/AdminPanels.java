package hrsystem;

import java.awt.BorderLayout;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import javax.swing.JButton;

/**
 * Name: AdminPanels
 * Purpose: Holds the smaller pages: Notifications (all alerts, clicking
 * one opens the related page), Audit Log (read-only, filterable,
 * exportable) and User Accounts (role-based access control).
 *
 * @author Hussain Alaskari
 * @version 3.0
 */
public final class AdminPanels {

    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm");

    private AdminPanels() {
    }

    /** Lists every alert produced by AlertCenter. */
    public static class NotificationsPanel extends PagePanel {
        private static final long serialVersionUID = 1L;
        private final DataTable<AlertCenter.Alert> table = new DataTable<>(56, "Search notifications...");

        /**
         * Name: NotificationsPanel Constructor
         * Purpose: Builds the page.
         *
         * @param navigator page navigator
         */
        public NotificationsPanel(PageNavigator navigator) {
            super(navigator, "Notifications");
            table.setNoun("notifications").setSearch(a -> a.getTitle() + " " + a.getDetail() + " " + a.getCategory());
            table.column("Severity", 130, (t, i, a) -> StyledTable.badgeCell(t, i, Badges.severity(a.getSeverity())),
                    Comparator.comparing(AlertCenter.Alert::getSeverity), a -> a.getSeverity().getLabel());
            table.textColumn("Category", 160, AlertCenter.Alert::getCategory, null,
                    Comparator.comparing(AlertCenter.Alert::getCategory));
            table.textColumn("Notification", 520, AlertCenter.Alert::getTitle, AlertCenter.Alert::getDetail, null);
            table.textColumn("Date", 140, a -> HrDates.format(a.getDate()), null,
                    Comparator.comparing(a -> a.getDate() == null ? java.time.LocalDate.MAX : a.getDate()));
            table.addFilter("All Severities", Arrays.asList(AlertCenter.Severity.values()), (a, s) -> a.getSeverity() == s);
            table.onClick(a -> {
                Employee e = a.getEmployeeId() > 0 ? getSystem().findEmployee(a.getEmployeeId()) : null;
                if (e != null && AlertCenter.PAGE_EMPLOYEES.equals(a.getPage())) {
                    getNavigator().showEmployeeProfile(e, null);
                } else {
                    getNavigator().navigate(a.getPage());
                }
            });
            getContent().add(table, BorderLayout.CENTER);
        }

        @Override
        public void refresh() {
            List<AlertCenter.Alert> list = new AlertCenter(getSystem()).getAlerts();
            table.setRows(list);
            setTitle("Notifications  •  " + list.size());
        }
    }

    /** Read-only audit log viewer. */
    public static class AuditPanel extends PagePanel {
        private static final long serialVersionUID = 1L;
        private final DataTable<AuditEntry> table = new DataTable<>(48, "Search user, record or details...");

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
            table.textColumn("Time", 160, a -> a.getTime().format(STAMP), null, Comparator.comparing(AuditEntry::getTime));
            table.textColumn("User", 170, AuditEntry::getUser, null, Comparator.comparing(AuditEntry::getUser));
            table.column("Action", 130, (t, i, a) -> StyledTable.badgeCell(t, i, Badges.of(a.getAction(),
                    a.getAction().contains("FAIL") || a.getAction().equals("DELETE") || a.getAction().equals("DENIED") ? Badges.RED
                    : a.getAction().equals("LOGIN") ? Badges.GREY : Badges.BLUE)),
                    Comparator.comparing(AuditEntry::getAction), AuditEntry::getAction);
            table.textColumn("Record", 200, AuditEntry::getRecord, null, Comparator.comparing(AuditEntry::getRecord));
            table.textColumn("Details", 520, AuditEntry::getDetails, null, null);
            table.addFilter("All Actions", Arrays.asList("LOGIN", "LOGIN_FAILED", "LOGOUT", "CREATE", "UPDATE",
                    "DELETE", "APPROVE", "EXPORT", "DENIED", "ACCESS", "PASSWORD", "PERMISSIONS", "COMPLAINT_SUBMIT",
                    "ASSIGN", "INVESTIGATION", "EVIDENCE_UPLOAD", "LETTER_ISSUE", "LETTER_REVOKE", "FLEET_ASSIGN",
                    "FLEET_RETURN", "BACKUP", "RESTORE", "SETTINGS", "ATTENDANCE_BULK"), (a, s) -> a.getAction().equals(s));
            getContent().add(table, BorderLayout.CENTER);
        }

        @Override
        public void refresh() {
            List<AuditEntry> list = new ArrayList<>(getSystem().getAuditLog());
            Collections.reverse(list);
            table.setRows(list);
        }
    }

    /** User accounts and roles. */
    public static class UsersPanel extends PagePanel {
        private static final long serialVersionUID = 1L;
        private final DataTable<UserAccount> table = new DataTable<>(52, "Search users...");

        /**
         * Name: UsersPanel Constructor
         * Purpose: Builds the page.
         *
         * @param navigator page navigator
         */
        public UsersPanel(PageNavigator navigator) {
            super(navigator, "User Accounts & Roles");
            JButton add = actionButton("Add User", SidebarIcon.PLUS, UITheme.ButtonStyle.PRIMARY);
            add.addActionListener(e -> addUser());
            addAction(add);
            JButton perms = actionButton("Permissions", SidebarIcon.LOCK, UITheme.ButtonStyle.SECONDARY);
            perms.setToolTipText("Give or remove individual permissions for one user");
            perms.addActionListener(e -> customPermissions());
            addAction(perms);
            JButton roles = actionButton("Roles", SidebarIcon.USERS, UITheme.ButtonStyle.SECONDARY);
            roles.setToolTipText("Permission matrix and switching roles on or off");
            roles.addActionListener(e -> roles());
            addAction(roles);
            table.setNoun("users").setSearch(u -> u.getUsername() + " " + u.getDisplayName() + " " + u.getRole());
            table.textColumn("User", 260, UserAccount::getDisplayName, UserAccount::getUsername,
                    Comparator.comparing(UserAccount::getUsername));
            table.textColumn("Role", 220, u -> u.getRole().toString(), u -> u.getEmployeeId() > 0
                    ? "Linked to employee " + u.getEmployeeId() : null, Comparator.comparing(UserAccount::getRole));
            table.column("Status", 140, (t, i, u) -> StyledTable.badgeCell(t, i, !u.isActive()
                    ? Badges.of("Disabled", Badges.GREY) : u.isLocked() ? Badges.of("Locked", Badges.RED)
                    : Badges.of("Active", Badges.GREEN)), null, u -> u.isActive() ? "Active" : "Disabled");
            table.textColumn("Last Login", 180, u -> u.getLastLogin() == null ? "Never" : u.getLastLogin().format(STAMP),
                    null, null);
            table.textColumn("Permissions", 480, u -> u.getEffectivePermissions().size() + " of "
                    + UserAccount.Permission.values().length + (u.hasCustomPermissions() ? "  (customised)" : "")
                    + (getSystem().getCompany().isRoleEnabled(u.getRole()) ? "" : "  -  role switched off"),
                    u -> u.getEffectivePermissions().toString()
                    .replace("[", "").replace("]", "").toLowerCase().replace('_', ' '), null);
            table.onClick(this::editUser);
            getContent().add(table, BorderLayout.CENTER);
        }

        @Override
        public void refresh() {
            table.setRows(getSystem().getUsers());
        }

        private void addUser() {
            FormDialog f = new FormDialog(this, "Add User", 520);
            f.text("u", "Username", "", "e.g. sara.hr").text("n", "Display name", "", "")
                    .combo("r", "Role", Arrays.asList(HrTypes.Role.values()), HrTypes.Role.HR_OFFICER)
                    .text("e", "Linked employee ID (self-service, else 0)", "0", "")
                    .password("p", "Initial password (at least 8 characters, letters and digits)")
                    .onSave("Add", null, form -> {
                        getSystem().require(UserAccount.Permission.MANAGE_USERS);
                        int emp = Integer.parseInt(form.getText("e").isEmpty() ? "0" : form.getText("e"));
                        if (emp > 0 && getSystem().findEmployee(emp) == null) {
                            throw new IllegalArgumentException("No employee has ID " + emp + ".");
                        }
                        UserAccount u = new UserAccount(form.getText("u"), form.getText("n"),
                                form.<HrTypes.Role>getChoice("r"), form.getSecret("p"), emp);
                        getSystem().addUser(u);
                        getSystem().audit("CREATE", "USER " + u.getUsername(), u.getRole().toString());
                    });
            if (f.open()) {
                getNavigator().dataChanged();
            }
        }

        private void editUser(UserAccount u) {
            FormDialog f = new FormDialog(this, u.getUsername(), 520);
            f.text("n", "Display name", u.getDisplayName(), "")
                    .combo("r", "Role", Arrays.asList(HrTypes.Role.values()), u.getRole())
                    .text("e", "Linked employee ID", String.valueOf(u.getEmployeeId()), "")
                    .check("a", "Account active", u.isActive())
                    .check("k", "Unlock account (after failed logins)", false)
                    .password("p", "Reset password - temporary (leave blank to keep)")
                    .note("After a reset the user must choose a new password at the next sign-in.")
                    .onSave("Save", null, form -> {
                        getSystem().require(UserAccount.Permission.MANAGE_USERS);
                        UserAccount me = getSystem().getCurrentUser();
                        if (u == me && (!form.isChecked("a") || form.getChoice("r") != HrTypes.Role.ADMIN)
                                && u.getRole() == HrTypes.Role.ADMIN) {
                            throw new IllegalArgumentException("You cannot disable or demote your own administrator account.");
                        }
                        int emp = Integer.parseInt(form.getText("e").isEmpty() ? "0" : form.getText("e"));
                        u.update(form.getText("n"), form.<HrTypes.Role>getChoice("r"), emp, form.isChecked("a"));
                        if (form.isChecked("k")) {
                            u.unlock();
                        }
                        if (!form.getSecret("p").isEmpty()) {
                            u.resetPassword(form.getSecret("p"));
                        }
                        getSystem().audit("UPDATE", "USER " + u.getUsername(), u.getRole() + (u.isActive() ? "" : ", disabled")
                                + (form.getSecret("p").isEmpty() ? "" : ", password reset"));
                    });
            if (f.open()) {
                getNavigator().dataChanged();
            }
        }

        private void customPermissions() {
            if (!can(UserAccount.Permission.MANAGE_USERS)) {
                AppDialog.showError(this, "Permissions", "You do not have permission to manage users.");
                return;
            }
            List<UserAccount> users = new ArrayList<>(getSystem().getUsers());
            UserAccount u = AppDialog.choose(this, "Permissions", "Whose permissions do you want to adjust?", users,
                    "Choose a user...", "Continue");
            if (u == null) {
                return;
            }
            if (u.getRole() == HrTypes.Role.EMPLOYEE) {
                AppDialog.showError(this, "Permissions", "Self-service employee accounts cannot receive staff "
                        + "permissions. Change the role first.");
                return;
            }
            java.util.Set<UserAccount.Permission> base = UserAccount.permissions(u.getRole());
            FormDialog f = new FormDialog(this, "Permissions - " + u.getDisplayName(), 600);
            f.note("Role: " + u.getRole() + ". Ticked boxes are what this user may do. Items marked (role) come "
                    + "with the role; changes are recorded in the audit log.");
            for (UserAccount.Permission p : UserAccount.Permission.values()) {
                f.check(p.name(), p.getLabel() + (base.contains(p) ? "  (role)" : ""), u.can(p) || (!u.isActive()
                        && u.getEffectivePermissions().contains(p)));
            }
            f.onSave("Save", null, form -> {
                getSystem().require(UserAccount.Permission.MANAGE_USERS);
                java.util.EnumSet<UserAccount.Permission> wanted = java.util.EnumSet.noneOf(UserAccount.Permission.class);
                for (UserAccount.Permission p : UserAccount.Permission.values()) {
                    if (form.isChecked(p.name())) {
                        wanted.add(p);
                    }
                }
                if (u == getSystem().getCurrentUser() && !wanted.contains(UserAccount.Permission.MANAGE_USERS)) {
                    throw new IllegalArgumentException("You cannot remove your own permission to manage users.");
                }
                u.setCustomPermissions(wanted);
                getSystem().audit("PERMISSIONS", "USER " + u.getUsername(), u.hasCustomPermissions()
                        ? "Custom permissions: " + wanted.size() + " of " + UserAccount.Permission.values().length
                        : "Back to role defaults");
            });
            if (f.open()) {
                getNavigator().dataChanged();
            }
        }

        private void roles() {
            List<String[]> rows = new ArrayList<>();
            String[] header = new String[HrTypes.Role.values().length + 1];
            header[0] = "Permission";
            for (int i = 0; i < HrTypes.Role.values().length; i++) {
                header[i + 1] = HrTypes.Role.values()[i].getLabel();
            }
            rows.add(header);
            StringBuilder text = new StringBuilder();
            for (HrTypes.Role r : HrTypes.Role.values()) {
                java.util.Set<UserAccount.Permission> set = UserAccount.permissions(r);
                text.append(r.getLabel()).append(getSystem().getCompany().isRoleEnabled(r) ? "" : "  [switched off]")
                        .append(" - ").append(set.size()).append(" permission(s)\n");
            }
            for (UserAccount.Permission p : UserAccount.Permission.values()) {
                String[] row = new String[header.length];
                row[0] = p.getLabel();
                for (int i = 0; i < HrTypes.Role.values().length; i++) {
                    row[i + 1] = UserAccount.permissions(HrTypes.Role.values()[i]).contains(p) ? "Yes" : "";
                }
                rows.add(row);
            }
            String choice = AppDialog.choose(this, "Roles", text.toString(), java.util.Arrays.asList(
                    "Export permission matrix (CSV)", "Switch roles on or off"), "Choose...", "Continue");
            if (choice == null) {
                return;
            }
            if (choice.startsWith("Export")) {
                Exporter.exportCsv(this, getSystem(), "Permission matrix", rows);
                return;
            }
            if (!can(UserAccount.Permission.MANAGE_USERS)) {
                AppDialog.showError(this, "Roles", "You do not have permission to manage users.");
                return;
            }
            FormDialog f = new FormDialog(this, "Switch Roles On or Off", 560);
            f.note("People whose role is switched off cannot sign in until it is switched on again. The System "
                    + "Administrator role is always on.");
            for (HrTypes.Role r : HrTypes.Role.values()) {
                if (r != HrTypes.Role.ADMIN) {
                    f.check(r.name(), r.getLabel(), getSystem().getCompany().isRoleEnabled(r));
                }
            }
            f.onSave("Save", null, form -> {
                getSystem().require(UserAccount.Permission.MANAGE_USERS);
                for (HrTypes.Role r : HrTypes.Role.values()) {
                    if (r != HrTypes.Role.ADMIN) {
                        getSystem().getCompany().setRoleEnabled(r, form.isChecked(r.name()));
                    }
                }
                getSystem().audit("PERMISSIONS", "ROLES", "Role availability changed");
            });
            if (f.open()) {
                getNavigator().dataChanged();
            }
        }
}
}
