package hrsystem;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

/**
 * Name: AccessPanel
 * Purpose: GUI class - Users & Access Management. It shows the account
 * statistics and every account, opens an account profile, creates the
 * missing employee accounts and switches roles on or off. Every change
 * goes through AccountManager.
 *
 * @author Hussain Alaskari
 * @version 5.0
 */
public class AccessPanel extends PagePanel {

    private static final long serialVersionUID = 1L;

    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");

    private final DataTable<UserAccount> table = new DataTable<>(54,
            "Search name, ID or department...");
    private final JPanel cards = new JPanel(new GridLayout(1, 7, 12, 0));
    private final JComboBox<UserAccount.Status> statusFilter;
    private final JComboBox<String> departmentFilter;
    private final transient Consumer<UserAccount> preview;

    /**
     * Name: AccessPanel Constructor
     * Purpose: Builds the page.
     *
     * @param navigator page navigator
     * @param preview opens the read-only "View as User" window
     */
    public AccessPanel(PageNavigator navigator, Consumer<UserAccount> preview) {
        super(navigator, "Users & Access");
        this.preview = preview;
        JButton add = actionButton("Add User", SidebarIcon.PLUS, UITheme.ButtonStyle.PRIMARY);
        add.addActionListener(e -> addUser());
        addAction(gate(add, UserAccount.Permission.MANAGE_USERS));
        JButton generate = actionButton("Create Accounts", SidebarIcon.USERS, UITheme.ButtonStyle.SECONDARY);
        generate.setToolTipText("Create an account for every employee who does not have one");
        generate.addActionListener(e -> generate());
        addAction(gate(generate, UserAccount.Permission.MANAGE_USERS));
        JButton roles = actionButton("Roles", SidebarIcon.LOCK, UITheme.ButtonStyle.SECONDARY);
        roles.setToolTipText("Permission matrix and switching roles on or off");
        roles.addActionListener(e -> roles());
        addAction(roles);
        JButton review = actionButton("Access Review", SidebarIcon.SHIELD, UITheme.ButtonStyle.SECONDARY);
        review.setToolTipText("Accounts that an administrator should check regularly");
        review.addActionListener(e -> new DocumentTextDialog(this, "Access Review", manager().getAccessReview()).open());
        addAction(review);

        table.setNoun("accounts").setSearch(u -> u.getUsername() + " " + u.getDisplayName() + " " + u.getEmployeeId()
                + " " + department(u) + " " + u.getRole());
        table.textColumn("User", 205, UserAccount::getDisplayName, UserAccount::getUsername,
                Comparator.comparing(u -> u.getDisplayName().toLowerCase()));
        table.textColumn("Employee", 185, u -> u.getEmployeeId() > 0 ? "EMP-" + u.getEmployeeId() : "Not linked",
                this::department, Comparator.comparing(UserAccount::getEmployeeId));
        table.textColumn("Role", 215, u -> u.getRole().getLabel(), u -> getSystem().getCompany()
                .isRoleEnabled(u.getRole()) ? null : "Role switched off", Comparator.comparing(UserAccount::getRole));
        table.column("Status", 130, (t, i, u) -> StyledTable.badgeCell(t, i, AccountProfileDialog.badge(u.getStatus())),
                Comparator.comparing(UserAccount::getStatus), u -> u.getStatus().getLabel());
        table.textColumn("Last sign-in", 165, u -> u.getLastLogin() == null ? "Never"
                : HrDates.format(u.getLastLogin().toLocalDate()), u -> u.isMustChangePassword() ? "Password pending"
                : u.getLastLogin() == null ? null : u.getLastLogin().format(CLOCK), Comparator.comparing(
                UserAccount::getLastLogin, Comparator.nullsFirst(Comparator.naturalOrder())));
        table.textColumn("Created", 130, u -> u.getCreatedAt() == null ? "-"
                : HrDates.format(u.getCreatedAt().toLocalDate()), null, null);
        table.textColumn("Permissions", 145, u -> u.getEffectivePermissions().size() + " of "
                + UserAccount.Permission.values().length, u -> u.hasCustomPermissions() ? "Customised" : "Role defaults",
                Comparator.comparing(u -> u.getEffectivePermissions().size()));
        departmentFilter = table.addFilter("All Departments", new ArrayList<>(), (u, d) -> d.equals(department(u)));
        table.addFilter("All Roles", Arrays.asList(HrTypes.Role.values()), (u, r) -> u.getRole() == r);
        statusFilter = table.addFilter("All Statuses", Arrays.asList(UserAccount.Status.values()),
                (u, s) -> u.getStatus() == s);
        table.onClick(this::openProfile);
        JButton change = gate(table.addFooterButton("Change Shown Accounts", SidebarIcon.USERS, this::changeMany),
                UserAccount.Permission.MANAGE_USERS);
        change.setToolTipText("Filter the list first, then set one status for every account shown");
        gate(table.addFooterButton("Export CSV", SidebarIcon.FILE, () -> Exporter.exportCsv(this, getSystem(),
                "User accounts", table.exportRows())), UserAccount.Permission.EXPORT);

        cards.setOpaque(false);
        cards.setBorder(BorderFactory.createEmptyBorder(0, 0, 14, 0));
        getContent().add(cards, BorderLayout.NORTH);
        getContent().add(table, BorderLayout.CENTER);
    }

