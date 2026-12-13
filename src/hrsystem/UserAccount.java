package hrsystem;

import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Name: UserAccount
 * Purpose: Architecture-domain class for a user of the HR system with a
 * role-based set of permissions. Passwords are never stored: only a
 * salted hash is kept. New and changed passwords use PBKDF2-HMAC-SHA256
 * (OWASP Password Storage Cheat Sheet); accounts saved by version 3 with
 * the older iterated SHA-256 hash still work and are upgraded the next
 * time the user signs in. Accounts lock for 15 minutes after five failed
 * sign-in attempts.
 *
 * <p>Permissions are deny-by-default: a user may do only what the role
 * allows, plus any extra permissions an administrator granted, minus any
 * the administrator removed. An extra permission may have an expiry date;
 * it stops working the day after that date without a restart, because the
 * effective permissions are worked out again on every check.</p>
 *
 * @author Hussain Alaskari
 * @version 5.0
 */
public class UserAccount implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Actions that can be allowed or denied. */
    public enum Permission {
        /** View the employee list and profiles. */
        VIEW_EMPLOYEES("View employees"),
        /** Change employees and departments, assign staff and heads. */
        EDIT_EMPLOYEES("Edit employees and departments"),
        /** See salaries, allowances, IBANs and payroll. */
        VIEW_SALARY("View salary information"),
        /** Run and approve payroll. */
        MANAGE_PAYROLL("Prepare and pay payroll"),
        /** Approve or reject leave requests. */
        APPROVE_LEAVE("Approve / reject leave"),
        /** Record leave requests for employees. */
        MANAGE_LEAVE("Record leave for employees"),
        /** Record attendance. */
        MANAGE_ATTENDANCE("Record attendance"),
        /** Open and investigate disciplinary cases. */
        MANAGE_DISCIPLINE("Open disciplinary cases"),
        /** Issue disciplinary decisions. */
        DECIDE_DISCIPLINE("Issue disciplinary decisions"),
        /** Manage documents and offboarding. */
        MANAGE_RECORDS("Manage documents and offboarding"),
        /** Change HR policies and legal settings. */
        MANAGE_POLICIES("Change legal rules and policies"),
        /** Manage users. */
        MANAGE_USERS("Manage users and permissions"),
        /** View the audit log. */
        VIEW_AUDIT("View the audit log"),
        /** Export data and reports. */
        EXPORT("Export data and reports"),
        /** Assess complaints, assign investigators and issue decisions. */
        MANAGE_COMPLAINTS("Assess complaints and assign investigators"),
        /** Work on the complaint investigations assigned to the user. */
        INVESTIGATE("Investigate assigned complaints"),
        /** Issue letters and certificates on the letterhead. */
        ISSUE_LETTERS("Issue letters and certificates"),
        /** Manage company cars, motorbikes and fuel cards. */
        MANAGE_FLEET("Manage fleet (cars and fuel cards)"),
        /** Change company details, letterhead, stamp and session settings. */
        MANAGE_SETTINGS("Change company settings"),
        /** Create, verify and restore backups. */
        MANAGE_BACKUPS("Create and restore backups"),
        // Version 5: separate view, create, delete and approve rights
        /** Add employees and departments. */
        ADD_EMPLOYEES("Add employees and departments"),
        /** Delete employees and departments. */
        DELETE_EMPLOYEES("Delete employees and departments"),
        /** See documents and contracts. */
        VIEW_DOCUMENTS("View documents and contracts"),
        /** See the attendance register. */
        VIEW_ATTENDANCE("View attendance records"),
        /** Approve a payroll run prepared by someone else. */
        APPROVE_PAYROLL("Approve payroll"),
        // Version 6
        /** Publish announcements and awards, answer feedback. */
        PUBLISH_NEWS("Publish news and awards, answer feedback");

        private final String label;

        Permission(String label) {
            this.label = label;
        }

        /**
         * Name: getLabel
         * Purpose: Returns the plain-English name shown to administrators.
         *
         * @return the label
         */
        public String getLabel() {
            return label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** State of an account, shown to administrators. */
    public enum Status {
        /** Can sign in. */
        ACTIVE("Active"),
        /** Switched off, for example before a person starts or after they leave. */
        INACTIVE("Inactive"),
        /** Stopped for a time by an administrator. */
        SUSPENDED("Suspended"),
        /** Locked by an administrator or after too many wrong passwords. */
        LOCKED("Locked");

        private final String label;

        Status(String label) {
            this.label = label;
        }

        /** @return display label */
        public String getLabel() {
            return label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** Version of the permission list; older accounts are upgraded on load. */
    private static final int PERMISSION_MODEL = 5;

    /** Iterations of the legacy (version 3) SHA-256 hash. */
    private static final int LEGACY_ITERATIONS = 20000;

    /** PBKDF2-HMAC-SHA256 work factor recommended by OWASP (2023). */
    private static final int PBKDF2_ITERATIONS = 600000;

    /** Length of the PBKDF2 hash in bits. */
    private static final int PBKDF2_BITS = 256;

    /** Hash format of new passwords. */
    private static final int HASH_PBKDF2 = 2;

    /** Failed attempts before the account locks. */
    private static final int MAX_ATTEMPTS = 5;

    /** Minutes an account stays locked. */
    private static final int LOCK_MINUTES = 15;

    private final String username;
    private String displayName;
    private HrTypes.Role role;
    private int employeeId;
    private byte[] salt;
    private byte[] hash;
    private boolean active;
    private int failedAttempts;
    private LocalDateTime lockedUntil;
    private LocalDateTime lastLogin;

    // ---- Version 4 fields (null / 0 in accounts saved by version 3) ----

    /** 0 = legacy iterated SHA-256, 2 = PBKDF2. */
    private int hashVersion;

    /** Permissions added to this user on top of the role. */
    private EnumSet<Permission> granted;

    /** Permissions removed from this user although the role has them. */
    private EnumSet<Permission> revoked;

    /** True after an administrator reset the password. */
    private boolean mustChangePassword;

    /** When the password was last set. */
    private LocalDateTime passwordChangedAt;

    /** When the account was created. */
    private LocalDateTime createdAt;

    /** Last failed sign-in attempt. */
    private LocalDateTime lastFailedLogin;

    // ---- Version 5 fields (null / false / 0 in older accounts) ----

    /** True while an administrator has suspended the account. */
    private boolean suspended;

    /** True while an administrator has locked the account. */
    private boolean adminLocked;

    /** Last day on which a temporary extra permission works. */
    private EnumMap<Permission, LocalDate> expiries;

    /** Personal settings (null in accounts saved before version 6). */
    private UserPreferences preferences;

    /** The part of the profile written by the user (null before version 6). */
    private UserProfile profile;

    /** Permission list version these grants were saved with. */
    private int permissionModel;

    /**
     * Name: UserAccount Constructor
     * Purpose: Creates an active account.
     *
     * @param username unique sign-in name (at least 3 characters)
     * @param displayName name shown in the program
     * @param role the role
     * @param password the initial password
     * @param employeeId linked employee ID (required for self-service)
     */
    public UserAccount(String username, String displayName, HrTypes.Role role,
            String password, int employeeId) {
        if (username == null || role == null || password == null) {
            throw new NullPointerException("Username, role and password are required.");
        }
        if (username.trim().length() < 3) {
            throw new IllegalArgumentException("The username must have at least 3 characters.");
        }
        if (role == HrTypes.Role.EMPLOYEE && employeeId <= 0) {
            throw new IllegalArgumentException("A self-service account must be linked to an employee.");
        }
        this.username = username.trim();
        this.displayName = HrRecords.optional(displayName).isEmpty() ? this.username
                : displayName.trim();
        this.role = role;
        this.employeeId = employeeId;
        this.active = true;
        this.createdAt = LocalDateTime.now();
        this.permissionModel = PERMISSION_MODEL;
        setPassword(password);
    }

    /**
     * Name: createInitial
     * Purpose: Creates an account with an initial password that the user
     * must replace at the first sign-in.
     *
     * @param username unique sign-in name
     * @param displayName name shown in the program
     * @param role the role
     * @param password the initial password
     * @param employeeId linked employee ID
     * @return the new account
     */
    static UserAccount createInitial(String username, String displayName, HrTypes.Role role,
            String password, int employeeId) {
        String problem = checkPasswordStrength(password);
        if (problem != null) {
            throw new IllegalArgumentException(problem);
        }
        UserAccount account = new UserAccount(username, displayName, role, password, employeeId);
        account.mustChangePassword = true;
        return account;
    }

    /**
     * Name: readObject
     * Purpose: Loads an account and upgrades permissions saved before
     * version 5. Some version 4 permissions were split in two, so a
     * personal grant or removal is copied to the new half as well. The
     * password hash is never touched.
     *
     * @param in the stream being read
     * @throws java.io.IOException if reading fails
     * @throws ClassNotFoundException if a class is missing
     */
    private void readObject(java.io.ObjectInputStream in) throws java.io.IOException, ClassNotFoundException {
        in.defaultReadObject();
        if (permissionModel < PERMISSION_MODEL) {
            if (role == HrTypes.Role.EMPLOYEE) {
                // version 4 ignored extra permissions on self-service
                // accounts, so an old leftover must not become active now
                granted = null;
            }
            split(granted);
            split(revoked);
            permissionModel = PERMISSION_MODEL;
        }
    }

    private static void split(EnumSet<Permission> set) {
        if (set == null) {
            return;
        }
        if (set.contains(Permission.EDIT_EMPLOYEES)) {
            set.add(Permission.ADD_EMPLOYEES);
            set.add(Permission.DELETE_EMPLOYEES);
        }
        if (set.contains(Permission.MANAGE_PAYROLL)) {
            set.add(Permission.APPROVE_PAYROLL);
        }
        if (set.contains(Permission.VIEW_EMPLOYEES)) {
            set.add(Permission.VIEW_DOCUMENTS);
            set.add(Permission.VIEW_ATTENDANCE);
        }
    }

    /**
     * Name: checkPasswordStrength
     * Purpose: Checks a new password against the password policy.
     *
     * @param password the password
     * @return an error message, or null if the password is acceptable
     */
    public static String checkPasswordStrength(String password) {
        if (password == null || password.length() < 8) {
            return "The password must have at least 8 characters.";
        }
        if (!password.matches(".*[A-Za-z].*") || !password.matches(".*\\d.*")) {
            return "The password must contain letters and digits.";
        }
        return null;
    }

    /**
     * Name: setPassword
     * Purpose: Stores a new salted PBKDF2 hash of the password.
     *
     * @param password the new password
     */
    public final void setPassword(String password) {
        if (password == null || password.isEmpty()) {
            throw new IllegalArgumentException("The password cannot be empty.");
        }
        salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        hash = pbkdf2(password, salt);
        hashVersion = HASH_PBKDF2;
        passwordChangedAt = LocalDateTime.now();
    }

    /**
     * Name: changePassword
     * Purpose: Lets users change their own password after confirming the
     * current one.
     *
     * @param current the current password
     * @param newPassword the new password
     * @throws IllegalArgumentException if the current password is wrong
     * or the new one breaks the password policy
     */
    public void changePassword(String current, String newPassword) {
        if (!matches(current)) {
            throw new IllegalArgumentException("The current password is not correct.");
        }
        String problem = checkPasswordStrength(newPassword);
        if (problem != null) {
            throw new IllegalArgumentException(problem);
        }
        if (matches(newPassword)) {
            throw new IllegalArgumentException("Choose a password different from the current one.");
        }
        setPassword(newPassword);
        mustChangePassword = false;
    }

    /**
     * Name: resetPassword
     * Purpose: Administrator reset: sets a temporary password, unlocks the
     * account and asks the user to choose a new password at next sign-in.
     *
     * @param temporary the temporary password
     */
    public void resetPassword(String temporary) {
        String problem = checkPasswordStrength(temporary);
        if (problem != null) {
            throw new IllegalArgumentException(problem);
        }
        setPassword(temporary);
        mustChangePassword = true;
        unlock();
    }

    private static byte[] legacyHash(String password, byte[] salt) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update(salt);
            byte[] result = digest.digest(password.getBytes(StandardCharsets.UTF_8));
            for (int i = 0; i < LEGACY_ITERATIONS; i++) {
                digest.reset();
                result = digest.digest(result);
            }
            return result;
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available.", exception);
        }
    }

    private static byte[] pbkdf2(String password, byte[] salt) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, PBKDF2_ITERATIONS, PBKDF2_BITS);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("PBKDF2 is not available.", exception);
        } finally {
            spec.clearPassword();
        }
    }

    /**
     * Name: matches
     * Purpose: Compares a password with the stored hash without changing
     * the failed-attempt counter.
     *
     * @param password the password to test
     * @return true if it matches
     */
    public boolean matches(String password) {
        if (password == null || hash == null) {
            return false;
        }
        byte[] test = hashVersion == HASH_PBKDF2 ? pbkdf2(password, salt) : legacyHash(password, salt);
        return MessageDigest.isEqual(hash, test);
    }

    /**
     * Name: checkPassword
     * Purpose: Signs in: checks the password, counts failures and locks
     * the account after too many. A legacy hash is upgraded to PBKDF2.
     *
     * @param password the password typed
     * @return true if the sign-in may continue
     */
    public boolean checkPassword(String password) {
        return checkPassword(password, MAX_ATTEMPTS, LOCK_MINUTES);
    }

    /**
     * Name: checkPassword
     * Purpose: As above, with the sign-in rules of the company.
     *
     * @param password the password typed
     * @param attempts wrong passwords before the account locks
     * @param minutes lock time
     * @return true if the sign-in may continue
     */
    boolean checkPassword(String password, int attempts, int minutes) {
        if (!isActive() || isLocked() || password == null) {
            return false;
        }
        boolean ok = matches(password);
        if (ok) {
            failedAttempts = 0;
            lastLogin = LocalDateTime.now();
            if (hashVersion != HASH_PBKDF2) {
                LocalDateTime changed = passwordChangedAt;
                setPassword(password);
                passwordChangedAt = changed;
            }
        } else {
            lastFailedLogin = LocalDateTime.now();
            if (++failedAttempts >= attempts) {
                lockedUntil = LocalDateTime.now().plusMinutes(minutes);
                failedAttempts = 0;
            }
        }
        return ok;
    }

    /**
     * Name: isLocked
     * Purpose: Tells whether the account is locked, either by an
     * administrator or for a short time after failed sign-ins.
     *
     * @return true if locked now
     */
    public boolean isLocked() {
        return adminLocked || (lockedUntil != null && LocalDateTime.now().isBefore(lockedUntil));
    }

    /** @return true if an administrator locked the account */
    public boolean isAdminLocked() {
        return adminLocked;
    }

    /**
     * Name: lock
     * Purpose: Locks the account until an administrator unlocks it.
     */
    void lock() {
        adminLocked = true;
    }

    /** @return personal settings, created on first use */
    public UserPreferences getPreferences() {
        if (preferences == null) {
            preferences = new UserPreferences();
        }
        return preferences;
    }

    /** @return the user's own profile, created on first use */
    public UserProfile getProfile() {
        if (profile == null) {
            profile = new UserProfile();
        }
        return profile;
    }

    /**
     * Name: getStatus
     * Purpose: Returns the state of the account.
     *
     * @return the status
     */
    public Status getStatus() {
        if (!active) {
            return Status.INACTIVE;
        }
        if (suspended) {
            return Status.SUSPENDED;
        }
        return isLocked() ? Status.LOCKED : Status.ACTIVE;
    }

    /**
     * Name: setStatus
     * Purpose: Changes the state of the account.
     *
     * @param status the new status
     */
    void setStatus(Status status) {
        active = status != Status.INACTIVE;
        suspended = status == Status.SUSPENDED;
        if (status == Status.LOCKED) {
            lock();
        } else if (status == Status.ACTIVE) {
            unlock();
        }
    }

    /**
     * Name: unlock
     * Purpose: Clears a lock and the failed-attempt counter.
     */
    public void unlock() {
        adminLocked = false;
        lockedUntil = null;
        failedAttempts = 0;
    }

    /**
     * Name: permissions
     * Purpose: Returns the default permissions of a role. This is the
     * permission matrix of the system.
     *
     * @param role the role
     * @return a new set of permissions
     */
    public static Set<Permission> permissions(HrTypes.Role role) {
        switch (role) {
            case ADMIN:
                return EnumSet.allOf(Permission.class);
            case HR_MANAGER:
                // All HR work, but not technical administration
                return EnumSet.complementOf(EnumSet.of(Permission.MANAGE_USERS,
                        Permission.MANAGE_SETTINGS, Permission.MANAGE_BACKUPS));
            case HR_OFFICER:
                return EnumSet.of(Permission.VIEW_EMPLOYEES, Permission.EDIT_EMPLOYEES,
                        Permission.ADD_EMPLOYEES, Permission.DELETE_EMPLOYEES,
                        Permission.VIEW_DOCUMENTS, Permission.VIEW_ATTENDANCE, Permission.MANAGE_LEAVE,
                        Permission.MANAGE_ATTENDANCE, Permission.MANAGE_DISCIPLINE, Permission.MANAGE_RECORDS,
                        Permission.ISSUE_LETTERS, Permission.MANAGE_FLEET, Permission.EXPORT,
                        Permission.PUBLISH_NEWS);
            case PAYROLL_OFFICER:
                return EnumSet.of(Permission.VIEW_EMPLOYEES, Permission.VIEW_SALARY,
                        Permission.MANAGE_PAYROLL, Permission.APPROVE_PAYROLL,
                        Permission.VIEW_ATTENDANCE, Permission.MANAGE_ATTENDANCE,
                        Permission.ISSUE_LETTERS, Permission.EXPORT);
            case DEPARTMENT_MANAGER:
                return EnumSet.of(Permission.VIEW_EMPLOYEES, Permission.APPROVE_LEAVE,
                        Permission.VIEW_ATTENDANCE, Permission.MANAGE_ATTENDANCE);
            case INVESTIGATION_OFFICER:
                return EnumSet.of(Permission.VIEW_EMPLOYEES, Permission.INVESTIGATE);
            case COMPLIANCE_OFFICER:
                return EnumSet.of(Permission.VIEW_EMPLOYEES, Permission.VIEW_DOCUMENTS,
                        Permission.MANAGE_POLICIES, Permission.VIEW_AUDIT, Permission.EXPORT);
            case AUDITOR:
                return EnumSet.of(Permission.VIEW_EMPLOYEES, Permission.VIEW_DOCUMENTS,
                        Permission.VIEW_ATTENDANCE, Permission.VIEW_AUDIT);
            case EMPLOYEE:
            default:
                return EnumSet.noneOf(Permission.class);
        }
    }

    /**
     * Name: getEffectivePermissions
     * Purpose: Role permissions plus the user's extra grants, minus the
     * permissions removed for this user.
     *
     * @return a new set
     */
    public Set<Permission> getEffectivePermissions() {
        EnumSet<Permission> set = EnumSet.noneOf(Permission.class);
        set.addAll(permissions(role));
        if (granted != null) {
            for (Permission p : granted) {
                if (!isExpired(p)) {
                    set.add(p);
                }
            }
        }
        if (revoked != null) {
            set.removeAll(revoked);
        }
        return set;
    }

    private boolean isExpired(Permission p) {
        LocalDate last = expiries == null ? null : expiries.get(p);
        return last != null && HrDates.today().isAfter(last);
    }

    /**
     * Name: getExpiries
     * Purpose: Returns the last day of each temporary extra permission,
     * including those that have already ended.
     *
     * @return read-only map
     */
    public Map<Permission, LocalDate> getExpiries() {
        return expiries == null ? Collections.<Permission, LocalDate>emptyMap()
                : Collections.unmodifiableMap(expiries);
    }

    /** @return a copy of the permissions given on top of the role */
    public Set<Permission> getGranted() {
        return granted == null ? EnumSet.noneOf(Permission.class) : EnumSet.copyOf(granted);
    }

    /** @return a copy of the role permissions taken away from this user */
    public Set<Permission> getRevoked() {
        return revoked == null ? EnumSet.noneOf(Permission.class) : EnumSet.copyOf(revoked);
    }

    /**
     * Name: setCustomPermissions
     * Purpose: Stores the differences between the wanted permissions and
     * the role defaults.
     *
     * @param wanted the permissions this user should have
     */
    public void setCustomPermissions(Set<Permission> wanted) {
        setCustomPermissions(wanted, Collections.<Permission, LocalDate>emptyMap());
    }

    /**
     * Name: setCustomPermissions
     * Purpose: As above, with an optional last day for each extra
     * permission. A date on a permission that the role already has is
     * ignored, because role permissions do not expire.
     *
     * @param wanted the permissions this user should have
     * @param lastDays last day per temporary permission
     */
    public void setCustomPermissions(Set<Permission> wanted, Map<Permission, LocalDate> lastDays) {
        expiries = new EnumMap<>(Permission.class);
        Set<Permission> base = permissions(role);
        granted = EnumSet.noneOf(Permission.class);
        revoked = EnumSet.noneOf(Permission.class);
        for (Permission p : Permission.values()) {
            if (wanted.contains(p) && !base.contains(p)) {
                granted.add(p);
                if (lastDays.get(p) != null) {
                    expiries.put(p, lastDays.get(p));
                }
            } else if (!wanted.contains(p) && base.contains(p)) {
                revoked.add(p);
            }
        }
    }

    /**
     * Name: hasCustomPermissions
     * Purpose: Tells whether this user differs from the role defaults.
     *
     * @return true if customised
     */
    public boolean hasCustomPermissions() {
        return (granted != null && !granted.isEmpty()) || (revoked != null && !revoked.isEmpty());
    }

    /**
     * Name: can
     * Purpose: Tells whether this user may perform an action.
     *
     * @param permission the action
     * @return true if allowed
     */
    public boolean can(Permission permission) {
        return isActive() && getEffectivePermissions().contains(permission);
    }

    public String getUsername() {
        return username;
    }

    public String getDisplayName() {
        return displayName;
    }

    public HrTypes.Role getRole() {
        return role;
    }

    public int getEmployeeId() {
        return employeeId;
    }

    /** @return true if the account is neither switched off nor suspended */
    public boolean isActive() {
        return active && !suspended;
    }

    public LocalDateTime getLastLogin() {
        return lastLogin;
    }

    public boolean isMustChangePassword() {
        return mustChangePassword;
    }

    public LocalDateTime getPasswordChangedAt() {
        return passwordChangedAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getLastFailedLogin() {
        return lastFailedLogin;
    }

    /**
     * Name: update
     * Purpose: Changes the name, role, linked employee and status.
     *
     * @param displayName display name
     * @param role role
     * @param employeeId linked employee (required for self-service)
     * @param active false to disable the account
     */
    public void update(String displayName, HrTypes.Role role, int employeeId, boolean active) {
        if (role == null) {
            throw new NullPointerException("Role cannot be null.");
        }
        if (role == HrTypes.Role.EMPLOYEE && employeeId <= 0) {
            throw new IllegalArgumentException("A self-service account must be linked to an employee.");
        }
        this.displayName = HrRecords.optional(displayName).isEmpty() ? username
                : displayName.trim();
        this.role = role;
        this.employeeId = employeeId;
        this.active = active;
        if (granted != null) {
            // keep only real differences from the (possibly new) role
            granted.removeAll(permissions(role));
        }
        if (revoked != null) {
            revoked.retainAll(permissions(role));
        }
    }

    @Override
    public String toString() {
        return displayName + " (" + username + ")";
    }
}
