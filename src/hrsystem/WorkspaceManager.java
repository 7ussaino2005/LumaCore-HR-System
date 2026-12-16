package hrsystem;

import hrsystem.UserAccount.Permission;
import hrsystem.Workspace.Announcement;
import hrsystem.Workspace.Award;
import hrsystem.Workspace.ContactRequest;
import hrsystem.Workspace.Feedback;
import hrsystem.Workspace.Finding;
import hrsystem.Workspace.Joining;
import hrsystem.Workspace.NewsType;
import hrsystem.Workspace.Priority;
import hrsystem.Workspace.Recognition;
import hrsystem.Workspace.StandIn;
import hrsystem.Workspace.State;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Name: WorkspaceManager
 * Purpose: Business-domain class with the rules for announcements,
 * recognition, feedback, profiles, contact requests, stand-ins, policy
 * acceptance, audit findings and joining checklists. Every method checks
 * who is signed in; the screens only show the result.
 *
 * @author Hussain Alaskari
 * @version 6.0
 */
public class WorkspaceManager {

    private final HrSystem system;
    private final Workspace data;

    /**
     * Name: WorkspaceManager Constructor
     * Purpose: Creates the manager.
     *
     * @param system the HR system
     */
    public WorkspaceManager(HrSystem system) {
        this.system = system;
        this.data = system.workspace();
    }

    private UserAccount me() {
        return system.getCurrentUser();
    }

    private UserAccount requireUser() {
        PreviewMode.requireWritable();
        if (me() == null || !me().isActive()) {
            throw new SecurityException("Please sign in first.");
        }
        return me();
    }

    private static String text(String value, String field, int min, int max) {
        String t = HrRecords.optional(value);
        if (t.length() < min) {
            throw new IllegalArgumentException(field + (min <= 1 ? " is required." : " needs at least " + min
                    + " characters."));
        }
        if (t.length() > max) {
            throw new IllegalArgumentException(field + " can have at most " + max + " characters.");
        }
        return t;
    }

    private int myDepartment() {
        Employee e = me() == null ? null : system.findEmployee(me().getEmployeeId());
        Department d = e == null ? null : system.getDepartmentOf(e);
        return d == null ? 0 : d.getDepartmentId();
    }

    // ---- Announcements and events -----------------------------------------

    /**
     * Name: getAnnouncements
     * Purpose: Returns the announcements for the signed-in user, newest
     * first. News for one department is shown to that department and to
     * the people who publish news.
     *
     * @return the announcements
     */
    List<Announcement> getAnnouncements() {
        List<Announcement> list = new ArrayList<>();
        for (Announcement a : data.announcements) {
            if (a.departmentId == 0 || system.can(Permission.PUBLISH_NEWS) || a.departmentId == myDepartment()) {
                list.add(a);
            }
        }
        Collections.reverse(list);
        return list;
    }

    /**
     * Name: publish
     * Purpose: Publishes an announcement or an event.
     */
    Announcement publish(NewsType type, Priority priority, String title, String body, int departmentId,
            LocalDate eventDate, LocalTime eventTime) {
        system.require(Permission.PUBLISH_NEWS);
        if (type.hasDate() && eventDate == null) {
            throw new IllegalArgumentException("Choose the date of the " + type.toString().toLowerCase() + ".");
        }
        if (type.hasDate() && eventDate.isBefore(HrDates.today())) {
            throw new IllegalArgumentException("The date is in the past.");
        }
        if (departmentId != 0 && system.findDepartment(departmentId) == null) {
            throw new IllegalArgumentException("Choose an existing department.");
        }
        Announcement a = new Announcement(data.takeId(), type, priority, text(title, "The title", 3, 90),
                text(body, "The text", 5, 2000), system.getCurrentUserName(), departmentId,
                type.hasDate() ? eventDate : null, type.hasDate() ? eventTime : null);
        data.announcements.add(a);
        system.audit("ANNOUNCE", "NEWS " + a.id, type + ": " + a.title);
        return a;
    }

