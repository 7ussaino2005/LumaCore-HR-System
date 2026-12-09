package hrsystem;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Name: AuditEntry
 * Purpose: Architecture-domain class recording one important action in
 * the audit log: when, who, what action, on which record, and details.
 * Entries cannot be changed after they are created.
 *
 * @author Hussain Alaskari
 * @version 3.0
 */
public final class AuditEntry implements Serializable {

    private static final long serialVersionUID = 1L;

    private final LocalDateTime time;
    private final String user;
    private final String action;
    private final String record;
    private final String details;

    /**
     * Name: AuditEntry Constructor
     * Purpose: Creates an audit entry.
     *
     * @param user who did it
     * @param action action, e.g. "CREATE", "APPROVE"
     * @param record the record affected, e.g. "EMP-1001"
     * @param details description
     */
    public AuditEntry(String user, String action, String record, String details) {
        this.time = HrDates.now();
        this.user = user == null || user.trim().isEmpty() ? "system" : user.trim();
        this.action = action == null ? "" : action.trim().toUpperCase();
        this.record = HrRecords.optional(record);
        this.details = HrRecords.optional(details);
    }

    /** @return when */
    public LocalDateTime getTime() {
        return time;
    }

    /** @return who */
    public String getUser() {
        return user;
    }

    /** @return action */
    public String getAction() {
        return action;
    }

    /** @return record affected */
    public String getRecord() {
        return record;
    }

    /** @return details */
    public String getDetails() {
        return details;
    }
}
