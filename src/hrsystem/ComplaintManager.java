package hrsystem;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Name: ComplaintManager
 * Purpose: Service class with the business rules of the confidential
 * "Complaints &amp; Employee Relations" module. Every public method checks
 * the signed-in user's rights itself, so the rules hold whichever screen
 * calls them.
 *
 * <p>Access rules:</p>
 * <ul>
 *   <li>The complainant sees their own complaint (without internal notes
 *   or the access log).</li>
 *   <li>Case handlers need MANAGE_COMPLAINTS. Complaints about HR staff or
 *   senior management are handled only by a System Administrator, and
 *   complaints about a System Administrator only by an HR Manager (the
 *   alternative reporting route).</li>
 *   <li>The assigned investigator (INVESTIGATE) sees the case.</li>
 *   <li>Nobody may handle or investigate a complaint they are the subject
 *   of, or that they made (conflict of interest). The person complained
 *   against never sees the complaint through the program; their
 *   response is recorded by the investigator.</li>
 * </ul>
 *
 * Every view, export and change by staff is written to the case's access
 * log and to the audit log.
 *
 * @author Hussain Alaskari
 * @version 4.0
 */
public class ComplaintManager {

    /** Largest evidence file accepted. */
    public static final long MAX_ATTACHMENT_BYTES = 10L * 1024 * 1024;

    /** Accepted evidence types. */
    public static final List<String> ALLOWED_TYPES = Collections.unmodifiableList(
            Arrays.asList("pdf", "docx", "txt", "png", "jpg", "jpeg"));

    /** Days to appeal a decision (company policy, not a statutory period). */
    public static final int APPEAL_DAYS = 7;

    /** Default investigation period (company policy). */
    public static final int DEFAULT_INVESTIGATION_DAYS = 21;

    /** Days a submitted complaint may wait for its first assessment. */
    public static final int ASSESSMENT_DAYS = 3;

    /** Shortest description accepted, so a complaint has enough detail. */
    private static final int MIN_DESCRIPTION = 30;

    private static final Map<Complaint.Status, Set<Complaint.Status>> NEXT = new EnumMap<>(Complaint.Status.class);

    static {
        allow(Complaint.Status.SUBMITTED, Complaint.Status.AWAITING_ASSESSMENT, Complaint.Status.UNDER_REVIEW,
                Complaint.Status.CLOSED);
        allow(Complaint.Status.AWAITING_ASSESSMENT, Complaint.Status.UNDER_REVIEW, Complaint.Status.CLOSED);
        allow(Complaint.Status.UNDER_REVIEW, Complaint.Status.INVESTIGATOR_ASSIGNED, Complaint.Status.RESOLVED,
                Complaint.Status.CLOSED);
        allow(Complaint.Status.INVESTIGATOR_ASSIGNED, Complaint.Status.IN_PROGRESS, Complaint.Status.CLOSED);
        allow(Complaint.Status.IN_PROGRESS, Complaint.Status.AWAITING_RESPONSE, Complaint.Status.AWAITING_WITNESS,
                Complaint.Status.PENDING_EVIDENCE, Complaint.Status.INVESTIGATION_COMPLETED, Complaint.Status.CLOSED);
        allow(Complaint.Status.AWAITING_RESPONSE, Complaint.Status.IN_PROGRESS, Complaint.Status.CLOSED);
        allow(Complaint.Status.AWAITING_WITNESS, Complaint.Status.IN_PROGRESS, Complaint.Status.CLOSED);
        allow(Complaint.Status.PENDING_EVIDENCE, Complaint.Status.IN_PROGRESS, Complaint.Status.CLOSED);
        allow(Complaint.Status.INVESTIGATION_COMPLETED, Complaint.Status.PENDING_DECISION);
        allow(Complaint.Status.PENDING_DECISION, Complaint.Status.DECISION_ISSUED, Complaint.Status.IN_PROGRESS);
        allow(Complaint.Status.DECISION_ISSUED, Complaint.Status.APPEAL_SUBMITTED, Complaint.Status.RESOLVED,
                Complaint.Status.CLOSED);
        allow(Complaint.Status.APPEAL_SUBMITTED, Complaint.Status.APPEAL_UNDER_REVIEW);
        allow(Complaint.Status.APPEAL_UNDER_REVIEW, Complaint.Status.RESOLVED);
        allow(Complaint.Status.RESOLVED, Complaint.Status.CLOSED);
        allow(Complaint.Status.CLOSED, Complaint.Status.ARCHIVED);
    }

    private static void allow(Complaint.Status from, Complaint.Status... to) {
        NEXT.put(from, EnumSet.copyOf(Arrays.asList(to)));
    }

    private final HrSystem system;

    /**
     * Name: ComplaintManager Constructor
     *
     * @param system the HR system
     */
    public ComplaintManager(HrSystem system) {
        this.system = system;
    }

    // =====================================================================
    // Access control
    // =====================================================================

    private UserAccount user() {
        return system.getCurrentUser();
    }

    private String userName() {
        return system.getCurrentUserName();
    }

    private String username() {
        return user() == null ? "system" : user().getUsername();
    }

    /**
     * Name: isComplainant
     * Purpose: Tells whether the signed-in user made the complaint.
     *
     * @param c the complaint
     * @return true for the complainant
     */
    public boolean isComplainant(Complaint c) {
        UserAccount u = user();
        return u != null && u.getEmployeeId() > 0 && u.getEmployeeId() == c.getComplainantId();
    }

    private boolean isRespondent(Complaint c, UserAccount u) {
        return u != null && u.getEmployeeId() > 0 && u.getEmployeeId() == c.getRespondentId();
    }

    /**
     * Name: isInvestigator
     * Purpose: Tells whether the signed-in user is the assigned investigator.
     *
     * @param c the complaint
     * @return true for the investigator
     */
    public boolean isInvestigator(Complaint c) {
        UserAccount u = user();
        return u != null && u.getUsername().equalsIgnoreCase(String.valueOf(c.getInvestigator()))
                && (u.can(UserAccount.Permission.INVESTIGATE) || u.can(UserAccount.Permission.MANAGE_COMPLAINTS))
                && !isRespondent(c, u) && !isComplainant(c);
    }

    /**
     * Name: mayManage
     * Purpose: Tells whether the signed-in user may handle the case
     * (assess, assign, decide), following the alternative route for
     * complaints about HR, management or administrators.
     *
     * @param c the complaint
     * @return true if allowed
     */
    public boolean mayManage(Complaint c) {
        // no one signed in = start-up / maintenance code, as in HrSystem.can()
        return user() == null || mayManage(c, user());
    }

    private boolean mayManage(Complaint c, UserAccount u) {
        if (u == null || !u.can(UserAccount.Permission.MANAGE_COMPLAINTS) || c.getStatus() == Complaint.Status.DRAFT
                || isRespondent(c, u) || (u.getEmployeeId() > 0 && u.getEmployeeId() == c.getComplainantId())) {
            return false;
        }
        if (c.getAgainstType() == Complaint.Party.ADMINISTRATOR) {
            return u.getRole() == HrTypes.Role.HR_MANAGER;
        }
        if (c.getAgainstType() == Complaint.Party.HR_PERSONNEL || c.getAgainstType() == Complaint.Party.MANAGEMENT) {
            return u.getRole() == HrTypes.Role.ADMIN;
        }
        return true;
    }