    private AccountManager manager() {
        return new AccountManager(getSystem());
    }

    private String department(UserAccount u) {
        Employee e = getSystem().findEmployee(u.getEmployeeId());
        Department d = e == null ? null : getSystem().getDepartmentOf(e);
        return d == null ? "No department" : d.getName();
    }

    @Override
    public void refresh() {
        Object selected = departmentFilter.getSelectedItem();
        if (departmentFilter.getItemCount() != getSystem().getDepartments().size() + 1) {
            departmentFilter.removeAllItems();
            departmentFilter.addItem(null);
            for (Department d : getSystem().getDepartments()) {
                departmentFilter.addItem(d.getName());
            }
            departmentFilter.setSelectedItem(selected);
        }
        table.setRows(new ArrayList<>(getSystem().getUsers()));
        AccountManager.Stats s = manager().getStats();
        cards.removeAll();
        card("Total employees", s.getEmployees(), UITheme.TEXT, () -> getNavigator().showEmployeeList());
        card("Registered accounts", s.getAccounts(), UITheme.TEXT, () -> statusFilter.setSelectedItem(null));
        statusCard("Active", s, UserAccount.Status.ACTIVE, UITheme.SUCCESS_TEXT);
        statusCard("Inactive", s, UserAccount.Status.INACTIVE, UITheme.TEXT_MUTED);
        statusCard("Suspended", s, UserAccount.Status.SUSPENDED, UITheme.WARNING);
        statusCard("Locked", s, UserAccount.Status.LOCKED, UITheme.DANGER);
        card("Without account", s.getWithoutAccount(), s.getWithoutAccount() > 0 ? UITheme.DANGER : UITheme.TEXT,
                this::generate);
        cards.revalidate();
        cards.repaint();
    }

    private void statusCard(String caption, AccountManager.Stats s, UserAccount.Status status, Color color) {
        card(caption, s.count(status), color, () -> statusFilter.setSelectedItem(status));
    }