    void removeAnnouncement(Announcement a) {
        system.require(Permission.PUBLISH_NEWS);
        data.announcements.remove(a);
        system.audit("DELETE", "NEWS " + a.id, "Announcement removed: " + a.title);
    }

    boolean isRead(Announcement a) {
        return me() != null && a.readBy.contains(me().getUsername());
    }

    void markRead(Announcement a) {
        if (me() != null && !PreviewMode.isActive()) {
            a.readBy.add(me().getUsername());
        }
    }

    // ---- Recognition ------------------------------------------------------

    List<Recognition> getRecognitions(int employeeId) {
        List<Recognition> list = new ArrayList<>();
        for (Recognition r : data.recognitions) {
            if (employeeId == 0 || r.employeeId == employeeId) {
                list.add(r);
            }
        }
        Collections.reverse(list);
        return list;
    }

    /**
     * Name: getEmployeeOfMonth
     * Purpose: Returns the Employee of the Month chosen this month.
     *
     * @return the recognition, or null
     */
    Recognition getEmployeeOfMonth() {
        LocalDate today = HrDates.today();
        for (Recognition r : getRecognitions(0)) {
            if (r.award == Award.MONTH && r.date.getYear() == today.getYear() && r.date.getMonth() == today.getMonth()) {
                return r;
            }
        }
        return null;
    }

    /**
     * Name: recognise
     * Purpose: Gives an award or a thank-you message. Everyone may thank a
     * colleague; badges and Employee of the Month need the permission.
     *
     * @param employeeId the colleague
     * @param award the award
     * @param message the reason
     */
    void recognise(int employeeId, Award award, String message) {
        UserAccount user = requireUser();
        Employee e = system.findEmployeeOrThrow(employeeId);
        if (award != Award.THANKS) {
            system.require(Permission.PUBLISH_NEWS);
        }
        if (user.getEmployeeId() == employeeId) {
            throw new IllegalArgumentException("You cannot recognise yourself.");
        }
        if (!e.getStatus().isEmployed()) {
            throw new IllegalArgumentException(e.getFullName() + " no longer works here.");
        }
        if (award == Award.MONTH && getEmployeeOfMonth() != null) {
            throw new IllegalStateException("The Employee of the Month has already been chosen this month.");
        }
        data.recognitions.add(new Recognition(data.takeId(), employeeId, award, text(message, "The message", 5, 300),
                system.getCurrentUserName()));
        system.timeline(e, "Recognition", award + " from " + system.getCurrentUserName());
        system.audit("RECOGNISE", e.getFormattedId(), award.toString());
    }

    // ---- Feedback ---------------------------------------------------------

    List<Feedback> getFeedback() {
        List<Feedback> list = new ArrayList<>();
        for (Feedback f : data.feedback) {
            if (system.can(Permission.PUBLISH_NEWS) || me() != null && f.username.equals(me().getUsername())) {
                list.add(f);
            }
        }
        Collections.reverse(list);
        return list;
    }

    /**
     * Name: senderOf
     * Purpose: Returns the name of the sender, or "Name hidden" when the
     * sender asked for it. The sender always sees their own name.
     *
     * @param f the feedback
     * @return the name to show
     */
    String senderOf(Feedback f) {
        boolean own = me() != null && f.username.equals(me().getUsername());
        if (f.nameHidden && !own) {
            return "Name hidden";
        }
        UserAccount u = system.findUser(f.username);
        return u == null ? f.username : u.getDisplayName();
    }

    Feedback sendFeedback(String type, String subject, String body, boolean hideName) {
        UserAccount user = requireUser();
        Feedback f = new Feedback(data.takeId(), user.getUsername(), type, text(subject, "The subject", 3, 90),
                text(body, "The text", 10, 2000), hideName);
        data.feedback.add(f);
        if (!hideName) {
            system.audit("FEEDBACK", "FEEDBACK " + f.id, type + " sent");
        }
        return f;
    }