    /**
     * Name: mayView
     * Purpose: Tells whether the signed-in user may open the complaint.
     *
     * @param c the complaint
     * @return true if allowed
     */
    public boolean mayView(Complaint c) {
        UserAccount admin = system.getPreviewer();
        if (admin != null && !mayManage(c, admin)) {
            // a preview never shows a case the administrator could not open
            return false;
        }
        return isComplainant(c) || mayManage(c) || isInvestigator(c);
    }

    /**
     * Name: isStaffView
     * Purpose: Tells whether the user sees the full case file (internal
     * notes, access log) rather than the complainant's view.
     *
     * @param c the complaint
     * @return true for case handlers and the investigator
     */
    public boolean isStaffView(Complaint c) {
        return mayManage(c) || isInvestigator(c);
    }

    private void deny(Complaint c, String what) {
        system.audit("DENIED", c.getReference(), what);
        throw new SecurityException("You are not allowed to " + what + " for this complaint.");
    }

    private void requireView(Complaint c) {
        if (!mayView(c)) {
            deny(c, "open the case");
        }
    }

    private void requireManage(Complaint c) {
        if (!mayManage(c)) {
            deny(c, "handle the case");
        }
    }

    private void requireInvestigatorOrManager(Complaint c) {
        if (!isInvestigator(c) && !mayManage(c)) {
            deny(c, "work on the investigation");
        }
    }

    private void requireComplainant(Complaint c) {
        if (!isComplainant(c)) {
            deny(c, "act as the complainant");
        }
    }

    /**
     * Name: getVisible
     * Purpose: Returns the complaints the signed-in user may open, newest
     * first. Drafts are visible only to their author.
     *
     * @return list of complaints
     */
    public List<Complaint> getVisible() {
        List<Complaint> out = new ArrayList<>();
        for (Complaint c : system.getComplaintsUnfiltered()) {
            if (mayView(c)) {
                out.add(c);
            }
        }
        Collections.reverse(out);
        return out;
    }

    /**
     * Name: recordAccess
     * Purpose: Writes a view, export or download to the access log.
     *
     * @param c the complaint
     * @param action what was done, e.g. "Viewed case file"
     */
    public void recordAccess(Complaint c, String action) {
        requireView(c);
        c.logAccess(userName() + " (" + username() + ")", action);
        if (!isComplainant(c)) {
            system.audit("ACCESS", c.getReference(), action);
        }
    }

    private void move(Complaint c, Complaint.Status to, String note) {
        Set<Complaint.Status> allowed = NEXT.get(c.getStatus());
        if (allowed == null || !allowed.contains(to)) {
            throw new IllegalStateException("A case that is \"" + c.getStatus() + "\" cannot move to \"" + to + "\".");
        }
        Complaint.Status from = c.getStatus();
        c.setStatus(to);
        c.log(userName(), "Status " + from + " -> " + to + (HrRecords.optional(note).isEmpty() ? "" : ": " + note));
        system.audit("UPDATE", c.getReference(), "Status " + to);
    }

    /**
     * Name: nextStatuses
     * Purpose: Lists the statuses a case may move to next.
     *
     * @param c the complaint
     * @return possible statuses
     */
    public Set<Complaint.Status> nextStatuses(Complaint c) {
        Set<Complaint.Status> s = NEXT.get(c.getStatus());
        return s == null ? EnumSet.noneOf(Complaint.Status.class) : EnumSet.copyOf(s);
    }

    // =====================================================================
    // Complainant actions
    // =====================================================================

    /**
     * Name: createDraft
     * Purpose: Starts a draft. Employees can only complain for themselves;
     * case handlers may type a complaint on behalf of an employee who
     * reported it in person.
     *
     * @param complainantId the complainant
     * @return the new draft
     */
    public Complaint createDraft(int complainantId) {
        UserAccount u = user();
        boolean self = u != null && u.getEmployeeId() == complainantId;
        if (u != null && !self && !u.can(UserAccount.Permission.MANAGE_COMPLAINTS)) {
            throw new SecurityException("You can only submit a complaint for yourself.");
        }
        system.findEmployeeOrThrow(complainantId);
        Complaint c = new Complaint(system.takeComplaintId(), complainantId, username());
        c.log(userName(), self || u == null ? "Draft started" : "Draft started on behalf of the employee");
        system.complaintList().add(c);
        return c;
    }

    private void requireDraftOwner(Complaint c) {
        UserAccount u = user();
        boolean author = u == null || u.getUsername().equalsIgnoreCase(c.getCreatedBy());
        if (c.getStatus() != Complaint.Status.DRAFT || !author) {
            throw new SecurityException("Only the author can change a draft, and only before it is submitted.");
        }
    }

    /**
     * Name: saveDraft
     * Purpose: Saves the draft text. No checks beyond basic sense, so an
     * employee can save unfinished work.
     */
    public void saveDraft(Complaint c, Complaint.Category category, String subject, Complaint.Party against,
            int respondentId, String respondentName, LocalDate incidentDate, String incidentTime, String location,
            String description, String previous, String witnesses, String resolution,
            Complaint.Confidentiality confidentiality) {
        requireDraftOwner(c);
        if (respondentId > 0 && respondentId == c.getComplainantId()) {
            throw new IllegalArgumentException("You cannot make a complaint against yourself.");
        }
        if (respondentId > 0) {
            system.findEmployeeOrThrow(respondentId);
        }
        c.setDetails(category, subject, against, respondentId, respondentName, incidentDate, incidentTime,
                location, description, previous, witnesses, resolution, confidentiality);
    }

    /**
     * Name: submit
     * Purpose: Validates and submits a draft. The typed signature must be
     * the complainant's full name. The submitted text is frozen and
     * hashed; a reference number is given.
     *
     * @param c the draft
     * @param typedSignature the full name typed as a signature
     * @param declaration true if the declaration of accuracy was accepted
     * @return the reference number
     */
    public String submit(Complaint c, String typedSignature, boolean declaration) {
        requireDraftOwner(c);
        List<String> problems = validate(c);
        Employee complainant = system.findEmployeeOrThrow(c.getComplainantId());
        if (!declaration) {
            problems.add("Confirm the declaration that the information is true and accurate.");
        }
        String sig = HrRecords.optional(typedSignature).replaceAll("\\s+", " ");
        if (!sig.equalsIgnoreCase(complainant.getFullName())) {
            problems.add("Type your full name exactly as \"" + complainant.getFullName() + "\" to sign.");
        }
        if (!problems.isEmpty()) {
            throw new IllegalArgumentException(String.join("\n", problems));
        }
        c.sign(sig);
        String ref = system.getCompany().nextNumber(system.getCompany().getComplaintPrefix(), HrDates.today().getYear());
        c.markSubmitted(ref, snapshot(c));
        c.log(userName(), "Complaint submitted and signed electronically (typed signature)");
        system.audit("COMPLAINT_SUBMIT", ref, c.getCategory() + (c.isSensitiveRoute() ? " - alternative route" : ""));
        return ref;
    }

