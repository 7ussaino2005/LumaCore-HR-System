package hrsystem;

import java.text.Normalizer;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.IntConsumer;

/**
 * Name: AccountManager
 * Purpose: Business-domain class with every rule about user accounts:
 * creating, changing, suspending, locking and deleting them, giving and
 * removing permissions, and creating accounts for employees who have
 * none. All screens use this class, so a rule cannot be skipped by using
 * a different screen.
 *
 * <p>Main protections: MANAGE_USERS is needed for every change; nobody
 * can change their own role, status or permissions; only a System
 * Administrator can touch an administrator account or hand out a
 * permission they do not hold; the last active administrator always
 * stays.</p>
 *
 * @author Hussain Alaskari
 * @version 5.0
 */
public class AccountManager {

    /** Audit action used for permission changes. */
    static final String PERMISSIONS = "PERMISSIONS";

    private final HrSystem system;

    /**
     * Name: AccountManager Constructor
     * Purpose: Creates the manager.
     *
     * @param system the HR system
     */
    public AccountManager(HrSystem system) {
        if (system == null) {
            throw new NullPointerException("System cannot be null.");
        }
        this.system = system;
    }

    /** Counts shown on the account management page. */
    public static final class Stats {
        private int employees;
        private int accounts;
        private int withoutAccount;
        private final EnumMap<UserAccount.Status, Integer> byStatus = new EnumMap<>(UserAccount.Status.class);

        /** @return employees who work for the company */
        public int getEmployees() {
            return employees;
        }

        /** @return registered accounts */
        public int getAccounts() {
            return accounts;
        }

        /** @return employed people who have no account */
        public int getWithoutAccount() {
            return withoutAccount;
        }

        /**
         * Name: count
         * Purpose: Returns how many accounts have a status.
         *
         * @param status the status
         * @return the number
         */
        public int count(UserAccount.Status status) {
            Integer n = byStatus.get(status);
            return n == null ? 0 : n;
        }
    }

    /**
     * Name: getStats
     * Purpose: Counts employees and accounts.
     *
     * @return the counts
     */
    public Stats getStats() {
        Stats s = new Stats();
        for (Employee e : system.getEmployees()) {
            if (e.getStatus().isEmployed()) {
                s.employees++;
            }
        }
        for (UserAccount u : system.getUsers()) {
            s.accounts++;
            s.byStatus.merge(u.getStatus(), 1, Integer::sum);
        }
        s.withoutAccount = getEmployeesWithoutAccount().size();
        return s;
    }

    // ---- Rules used by every change ---------------------------------------

    private UserAccount me() {
        return system.getCurrentUser();
    }

    private boolean isAdmin() {
        // no one signed in = start-up code and tests, as in HrSystem.can()
        return me() == null || me().getRole() == HrTypes.Role.ADMIN;
    }

    /**
     * Name: requireManage
     * Purpose: Checks that the signed-in user may change an account.
     *
     * @param account the account, or null for a new one
     */
    private void requireManage(UserAccount account) {
        system.require(UserAccount.Permission.MANAGE_USERS);
        if (account != null && account.getRole() == HrTypes.Role.ADMIN && !isAdmin()) {
            deny(account, "change an administrator account");
        }
    }

    private void requireNotSelf(UserAccount account, String what) {
        if (account == me()) {
            deny(account, what);
        }
    }

    private void deny(UserAccount account, String what) {
        system.audit("DENIED", record(account), "Tried to " + what);
        throw new SecurityException("You are not allowed to " + what + ".");
    }

    private static String record(UserAccount account) {
        return "USER " + account.getUsername();
    }

    /** Stops a change that would leave no working administrator. */
    private void requireAnotherAdmin(UserAccount account) {
        boolean working = account.getRole() == HrTypes.Role.ADMIN && account.isActive() && !account.isAdminLocked();
        if (working && system.countAdmins() <= 1) {
            throw new IllegalStateException("This is the last active System Administrator. "
                    + "Create or activate another administrator first.");
        }
    }

    private void requireEmployee(int employeeId, UserAccount except) {
        if (employeeId <= 0) {
            return;
        }
        if (system.findEmployee(employeeId) == null) {
            throw new IllegalArgumentException("No employee has ID " + employeeId + ".");
        }
        UserAccount other = system.findAccountOf(employeeId);
        if (other != null && other != except) {
            throw new IllegalArgumentException("Employee " + employeeId + " already has the account \""
                    + other.getUsername() + "\".");
        }
    }

