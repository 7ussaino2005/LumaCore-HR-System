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
    private static final String ADMIN_USERNAME = "Hussain Alaskari";

    /** Password of the HR administrator account. */
    private static final String ADMIN_PASSWORD = "3300";

    /** Preference key used to remember the username. */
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
     * Purpose: Checks a username and password. The username is not
     * case-sensitive and surrounding spaces are ignored.
     *
     * @param username the username entered
     * @param password the password entered
     * @return the account's display name if the details are correct,
     * otherwise null
     */
    public String authenticate(String username, String password) {
        if (username == null || password == null) {
            return null;
        }
        String user = username.trim().replaceAll("\\s+", " ");
        if (user.equalsIgnoreCase(ADMIN_USERNAME) && password.equals(ADMIN_PASSWORD)) {
            return ADMIN_USERNAME;
        }
        return null;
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