    /**
     * Name: validate
     * Purpose: Lists what is missing before a draft can be submitted.
     *
     * @param c the draft
     * @return problems (empty when ready)
     */
    public List<String> validate(Complaint c) {
        List<String> p = new ArrayList<>();
        if (c.getCategory() == null) {
            p.add("Choose the complaint category.");
        }
        if (c.getSubject().length() < 5) {
            p.add("Enter a short subject (at least 5 characters).");
        }
        if (c.getAgainstType() == null) {
            p.add("Choose who the complaint is about.");
        } else if (c.getAgainstType() != Complaint.Party.NOBODY && c.getRespondentId() <= 0
                && c.getRespondentName().isEmpty()) {
            p.add("Choose or name the person the complaint is about.");
        }
        if (c.getIncidentDate() == null) {
            p.add("Enter the incident date.");
        } else if (c.getIncidentDate().isAfter(HrDates.today())) {
            p.add("The incident date cannot be in the future.");
        }
        if (c.getDescription().trim().length() < MIN_DESCRIPTION) {
            p.add("Describe what happened (at least " + MIN_DESCRIPTION + " characters).");
        }
        return p;
    }

    /**
     * Name: snapshot
     * Purpose: Builds the frozen text of the complaint as submitted.
     *
     * @param c the complaint
     * @return the text
     */
    String snapshot(Complaint c) {
        StringBuilder sb = new StringBuilder();
        Employee e = system.findEmployee(c.getComplainantId());
        sb.append("Complainant: ").append(e == null ? c.getComplainantId() : e.getFullName() + " (" + e.getFormattedId() + ")")
                .append("\nCategory: ").append(c.getCategory())
                .append("\nSubject: ").append(c.getSubject())
                .append("\nAbout: ").append(c.getAgainstType()).append(" - ").append(respondentText(c))
                .append("\nIncident: ").append(HrDates.format(c.getIncidentDate())).append(' ').append(c.getIncidentTime())
                .append(" at ").append(c.getLocation())
                .append("\n\nDescription:\n").append(c.getDescription())
                .append("\n\nPrevious related incidents:\n").append(c.getPreviousIncidents())
                .append("\n\nWitnesses:\n").append(c.getWitnesses())
                .append("\n\nRequested resolution:\n").append(c.getRequestedResolution())
                .append("\n\nConfidentiality: ").append(c.getConfidentiality())
                .append("\nSigned: ").append(c.getSignatureName()).append(" at ").append(HrDates.format(c.getSignedAt()));
        return sb.toString();
    }

    /**
     * Name: respondentText
     * Purpose: Describes the person complained against.
     *
     * @param c the complaint
     * @return name and ID, a typed name, or "-"
     */
    public String respondentText(Complaint c) {
        Employee r = c.getRespondentId() > 0 ? system.findEmployee(c.getRespondentId()) : null;
        if (r != null) {
            return r.getFullName() + " (" + r.getFormattedId() + ")";
        }
        return c.getRespondentName().isEmpty() ? "-" : c.getRespondentName();
    }

    /**
     * Name: complainantText
     * Purpose: Describes the complainant.
     *
     * @param c the complaint
     * @return name and ID
     */
    public String complainantText(Complaint c) {
        Employee e = system.findEmployee(c.getComplainantId());
        return e == null ? "Employee " + c.getComplainantId() : e.getFullName() + " (" + e.getFormattedId() + ")";
    }

    /**
     * Name: deleteDraft
     * Purpose: Deletes an unsubmitted draft (submitted complaints are
     * never deleted, only closed and archived).
     *
     * @param c the draft
     */
    public void deleteDraft(Complaint c) {
        requireDraftOwner(c);
        for (Complaint.Evidence e : c.getEvidence()) {
            File f = new File(AppFiles.base(), e.getStoredPath());
            f.setWritable(true, true);
            if (f.exists() && !f.delete()) {
                f.deleteOnExit();
            }
        }
        system.complaintList().remove(c);
    }

    /**
     * Name: addComplainantStatement
     * Purpose: Adds a further statement or correction from the
     * complainant. The original complaint is not changed.
     *
     * @param c the complaint
     * @param text the statement
     */
    public void addComplainantStatement(Complaint c, String text) {
        requireComplainant(c);
        if (c.getStatus() == Complaint.Status.DRAFT) {
            throw new IllegalStateException("Edit the draft instead; statements are for submitted complaints.");
        }
        if (!c.getStatus().isOpen()) {
            throw new IllegalStateException("This case is " + c.getStatus().toString().toLowerCase(Locale.ROOT)
                    + "; it no longer accepts statements.");
        }
        c.addStatement(new Complaint.Statement(Complaint.StatementType.COMPLAINANT_UPDATE,
                complainantText(c), HrDates.today(), required(text, "Type the statement."), userName()));
        c.log(userName(), "Additional statement added by the complainant");
        system.audit("UPDATE", c.getReference(), "Complainant statement added");
    }

    /**
     * Name: withdraw
     * Purpose: Lets the complainant withdraw a complaint before a
     * decision is issued. The record is kept and closed.
     *
     * @param c the complaint
     * @param reason the reason
     */
    public void withdraw(Complaint c, String reason) {
        requireComplainant(c);
        if (!c.getStatus().isOpen() || c.getStatus().ordinal() >= Complaint.Status.DECISION_ISSUED.ordinal()) {
            throw new IllegalStateException("Only an open complaint without a decision can be withdrawn.");
        }
        Complaint.Status from = c.getStatus();
        c.setStatus(Complaint.Status.CLOSED);
        c.log(userName(), "Withdrawn by the complainant (was " + from + "): " + required(reason, "Give a reason."));
        system.audit("UPDATE", c.getReference(), "Withdrawn by the complainant");
    }

    /**
     * Name: appeal
     * Purpose: The complainant appeals a decision within the appeal period.
     *
     * @param c the complaint
     * @param text grounds of the appeal
     */
    public void appeal(Complaint c, String text) {
        requireComplainant(c);
        if (c.getStatus() != Complaint.Status.DECISION_ISSUED) {
            throw new IllegalStateException("You can appeal only after a decision is issued.");
        }
        if (c.getAppealDeadline() != null && HrDates.today().isAfter(c.getAppealDeadline())) {
            throw new IllegalStateException("The appeal period ended on " + HrDates.format(c.getAppealDeadline()) + ".");
        }
        c.addStatement(new Complaint.Statement(Complaint.StatementType.APPEAL, complainantText(c), HrDates.today(),
                required(text, "Explain the grounds of the appeal."), userName()));
        move(c, Complaint.Status.APPEAL_SUBMITTED, "Appeal lodged by the complainant");
    }