    private static String reasonText(String reason) {
        String r = HrRecords.optional(reason);
        return r.isEmpty() ? "" : " Reason: " + r;
    }

    // ---- Create, change, delete -------------------------------------------

    /**
     * Name: create
     * Purpose: Adds one account. The user must replace the initial
     * password at the first sign-in.
     *
     * @param username sign-in name
     * @param displayName display name
     * @param role the role
     * @param employeeId linked employee, or 0
     * @param password the initial password
     * @return the account
     */
    public UserAccount create(String username, String displayName, HrTypes.Role role, int employeeId,
            String password) {
        requireManage(null);
        if (role == HrTypes.Role.ADMIN && !isAdmin()) {
            throw new SecurityException("Only a System Administrator can create another administrator.");
        }
        requireRoleAllowed(role);
        requireEmployee(employeeId, null);
        if (needsEmployee(role) && employeeId <= 0) {
            throw new IllegalArgumentException("A " + role.getLabel() + " account must be linked to an employee.");
        }
        if (system.findUser(username) != null) {
            throw new IllegalArgumentException("The username \"" + username.trim() + "\" is already taken.");
        }
        requirePassword(password);
        UserAccount account = UserAccount.createInitial(username, displayName, role, password, employeeId);
        system.addUser(account);
        return account;
    }

    private void requirePassword(String password) {
        String problem = system.getCompany().checkPassword(password);
        if (problem != null) {
            throw new IllegalArgumentException(problem);
        }
    }

    /** Roles limited to a person or a department need an employee link. */
    private static boolean needsEmployee(HrTypes.Role role) {
        return role == HrTypes.Role.EMPLOYEE || role == HrTypes.Role.DEPARTMENT_MANAGER;
    }

    /** A manager who is not an administrator cannot hand out more than they hold. */
    private void requireRoleAllowed(HrTypes.Role role) {
        if (!isAdmin() && !me().getEffectivePermissions().containsAll(UserAccount.permissions(role))) {
            throw new SecurityException("You cannot give a role that has more permissions than you have.");
        }
    }

    /**
     * Name: updateDetails
     * Purpose: Changes the display name and the linked employee.
     *
     * @param account the account
     * @param displayName display name
     * @param employeeId linked employee, or 0
     */
    public void updateDetails(UserAccount account, String displayName, int employeeId) {
        requireManage(account);
        if (employeeId != account.getEmployeeId()) {
            requireNotSelf(account, "change the employee linked to your own account");
            requireEmployee(employeeId, account);
            if (needsEmployee(account.getRole()) && employeeId <= 0) {
                throw new IllegalArgumentException("This role must be linked to an employee.");
            }
        }
        boolean enabled = account.getStatus() != UserAccount.Status.INACTIVE;
        account.update(displayName, account.getRole(), employeeId, enabled);
        system.audit("UPDATE", record(account), "Account details changed"
                + (employeeId > 0 ? ", linked to employee " + employeeId : ""));
    }

    /**
     * Name: setStatus
     * Purpose: Activates, deactivates, suspends or locks an account.
     *
     * @param account the account
     * @param status the new status
     * @param reason why; required unless the account becomes active
     */
    public void setStatus(UserAccount account, UserAccount.Status status, String reason) {
        requireManage(account);
        UserAccount.Status old = account.getStatus();
        if (old == status) {
            return;
        }
        if (status != UserAccount.Status.ACTIVE) {
            requireNotSelf(account, "switch off your own account");
            requireAnotherAdmin(account);
            if (HrRecords.optional(reason).length() < 5) {
                throw new IllegalArgumentException("Give a short reason (at least 5 characters).");
            }
        } else {
            Employee e = system.findEmployee(account.getEmployeeId());
            if (e != null && !e.getStatus().isEmployed()) {
                throw new IllegalStateException(e.getFullName() + " no longer works here ("
                        + e.getStatus().getLabel() + "), so the account cannot be activated.");
            }
        }
        account.setStatus(status);
        system.audit("ACCOUNT_STATUS", record(account), old + " to " + status + "." + reasonText(reason));
    }

    /**
     * Name: setStatusOf
     * Purpose: Changes the status of several accounts. Each account goes
     * through the same rules as a single change; one that is not allowed
     * is skipped and reported, and the others continue.
     *
     * @param accounts the accounts
     * @param status the new status
     * @param reason why; required unless the accounts become active
     * @return one line for each account that was skipped
     */
    public List<String> setStatusOf(List<UserAccount> accounts, UserAccount.Status status, String reason) {
        requireManage(null);
        if (status != UserAccount.Status.ACTIVE && HrRecords.optional(reason).length() < 5) {
            throw new IllegalArgumentException("Give a short reason (at least 5 characters).");
        }
        List<String> skipped = new ArrayList<>();
        for (UserAccount u : accounts) {
            try {
                setStatus(u, status, reason);
            } catch (RuntimeException refused) {
                skipped.add(u.getUsername() + ": " + refused.getMessage());
            }
        }
        return skipped;
    }

