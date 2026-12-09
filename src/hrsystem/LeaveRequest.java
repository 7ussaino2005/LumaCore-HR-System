package hrsystem;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Name: LeaveRequest
 * Purpose: Business-domain class for a leave request and its approval
 * workflow (pending, approved, rejected, cancelled). It keeps the full
 * approval history (who did what and when). Entitlement checks are done
 * by LeaveManager before a request is created or approved.
 *
 * @author Hussain Alaskari
 * @version 3.0
 */
public class LeaveRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    private final int requestId;
    private final int employeeId;
    private final HrTypes.LeaveType type;
    private final LocalDate startDate;
    private final LocalDate endDate;
    private final double days;
    private final String reason;
    private final String attachment;
    private final LocalDateTime requestedAt;
    private final String requestedBy;
    private HrTypes.ApprovalStatus status;
    private String decidedBy;
    private LocalDateTime decidedAt;
    private String decisionNote;
    private final ArrayList<String> history;

    /**
     * Name: LeaveRequest Constructor
     * Purpose: Creates a pending leave request.
     *
     * @param requestId unique ID
     * @param employeeId employee ID
     * @param type leave type
     * @param startDate first day
     * @param endDate last day
     * @param days chargeable days
     * @param reason reason given
     * @param attachment supporting document path (e.g. medical certificate)
     * @param requestedBy user who submitted it
     * @throws NullPointerException if type or a date is null
     * @throws IllegalArgumentException if the dates are invalid
     */
    public LeaveRequest(int requestId, int employeeId, HrTypes.LeaveType type,
            LocalDate startDate, LocalDate endDate, double days, String reason,
            String attachment, String requestedBy) {
        if (type == null || startDate == null || endDate == null) {
            throw new NullPointerException("Leave type and dates are required.");
        }
        if (endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("The last day of leave cannot be before the first day.");
        }
        if (days <= 0) {
            throw new IllegalArgumentException(
                    "The selected dates contain no chargeable leave days.");
        }
        this.requestId = requestId;
        this.employeeId = employeeId;
        this.type = type;
        this.startDate = startDate;
        this.endDate = endDate;
        this.days = days;
        this.reason = HrRecords.optional(reason);
        this.attachment = HrRecords.optional(attachment);
        this.requestedBy = HrRecords.optional(requestedBy);
        this.requestedAt = HrDates.now();
        this.status = HrTypes.ApprovalStatus.PENDING;
        this.decisionNote = "";
        this.history = new ArrayList<>();
        history.add(HrDates.format(requestedAt) + " - Submitted by " + this.requestedBy);
    }

    /**
     * Name: decide
     * Purpose: Approves, rejects or cancels the request.
     *
     * @param newStatus APPROVED, REJECTED or CANCELLED
     * @param user who decided
     * @param note decision note (required when rejecting)
     * @throws IllegalStateException if the request was already decided
     * @throws IllegalArgumentException if a rejection has no reason
     */
    public void decide(HrTypes.ApprovalStatus newStatus, String user, String note) {
        if (newStatus == null || newStatus == HrTypes.ApprovalStatus.PENDING) {
            throw new IllegalArgumentException("Choose approve, reject or cancel.");
        }
        if (newStatus == HrTypes.ApprovalStatus.CANCELLED) {
            if (status == HrTypes.ApprovalStatus.REJECTED
                    || status == HrTypes.ApprovalStatus.CANCELLED) {
                throw new IllegalStateException("This request is already " + status.getLabel() + ".");
            }
        } else if (status != HrTypes.ApprovalStatus.PENDING) {
            throw new IllegalStateException("This request has already been " + status.getLabel() + ".");
        }
        if (newStatus == HrTypes.ApprovalStatus.REJECTED
                && (note == null || note.trim().isEmpty())) {
            throw new IllegalArgumentException("Enter the reason for rejecting the request.");
        }
        this.status = newStatus;
        this.decidedBy = HrRecords.optional(user);
        this.decidedAt = HrDates.now();
        this.decisionNote = HrRecords.optional(note);
        history.add(HrDates.format(decidedAt) + " - " + newStatus.getLabel() + " by "
                + decidedBy + (decisionNote.isEmpty() ? "" : ": " + decisionNote));
    }

    /**
     * Name: overlaps
     * Purpose: Tells whether this request overlaps a period.
     *
     * @param from first day
     * @param to last day
     * @return true if any day is shared
     */
    public boolean overlaps(LocalDate from, LocalDate to) {
        return !endDate.isBefore(from) && !startDate.isAfter(to);
    }

    /**
     * Name: covers
     * Purpose: Tells whether an approved request covers a date.
     *
     * @param date the date
     * @return true if approved and the date is within the request
     */
    public boolean covers(LocalDate date) {
        return status == HrTypes.ApprovalStatus.APPROVED && !date.isBefore(startDate)
                && !date.isAfter(endDate);
    }

    /** @return request ID */
    public int getRequestId() {
        return requestId;
    }

    /** @return formatted ID, e.g. LV-00012 */
    public String getFormattedId() {
        return String.format("LV-%05d", requestId);
    }

    /** @return employee ID */
    public int getEmployeeId() {
        return employeeId;
    }

    /** @return leave type */
    public HrTypes.LeaveType getType() {
        return type;
    }

    /** @return first day */
    public LocalDate getStartDate() {
        return startDate;
    }

    /** @return last day */
    public LocalDate getEndDate() {
        return endDate;
    }

    /** @return chargeable days */
    public double getDays() {
        return days;
    }

    /** @return reason */
    public String getReason() {
        return reason;
    }

    /** @return attachment path */
    public String getAttachment() {
        return attachment;
    }

    /** @return submission time */
    public LocalDateTime getRequestedAt() {
        return requestedAt;
    }

    /** @return who submitted */
    public String getRequestedBy() {
        return requestedBy;
    }

    /** @return status */
    public HrTypes.ApprovalStatus getStatus() {
        return status;
    }

    /** @return who decided, or null */
    public String getDecidedBy() {
        return decidedBy;
    }

    /** @return when decided, or null */
    public LocalDateTime getDecidedAt() {
        return decidedAt;
    }

    /** @return decision note */
    public String getDecisionNote() {
        return decisionNote;
    }

    /** @return read-only approval history */
    public List<String> getHistory() {
        return Collections.unmodifiableList(history);
    }

    /**
     * Name: isActive
     * Purpose: Tells whether the request counts against balances.
     *
     * @return true if pending or approved
     */
    public boolean isActive() {
        return status == HrTypes.ApprovalStatus.PENDING
                || status == HrTypes.ApprovalStatus.APPROVED;
    }
}