    // =====================================================================
    // Evidence
    // =====================================================================

    /**
     * Name: attach
     * Purpose: Adds an evidence file. The type is checked by extension and
     * by the file's first bytes, the size is limited, and a read-only copy
     * is stored with its SHA-256 hash. Original files are never replaced.
     *
     * @param c the complaint
     * @param file the chosen file
     * @param description what the file shows
     * @return the evidence record
     * @throws IOException if the file cannot be read or copied
     */
    public Complaint.Evidence attach(Complaint c, File file, String description) throws IOException {
        boolean complainant = isComplainant(c);
        if (!complainant && !isInvestigator(c) && !mayManage(c)) {
            deny(c, "add evidence");
        }
        if (complainant && !c.getStatus().isOpen() && c.getStatus() != Complaint.Status.DRAFT) {
            throw new IllegalStateException("This case no longer accepts evidence.");
        }
        String type = checkAttachment(file);
        File folder = AppFiles.folder(AppFiles.ATTACHMENTS, "complaints", "case-" + c.getId());
        File target = AppFiles.unique(folder, (c.getEvidence().size() + 1) + "-" + AppFiles.safeName(file.getName()));
        AppFiles.copyReadOnly(file, target);
        String hash = AppFiles.sha256(target);
        String relative = AppFiles.ATTACHMENTS + "/complaints/case-" + c.getId() + "/" + target.getName();
        Complaint.Evidence e = new Complaint.Evidence(file.getName(), relative, type, target.length(), hash,
                required(description, "Describe what the file shows."), userName());
        c.addEvidence(e);
        c.log(userName(), "Evidence added: " + file.getName() + " (SHA-256 " + hash.substring(0, 12) + "...)");
        if (c.getStatus() != Complaint.Status.DRAFT) {
            system.audit("EVIDENCE_UPLOAD", c.getReference(), file.getName());
        }
        return e;
    }

    /**
     * Name: checkAttachment
     * Purpose: Validates an attachment (type, size, real content).
     *
     * @param file the file
     * @return the lower-case extension
     * @throws IOException if the file cannot be read
     */
    public static String checkAttachment(File file) throws IOException {
        if (file == null || !file.isFile() || !file.canRead()) {
            throw new IllegalArgumentException("The file cannot be read.");
        }
        String name = file.getName();
        int dot = name.lastIndexOf('.');
        String ext = dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
        if (!ALLOWED_TYPES.contains(ext)) {
            throw new IllegalArgumentException("Only PDF, DOCX, TXT, PNG, JPG and JPEG files are accepted.");
        }
        if (file.length() == 0) {
            throw new IllegalArgumentException("The file is empty.");
        }
        if (file.length() > MAX_ATTACHMENT_BYTES) {
            throw new IllegalArgumentException("The file is larger than " + AppFiles.sizeText(MAX_ATTACHMENT_BYTES) + ".");
        }
        byte[] head = new byte[8];
        int n;
        try (InputStream in = new FileInputStream(file)) {
            n = in.read(head);
        }
        if (!matchesType(ext, head, n)) {
            throw new IllegalArgumentException("The file content does not match its ." + ext + " extension.");
        }
        return ext;
    }

    private static boolean matchesType(String ext, byte[] h, int n) {
        switch (ext) {
            case "pdf":
                return n >= 4 && h[0] == '%' && h[1] == 'P' && h[2] == 'D' && h[3] == 'F';
            case "docx":
                return n >= 2 && h[0] == 'P' && h[1] == 'K';
            case "png":
                return n >= 4 && (h[0] & 0xFF) == 0x89 && h[1] == 'P' && h[2] == 'N' && h[3] == 'G';
            case "jpg":
            case "jpeg":
                return n >= 2 && (h[0] & 0xFF) == 0xFF && (h[1] & 0xFF) == 0xD8;
            default:
                // text: refuse obvious binary content
                for (int i = 0; i < n; i++) {
                    if (h[i] == 0) {
                        return false;
                    }
                }
                return true;
        }
    }

    /**
     * Name: verifyEvidence
     * Purpose: Re-computes the hash of an evidence file to show it has
     * not been changed since it was uploaded.
     *
     * @param c the complaint
     * @param e the evidence
     * @return a plain-English result
     */
    public String verifyEvidence(Complaint c, Complaint.Evidence e) {
        requireView(c);
        File f = evidenceFile(e);
        try {
            if (!f.isFile()) {
                return "MISSING: the stored copy of " + e.getOriginalName() + " was not found.";
            }
            String now = AppFiles.sha256(f);
            return now.equals(e.getSha256()) ? "Intact: " + e.getOriginalName() + " matches its SHA-256 hash."
                    : "CHANGED: " + e.getOriginalName() + " no longer matches the hash recorded at upload.";
        } catch (IOException ex) {
            return "The file could not be read: " + ex.getMessage();
        }
    }

    /**
     * Name: evidenceFile
     * Purpose: Returns the stored copy of an evidence file.
     *
     * @param e the evidence
     * @return the file
     */
    public File evidenceFile(Complaint.Evidence e) {
        return new File(AppFiles.base(), e.getStoredPath());
    }

    // =====================================================================
    // Case handling
    // =====================================================================

    /**
     * Name: assess
     * Purpose: First assessment: moves the case on and sets its priority.
     *
     * @param c the complaint
     * @param to AWAITING_ASSESSMENT, UNDER_REVIEW or CLOSED
     * @param priority priority
     * @param note assessment note
     */
    public void assess(Complaint c, Complaint.Status to, Complaint.Priority priority, String note) {
        requireManage(c);
        if (to == Complaint.Status.CLOSED) {
            required(note, "Explain why the complaint is closed without investigation.");
        }
        c.setPriority(priority == null ? Complaint.Priority.NORMAL : priority);
        move(c, to, note);
    }