    private void card(String caption, int value, Color color, Runnable action) {
        CardPanel card = new CardPanel(new BorderLayout());
        card.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 10));
        card.add(UITheme.label(String.valueOf(value), Font.BOLD, 24, color), BorderLayout.CENTER);
        card.add(UITheme.label(caption, Font.PLAIN, 12, UITheme.TEXT_MUTED), BorderLayout.SOUTH);
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        EasyClick.on(card, e -> action.run());
        card.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                card.setFill(UITheme.SURFACE_MUTED);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                card.setFill(UITheme.SURFACE);
            }
        });
        cards.add(card);
    }

    // ---- One account ------------------------------------------------------

    private void openProfile(UserAccount u) {
        AccountProfileDialog.Action action;
        do {
            AccountProfileDialog profile = new AccountProfileDialog(this, getSystem(), u);
            profile.open();
            action = profile.getAction();
            if (action == AccountProfileDialog.Action.VIEW_AS) {
                preview.accept(u);
                return;
            } else if (action == AccountProfileDialog.Action.DELETE) {
                if (deleteUser(u)) {
                    return;
                }
            } else if (action != null) {
                change(u, action);
            }
        } while (action != null);
    }

    private void change(UserAccount u, AccountProfileDialog.Action action) {
        ModalDialog dialog;
        switch (action) {
            case ACCESS:
                dialog = new PermissionDialog(this, manager(), u);
                break;
            case STATUS:
                dialog = new FormDialog(this, "Account Status - " + u.getUsername(), 520)
                        .combo("s", "Status", Arrays.asList(UserAccount.Status.values()), u.getStatus())
                        .wideText("why", "Reason", "", "Required unless the account becomes active")
                        .note("Active: can sign in and clears any lock. Inactive: switched off. Suspended: stopped "
                                + "for a time. Locked: closed until an administrator unlocks it.")
                        .onSave("Save", null, f -> manager().setStatus(u, f.getChoice("s"), f.getText("why")));
                break;
            case PASSWORD:
                dialog = new FormDialog(this, "Reset Password - " + u.getUsername(), 520)
                        .password("p", "Temporary password (at least 8 characters, letters and digits)")
                        .note("The user must choose a new password at the next sign-in. The password is never "
                                + "written to the audit log.")
                        .onSave("Reset Password", null, f -> manager().resetPassword(u, f.getSecret("p")));
                break;
            case DETAILS:
            default:
                dialog = new FormDialog(this, "Edit Account - " + u.getUsername(), 520)
                        .text("n", "Display name", u.getDisplayName(), "")
                        .text("e", "Linked employee ID (0 = none)", String.valueOf(u.getEmployeeId()), "")
                        .onSave("Save", null, f -> manager().updateDetails(u, f.getText("n"), employeeId(f.getText("e"))));
                break;
        }
        if (dialog.open()) {
            getNavigator().dataChanged();
        }
    }

    private static int employeeId(String text) {
        String digits = text.trim().toUpperCase().replace("EMP-", "");
        if (digits.isEmpty()) {
            return 0;
        }
        try {
            return Integer.parseInt(digits);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("The employee ID must be a number, for example 1001.", exception);
        }
    }

    private boolean deleteUser(UserAccount u) {
        if (!AccountDialogs.confirmPassword(this, getSystem(), "Delete Account", "Delete the account \"" + u.getUsername()
                + "\"? The employee record is kept. Deactivating is safer, because the account can be used again.",
                "Delete")) {
            getNavigator().dataChanged(); // saves a recorded wrong password
            return false;
        }
        return run("Delete Account", () -> manager().delete(u));
    }

    /** Sets one status for every account in the filtered list. */
    private void changeMany() {
        List<UserAccount> shown = table.getVisibleRows();
        if (shown.isEmpty()) {
            AppDialog.showMessage(this, "Change Accounts", "No account is shown. Change the search or the filters.",
                    AppDialog.Kind.INFO);
            return;
        }
        String[] choice = new String[1];
        FormDialog f = new FormDialog(this, "Change " + shown.size() + " Account(s)", 560);
        f.note("The new status is used for all " + shown.size() + " account(s) that are shown now. Use the search and "
                + "the filters first to choose them. Your own account and the last administrator are skipped.")
                .combo("s", "New status", Arrays.asList(UserAccount.Status.values()), UserAccount.Status.ACTIVE)
                .wideText("why", "Reason", "", "Required unless the accounts become active")
                .onSave("Continue", null, form -> {
                    if (form.getChoice("s") != UserAccount.Status.ACTIVE && form.getText("why").length() < 5) {
                        throw new IllegalArgumentException("Give a short reason (at least 5 characters).");
                    }
                    choice[0] = form.getText("why");
                });
        if (!f.open()) {
            return;
        }
        UserAccount.Status status = f.getChoice("s");
        if (!AccountDialogs.confirmPassword(this, getSystem(), "Change " + shown.size() + " Account(s)",
                "Set " + shown.size() + " account(s) to " + status + "?", "Apply")) {
            getNavigator().dataChanged();
            return;
        }
        run("Change Accounts", () -> {
            List<String> skipped = manager().setStatusOf(shown, status, choice[0]);
            AppDialog.showMessage(this, "Accounts Changed", (shown.size() - skipped.size()) + " account(s) are now "
                    + status + "." + (skipped.isEmpty() ? "" : "\n\nSkipped:\n- " + String.join("\n- ",
                    skipped.subList(0, Math.min(6, skipped.size()))) + (skipped.size() > 6 ? "\n- and "
                    + (skipped.size() - 6) + " more" : "")), AppDialog.Kind.SUCCESS);
        });
    }

    private void addUser() {
        FormDialog f = new FormDialog(this, "Add User", 560);
        f.text("u", "Username", "", "e.g. sara.ali").text("n", "Display name", "", "")
                .combo("r", "Role", Arrays.asList(HrTypes.Role.values()), HrTypes.Role.EMPLOYEE)
                .text("e", "Linked employee ID (0 = none)", "0", "")
                .password("p", "Initial password (at least 8 characters, letters and digits)")
                .note("The user must choose a new password at the first sign-in.")
                .onSave("Add", null, form -> manager().create(form.getText("u"), form.getText("n"),
                        form.<HrTypes.Role>getChoice("r"), employeeId(form.getText("e")), form.getSecret("p")));
        if (f.open()) {
            getNavigator().dataChanged();
        }
    }

    // ---- Accounts for all employees ---------------------------------------

    private void generate() {
        List<AccountManager.Plan> plans;
        try {
            plans = manager().planAccounts();
        } catch (RuntimeException exception) {
            AppDialog.showError(this, "Create Employee Accounts", exception.getMessage());
            return;
        }
        if (plans.isEmpty()) {
            AppDialog.showMessage(this, "Create Employee Accounts", "Every employee already has an account.",
                    AppDialog.Kind.INFO);
            return;
        }
        int managers = 0;
        for (AccountManager.Plan p : plans) {
            managers += p.role == HrTypes.Role.DEPARTMENT_MANAGER ? 1 : 0;
        }
        String[] password = new String[1];
        FormDialog f = new FormDialog(this, "Create Employee Accounts", 560);
        f.note(plans.size() + " employee(s) have no account. " + managers + " head(s) of department become Department "
                + "Manager; the others become Employee (Self-service). Existing accounts and passwords are not changed. "
                + "The first username will be \"" + plans.get(0).username + "\".")
                .password("p", "Initial password for the new accounts")
                .password("q", "Repeat the password")
                .note("For demonstration only: in a real company every person gets a different initial password. "
                        + "Each user must choose a new one at the first sign-in.")
                .onSave("Create Accounts", null, form -> {
                    if (!form.getSecret("p").equals(form.getSecret("q"))) {
                        throw new IllegalArgumentException("The two passwords are not the same.");
                    }
                    String problem = getSystem().getCompany().checkPassword(form.getSecret("p"));
                    if (problem != null) {
                        throw new IllegalArgumentException(problem);
                    }
                    password[0] = form.getSecret("p");
                });
        if (f.open()) {
            new Generation(plans, password[0]).start();
        }
    }

    /** Creates the accounts in the background while a progress bar is shown. */
    private final class Generation extends ModalDialog {

        private static final long serialVersionUID = 1L;

        private final JProgressBar bar;
        private final transient SwingWorker<List<UserAccount>, Integer> worker;

        Generation(List<AccountManager.Plan> plans, String password) {
            super(SwingUtilities.getWindowAncestor(AccessPanel.this), "Creating Accounts", 480);
            bar = new JProgressBar(0, plans.size());
            bar.setStringPainted(true);
            bar.setForeground(UITheme.PRIMARY);
            addRow(UITheme.label("Each password is protected separately, so this takes a little while.", Font.PLAIN, 13,
                    UITheme.TEXT_MUTED), 0, 0);
            addRow(bar, 1, 14);
            JButton cancel = UITheme.button("Cancel", UITheme.ButtonStyle.SECONDARY);
            cancel.addActionListener(e -> dispose());
            addFooterButton(cancel);
            worker = new SwingWorker<List<UserAccount>, Integer>() {
                @Override
                protected List<UserAccount> doInBackground() throws Exception {
                    return AccountManager.prepareAccounts(plans, password, n -> publish(n));
                }

                @Override
                protected void process(List<Integer> done) {
                    bar.setValue(done.get(done.size() - 1));
                    bar.setString(bar.getValue() + " of " + bar.getMaximum());
                }

                @Override
                protected void done() {
                    Generation.this.dispose();
                }
            };
        }

        void start() {
            worker.execute();
            open();
            if (!worker.isDone()) {
                worker.cancel(true); // closed before the end: nothing was added
                return;
            }
            try {
                int added = manager().addPrepared(worker.get());
                getNavigator().dataChanged();
                AppDialog.showMessage(AccessPanel.this, "Accounts Created", added + " account(s) were created and saved.",
                        AppDialog.Kind.SUCCESS);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            } catch (java.util.concurrent.ExecutionException | RuntimeException exception) {
                AppDialog.showError(AccessPanel.this, "Create Employee Accounts", exception.getMessage());
            }
        }
    }

    // ---- Roles ------------------------------------------------------------

    private void roles() {
        StringBuilder text = new StringBuilder();
        for (HrTypes.Role r : HrTypes.Role.values()) {
            text.append(r.getLabel()).append(getSystem().getCompany().isRoleEnabled(r) ? "" : "  [switched off]")
                    .append(" - ").append(UserAccount.permissions(r).size()).append(" permission(s)\n");
        }
        String choice = AppDialog.choose(this, "Roles", text.toString(), Arrays.asList(
                "Export permission matrix (CSV)", "Switch roles on or off"), "Choose...", "Continue");
        if (choice == null) {
            return;
        }
        if (choice.startsWith("Export")) {
            Exporter.exportCsv(this, getSystem(), "Permission matrix", matrixRows());
        } else {
            switchRoles();
        }
    }

    /**
     * Name: matrixRows
     * Purpose: Returns the default permissions of every role as a table.
     *
     * @return rows with a header
     */
    static List<String[]> matrixRows() {
        HrTypes.Role[] roles = HrTypes.Role.values();
        List<String[]> rows = new ArrayList<>();
        String[] header = new String[roles.length + 1];
        header[0] = "Permission";
        for (int i = 0; i < roles.length; i++) {
            header[i + 1] = roles[i].getLabel();
        }
        rows.add(header);
        for (UserAccount.Permission p : UserAccount.Permission.values()) {
            String[] row = new String[header.length];
            row[0] = p.getLabel();
            for (int i = 0; i < roles.length; i++) {
                Set<UserAccount.Permission> set = UserAccount.permissions(roles[i]);
                row[i + 1] = set.contains(p) ? "Yes" : "";
            }
            rows.add(row);
        }
        return rows;
    }

    private void switchRoles() {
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
            getSystem().audit(AccountManager.PERMISSIONS, "ROLES", "Role availability changed");
        });
        if (f.open()) {
            getNavigator().dataChanged();
        }
    }
}
