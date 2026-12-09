package hrsystem;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Name: DisciplinaryCase
 * Purpose: Business-domain class recording a disciplinary case from the
 * allegation to the decision, acknowledgement, grievance and lifting of
 * the penalty. The procedural safeguards of Arts. 75-80 are enforced by
 * DisciplineManager; this class stores the facts and history so the
 * employee file contains the investigation records (Art. 68).
 *
 * @author Hussain Alaskari
 * @version 3.0
 */
public class DisciplinaryCase implements Serializable {

    private static final long serialVersionUID = 1L;

    private final int caseId;
    private final int employeeId;
    private final String violation;
    private final LocalDate incidentDate;
    private final LocalDate discoveredDate;
    private final boolean workRelated;
    private final boolean criminalOffence;
    private HrTypes.CaseStatus status;
    private LocalDate notifiedDate;
    private LocalDate investigationDate;
    private String investigator = "";
    private boolean investigatorLevelConfirmed;
    private boolean oralInvestigation;
    private String employeeStatement = "";
    private String findings = "";
    private LocalDate provenDate;
    private HrTypes.PenaltyType penalty;
    private int deductionDays;
    private LocalDate decisionDate;
    private String decisionReason = "";
    private String decidedBy = "";
    private LocalDate employeeNotifiedDate;
    private boolean acknowledged;
    private LocalDate acknowledgedDate;
    private LocalDate grievanceDate;
    private String grievanceText = "";
    private String grievanceOutcome = "";
    private LocalDate liftedDate;
    private final ArrayList<String> evidence = new ArrayList<>();
    private final ArrayList<String> history = new ArrayList<>();

