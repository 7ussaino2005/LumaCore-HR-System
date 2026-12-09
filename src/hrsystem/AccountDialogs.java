package hrsystem;

import java.awt.Component;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Name: AccountDialogs
 * Purpose: GUI helpers for the signed-in user's own account: changing the
 * password (also forced after an administrator reset) and viewing the
 * account's recent sign-in history from the audit log.
 *
 * @author Hussain Alaskari
 * @version 4.0
 */
public final class AccountDialogs {

    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm");

    private AccountDialogs() {
    }

    /**
     * Name: changePassword
     * Purpose: Lets the signed-in user change their own password.
     *
     * @param parent parent component
     * @param system the HR system
     * @param account the account
     * @return true if changed
     */
    public static boolean changePassword(Component parent, HrSystem system, UserAccount account) {
        return show(parent, system, account, false);
    }

    /**
     * Name: forcedChange
     * Purpose: After an administrator reset, the user must choose a new
     * password before continuing.
     *
     * @param parent parent component
     * @param system the HR system
     * @param account the account
     * @return true if the password was changed
     */
    public static boolean forcedChange(Component parent, HrSystem system, UserAccount account) {
        return show(parent, system, account, true);
    }

    private static boolean show(Component parent, HrSystem system, UserAccount account, boolean forced) {
        FormDialog f = new FormDialog(parent, forced ? "Choose a New Password" : "Change Password", 520);
        if (forced) {
            f.note("Your password was reset by an administrator. Choose a new password that only you know.");
        }
        f.password("cur", forced ? "Temporary password" : "Current password")
                .password("new", "New password")
                .password("again", "Repeat new password")
                .note("At least 8 characters, with letters and digits. Do not reuse a password from another system.")
                .onSave("Change Password", null, form -> {
                    if (!form.getSecret("new").equals(form.getSecret("again"))) {
                        throw new IllegalArgumentException("The two new passwords are not the same.");
                    }
                    account.changePassword(form.getSecret("cur"), form.getSecret("new"));
                    system.audit("PASSWORD", "USER " + account.getUsername(), forced ? "Password changed after reset"
                            : "Password changed by the user");
                });
        return f.open();
    }

    /**
     * Name: loginHistory
     * Purpose: Shows the last sign-ins and failed attempts for the account,
     * so the user can spot use they do not recognise.
     *
     * @param parent parent component
     * @param system the HR system
     * @param account the account
     */
    public static void loginHistory(Component parent, HrSystem system, UserAccount account) {
        List<String> lines = new ArrayList<>();
        String record = "USER " + account.getUsername();
        List<AuditEntry> log = new ArrayList<>(system.getAuditLog());
        Collections.reverse(log);
        for (AuditEntry a : log) {
            if (record.equalsIgnoreCase(a.getRecord()) && (a.getAction().startsWith("LOGIN")
                    || a.getAction().equals("LOGOUT") || a.getAction().equals("PASSWORD"))) {
                lines.add(a.getTime().format(STAMP) + "   " + a.getAction() + "   " + a.getDetails());
                if (lines.size() >= 25) {
                    break;
                }
            }
        }
        AppDialog.showMessage(parent, "Sign-in History - " + account.getUsername(), lines.isEmpty()
                ? "No sign-ins recorded yet." : String.join("\n", lines) + "\n\nIf you see anything you do not "
                + "recognise, change your password and tell the administrator.", AppDialog.Kind.INFO);
    }
}
