package hrsystem;

import java.awt.Component;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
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
            f.note("You are using a password given to you by an administrator. Choose a new one that only you know.");
        }
        f.password("cur", forced ? "Temporary password" : "Current password")
                .password("new", "New password")
                .password("again", "Repeat new password")
                .note("At least " + system.getCompany().getMinPassword() + " characters, with letters and digits. Do not reuse a password from another system.")
                .onSave("Change Password", null, form -> {
                    if (!form.getSecret("new").equals(form.getSecret("again"))) {
                        throw new IllegalArgumentException("The two new passwords are not the same.");
                    }
                    String problem = system.getCompany().checkPassword(form.getSecret("new"));
                    if (problem != null) {
                        throw new IllegalArgumentException(problem);
                    }
                    account.changePassword(form.getSecret("cur"), form.getSecret("new"));
                    system.audit("PASSWORD", "USER " + account.getUsername(), forced ? "Password changed after reset"
                            : "Password changed by the user");
                });
        showStrength(f);
        return f.open();
    }

    /** Shows how strong the new password is while it is typed. */
    private static void showStrength(FormDialog f) {
        if (!(f.field("new") instanceof javax.swing.JPasswordField)) {
            return;
        }
        javax.swing.JPasswordField field = (javax.swing.JPasswordField) f.field("new");
        field.addCaretListener(e -> {
            String[] names = {"too short", "weak", "fair", "good", "strong"};
            java.awt.Color[] tones = {UITheme.DANGER, UITheme.DANGER, new java.awt.Color(217, 119, 6),
                new java.awt.Color(13, 148, 136), UITheme.SUCCESS};
            int s = strength(new String(field.getPassword()));
            f.setLabel("new", "New password: " + names[s], tones[s]);
        });
    }

    /**
     * Name: strength
     * Purpose: Rates a password by length and by kinds of characters.
     *
     * @param p the password
     * @return 0 (too short) to 4 (strong)
     */
    static int strength(String p) {
        if (p.length() < 8) {
            return 0;
        }
        int kinds = (p.matches(".*[a-z].*") ? 1 : 0) + (p.matches(".*[A-Z].*") ? 1 : 0)
                + (p.matches(".*[0-9].*") ? 1 : 0) + (p.matches(".*[^A-Za-z0-9].*") ? 1 : 0);
        return Math.min(4, Math.max(1, kinds - 1 + (p.length() >= 12 ? 1 : 0)));
    }

    /**
     * Name: confirmPassword
     * Purpose: Asks the signed-in user for their password before a risky
     * action, so an open, unattended program cannot be misused. The window
     * closes after three wrong attempts and each one is recorded.
     *
     * @param parent parent component
     * @param system the HR system
     * @param title what is about to happen
     * @param warning the consequences
     * @param button text of the confirm button
     * @return true if the password was correct
     */
    public static boolean confirmPassword(Component parent, HrSystem system, String title, String warning,
            String button) {
        UserAccount me = system.getCurrentUser();
        if (me == null) {
            return false;
        }
        int[] wrong = new int[1];
        FormDialog f = new FormDialog(parent, title, 540);
        f.note(warning).password("p", "Your password, to confirm")
                .onSave(button, null, form -> {
                    if (wrong[0] >= 3) {
                        throw new SecurityException("Too many wrong passwords. Close this window and start again.");
                    }
                    if (!me.matches(form.getSecret("p"))) {
                        wrong[0]++;
                        system.audit("LOGIN_FAILED", "USER " + me.getUsername(), "Wrong password when confirming: "
                                + title);
                        throw new SecurityException(wrong[0] >= 3 ? "Too many wrong passwords. The action was stopped."
                                : "The password is not correct.");
                    }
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
        for (AuditEntry a : system.getAuditLog()) { // newest first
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