    void answerFeedback(Feedback f, State state, String answer) {
        system.require(Permission.PUBLISH_NEWS);
        if (me() != null && f.username.equals(me().getUsername())) {
            throw new SecurityException("Another person must answer your own feedback.");
        }
        f.answer = text(answer, "The answer", 3, 1000);
        f.state = state;
        f.answered = LocalDateTime.now();
        system.audit("FEEDBACK", "FEEDBACK " + f.id, "Answered: " + state);
    }

    // ---- Profiles ---------------------------------------------------------

    /**
     * Name: maySee
     * Purpose: Tells whether the signed-in user may see an optional part
     * of a profile.
     *
     * @param owner the account of the profile
     * @param part the part
     * @return true if allowed
     */
    boolean maySee(UserAccount owner, UserProfile.Part part) {
        if (owner == null) {
            return false;
        }
        if (owner == me()) {
            return true;
        }
        switch (owner.getProfile().getVisibility(part)) {
            case EVERYONE:
                return true;
            case HR:
                return system.can(Permission.MANAGE_RECORDS);
            case ONLY_ME:
            default:
                return false;
        }
    }

    /** Returns the profile that the signed-in user may change: only the own one. */
    UserProfile editProfile() {
        return requireUser().getProfile();
    }

    void profileSaved(String what) {
        requireUser();
        system.audit("PROFILE", "USER " + me().getUsername(), what);
    }

    // ---- Contact requests -------------------------------------------------

    List<ContactRequest> getContactRequests() {
        List<ContactRequest> list = new ArrayList<>();
        for (ContactRequest r : data.contactRequests) {
            boolean own = me() != null && me().getEmployeeId() == r.employeeId;
            if (own || system.can(Permission.MANAGE_RECORDS) && system.isInScope(r.employeeId)) {
                list.add(r);
            }
        }
        Collections.reverse(list);
        return list;
    }

    /**
     * Name: requestContactChange
     * Purpose: Asks HR to change the user's own phone, e-mail or bank
     * account. Nothing changes until HR approves.
     */
    ContactRequest requestContactChange(String phone, String email, String bank, String iban) {
        UserAccount user = requireUser();
        Employee e = system.findEmployeeOrThrow(user.getEmployeeId());
        for (ContactRequest r : data.contactRequests) {
            if (r.employeeId == e.getEmployeeId() && r.state == State.NEW) {
                throw new IllegalStateException("You already have a request that is waiting for HR.");
            }
        }
        String[] problems = {EmployeeProfile.checkPhone(phone), EmployeeProfile.checkEmail(email),
            EmployeeProfile.checkIban(iban)};
        for (String p : problems) {
            if (p != null) {
                throw new IllegalArgumentException(p);
            }
        }
        EmployeeProfile p = e.getProfile();
        if (HrRecords.optional(phone).equals(p.getPhone()) && HrRecords.optional(email).equals(p.getEmail())
                && HrRecords.optional(bank).equals(p.getBankName()) && HrRecords.optional(iban).equals(p.getIban())) {
            throw new IllegalArgumentException("Nothing was changed.");
        }
        ContactRequest r = new ContactRequest(data.takeId(), e.getEmployeeId(), HrRecords.optional(phone),
                HrRecords.optional(email), HrRecords.optional(bank), HrRecords.optional(iban));
        data.contactRequests.add(r);
        system.audit("REQUEST", e.getFormattedId(), "Change of contact or bank details requested");
        return r;
    }

