package hrsystem;

import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.EnumSet;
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
 * the administrator removed.</p>
 *
 * @author Hussain Alaskari
 * @version 4.0
 */
public class UserAccount implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Actions that can be allowed or denied. */
    public enum Permission {
        /** View the employee list and profiles. */
        VIEW_EMPLOYEES("View employees"),
        /** Add, edit and delete employees and departments. */
        EDIT_EMPLOYEES("Add / edit employees and departments"),
        /** See salaries, allowances, IBANs and payroll. */
        VIEW_SALARY("View salary information"),
        /** Run and approve payroll. */
        MANAGE_PAYROLL("Prepare and approve payroll"),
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
        MANAGE_BACKUPS("Create and restore backups");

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
        setPassword(password);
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
        if (!active || isLocked() || password == null) {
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
            if (++failedAttempts >= MAX_ATTEMPTS) {
                lockedUntil = LocalDateTime.now().plusMinutes(LOCK_MINUTES);
                failedAttempts = 0;
            }
        }
        return ok;
    }

    /**
     * Name: isLocked
     * Purpose: Tells whether the account is locked after failed sign-ins.
     *
     * @return true if locked now
     */
    public boolean isLocked() {
        return lockedUntil != null && LocalDateTime.now().isBefore(lockedUntil);
    }

    /**
     * Name: unlock
     * Purpose: Clears a lock and the failed-attempt counter.
     */
    public void unlock() {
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
                        Permission.MANAGE_LEAVE, Permission.MANAGE_ATTENDANCE,
                        Permission.MANAGE_DISCIPLINE, Permission.MANAGE_RECORDS,
                        Permission.ISSUE_LETTERS, Permission.MANAGE_FLEET, Permission.EXPORT);
            case PAYROLL_OFFICER:
                return EnumSet.of(Permission.VIEW_EMPLOYEES, Permission.VIEW_SALARY,
                        Permission.MANAGE_PAYROLL, Permission.MANAGE_ATTENDANCE,
                        Permission.ISSUE_LETTERS, Permission.EXPORT);
            case DEPARTMENT_MANAGER:
                return EnumSet.of(Permission.VIEW_EMPLOYEES, Permission.APPROVE_LEAVE,
                        Permission.MANAGE_ATTENDANCE);
            case INVESTIGATION_OFFICER:
                return EnumSet.of(Permission.VIEW_EMPLOYEES, Permission.INVESTIGATE);
            case COMPLIANCE_OFFICER:
                return EnumSet.of(Permission.VIEW_EMPLOYEES, Permission.MANAGE_POLICIES,
                        Permission.VIEW_AUDIT, Permission.EXPORT);
            case AUDITOR:
                return EnumSet.of(Permission.VIEW_EMPLOYEES, Permission.VIEW_AUDIT);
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
            set.addAll(granted);
        }
        if (revoked != null) {
            set.removeAll(revoked);
        }
        if (role == HrTypes.Role.EMPLOYEE) {
            // Self-service accounts never receive staff permissions
            set.clear();
        }
        return set;
    }

    /**
     * Name: setCustomPermissions
     * Purpose: Stores the differences between the wanted permissions and
     * the role defaults.
     *
     * @param wanted the permissions this user should have
     */
    public void setCustomPermissions(Set<Permission> wanted) {
        Set<Permission> base = permissions(role);
        granted = EnumSet.noneOf(Permission.class);
        revoked = EnumSet.noneOf(Permission.class);
        for (Permission p : Permission.values()) {
            if (wanted.contains(p) && !base.contains(p)) {
                granted.add(p);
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
        return active && getEffectivePermissions().contains(permission);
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

    public boolean isActive() {
        return active;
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
    }

    @Override
    public String toString() {
        return displayName + " (" + username + ")";
    }
}