    /**
     * Name: resetPassword
     * Purpose: Sets a temporary password. It must be changed at the next
     * sign-in and is never written to the audit log.
     *
     * @param account the account
     * @param temporary the temporary password
     */
    public void resetPassword(UserAccount account, String temporary) {
        requireManage(account);
        requireNotSelf(account, "reset your own password here (use Change password in the account menu)");
        requirePassword(temporary);
        boolean adminLock = account.isAdminLocked();
        account.resetPassword(temporary);
        if (adminLock) {
            account.lock(); // a reset must not quietly lift an administrator lock
        }
        system.audit("PASSWORD", record(account), "Password reset by an administrator");
    }

    /**
     * Name: delete
     * Purpose: Deletes an account. The employee record stays.
     *
     * @param account the account
     */
    public void delete(UserAccount account) {
        requireManage(account);
        requireNotSelf(account, "delete your own account");
        requireAnotherAdmin(account);
        system.removeUser(account);
    }

    // ---- Roles and permissions --------------------------------------------

    /**
     * Name: setAccess
     * Purpose: Saves the role and the individual permissions in one step.
     * The new rights apply at once, because permissions are worked out on
     * every check.
     *
     * @param account the account
     * @param role the primary role
     * @param wanted every permission the user should have
     * @param lastDays last day of temporary extra permissions
     * @param reason why the access changed (required)
     */
    public void setAccess(UserAccount account, HrTypes.Role role, Set<UserAccount.Permission> wanted,
            Map<UserAccount.Permission, LocalDate> lastDays, String reason) {
        requireManage(account);
        requireNotSelf(account, "change your own role or permissions");
        if (HrRecords.optional(reason).length() < 5) {
            throw new IllegalArgumentException("Give a short reason (at least 5 characters).");
        }
        if (needsEmployee(role) && account.getEmployeeId() <= 0) {
            throw new IllegalArgumentException("A " + role.getLabel() + " account must be linked to an employee first.");
        }
        Set<UserAccount.Permission> before = account.getEffectivePermissions();
        if (!isAdmin()) {
            EnumSet<UserAccount.Permission> added = EnumSet.noneOf(UserAccount.Permission.class);
            added.addAll(wanted);
            added.removeAll(before);
            if (role == HrTypes.Role.ADMIN || !me().getEffectivePermissions().containsAll(added)) {
                deny(account, "give permissions you do not have yourself");
            }
        }
        for (Map.Entry<UserAccount.Permission, LocalDate> d : lastDays.entrySet()) {
            if (d.getValue() != null && d.getValue().isBefore(HrDates.today())
                    && !d.getValue().equals(account.getExpiries().get(d.getKey()))) {
                throw new IllegalArgumentException("The last day for \"" + d.getKey() + "\" is in the past.");
            }
        }
        if (role == HrTypes.Role.ADMIN) {
            if (!wanted.containsAll(UserAccount.permissions(role))) {
                throw new IllegalArgumentException("A System Administrator always has every permission. "
                        + "Choose another role to limit this user.");
            }
        } else {
            requireAnotherAdmin(account);
        }
        HrTypes.Role oldRole = account.getRole();
        boolean enabled = account.getStatus() != UserAccount.Status.INACTIVE;
        account.update(account.getDisplayName(), role, account.getEmployeeId(), enabled);
        account.setCustomPermissions(wanted, lastDays);
        system.audit(PERMISSIONS, record(account), describe(account, oldRole, before) + reasonText(reason));
    }

    /**
     * Name: restoreDefaults
     * Purpose: Removes every personal change so the role defaults apply.
     *
     * @param account the account
     * @param reason why
     */
    public void restoreDefaults(UserAccount account, String reason) {
        setAccess(account, account.getRole(), UserAccount.permissions(account.getRole()),
                Collections.<UserAccount.Permission, LocalDate>emptyMap(), reason);
    }