    void decideContactRequest(ContactRequest r, boolean approve, String note) {
        system.require(Permission.MANAGE_RECORDS);
        system.requireScope(r.employeeId);
        if (r.state != State.NEW) {
            throw new IllegalStateException("This request has already been decided.");
        }
        if (me() != null && me().getEmployeeId() == r.employeeId) {
            throw new SecurityException("You cannot decide your own request.");
        }
        if (!approve) {
            text(note, "The reason", 5, 300);
        } else {
            EmployeeProfile p = system.findEmployeeOrThrow(r.employeeId).getProfile();
            new EmployeeRecordsManager(system).updateContact(r.employeeId, r.phone, r.email, r.bank, r.iban,
                    p.getEmergencyName(), p.getEmergencyRelation(), p.getEmergencyPhone());
        }
        r.state = approve ? State.DONE : State.DECLINED;
        r.note = HrRecords.optional(note);
        r.decidedBy = system.getCurrentUserName();
        r.decided = LocalDateTime.now();
        system.audit(approve ? "APPROVE" : "REJECT", "EMP-" + r.employeeId, "Contact or bank details");
    }

    // ---- Stand-in approver ------------------------------------------------

    /**
     * Name: setStandIn
     * Purpose: Lets a department manager name a colleague who approves
     * leave for the department during an absence.
     *
     * @param standIn the colleague's account
     * @param from first day
     * @param to last day
     */
    void setStandIn(UserAccount standIn, LocalDate from, LocalDate to) {
        UserAccount user = requireUser();
        system.require(Permission.APPROVE_LEAVE);
        if (user.getRole() != HrTypes.Role.DEPARTMENT_MANAGER) {
            throw new SecurityException("Only a Department Manager needs a stand-in.");
        }
        Employee other = system.findEmployee(standIn.getEmployeeId());
        if (standIn == user || other == null || !system.isInScope(other.getEmployeeId()) || !standIn.isActive()) {
            throw new IllegalArgumentException("Choose an active colleague of your own department.");
        }
        if (from == null || to == null || to.isBefore(from) || to.isBefore(HrDates.today())) {
            throw new IllegalArgumentException("Choose a valid period.");
        }
        if (to.isAfter(from.plusDays(60))) {
            throw new IllegalArgumentException("A stand-in can be named for at most 60 days.");
        }
        data.standIns.removeIf(s -> s.manager.equals(user.getUsername()));
        data.standIns.add(new StandIn(user.getUsername(), standIn.getUsername(), from, to));
        system.audit(AccountManager.PERMISSIONS, "USER " + standIn.getUsername(), "Stand-in for "
                + user.getDisplayName() + " from " + HrDates.format(from) + " to " + HrDates.format(to));
    }

    void endStandIn() {
        UserAccount user = requireUser();
        if (data.standIns.removeIf(s -> s.manager.equals(user.getUsername()))) {
            system.audit(AccountManager.PERMISSIONS, "USER " + user.getUsername(), "Stand-in ended");
        }
    }

    StandIn getMyStandIn() {
        for (StandIn s : data.standIns) {
            if (me() != null && s.manager.equals(me().getUsername()) && !s.to.isBefore(HrDates.today())) {
                return s;
            }
        }
        return null;
    }

    // ---- Policy acceptance and rule reviews -------------------------------

    boolean hasAcceptedPolicies(UserAccount user) {
        LocalDateTime at = user == null ? null : data.policyAccepted.get(user.getUsername());
        return at != null && (data.policyPublished == null || !at.isBefore(data.policyPublished));
    }

    void acceptPolicies() {
        UserAccount user = requireUser();
        data.policyAccepted.put(user.getUsername(), LocalDateTime.now());
        system.audit("POLICY_ACCEPT", "USER " + user.getUsername(), "Read and accepted the policies");
    }

    LocalDateTime acceptedAt(UserAccount user) {
        return data.policyAccepted.get(user.getUsername());
    }

    /** Asks every user to read the policies again. */
    void publishPolicies(String what) {
        system.require(Permission.MANAGE_POLICIES);
        String text = text(what, "The change", 5, 300);
        data.policyPublished = LocalDateTime.now();
        data.announcements.add(new Announcement(data.takeId(), NewsType.POLICY, Priority.IMPORTANT,
                "Policies changed - please read them", text, system.getCurrentUserName(), 0, null, null));
        system.audit("POLICY_ACCEPT", "POLICY", "New acceptance requested: " + text);
    }

