package hrsystem;

import java.util.prefs.Preferences;

/**
 * Name: LoginManager
 * Purpose: Business-domain class that checks HR staff log-in details
 * and remembers the last username when "Remember me" is ticked. It is
 * kept separate from the login window so the rules contain no GUI code.
 *
 * @author Hussain Alaskari
 * @version 2.0
 */
public class LoginManager {

    /** Username of the HR administrator account. */
    private static final String REMEMBER_KEY = "rememberedUsername";

    /** Storage for the remembered username. */
    private final Preferences preferences;

    /**
     * Name: LoginManager Constructor
     * Purpose: Creates a login manager.
     */
    public LoginManager() {
        preferences = Preferences.userNodeForPackage(LoginManager.class);
    }

    /**
     * Name: authenticate
     * Purpose: Checks a username and password against the user accounts
     * stored in the HR system. Passwords are stored as salted hashes, and
     * an account is locked for 15 minutes after five failed attempts.
     * Every attempt is written to the audit log.
     *
     * @param system the loaded HR system
     * @param username the username typed by the user
     * @param password the password typed by the user
     * @return the signed-in account
     * @throws SecurityException with a user-friendly message if the
     * details are wrong or the account is locked or disabled
     */
    public UserAccount authenticate(HrSystem system, String username, String password) {
        if (system == null || username == null || password == null) {
            throw new SecurityException("Please enter your username and password.");
        }
        String user = username.trim().replaceAll("\\s+", " ");
        UserAccount account = system.findUser(user);
        if (account == null) {
            system.audit("LOGIN_FAILED", "USER " + user, "Unknown username");
            throw new SecurityException("Incorrect username or password. Please try again.");
        }
        if (!account.isActive()) {
            String state = account.getStatus().getLabel().toLowerCase(java.util.Locale.ROOT);
            system.audit("LOGIN_FAILED", "USER " + account.getUsername(), "Account is " + state);
            throw new SecurityException("This account is " + state + ". Contact the system administrator.");
        }
        Employee linked = system.findEmployee(account.getEmployeeId());
        if (account.getRole() != HrTypes.Role.ADMIN && linked != null && !linked.getStatus().isEmployed()) {
            system.audit("LOGIN_FAILED", "USER " + account.getUsername(), "Employment ended");
            throw new SecurityException("This account belongs to a person who no longer works here. "
                    + "Contact the system administrator.");
        }
        if (account.isAdminLocked()) {
            system.audit("LOGIN_FAILED", "USER " + account.getUsername(), "Locked by an administrator");
            throw new SecurityException("This account was locked by an administrator. "
                    + "Contact the system administrator.");
        }
        if (account.isLocked()) {
            system.audit("LOGIN_FAILED", "USER " + account.getUsername(), "Account locked");
            throw new SecurityException("This account is locked after too many failed attempts. "
                    + "Try again in " + system.getCompany().getLockMinutes() + " minutes or ask an administrator to unlock it.");
        }
        if (system.getCompany() != null && !system.getCompany().isRoleEnabled(account.getRole())) {
            system.audit("LOGIN_FAILED", "USER " + account.getUsername(), "Role switched off");
            throw new SecurityException("Sign-in for the " + account.getRole().getLabel()
                    + " role is switched off. Contact the system administrator.");
        }
        if (!account.checkPassword(password, system.getCompany().getMaxAttempts(),
                system.getCompany().getLockMinutes())) {
            system.audit("LOGIN_FAILED", "USER " + account.getUsername(), account.isLocked()
                    ? "Wrong password - account locked for " + system.getCompany().getLockMinutes() + " minutes" : "Wrong password");
            throw new SecurityException(account.isLocked()
                    ? "Too many failed attempts - the account is locked for " + system.getCompany().getLockMinutes()
                    + " minutes."
                    : "Incorrect username or password. Please try again.");
        }
        system.setCurrentUser(account);
        system.audit("LOGIN", "USER " + account.getUsername(), "Signed in as "
                + account.getRole().getLabel());
        return account;
    }

    /**
     * Name: getRememberedUsername
     * Purpose: Returns the username saved by "Remember me".
     *
     * @return the remembered username, or an empty string
     */
    public String getRememberedUsername() {
        try {
            return preferences.get(REMEMBER_KEY, "");
        } catch (SecurityException | IllegalStateException exception) {
            return "";
        }
    }

    /**
     * Name: setRememberedUsername
     * Purpose: Saves or clears the remembered username.
     *
     * @param username the username to remember, or null to forget it
     */
    public void setRememberedUsername(String username) {
        try {
            if (username == null || username.trim().isEmpty()) {
                preferences.remove(REMEMBER_KEY);
            } else {
                preferences.put(REMEMBER_KEY, username.trim());
            }
        } catch (SecurityException | IllegalStateException exception) {
            // Remembering the name is optional; ignore storage problems.
        }
    }
}