    private static String describe(UserAccount account, HrTypes.Role oldRole, Set<UserAccount.Permission> before) {
        Set<UserAccount.Permission> after = account.getEffectivePermissions();
        StringBuilder sb = new StringBuilder();
        if (oldRole != account.getRole()) {
            sb.append("Role ").append(oldRole).append(" to ").append(account.getRole()).append(". ");
        }
        List<String> added = new ArrayList<>();
        List<String> removed = new ArrayList<>();
        for (UserAccount.Permission p : UserAccount.Permission.values()) {
            if (after.contains(p) && !before.contains(p)) {
                LocalDate last = account.getExpiries().get(p);
                added.add(p + (last == null ? "" : " until " + HrDates.format(last)));
            } else if (!after.contains(p) && before.contains(p)) {
                removed.add(p.toString());
            }
        }
        if (!added.isEmpty()) {
            sb.append("Added: ").append(String.join(", ", added)).append(". ");
        }
        if (!removed.isEmpty()) {
            sb.append("Removed: ").append(String.join(", ", removed)).append(". ");
        }
        if (sb.length() == 0) {
            sb.append("Access reviewed, no permission changed. ");
        }
        return sb.toString().trim();
    }

    /**
     * Name: getHistory
     * Purpose: Returns what happened to an account, newest first.
     *
     * @param account the account
     * @return audit entries about this account
     */
    public List<AuditEntry> getHistory(UserAccount account) {
        List<AuditEntry> list = new ArrayList<>();
        for (AuditEntry a : system.getAuditLog()) {
            if (record(account).equalsIgnoreCase(a.getRecord())) {
                list.add(a);
            }
        }
        return list;
    }

    // ---- Accounts for employees -------------------------------------------

    /** One account that is about to be created. */
    static final class Plan {
        final Employee employee;
        final String username;
        final HrTypes.Role role;

        Plan(Employee employee, String username, HrTypes.Role role) {
            this.employee = employee;
            this.username = username;
            this.role = role;
        }
    }

    /**
     * Name: getEmployeesWithoutAccount
     * Purpose: Lists the people who work here and have no account of any
     * status.
     *
     * @return the employees
     */
    public List<Employee> getEmployeesWithoutAccount() {
        Set<Integer> linked = new HashSet<>();
        for (UserAccount u : system.getUsers()) {
            linked.add(u.getEmployeeId());
        }
        List<Employee> list = new ArrayList<>();
        for (Employee e : system.getEmployees()) {
            if (e.getStatus().isEmployed() && !linked.contains(e.getEmployeeId())) {
                list.add(e);
            }
        }
        return list;
    }

    /**
     * Name: planAccounts
     * Purpose: Decides the username and role of every missing account
     * without creating anything. The head of a department becomes
     * Department Manager, because the system records that duty; everyone
     * else gets Employee (Self-service).
     *
     * @return the plan
     */
    List<Plan> planAccounts() {
        system.require(UserAccount.Permission.MANAGE_USERS);
        Set<String> taken = new HashSet<>();
        for (UserAccount u : system.getUsers()) {
            taken.add(u.getUsername().toLowerCase(Locale.ROOT));
        }
        List<Plan> plans = new ArrayList<>();
        for (Employee e : getEmployeesWithoutAccount()) {
            Department d = system.getDepartmentOf(e);
            boolean head = d != null && d.isHead(e);
            HrTypes.Role role = head ? HrTypes.Role.DEPARTMENT_MANAGER : HrTypes.Role.EMPLOYEE;
            requireRoleAllowed(role);
            plans.add(new Plan(e, suggestUsername(e, taken), role));
        }
        return plans;
    }

    /**
     * Name: suggestUsername
     * Purpose: Builds a username such as "sara.ali". If it is taken the
     * employee ID is added ("sara.ali.1042"), which is always unique.
     *
     * @param e the employee
     * @param taken usernames in use, in lower case; the result is added
     * @return the username
     */
    static String suggestUsername(Employee e, Set<String> taken) {
        String first = plain(e.getFirstName());
        String last = plain(e.getLastName());
        String name = first + (first.isEmpty() || last.isEmpty() ? "" : ".") + last;
        if (name.length() < 3) {
            name = "employee." + e.getEmployeeId();
        }
        if (taken.contains(name)) {
            name = name + "." + e.getEmployeeId();
        }
        taken.add(name);
        return name;
    }

    private static String plain(String text) {
        return Normalizer.normalize(HrRecords.optional(text), Normalizer.Form.NFD)
                .toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }

    /**
     * Name: prepareAccounts
     * Purpose: Builds the planned accounts in memory. Each password gets
     * its own salt and a slow hash, so the work is shared between the
     * processor cores. This method does not change the HR system and can
     * run in the background.
     *
     * @param plans the plan
     * @param password the initial password
     * @param progress receives the number finished so far
     * @return the new accounts
     * @throws InterruptedException if the work is cancelled
     */
    static List<UserAccount> prepareAccounts(List<Plan> plans, String password, IntConsumer progress)
            throws InterruptedException {
        String problem = UserAccount.checkPasswordStrength(password);
        if (problem != null) {
            throw new IllegalArgumentException(problem);
        }
        int threads = Math.max(1, Runtime.getRuntime().availableProcessors() - 1);
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            List<Future<UserAccount>> jobs = new ArrayList<>();
            for (Plan p : plans) {
                jobs.add(pool.submit(() -> UserAccount.createInitial(p.username, p.employee.getFullName(), p.role,
                        password, p.employee.getEmployeeId())));
            }
            List<UserAccount> accounts = new ArrayList<>();
            for (Future<UserAccount> job : jobs) {
                accounts.add(job.get());
                progress.accept(accounts.size());
            }
            return accounts;
        } catch (ExecutionException | CancellationException exception) {
            throw new IllegalStateException("The accounts could not be prepared: " + exception.getMessage(), exception);
        } finally {
            pool.shutdownNow();
        }
    }

    /**
     * Name: addPrepared
     * Purpose: Adds prepared accounts. An employee who received an account
     * in the meantime is skipped, so running the process again never
     * creates a duplicate or changes an existing password.
     *
     * @param accounts accounts from prepareAccounts
     * @return the number added
     */
    public int addPrepared(List<UserAccount> accounts) {
        system.require(UserAccount.Permission.MANAGE_USERS);
        int added = 0;
        int managers = 0;
        for (UserAccount u : accounts) {
            Employee e = system.findEmployee(u.getEmployeeId());
            if (e == null || !e.getStatus().isEmployed() || system.findAccountOf(u.getEmployeeId()) != null
                    || system.findUser(u.getUsername()) != null) {
                continue;
            }
            system.addUser(u);
            added++;
            if (u.getRole() == HrTypes.Role.DEPARTMENT_MANAGER) {
                managers++;
            }
        }
        system.audit("ACCOUNTS", "USERS", added + " employee account(s) created, " + managers
                + " as Department Manager. Passwords must be changed at first sign-in.");
        return added;
    }

    /**
     * Name: getAccessReview
     * Purpose: Lists accounts that should be checked regularly: strong
     * permissions, personal exceptions, temporary access and accounts that
     * nobody has used for 90 days.
     *
     * @return the list as text
     */
    public String getAccessReview() {
        if (!system.can(UserAccount.Permission.MANAGE_USERS) && !system.can(UserAccount.Permission.VIEW_AUDIT)) {
            throw new SecurityException("You do not have permission to review accounts.");
        }
        List<String> admins = new ArrayList<>();
        List<String> custom = new ArrayList<>();
        List<String> temporary = new ArrayList<>();
        List<String> unused = new ArrayList<>();
        List<String> left = new ArrayList<>();
        java.time.LocalDateTime old = java.time.LocalDateTime.now().minusDays(90);
        int never = 0;
        for (UserAccount u : system.getUsers()) {
            String name = "- " + u.getDisplayName() + " (" + u.getUsername() + ", " + u.getRole().getLabel() + ")";
            if (!u.isActive()) {
                continue;
            }
            if (u.can(UserAccount.Permission.MANAGE_USERS)) {
                admins.add(name);
            }
            if (u.hasCustomPermissions()) {
                custom.add(name);
            }
            if (!u.getExpiries().isEmpty()) {
                temporary.add(name);
            }
            never += u.getLastLogin() == null ? 1 : 0;
            if (u.getLastLogin() != null && u.getLastLogin().isBefore(old)) {
                unused.add(name + ", last used " + HrDates.format(u.getLastLogin()));
            }
            Employee e = system.findEmployee(u.getEmployeeId());
            if (e != null && !e.getStatus().isEmployed()) {
                left.add(name);
            }
        }
        return section("CAN MANAGE ACCOUNTS", admins) + section("PERMISSIONS DIFFERENT FROM THE ROLE", custom)
                + section("TEMPORARY PERMISSIONS", temporary) + section("NOT USED FOR 90 DAYS", unused)
                + section("ACTIVE ACCOUNT, BUT NO LONGER EMPLOYED", left) + "NEVER USED: " + never + " active account(s)";
    }

    private static String section(String title, List<String> lines) {
        return title + " (" + lines.size() + ")\n" + (lines.isEmpty() ? "None" : String.join("\n", lines)) + "\n\n";
    }
}