    LocalDate getRuleReview(LegalRule rule) {
        return data.ruleReviews.get(rule.getKey());
    }

    void setRuleReview(LegalRule rule, LocalDate next) {
        system.require(Permission.MANAGE_POLICIES);
        if (next != null && next.isBefore(HrDates.today())) {
            throw new IllegalArgumentException("The review date is in the past.");
        }
        data.ruleReviews.put(rule.getKey(), next);
        system.audit("UPDATE", "RULE " + rule.getKey(), "Next review " + HrDates.format(next));
    }

    /** @return keys of rules whose review date is today or earlier */
    List<String> getDueReviews() {
        List<String> due = new ArrayList<>();
        for (Map.Entry<String, LocalDate> r : data.ruleReviews.entrySet()) {
            if (r.getValue() != null && !r.getValue().isAfter(HrDates.today())) {
                due.add(r.getKey());
            }
        }
        return due;
    }

    // ---- Audit findings ---------------------------------------------------

    List<Finding> getFindings() {
        if (!system.can(Permission.VIEW_AUDIT)) {
            return new ArrayList<>();
        }
        List<Finding> list = new ArrayList<>(data.findings);
        Collections.reverse(list);
        return list;
    }

    void addFinding(String area, String level, String body) {
        requireUser();
        system.require(Permission.VIEW_AUDIT);
        Finding f = new Finding(data.takeId(), system.getCurrentUserName(), area, level,
                text(body, "The finding", 10, 1000));
        data.findings.add(f);
        system.audit("FINDING", "FINDING " + f.id, area + " (" + level + ")");
    }

    /** Answers a finding. The person who wrote it cannot close it. */
    void answerFinding(Finding f, State state, String response) {
        requireUser();
        system.require(Permission.VIEW_AUDIT);
        if (me().getRole() == HrTypes.Role.AUDITOR || f.author.equals(system.getCurrentUserName())) {
            throw new SecurityException("The responsible manager answers a finding, not the auditor who wrote it.");
        }
        f.response = text(response, "The response", 5, 1000);
        f.state = state;
        system.audit("FINDING", "FINDING " + f.id, "Answered: " + state);
    }

    // ---- Joining checklist ------------------------------------------------

    List<Joining> getJoinings() {
        system.require(Permission.MANAGE_RECORDS);
        return new ArrayList<>(data.joinings);
    }

    Joining startJoining(int employeeId) {
        system.require(Permission.MANAGE_RECORDS);
        system.findEmployeeOrThrow(employeeId);
        for (Joining j : data.joinings) {
            if (j.employeeId == employeeId) {
                return j;
            }
        }
        Joining j = new Joining(employeeId);
        data.joinings.add(j);
        system.audit("CREATE", "EMP-" + employeeId, "Joining checklist started");
        return j;
    }

    void setJoiningSteps(Joining j, List<String> done) {
        system.require(Permission.MANAGE_RECORDS);
        for (String step : Joining.STEPS) {
            if (!done.contains(step)) {
                j.done.remove(step);
            } else if (!j.done.containsKey(step)) {
                j.done.put(step, system.getCurrentUserName() + ", " + HrDates.format(HrDates.today()));
            }
        }
        system.audit("UPDATE", "EMP-" + j.employeeId, "Joining checklist " + j.done.size() + " of "
                + Joining.STEPS.length);
    }

    /** Removes the records of a deleted employee. */
    static void purge(Workspace data, int employeeId) {
        data.contactRequests.removeIf(r -> r.employeeId == employeeId);
        data.recognitions.removeIf(r -> r.employeeId == employeeId);
        data.joinings.removeIf(j -> j.employeeId == employeeId);
        LegalManager.purge(data.legal(), employeeId);
    }
}
