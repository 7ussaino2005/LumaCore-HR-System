package hrsystem;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Name: OffboardingCase
 * Purpose: Business-domain class for an employee's separation: how and
 * when employment ends, the notice period, the exit clearance checklist
 * (assets, access, finance), the final settlement and the employment
 * certificate (Art. 13). Legal checks are made by OffboardingManager.
 *
 * @author Hussain Alaskari
 * @version 3.0
 */
public class OffboardingCase implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Default exit clearance checklist. */
    public static final String[] DEFAULT_CHECKLIST = {
        "Resignation / termination letter on file",
        "Company assets returned",
        "IT accounts and building access revoked",
        "Outstanding advances / loans settled",
        "Handover of duties completed",
        "LMRA work permit cancellation (expatriates)",
        "SIO notified of end of service",
        "Exit interview completed"
    };

    /** Lifecycle of the case. */
    public enum Stage {
        /** Notice recorded, clearance in progress. */
        IN_PROGRESS("In Progress"),
        /** Final settlement calculated. */
        SETTLEMENT_READY("Settlement Ready"),
        /** Separation completed. */
        COMPLETED("Completed"),
        /** Withdrawn (e.g. resignation withdrawn by agreement). */
        WITHDRAWN("Withdrawn");

        private final String label;

        Stage(String label) {
            this.label = label;
        }

        /**
         * Name: getLabel
         * Purpose: Returns the text shown to users.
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

    private final int caseId;
    private final int employeeId;
    private final HrTypes.SeparationType type;
    private final LocalDate noticeDate;
    private LocalDate lastWorkingDay;
    private final String reason;
    private final int summaryGround;
    private boolean noticeServed;
    private boolean arbitrary;
    private Stage stage;
    private FinalSettlement settlement;
    private LocalDate certificateIssued;
    private final ArrayList<HrRecords.ClearanceItem> checklist;
    private final ArrayList<String> history;

    /**
     * Name: OffboardingCase Constructor
     * Purpose: Creates a separation case.
     *
     * @param caseId unique ID
     * @param employeeId employee ID
     * @param type separation type
     * @param noticeDate date notice was given (or decision date)
     * @param lastWorkingDay last working day
     * @param reason reason / details
     * @param summaryGround Art. 107 ground number (1-11), or 0
     * @param noticeServed true if the notice period is worked or honoured
     * @param user who created the case
     * @throws NullPointerException if type or a date is null
     * @throws IllegalArgumentException if the dates are inconsistent
     */
    public OffboardingCase(int caseId, int employeeId, HrTypes.SeparationType type,
            LocalDate noticeDate, LocalDate lastWorkingDay, String reason, int summaryGround,
            boolean noticeServed, String user) {
        if (type == null || noticeDate == null || lastWorkingDay == null) {
            throw new NullPointerException("Separation type and dates are required.");
        }
        if (lastWorkingDay.isBefore(noticeDate)) {
            throw new IllegalArgumentException("The last working day cannot be before the notice date.");
        }
        this.caseId = caseId;
        this.employeeId = employeeId;
        this.type = type;
        this.noticeDate = noticeDate;
        this.lastWorkingDay = lastWorkingDay;
        this.reason = HrRecords.optional(reason);
        this.summaryGround = summaryGround;
        this.noticeServed = noticeServed;
        this.stage = Stage.IN_PROGRESS;
        this.checklist = new ArrayList<>();
        for (String item : DEFAULT_CHECKLIST) {
            checklist.add(new HrRecords.ClearanceItem(item));
        }
        this.history = new ArrayList<>();
        log("Case created by " + HrRecords.optional(user) + " (" + type.getLabel() + ")");
    }

    /**
     * Name: log
     * Purpose: Adds a dated line to the case history.
     *
     * @param text what happened
     */
    void log(String text) {
        history.add(HrDates.format(HrDates.now()) + " - " + text);
    }

    void setSettlement(FinalSettlement settlement) {
        this.settlement = settlement;
        this.stage = Stage.SETTLEMENT_READY;
    }

    void setStage(Stage stage) {
        this.stage = stage;
    }

    void setArbitrary(boolean arbitrary) {
        this.arbitrary = arbitrary;
    }

    void setLastWorkingDay(LocalDate date) {
        this.lastWorkingDay = date;
    }

    void setCertificateIssued(LocalDate date) {
        this.certificateIssued = date;
    }

    /** @return case ID */
    public int getCaseId() {
        return caseId;
    }

    /** @return formatted ID, e.g. EX-00003 */
    public String getFormattedId() {
        return String.format("EX-%05d", caseId);
    }

    /** @return employee ID */
    public int getEmployeeId() {
        return employeeId;
    }

    /** @return separation type */
    public HrTypes.SeparationType getType() {
        return type;
    }

    /** @return notice date */
    public LocalDate getNoticeDate() {
        return noticeDate;
    }

    /** @return last working day */
    public LocalDate getLastWorkingDay() {
        return lastWorkingDay;
    }

    /** @return reason */
    public String getReason() {
        return reason;
    }

    /** @return Art. 107 ground number or 0 */
    public int getSummaryGround() {
        return summaryGround;
    }

    /** @return true if notice is honoured */
    public boolean isNoticeServed() {
        return noticeServed;
    }

    /** @return true if marked as arbitrary dismissal (Arts. 104-105) */
    public boolean isArbitrary() {
        return arbitrary;
    }

    /** @return stage */
    public Stage getStage() {
        return stage;
    }

    /** @return the settlement or null */
    public FinalSettlement getSettlement() {
        return settlement;
    }

    /** @return certificate issue date or null */
    public LocalDate getCertificateIssued() {
        return certificateIssued;
    }

    /** @return read-only checklist */
    public List<HrRecords.ClearanceItem> getChecklist() {
        return Collections.unmodifiableList(checklist);
    }

    /** @return read-only history */
    public List<String> getHistory() {
        return Collections.unmodifiableList(history);
    }

    /**
     * Name: getClearedCount
     * Purpose: Counts cleared checklist items.
     *
     * @return number cleared
     */
    public int getClearedCount() {
        int count = 0;
        for (HrRecords.ClearanceItem item : checklist) {
            if (item.isCleared()) {
                count++;
            }
        }
        return count;
    }
}