    /**
     * Name: assignInvestigator
     * Purpose: Assigns (or re-assigns) the investigator. The investigator
     * must be able to investigate, must not be the complainant or the
     * person complained against, and must declare no conflict of interest.
     *
     * @param c the complaint
     * @param investigator the investigator's account
     * @param due investigation deadline
     * @param noConflict declaration that there is no conflict of interest
     */
    public void assignInvestigator(Complaint c, UserAccount investigator, LocalDate due, boolean noConflict) {
        requireManage(c);
        if (investigator == null) {
            throw new IllegalArgumentException("Choose the investigator.");
        }
        if (!investigator.can(UserAccount.Permission.INVESTIGATE)
                && !investigator.can(UserAccount.Permission.MANAGE_COMPLAINTS)) {
            throw new IllegalArgumentException(investigator.getDisplayName() + " cannot investigate complaints.");
        }
        if (investigator.getEmployeeId() > 0 && (investigator.getEmployeeId() == c.getRespondentId()
                || investigator.getEmployeeId() == c.getComplainantId())) {
            throw new IllegalArgumentException("Conflict of interest: " + investigator.getDisplayName()
                    + " is a party to this complaint.");
        }
        if (!noConflict) {
            throw new IllegalArgumentException("Confirm that the investigator has no conflict of interest.");
        }
        if (due == null || due.isBefore(HrDates.today())) {
            throw new IllegalArgumentException("Choose an investigation deadline from today onwards.");
        }
        boolean reassign = c.getInvestigator() != null;
        String old = c.getInvestigator();
        c.setInvestigator(investigator.getUsername(), due);
        c.addDeclaration(userName(), investigator.getDisplayName()
                + " declared to have no personal, family or reporting relationship with the parties.");
        if (c.getStatus() == Complaint.Status.UNDER_REVIEW) {
            move(c, Complaint.Status.INVESTIGATOR_ASSIGNED, "Investigator " + investigator.getDisplayName());
        } else if (!reassign) {
            throw new IllegalStateException("Review the complaint before assigning an investigator.");
        } else {
            c.log(userName(), "Investigator changed from " + old + " to " + investigator.getUsername());
        }
        system.audit("ASSIGN", c.getReference(), "Investigator " + investigator.getUsername()
                + (reassign ? " (re-assigned from " + old + ")" : "") + ", due " + HrDates.format(due));
    }

    /**
     * Name: requestMoreTime
     * Purpose: The investigator asks for a later deadline with a reason.
     * Only a case manager can decide it.
     *
     * @param c the complaint
     * @param due the wanted deadline
     * @param reason why more time is needed
     */
    public void requestMoreTime(Complaint c, LocalDate due, String reason) {
        requireInvestigatorOrManager(c);
        if (c.getInvestigationDue() == null || c.getStatus().compareTo(Complaint.Status.INVESTIGATION_COMPLETED) >= 0) {
            throw new IllegalStateException("This case has no open investigation.");
        }
        if (due == null || !due.isAfter(c.getInvestigationDue()) || due.isBefore(HrDates.today())) {
            throw new IllegalArgumentException("Choose a date after the present deadline.");
        }
        if (HrRecords.optional(reason).length() < 10) {
            throw new IllegalArgumentException("Explain in at least 10 characters why more time is needed.");
        }
        c.requestDue(due, reason.trim());
        c.log(userName(), "More time requested until " + HrDates.format(due) + ": " + reason.trim());
        system.audit("REQUEST", c.getReference(), "More time requested until " + HrDates.format(due));
    }

    /**
     * Name: decideMoreTime
     * Purpose: Approves or refuses the later deadline.
     *
     * @param c the complaint
     * @param approve true to move the deadline
     * @param note explanation
     */
    public void decideMoreTime(Complaint c, boolean approve, String note) {
        requireManage(c);
        if (c.getRequestedDue() == null) {
            throw new IllegalStateException("No extra time was requested.");
        }
        if (isInvestigator(c)) {
            throw new SecurityException("Another case manager must decide your own request.");
        }
        LocalDate due = c.getRequestedDue();
        if (approve) {
            c.setInvestigationDue(due);
        }
        c.requestDue(null, null);
        c.log(userName(), (approve ? "Deadline moved to " : "Deadline not moved to ") + HrDates.format(due)
                + (HrRecords.optional(note).isEmpty() ? "" : ": " + note.trim()));
        system.audit("DECISION", c.getReference(), (approve ? "More time approved until " : "More time refused: ")
                + HrDates.format(due));
    }

    /**
     * Name: setInvestigationStatus
     * Purpose: Moves an investigation between "in progress" and the
     * waiting statuses.
     *
     * @param c the complaint
     * @param to the new status
     * @param note note
     */
    public void setInvestigationStatus(Complaint c, Complaint.Status to, String note) {
        requireInvestigatorOrManager(c);
        EnumSet<Complaint.Status> ok = EnumSet.of(Complaint.Status.IN_PROGRESS, Complaint.Status.AWAITING_RESPONSE,
                Complaint.Status.AWAITING_WITNESS, Complaint.Status.PENDING_EVIDENCE);
        if (!ok.contains(to)) {
            throw new IllegalArgumentException("Choose an investigation status.");
        }
        move(c, to, note);
    }

    /**
     * Name: addStatement
     * Purpose: Records a response, witness statement or interview minutes.
     *
     * @param c the complaint
     * @param type statement type
     * @param person who gave it
     * @param date date given
     * @param text the statement
     */
    public void addStatement(Complaint c, Complaint.StatementType type, String person, LocalDate date, String text) {
        requireInvestigatorOrManager(c);
        if (type == null || type == Complaint.StatementType.COMPLAINANT_UPDATE || type == Complaint.StatementType.APPEAL) {
            throw new IllegalArgumentException("Choose a response, witness statement or interview minutes.");
        }
        if (date == null || date.isAfter(HrDates.today())) {
            throw new IllegalArgumentException("Enter the date the statement was given (not in the future).");
        }
        c.addStatement(new Complaint.Statement(type, required(person, "Enter who gave the statement."), date,
                required(text, "Type the statement."), userName()));
        c.log(userName(), type + " recorded (" + person + ")");
        system.audit("INVESTIGATION", c.getReference(), type.toString());
    }

    /**
     * Name: addNote
     * Purpose: Adds a confidential internal note (never shown to the
     * complainant).
     *
     * @param c the complaint
     * @param text the note
     */
    public void addNote(Complaint c, String text) {
        requireInvestigatorOrManager(c);
        c.addNote(userName(), required(text, "Type the note."));
        system.audit("INVESTIGATION", c.getReference(), "Internal note added");
    }

    /**
     * Name: addTask
     * Purpose: Adds a task with a deadline (interview, request for
     * evidence...).
     */
    public void addTask(Complaint c, String description, LocalDate due, String owner) {
        requireInvestigatorOrManager(c);
        if (due == null) {
            throw new IllegalArgumentException("Enter the deadline.");
        }
        c.addTask(new Complaint.Task(required(description, "Describe the task."), due, HrRecords.optional(owner)));
        c.log(userName(), "Task added: " + description + " (due " + HrDates.format(due) + ")");
    }

    /**
     * Name: completeTask
     * Purpose: Marks a task as done.
     */
    public void completeTask(Complaint c, Complaint.Task t) {
        requireInvestigatorOrManager(c);
        t.markDone();
        c.log(userName(), "Task done: " + t.getDescription());
    }

    /**
     * Name: setRelatedReferences
     * Purpose: Links other complaints or disciplinary cases.
     */
    public void setRelatedReferences(Complaint c, String refs) {
        requireInvestigatorOrManager(c);
        c.setRelatedReferences(refs);
        c.log(userName(), "Related references: " + refs);
    }

    /**
     * Name: informRespondent
     * Purpose: Records that the person complained against was told of the
     * allegations and invited to respond (due process). Only the
     * allegations are disclosed, not the full complaint file.
     *
     * @param c the complaint
     * @param note how and when they were informed
     */
    public void informRespondent(Complaint c, String note) {
        requireInvestigatorOrManager(c);
        if (c.getAgainstType() == Complaint.Party.NOBODY) {
            throw new IllegalStateException("This complaint is not about a specific person.");
        }
        c.setRespondentInformed(true);
        c.log(userName(), "Respondent informed of the allegations and invited to respond: "
                + required(note, "Describe how the employee was informed."));
        system.audit("DISCLOSURE", c.getReference(), "Allegations disclosed to the respondent");
    }

