package hrsystem;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Name: Complaint
 * Purpose: Architecture-domain class for a confidential employee complaint
 * and the investigation that follows it. The class only holds data and
 * simple checks; the workflow rules (who may do what, which status may
 * follow which) are in {@link ComplaintManager}.
 *
 * <p>Allegations, evidence, statements, findings and decisions are kept
 * apart on purpose: a complaint is an allegation, never a finding. Once
 * submitted, the original text is frozen together with its SHA-256 hash
 * so any later change would be visible; corrections are added as
 * separate statements.</p>
 *
 * @author Hussain Alaskari
 * @version 4.0
 */
public class Complaint implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Complaint categories. */
    public enum Category {
        UNPROFESSIONAL_CONDUCT("Unprofessional Conduct"),
        DISRESPECTFUL_COMMUNICATION("Disrespectful Communication"),
        OFFENSIVE_REMARKS("Offensive Remarks"),
        BULLYING("Workplace Bullying"),
        HARASSMENT("Harassment"),
        DISCRIMINATION("Discrimination"),
        PUBLIC_HUMILIATION("Public Humiliation"),
        RETALIATION("Retaliation"),
        ABUSE_OF_AUTHORITY("Abuse of Authority"),
        WORKPLACE_CONFLICT("Workplace Conflict"),
        EMPLOYMENT_DISPUTE("Employment Dispute"),
        SALARY_DISPUTE("Salary Dispute"),
        POLICY_VIOLATION("Policy Violation"),
        HEALTH_AND_SAFETY("Health and Safety Concern"),
        OTHER("Other Complaint");

        private final String label;

        Category(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** Who the complaint is about. */
    public enum Party {
        COLLEAGUE("Colleague"),
        SUPERVISOR("Supervisor"),
        DEPARTMENT_MANAGER("Department manager"),
        HR_PERSONNEL("HR personnel"),
        MANAGEMENT("Senior management"),
        ADMINISTRATOR("System administrator"),
        OTHER("Other party (customer, contractor...)"),
        NOBODY("No specific person (a situation or policy)");

        private final String label;

        Party(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** Case status. Draft is private to the employee. */
    public enum Status {
        DRAFT("Draft"),
        SUBMITTED("Submitted"),
        AWAITING_ASSESSMENT("Awaiting Initial Assessment"),
        UNDER_REVIEW("Under Review"),
        INVESTIGATOR_ASSIGNED("Investigator Assigned"),
        IN_PROGRESS("Investigation in Progress"),
        AWAITING_RESPONSE("Awaiting Employee Response"),
        AWAITING_WITNESS("Awaiting Witness Statement"),
        PENDING_EVIDENCE("Pending Evidence"),
        INVESTIGATION_COMPLETED("Investigation Completed"),
        PENDING_DECISION("Pending Decision"),
        DECISION_ISSUED("Decision Issued"),
        APPEAL_SUBMITTED("Appeal Submitted"),
        APPEAL_UNDER_REVIEW("Appeal Under Review"),
        RESOLVED("Resolved"),
        CLOSED("Closed"),
        ARCHIVED("Archived");

        private final String label;

        Status(String label) {
            this.label = label;
        }

        /**
         * Name: isOpen
         * Purpose: Tells whether the case still needs work.
         *
         * @return true for submitted cases that are not resolved or closed
         */
        public boolean isOpen() {
            return this != DRAFT && this != RESOLVED && this != CLOSED && this != ARCHIVED;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** How widely the complainant's identity may be shared. */
    public enum Confidentiality {
        STANDARD("Standard - shared with the people handling the case"),
        RESTRICTED("Restricted - identity disclosed only when due process requires it");

        private final String label;

        Confidentiality(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** Case priority. */
    public enum Priority {
        LOW("Low"), NORMAL("Normal"), HIGH("High"), URGENT("Urgent");

        private final String label;

        Priority(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** Result of the investigation. Set only by the investigator. */
    public enum Outcome {
        SUBSTANTIATED("Substantiated"),
        PARTLY_SUBSTANTIATED("Partly substantiated"),
        NOT_SUBSTANTIATED("Not substantiated"),
        INCONCLUSIVE("Inconclusive - not enough evidence");

        private final String label;

        Outcome(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** Kind of statement added to the file. */
    public enum StatementType {
        COMPLAINANT_UPDATE("Additional statement by the complainant"),
        RESPONDENT_RESPONSE("Response of the employee complained against"),
        WITNESS_STATEMENT("Witness statement"),
        INTERVIEW_MINUTES("Interview minutes"),
        APPEAL("Appeal");

        private final String label;

        StatementType(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** A statement recorded on the case. Never edited after it is added. */
    public static class Statement implements Serializable {
        private static final long serialVersionUID = 1L;
        private final StatementType type;
        private final String person;
        private final LocalDate date;
        private final String text;
        private final String recordedBy;
        private final LocalDateTime recordedAt;

        Statement(StatementType type, String person, LocalDate date, String text, String recordedBy) {
            this.type = type;
            this.person = person;
            this.date = date;
            this.text = text;
            this.recordedBy = recordedBy;
            this.recordedAt = HrDates.now();
        }

        public StatementType getType() {
            return type;
        }

        public String getPerson() {
            return person;
        }

        public LocalDate getDate() {
            return date;
        }

        public String getText() {
            return text;
        }

        public String getRecordedBy() {
            return recordedBy;
        }

        public LocalDateTime getRecordedAt() {
            return recordedAt;
        }
    }

    /** Evidence file metadata. The file itself is a read-only copy. */
    public static class Evidence implements Serializable {
        private static final long serialVersionUID = 1L;
        private final String originalName;
        private final String storedPath;
        private final String fileType;
        private final long size;
        private final String sha256;
        private final String description;
        private final String uploadedBy;
        private final LocalDateTime uploadedAt;

        Evidence(String originalName, String storedPath, String fileType, long size, String sha256,
                String description, String uploadedBy) {
            this.originalName = originalName;
            this.storedPath = storedPath;
            this.fileType = fileType;
            this.size = size;
            this.sha256 = sha256;
            this.description = description;
            this.uploadedBy = uploadedBy;
            this.uploadedAt = HrDates.now();
        }

        public String getOriginalName() {
            return originalName;
        }

        public String getStoredPath() {
            return storedPath;
        }

        public String getFileType() {
            return fileType;
        }

        public long getSize() {
            return size;
        }

        public String getSha256() {
            return sha256;
        }

        public String getDescription() {
            return description;
        }

        public String getUploadedBy() {
            return uploadedBy;
        }

        public LocalDateTime getUploadedAt() {
            return uploadedAt;
        }

        @Override
        public String toString() {
            return originalName + " - " + description;
        }
    }

    /** A simple dated entry (history, notes, access log, declarations). */
    public static class Entry implements Serializable {
        private static final long serialVersionUID = 1L;
        private final LocalDateTime time;
        private final String user;
        private final String text;

        Entry(String user, String text) {
            this.time = HrDates.now();
            this.user = user;
            this.text = text;
        }

        public LocalDateTime getTime() {
            return time;
        }

        public String getUser() {
            return user;
        }

        public String getText() {
            return text;
        }

        @Override
        public String toString() {
            return HrDates.format(time) + "  " + user + ": " + text;
        }
    }

    /** A task with a deadline on the investigation plan. */
    public static class Task implements Serializable {
        private static final long serialVersionUID = 1L;
        private final String description;
        private final LocalDate due;
        private final String owner;
        private LocalDateTime doneAt;

        Task(String description, LocalDate due, String owner) {
            this.description = description;
            this.due = due;
            this.owner = owner;
        }

        public String getDescription() {
            return description;
        }

        public LocalDate getDue() {
            return due;
        }

        public String getOwner() {
            return owner;
        }

        public boolean isDone() {
            return doneAt != null;
        }

        void markDone() {
            doneAt = HrDates.now();
        }

        @Override
        public String toString() {
            return (isDone() ? "[done] " : "[open] ") + description + " - due " + HrDates.format(due)
                    + (owner == null || owner.isEmpty() ? "" : " (" + owner + ")");
        }
    }

    // ---- identity --------------------------------------------------------

    private final int id;
    private String reference;
    private final int complainantId;
    private final String createdBy;
    private final LocalDateTime createdAt;

    // ---- the complaint (editable only while a draft) ---------------------

    private Category category;
    private String subject;
    private Party againstType;
    private int respondentId;
    private String respondentName;
    private LocalDate incidentDate;
    private String incidentTime;
    private String location;
    private String description;
    private String previousIncidents;
    private String witnesses;
    private String requestedResolution;
    private Confidentiality confidentiality = Confidentiality.STANDARD;
    private boolean declarationAccepted;
    private String signatureName;
    private LocalDateTime signedAt;

    // ---- case handling ---------------------------------------------------

    private Status status = Status.DRAFT;
    private Priority priority = Priority.NORMAL;
    private LocalDateTime submittedAt;
    private String originalSnapshot;
    private String originalHash;
    private String investigator;
    private LocalDate investigationDue;
    private LocalDate requestedDue;
    private String requestedReason;
    private String findings;
    private String recommendation;
    private Outcome outcome;
    private String investigatedBy;
    private String decision;
    private String decidedBy;
    private LocalDateTime decidedAt;
    private LocalDate appealDeadline;
    private String appealOutcome;
    private boolean respondentInformed;
    private String relatedReferences = "";

    private final ArrayList<Statement> statements = new ArrayList<>();
    private final ArrayList<Evidence> evidence = new ArrayList<>();
    private final ArrayList<Entry> notes = new ArrayList<>();
    private final ArrayList<Entry> history = new ArrayList<>();
    private final ArrayList<Entry> accessLog = new ArrayList<>();
    private final ArrayList<Entry> declarations = new ArrayList<>();
    private final ArrayList<Task> tasks = new ArrayList<>();

    /**
     * Name: Complaint Constructor
     * Purpose: Starts a draft complaint.
     *
     * @param id internal ID
     * @param complainantId the employee making the complaint
     * @param createdBy user name of the person typing it
     */
    Complaint(int id, int complainantId, String createdBy) {
        if (complainantId <= 0) {
            throw new IllegalArgumentException("A complaint must be made by an employee.");
        }
        this.id = id;
        this.complainantId = complainantId;
        this.createdBy = createdBy;
        this.createdAt = HrDates.now();
        this.reference = "DRAFT-" + id;
    }

    /**
     * Name: setDetails
     * Purpose: Fills or changes the complaint while it is a draft.
     */
    void setDetails(Category category, String subject, Party againstType, int respondentId,
            String respondentName, LocalDate incidentDate, String incidentTime, String location,
            String description, String previousIncidents, String witnesses, String requestedResolution,
            Confidentiality confidentiality) {
        if (status != Status.DRAFT) {
            throw new IllegalStateException("A submitted complaint cannot be edited. Add a statement instead.");
        }
        this.category = category;
        this.subject = HrRecords.optional(subject);
        this.againstType = againstType;
        this.respondentId = Math.max(0, respondentId);
        this.respondentName = HrRecords.optional(respondentName);
        this.incidentDate = incidentDate;
        this.incidentTime = HrRecords.optional(incidentTime);
        this.location = HrRecords.optional(location);
        this.description = description == null ? "" : description.replace("\r\n", "\n");
        this.previousIncidents = HrRecords.optional(previousIncidents);
        this.witnesses = HrRecords.optional(witnesses);
        this.requestedResolution = HrRecords.optional(requestedResolution);
        this.confidentiality = confidentiality == null ? Confidentiality.STANDARD : confidentiality;
    }

    void sign(String name) {
        this.signatureName = name;
        this.signedAt = HrDates.now();
        this.declarationAccepted = true;
    }

    void markSubmitted(String reference, String snapshot) {
        this.reference = reference;
        this.originalSnapshot = snapshot;
        this.originalHash = AppFiles.sha256(snapshot.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        this.submittedAt = HrDates.now();
        this.status = Status.SUBMITTED;
    }

    void setStatus(Status status) {
        this.status = status;
    }

    void setPriority(Priority priority) {
        this.priority = priority;
    }

    void requestDue(LocalDate due, String reason) {
        this.requestedDue = due;
        this.requestedReason = reason;
    }

    void setInvestigationDue(LocalDate due) {
        this.investigationDue = due;
    }

    /** @return the new deadline the investigator asked for, or null */
    public LocalDate getRequestedDue() {
        return requestedDue;
    }

    /** @return why more time is needed, or null */
    public String getRequestedReason() {
        return requestedReason;
    }

    void setInvestigator(String investigator, LocalDate due) {
        this.investigator = investigator;
        this.investigationDue = due;
    }

    void setFindings(String findings, Outcome outcome, String recommendation, String by) {
        this.findings = findings;
        this.outcome = outcome;
        this.recommendation = recommendation;
        this.investigatedBy = by;
    }

    void setDecision(String decision, String by, LocalDate appealDeadline) {
        this.decision = decision;
        this.decidedBy = by;
        this.decidedAt = HrDates.now();
        this.appealDeadline = appealDeadline;
    }

    void setAppealOutcome(String appealOutcome) {
        this.appealOutcome = appealOutcome;
    }

    void setRespondentInformed(boolean informed) {
        this.respondentInformed = informed;
    }

    void setRelatedReferences(String refs) {
        this.relatedReferences = HrRecords.optional(refs);
    }

    void addStatement(Statement s) {
        statements.add(s);
    }

    void addEvidence(Evidence e) {
        evidence.add(e);
    }

    void addNote(String user, String text) {
        notes.add(new Entry(user, text));
    }

    void log(String user, String text) {
        history.add(new Entry(user, text));
    }

    void logAccess(String user, String action) {
        accessLog.add(new Entry(user, action));
    }

    void addDeclaration(String user, String text) {
        declarations.add(new Entry(user, text));
    }

    void addTask(Task t) {
        tasks.add(t);
    }

    // ---- getters -----------------------------------------------------------

    public int getId() {
        return id;
    }

    public String getReference() {
        return reference;
    }

    public int getComplainantId() {
        return complainantId;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public Category getCategory() {
        return category;
    }

    public String getSubject() {
        return subject == null ? "" : subject;
    }

    public Party getAgainstType() {
        return againstType;
    }

    public int getRespondentId() {
        return respondentId;
    }

    public String getRespondentName() {
        return respondentName == null ? "" : respondentName;
    }

    public LocalDate getIncidentDate() {
        return incidentDate;
    }

    public String getIncidentTime() {
        return incidentTime == null ? "" : incidentTime;
    }

    public String getLocation() {
        return location == null ? "" : location;
    }

    public String getDescription() {
        return description == null ? "" : description;
    }

    public String getPreviousIncidents() {
        return previousIncidents == null ? "" : previousIncidents;
    }

    public String getWitnesses() {
        return witnesses == null ? "" : witnesses;
    }

    public String getRequestedResolution() {
        return requestedResolution == null ? "" : requestedResolution;
    }

    public Confidentiality getConfidentiality() {
        return confidentiality;
    }

    public boolean isDeclarationAccepted() {
        return declarationAccepted;
    }

    public String getSignatureName() {
        return signatureName;
    }

    public LocalDateTime getSignedAt() {
        return signedAt;
    }

    public Status getStatus() {
        return status;
    }

    public Priority getPriority() {
        return priority;
    }

    public LocalDateTime getSubmittedAt() {
        return submittedAt;
    }

    public String getOriginalSnapshot() {
        return originalSnapshot;
    }

    public String getOriginalHash() {
        return originalHash;
    }

    public String getInvestigator() {
        return investigator;
    }

    public LocalDate getInvestigationDue() {
        return investigationDue;
    }

    public String getFindings() {
        return findings;
    }

    public String getRecommendation() {
        return recommendation;
    }

    public Outcome getOutcome() {
        return outcome;
    }

    public String getInvestigatedBy() {
        return investigatedBy;
    }

    public String getDecision() {
        return decision;
    }

    public String getDecidedBy() {
        return decidedBy;
    }

    public LocalDateTime getDecidedAt() {
        return decidedAt;
    }

    public LocalDate getAppealDeadline() {
        return appealDeadline;
    }

    public String getAppealOutcome() {
        return appealOutcome;
    }

    public boolean isRespondentInformed() {
        return respondentInformed;
    }

    public String getRelatedReferences() {
        return relatedReferences == null ? "" : relatedReferences;
    }

    public List<Statement> getStatements() {
        return Collections.unmodifiableList(statements);
    }

    public List<Evidence> getEvidence() {
        return Collections.unmodifiableList(evidence);
    }

    public List<Entry> getNotes() {
        return Collections.unmodifiableList(notes);
    }

    public List<Entry> getHistory() {
        return Collections.unmodifiableList(history);
    }

    public List<Entry> getAccessLog() {
        return Collections.unmodifiableList(accessLog);
    }

    public List<Entry> getDeclarations() {
        return Collections.unmodifiableList(declarations);
    }

    public List<Task> getTasks() {
        return Collections.unmodifiableList(tasks);
    }

    /**
     * Name: isSensitiveRoute
     * Purpose: Complaints about HR staff, senior management or the system
     * administrator follow the alternative reporting route (see
     * ComplaintManager.mayManage).
     *
     * @return true if the alternative route applies
     */
    public boolean isSensitiveRoute() {
        return againstType == Party.HR_PERSONNEL || againstType == Party.MANAGEMENT
                || againstType == Party.ADMINISTRATOR;
    }

    /**
     * Name: isOverdue
     * Purpose: Tells whether the investigation deadline has passed.
     *
     * @return true if overdue
     */
    public boolean isOverdue() {
        return investigationDue != null && status.isOpen()
                && status.ordinal() < Status.INVESTIGATION_COMPLETED.ordinal()
                && investigationDue.isBefore(HrDates.today());
    }
}
