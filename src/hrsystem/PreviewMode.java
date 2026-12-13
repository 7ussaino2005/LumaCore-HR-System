package hrsystem;

/**
 * Name: PreviewMode
 * Purpose: Business-domain switch for "View as User". While an
 * administrator previews another account the whole program is read-only.
 * Every method that writes a file or adds an audit entry asks this class
 * first, so the protection does not depend on hidden buttons. The preview
 * also works on a copy of the data, which is thrown away afterwards.
 *
 * @author Hussain Alaskari
 * @version 5.0
 */
final class PreviewMode {

    /** Message shown when a change is attempted during a preview. */
    static final String MESSAGE = "This is a read-only preview. Nothing can be changed, saved or exported. "
            + "Choose Exit Preview to return to your own account.";

    private static volatile boolean active;

    private PreviewMode() {
    }

    /** @return true while a preview is open */
    static boolean isActive() {
        return active;
    }

    /**
     * Name: begin
     * Purpose: Makes the program read-only.
     *
     * @throws IllegalStateException if a preview is already open
     */
    static void begin() {
        if (active) {
            throw new IllegalStateException("A preview is already open.");
        }
        active = true;
    }

    /**
     * Name: end
     * Purpose: Ends the read-only state.
     */
    static void end() {
        active = false;
    }

    /**
     * Name: requireWritable
     * Purpose: Stops a change while a preview is open.
     *
     * @throws SecurityException during a preview
     */
    static void requireWritable() {
        if (active) {
            throw new SecurityException(MESSAGE);
        }
    }
}