    /**
     * Name: completeInvestigation
     * Purpose: Records the findings. The person complained against must
     * have been given the chance to respond. The outcome is a finding of
     * fact by the investigator; it is not a sanction.
     */
    public void completeInvestigation(Complaint c, String findings, Complaint.Outcome outcome, String recommendation) {
        requireInvestigatorOrManager(c);
        if (c.getStatus() != Complaint.Status.IN_PROGRESS) {
            throw new IllegalStateException("Set the investigation to \"in progress\" first.");
        }
        if (outcome == null) {
            throw new IllegalArgumentException("Choose the outcome of the investigation.");
        }
        if (c.getAgainstType() != Complaint.Party.NOBODY && !c.isRespondentInformed() && !hasResponse(c)) {
            throw new IllegalStateException("The person complained against has not been given the chance to respond. "
                    + "Record their response, or record that they were informed and invited to respond.");
        }
        c.setFindings(required(findings, "Write the findings."), outcome, HrRecords.optional(recommendation), userName());
        move(c, Complaint.Status.INVESTIGATION_COMPLETED, "Outcome: " + outcome);
        move(c, Complaint.Status.PENDING_DECISION, null);
    }

    private boolean hasResponse(Complaint c) {
        for (Complaint.Statement s : c.getStatements()) {
            if (s.getType() == Complaint.StatementType.RESPONDENT_RESPONSE) {
                return true;
            }
        }
        return false;
    }

    /**
     * Name: returnForInvestigation
     * Purpose: Sends a case back to the investigator before a decision.
     */
    public void returnForInvestigation(Complaint c, String reason) {
        requireManage(c);
        move(c, Complaint.Status.IN_PROGRESS, "Returned for further investigation: "
                + required(reason, "Explain what needs more investigation."));
    }

    /**
     * Name: issueDecision
     * Purpose: Issues the decision. For separation of duties the decision
     * maker must not be the investigator. Any disciplinary penalty must
     * then follow the Discipline module (Arts. 75-78).
     */
    public void issueDecision(Complaint c, String decision) {
        requireManage(c);
        if (c.getStatus() != Complaint.Status.PENDING_DECISION) {
            throw new IllegalStateException("A decision can be issued only after the investigation is completed.");
        }
        UserAccount u = user();
        if (u != null && u.getUsername().equalsIgnoreCase(String.valueOf(c.getInvestigator()))) {
            throw new SecurityException("The investigator cannot also issue the decision. Ask another case handler.");
        }
        c.setDecision(required(decision, "Write the decision and its reasons."), userName(),
                HrDates.today().plusDays(APPEAL_DAYS));
        move(c, Complaint.Status.DECISION_ISSUED, "Appeal possible until " + HrDates.format(c.getAppealDeadline()));
    }

    /**
     * Name: reviewAppeal
     * Purpose: Starts the review of an appeal.
     */
    public void reviewAppeal(Complaint c) {
        requireManage(c);
        if (user() != null && user().getUsername().equalsIgnoreCase(String.valueOf(c.getDecidedBy()))
                && system.getUsers().size() > 1) {
            c.log(userName(), "Note: the appeal is reviewed by the person who issued the decision");
        }
        move(c, Complaint.Status.APPEAL_UNDER_REVIEW, null);
    }

    /**
     * Name: decideAppeal
     * Purpose: Decides an appeal and resolves the case.
     */
    public void decideAppeal(Complaint c, String outcome) {
        requireManage(c);
        if (c.getStatus() != Complaint.Status.APPEAL_UNDER_REVIEW) {
            throw new IllegalStateException("Start the appeal review first.");
        }
        c.setAppealOutcome(required(outcome, "Write the appeal decision."));
        move(c, Complaint.Status.RESOLVED, "Appeal decided");
    }

    /**
     * Name: changeStatus
     * Purpose: Resolves, closes or archives a case.
     */
    public void changeStatus(Complaint c, Complaint.Status to, String note) {
        requireManage(c);
        if (to != Complaint.Status.RESOLVED && to != Complaint.Status.CLOSED && to != Complaint.Status.ARCHIVED) {
            throw new IllegalArgumentException("Use the matching action for that status.");
        }
        move(c, to, required(note, "Add a short note."));
    }

    /**
     * Name: startInvestigation
     * Purpose: The investigator starts work.
     */
    public void startInvestigation(Complaint c) {
        requireInvestigatorOrManager(c);
        move(c, Complaint.Status.IN_PROGRESS, null);
    }

    // =====================================================================
    // Investigators, reminders, text and documents
    // =====================================================================

    /**
     * Name: getPossibleInvestigators
     * Purpose: Lists active accounts that may investigate this case.
     *
     * @param c the complaint
     * @return accounts
     */
    public List<UserAccount> getPossibleInvestigators(Complaint c) {
        List<UserAccount> out = new ArrayList<>();
        for (UserAccount u : system.getUsers()) {
            boolean able = u.can(UserAccount.Permission.INVESTIGATE) || u.can(UserAccount.Permission.MANAGE_COMPLAINTS);
            boolean party = u.getEmployeeId() > 0 && (u.getEmployeeId() == c.getRespondentId()
                    || u.getEmployeeId() == c.getComplainantId());
            if (u.isActive() && able && !party && system.getCompany().isRoleEnabled(u.getRole())) {
                out.add(u);
            }
        }
        return out;
    }

    /**
     * Name: getReminders
     * Purpose: Lists overdue or waiting work for the signed-in user. No
     * confidential details are included: only references and dates.
     *
     * @return reminders
     */
    public List<String> getReminders() {
        List<String> out = new ArrayList<>();
        LocalDate today = HrDates.today();
        for (Complaint c : system.getComplaintsUnfiltered()) {
            if (!c.getStatus().isOpen() || !mayView(c) || !(mayManage(c) || isInvestigator(c))) {
                continue;
            }
            if (c.getStatus() == Complaint.Status.SUBMITTED && c.getSubmittedAt() != null
                    && c.getSubmittedAt().toLocalDate().plusDays(ASSESSMENT_DAYS).isBefore(today)) {
                out.add("OVERDUE|" + c.getReference() + " waiting for initial assessment since "
                        + HrDates.format(c.getSubmittedAt().toLocalDate()));
            } else if (c.getStatus() == Complaint.Status.SUBMITTED) {
                out.add("NEW|" + c.getReference() + " submitted - assessment needed");
            }
            if (c.isOverdue()) {
                out.add("OVERDUE|" + c.getReference() + " investigation deadline passed ("
                        + HrDates.format(c.getInvestigationDue()) + ")");
            }
            for (Complaint.Task t : c.getTasks()) {
                if (!t.isDone() && t.getDue().isBefore(today)) {
                    out.add("OVERDUE|" + c.getReference() + " task overdue since " + HrDates.format(t.getDue()));
                }
            }
            if (c.getRequestedDue() != null && mayManage(c) && !isInvestigator(c)) {
                out.add("WAIT|" + c.getReference() + " investigator asks for more time");
            }
            if (c.getStatus() == Complaint.Status.PENDING_DECISION && mayManage(c)) {
                out.add("WAIT|" + c.getReference() + " investigation complete - decision needed");
            }
            if (c.getStatus() == Complaint.Status.APPEAL_SUBMITTED && mayManage(c)) {
                out.add("WAIT|" + c.getReference() + " appeal lodged - review needed");
            }
        }
        return out;
    }