    /**
     * Name: DisciplinaryCase Constructor
     * Purpose: Opens a case for an alleged violation.
     *
     * @param caseId unique ID
     * @param employeeId employee ID
     * @param violation description of the alleged violation
     * @param incidentDate date of the incident
     * @param discoveredDate date the employer learned of it
     * @param workRelated false if the act has no connection with work
     * @param criminalOffence true if the act is a criminal offence
     * @param user who opened the case
     * @throws NullPointerException if a date is null
     * @throws IllegalArgumentException if dates are invalid or the act is
     * not work-related (Art. 78(1))
     */
    public DisciplinaryCase(int caseId, int employeeId, String violation,
            LocalDate incidentDate, LocalDate discoveredDate, boolean workRelated,
            boolean criminalOffence, String user) {
        if (incidentDate == null || discoveredDate == null) {
            throw new NullPointerException("Incident and discovery dates are required.");
        }
        if (discoveredDate.isBefore(incidentDate)) {
            throw new IllegalArgumentException("The discovery date cannot be before the incident.");
        }
        if (discoveredDate.isAfter(HrDates.today())) {
            throw new IllegalArgumentException("The discovery date cannot be in the future.");
        }
        if (!workRelated) {
            throw new IllegalArgumentException("A worker cannot be disciplined for an act that "
                    + "has no connection with work (Art. 78(1)).");
        }
        this.caseId = caseId;
        this.employeeId = employeeId;
        this.violation = HrRecords.require(violation, "Violation description");
        this.incidentDate = incidentDate;
        this.discoveredDate = discoveredDate;
        this.workRelated = true;
        this.criminalOffence = criminalOffence;
        this.status = HrTypes.CaseStatus.OPEN;
        log("Case opened by " + HrRecords.optional(user));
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

    // Package-private setters used by DisciplineManager after its checks.

    void setNotified(LocalDate date) {
        this.notifiedDate = date;
    }

    void setInvestigation(LocalDate date, String investigator, boolean levelConfirmed,
            boolean oral, String statement, String findings, LocalDate proven) {
        this.investigationDate = date;
        this.investigator = HrRecords.optional(investigator);
        this.investigatorLevelConfirmed = levelConfirmed;
        this.oralInvestigation = oral;
        this.employeeStatement = HrRecords.optional(statement);
        this.findings = HrRecords.optional(findings);
        this.provenDate = proven;
    }

    void setDecision(HrTypes.PenaltyType penalty, int days, LocalDate date, String reason,
            String by) {
        this.penalty = penalty;
        this.deductionDays = days;
        this.decisionDate = date;
        this.decisionReason = HrRecords.optional(reason);
        this.decidedBy = HrRecords.optional(by);
    }

    void setEmployeeNotified(LocalDate date) {
        this.employeeNotifiedDate = date;
    }

    void setAcknowledged(LocalDate date) {
        this.acknowledged = date != null;
        this.acknowledgedDate = date;
    }

    void setGrievance(LocalDate date, String text) {
        this.grievanceDate = date;
        this.grievanceText = HrRecords.optional(text);
    }

    void setGrievanceOutcome(String outcome) {
        this.grievanceOutcome = HrRecords.optional(outcome);
    }

    void setLifted(LocalDate date) {
        this.liftedDate = date;
    }

    void setStatus(HrTypes.CaseStatus status) {
        this.status = status;
    }

    /**
     * Name: addEvidence
     * Purpose: Attaches supporting evidence (a file path or description).
     *
     * @param item the evidence
     */
    public void addEvidence(String item) {
        evidence.add(HrRecords.require(item, "Evidence"));
        log("Evidence added: " + item.trim());
    }

    /** @return case ID */
    public int getCaseId() {
        return caseId;
    }

    /** @return formatted ID, e.g. DC-00007 */
    public String getFormattedId() {
        return String.format("DC-%05d", caseId);
    }

    /** @return employee ID */
    public int getEmployeeId() {
        return employeeId;
    }

    /** @return the violation */
    public String getViolation() {
        return violation;
    }

    /** @return incident date */
    public LocalDate getIncidentDate() {
        return incidentDate;
    }

    /** @return discovery date */
    public LocalDate getDiscoveredDate() {
        return discoveredDate;
    }

    /** @return true if work-related */
    public boolean isWorkRelated() {
        return workRelated;
    }

    /** @return true if a criminal offence */
    public boolean isCriminalOffence() {
        return criminalOffence;
    }

    /** @return status */
    public HrTypes.CaseStatus getStatus() {
        return status;
    }

    /** @return date notified in writing, or null */
    public LocalDate getNotifiedDate() {
        return notifiedDate;
    }

    /** @return investigation date, or null */
    public LocalDate getInvestigationDate() {
        return investigationDate;
    }

    /** @return investigator */
    public String getInvestigator() {
        return investigator;
    }

    /** @return true if the investigator's level was confirmed (Art. 76(b)) */
    public boolean isInvestigatorLevelConfirmed() {
        return investigatorLevelConfirmed;
    }

    /** @return true if investigated orally */
    public boolean isOralInvestigation() {
        return oralInvestigation;
    }

    /** @return employee statement */
    public String getEmployeeStatement() {
        return employeeStatement;
    }

    /** @return findings */
    public String getFindings() {
        return findings;
    }

    /** @return date the violation was proven, or null */
    public LocalDate getProvenDate() {
        return provenDate;
    }

    /** @return penalty or null */
    public HrTypes.PenaltyType getPenalty() {
        return penalty;
    }

    /** @return days of wage deducted / suspended */
    public int getDeductionDays() {
        return deductionDays;
    }

    /** @return decision date or null */
    public LocalDate getDecisionDate() {
        return decisionDate;
    }

    /** @return decision reasons */
    public String getDecisionReason() {
        return decisionReason;
    }

    /** @return who decided */
    public String getDecidedBy() {
        return decidedBy;
    }

    /** @return date the employee was notified of the decision, or null */
    public LocalDate getEmployeeNotifiedDate() {
        return employeeNotifiedDate;
    }

    /** @return true if the employee acknowledged */
    public boolean isAcknowledged() {
        return acknowledged;
    }

    /** @return acknowledgement date or null */
    public LocalDate getAcknowledgedDate() {
        return acknowledgedDate;
    }

    /** @return grievance date or null */
    public LocalDate getGrievanceDate() {
        return grievanceDate;
    }

    /** @return grievance text */
    public String getGrievanceText() {
        return grievanceText;
    }

    /** @return grievance outcome */
    public String getGrievanceOutcome() {
        return grievanceOutcome;
    }

    /** @return date the penalty was lifted, or null */
    public LocalDate getLiftedDate() {
        return liftedDate;
    }

    /** @return read-only evidence list */
    public List<String> getEvidence() {
        return Collections.unmodifiableList(evidence);
    }

    /** @return read-only history */
    public List<String> getHistory() {
        return Collections.unmodifiableList(history);
    }
}