    private static String required(String text, String message) {
        String t = text == null ? "" : text.trim();
        if (t.isEmpty()) {
            throw new IllegalArgumentException(message);
        }
        return t;
    }

    /**
     * Name: caseFileText
     * Purpose: Plain-text case file for the screen and the clipboard.
     * The complainant's view leaves out internal notes, declarations and
     * the access log; witness names are shown only to case staff.
     *
     * @param c the complaint
     * @return the text
     */
    public String caseFileText(Complaint c) {
        requireView(c);
        boolean staff = isStaffView(c);
        StringBuilder sb = new StringBuilder();
        sb.append(c.getReference()).append("  -  ").append(c.getSubject()).append("\n")
                .append("Status: ").append(c.getStatus()).append("    Priority: ").append(c.getPriority()).append("\n");
        if (c.isSensitiveRoute()) {
            sb.append("Route: alternative reporting route (complaint about ").append(c.getAgainstType()).append(")\n");
        }
        sb.append("\n== OVERVIEW ==\nComplainant: ").append(staff && c.getConfidentiality() == Complaint.Confidentiality.RESTRICTED
                && !mayManage(c) ? "(restricted - known to the case handler)" : complainantText(c))
                .append("\nCategory: ").append(c.getCategory())
                .append("\nAbout: ").append(c.getAgainstType()).append(" - ").append(respondentText(c))
                .append("\nIncident: ").append(HrDates.format(c.getIncidentDate())).append(' ').append(c.getIncidentTime())
                .append(c.getLocation().isEmpty() ? "" : " at " + c.getLocation())
                .append("\nSubmitted: ").append(c.getSubmittedAt() == null ? "not yet (draft)" : HrDates.format(c.getSubmittedAt()))
                .append("\nConfidentiality: ").append(c.getConfidentiality());
        if (c.getInvestigator() != null) {
            sb.append("\nInvestigator: ").append(c.getInvestigator()).append(", due ").append(HrDates.format(c.getInvestigationDue()))
                    .append(c.isOverdue() ? "  (OVERDUE)" : "");
        }
        if (!c.getRelatedReferences().isEmpty()) {
            sb.append("\nRelated: ").append(c.getRelatedReferences());
        }
        sb.append("\n\n== ALLEGATIONS (as submitted - not findings) ==\n").append(c.getDescription());
        if (!c.getPreviousIncidents().isEmpty()) {
            sb.append("\n\nPrevious related incidents:\n").append(c.getPreviousIncidents());
        }
        if (!c.getWitnesses().isEmpty()) {
            sb.append("\n\n== WITNESSES ==\n").append(staff || isComplainant(c) ? c.getWitnesses() : "(restricted)");
        }
        if (!c.getRequestedResolution().isEmpty()) {
            sb.append("\n\nRequested resolution:\n").append(c.getRequestedResolution());
        }
        if (c.getOriginalHash() != null) {
            sb.append("\n\nOriginal submission SHA-256: ").append(c.getOriginalHash());
        }
        sb.append("\n\n== EVIDENCE (").append(c.getEvidence().size()).append(") ==");
        for (Complaint.Evidence e : c.getEvidence()) {
            sb.append("\n- ").append(e.getOriginalName()).append(" (").append(e.getFileType().toUpperCase(Locale.ROOT))
                    .append(", ").append(AppFiles.sizeText(e.getSize())).append(") - ").append(e.getDescription())
                    .append("\n  uploaded by ").append(e.getUploadedBy()).append(", ").append(HrDates.format(e.getUploadedAt()))
                    .append("\n  SHA-256 ").append(e.getSha256());
        }
        sb.append("\n\n== STATEMENTS AND RESPONSES (").append(c.getStatements().size()).append(") ==");
        for (Complaint.Statement s : c.getStatements()) {
            if (!staff && s.getType() != Complaint.StatementType.COMPLAINANT_UPDATE
                    && s.getType() != Complaint.StatementType.APPEAL) {
                continue;
            }
            sb.append("\n- ").append(s.getType()).append(" - ").append(s.getPerson()).append(", ")
                    .append(HrDates.format(s.getDate())).append(" (recorded by ").append(s.getRecordedBy()).append(")\n  ")
                    .append(s.getText().replace("\n", "\n  "));
        }
        if (staff) {
            sb.append("\n\n== TASKS AND DEADLINES ==");
            for (Complaint.Task t : c.getTasks()) {
                sb.append("\n- ").append(t);
            }
            sb.append("\n\n== CONFIDENTIAL INTERNAL NOTES ==");
            for (Complaint.Entry n : c.getNotes()) {
                sb.append("\n- ").append(n);
            }
            sb.append("\n\n== CONFLICT-OF-INTEREST DECLARATIONS ==");
            for (Complaint.Entry d : c.getDeclarations()) {
                sb.append("\n- ").append(d);
            }
        }
        if (c.getOutcome() != null) {
            sb.append("\n\n== FINDINGS (investigator: ").append(c.getInvestigatedBy()).append(") ==\nOutcome: ")
                    .append(c.getOutcome()).append("\n").append(c.getFindings());
            if (staff && !HrRecords.optional(c.getRecommendation()).isEmpty()) {
                sb.append("\n\nRecommendation:\n").append(c.getRecommendation());
            }
        }
        if (c.getDecision() != null) {
            sb.append("\n\n== DECISION (").append(c.getDecidedBy()).append(", ").append(HrDates.format(c.getDecidedAt()))
                    .append(") ==\n").append(c.getDecision()).append("\nAppeal possible until ")
                    .append(HrDates.format(c.getAppealDeadline()));
        }
        if (c.getAppealOutcome() != null) {
            sb.append("\n\n== APPEAL DECISION ==\n").append(c.getAppealOutcome());
        }
        sb.append("\n\n== TIMELINE ==");
        for (Complaint.Entry h : c.getHistory()) {
            sb.append("\n- ").append(h);
        }
        if (staff) {
            sb.append("\n\n== ACCESS HISTORY ==");
            for (Complaint.Entry a : c.getAccessLog()) {
                sb.append("\n- ").append(a);
            }
        }
        return sb.toString();
    }

    /**
     * Name: toDocument
     * Purpose: Builds the official complaint form (or the submission
     * receipt) for PDF / Word export.
     *
     * @param c the complaint
     * @param receipt true for the short submission receipt
     * @return the document
     */
    public OfficialDocument toDocument(Complaint c, boolean receipt) {
        requireView(c);
        boolean draft = c.getStatus() == Complaint.Status.DRAFT;
        OfficialDocument d = new OfficialDocument(receipt ? "Complaint Submission Receipt" : "Employee Complaint Form",
                c.getReference());
        d.setTitleAr(receipt ? "إيصال استلام شكوى" : "نموذج شكوى موظف");
        d.setDraft(draft);
        d.setConfidential("CONFIDENTIAL - Employee relations record. Access is restricted to the people handling "
                + "this case. Confidentiality is kept as far as reasonably possible, but due process may require "
                + "the allegations to be shared with the person complained against.");
        Employee e = system.findEmployee(c.getComplainantId());
        Department dept = e == null ? null : system.getDepartmentOf(e);
        if (receipt) {
            d.paragraph("This receipt confirms that the complaint below was received by "
                    + system.getCompany().getName() + ". Keep the reference number to follow its progress in the "
                    + "\"My Complaints\" page.");
            d.field("Reference number", c.getReference())
                    .field("Submitted", HrDates.format(c.getSubmittedAt()))
                    .field("Complainant", complainantText(c))
                    .field("Category", String.valueOf(c.getCategory()))
                    .field("Subject", c.getSubject())
                    .field("Evidence files", String.valueOf(c.getEvidence().size()))
                    .field("Integrity (SHA-256 of the submission)", c.getOriginalHash());
            d.paragraph("Submitting a complaint does not mean anyone is presumed to have done wrong. The complaint "
                    + "will be assessed and, where needed, investigated fairly, and both sides will be heard.");
            d.signatures(new OfficialDocument.Signature("Received for the company", "", "HR / Employee Relations",
                    null, null, false));
            return d;
        }
        int n = 0;
        d.heading((++n) + ". Complainant");
        d.field("Name", e == null ? "-" : e.getFullName())
                .field("Employee ID", e == null ? "-" : e.getFormattedId())
                .field("Department", dept == null ? "-" : dept.getName())
                .field("Job title", e == null ? "-" : HrRecords.optional(e.getProfile().getJobTitle()));
        d.heading((++n) + ". Complaint");
        d.field("Category", String.valueOf(c.getCategory()))
                .field("Subject", c.getSubject())
                .field("About", c.getAgainstType() + " - " + respondentText(c))
                .field("Incident date and time", HrDates.format(c.getIncidentDate()) + " " + c.getIncidentTime())
                .field("Location", c.getLocation())
                .field("Confidentiality preference", String.valueOf(c.getConfidentiality()));
        d.heading((++n) + ". Description of what happened");
        d.paragraph(c.getDescription());
        if (!c.getPreviousIncidents().isEmpty()) {
            d.heading((++n) + ". Previous related incidents");
            d.paragraph(c.getPreviousIncidents());
        }
        d.heading((++n) + ". Witnesses");
        d.paragraph(c.getWitnesses().isEmpty() ? "None named." : c.getWitnesses());
        d.heading((++n) + ". Supporting evidence");
        if (c.getEvidence().isEmpty()) {
            d.paragraph("No files attached.");
        }
        for (Complaint.Evidence ev : c.getEvidence()) {
            d.paragraph("- " + ev.getOriginalName() + " (" + AppFiles.sizeText(ev.getSize()) + "): "
                    + ev.getDescription() + "  [SHA-256 " + ev.getSha256().substring(0, 16) + "...]");
        }
        d.heading((++n) + ". Requested resolution");
        d.paragraph(c.getRequestedResolution().isEmpty() ? "-" : c.getRequestedResolution());
        d.heading((++n) + ". Declaration");
        d.paragraph("I declare that the information in this complaint is true and accurate to the best of my "
                + "knowledge. I understand that a complaint is an allegation and will be investigated fairly.");
        if (!draft) {
            d.field("Submitted", HrDates.format(c.getSubmittedAt()))
                    .field("Integrity (SHA-256 of the submission)", c.getOriginalHash());
        }
        d.signatures(new OfficialDocument.Signature("Employee", e == null ? "" : e.getFullName(),
                        "Electronic acknowledgement (typed name)", c.getSignatureName(), c.getSignedAt(), false),
                new OfficialDocument.Signature("Received by (HR / Employee Relations)", "", "Official acknowledgement",
                        null, null, false));
        return d;
    }

    /**
     * Name: toInvestigationReport
     * Purpose: Builds the investigation report (staff only).
     *
     * @param c the complaint
     * @return the document
     */
    public OfficialDocument toInvestigationReport(Complaint c) {
        if (!isStaffView(c)) {
            deny(c, "print the investigation report");
        }
        OfficialDocument d = new OfficialDocument("Investigation Report", c.getReference() + "/INV");
        d.setTitleAr("تقرير التحقيق");
        d.setConfidential("STRICTLY CONFIDENTIAL - investigation record. Do not copy or share outside the people "
                + "handling this case.");
        d.field("Complaint", c.getReference() + " - " + c.getSubject())
                .field("Status", String.valueOf(c.getStatus()))
                .field("Complainant", complainantText(c))
                .field("About", c.getAgainstType() + " - " + respondentText(c))
                .field("Investigator", String.valueOf(c.getInvestigator()))
                .field("Deadline", HrDates.format(c.getInvestigationDue()));
        d.heading("Allegations");
        d.paragraph(c.getDescription());
        d.heading("Evidence reviewed");
        for (Complaint.Evidence ev : c.getEvidence()) {
            d.paragraph("- " + ev.getOriginalName() + ": " + ev.getDescription() + " (SHA-256 " + ev.getSha256() + ")");
        }
        d.heading("Statements, responses and interviews");
        for (Complaint.Statement s : c.getStatements()) {
            d.paragraph(s.getType() + " - " + s.getPerson() + ", " + HrDates.format(s.getDate()) + ":\n" + s.getText());
        }
        d.heading("Findings");
        d.paragraph(c.getOutcome() == null ? "Investigation not completed yet."
                : "Outcome: " + c.getOutcome() + "\n" + c.getFindings());
        if (!HrRecords.optional(c.getRecommendation()).isEmpty()) {
            d.heading("Recommendation");
            d.paragraph(c.getRecommendation() + "\n(Any disciplinary penalty must follow the procedure of "
                    + "Labour Law No. 36 of 2012, Arts. 75-78, through the Discipline module.)");
        }
        if (c.getDecision() != null) {
            d.heading("Decision");
            d.paragraph(c.getDecision() + "\nIssued by " + c.getDecidedBy() + " on " + HrDates.format(c.getDecidedAt()));
        }
        d.signatures(new OfficialDocument.Signature("Investigator", String.valueOf(c.getInvestigatedBy()), "",
                null, null, false), new OfficialDocument.Signature("Decision maker", HrRecords.optional(c.getDecidedBy()),
                "", null, null, true));
        return d;
    }
}
