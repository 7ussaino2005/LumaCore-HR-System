package hrsystem;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;

/**
 * Name: Workspace
 * Purpose: Architecture-domain container for the data added in version 6:
 * announcements and events, recognition, feedback, requests to change
 * contact details, stand-in approvers, policy acceptance, audit findings
 * and joining checklists. Data saved by an older version has no Workspace;
 * HrSystem then creates an empty one and changes nothing else.
 *
 * @author Hussain Alaskari
 * @version 6.0
 */
final class Workspace implements Serializable {

    private static final long serialVersionUID = 1L;

    final ArrayList<Announcement> announcements = new ArrayList<>();
    final ArrayList<Recognition> recognitions = new ArrayList<>();
    final ArrayList<Feedback> feedback = new ArrayList<>();
    final ArrayList<ContactRequest> contactRequests = new ArrayList<>();
    final ArrayList<StandIn> standIns = new ArrayList<>();
    final ArrayList<Finding> findings = new ArrayList<>();
    final ArrayList<Joining> joinings = new ArrayList<>();

    /** Username to the time the policy handbook was accepted. */
    final LinkedHashMap<String, LocalDateTime> policyAccepted = new LinkedHashMap<>();

    /** Time the users were last asked to read the policies. */
    LocalDateTime policyPublished;

    /** Legal rule key to the date of its next review. */
    final LinkedHashMap<String, LocalDate> ruleReviews = new LinkedHashMap<>();

    /** True after the sample pictures and biographies were added once. */
    boolean sampleProfiles;

    /** Legal records (version 7), or null in older data. */
    private LegalData legal;

    /** Language of the sign-in screen: "ar", or null for English. */
    String language;

    LegalData legal() {
        if (legal == null) {
            legal = new LegalData();
        }
        return legal;
    }

    private int nextId = 1;

    int takeId() {
        return nextId++;
    }

    /** Kind of announcement; the last three have a date in the calendar. */
    enum NewsType {
        NEWS("Company news"), POLICY("Policy update"), HOLIDAY("Holiday notice"), NOTICE("Important notice"),
        EVENT("Company event"), MEETING("Meeting"), TRAINING("Training session");

        private final String label;

        NewsType(String label) {
            this.label = label;
        }

        boolean hasDate() {
            return this == EVENT || this == MEETING || this == TRAINING;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** How important an announcement is. */
    enum Priority {
        NORMAL("Normal"), IMPORTANT("Important"), URGENT("Urgent");

        private final String label;

        Priority(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** News or an event published to the company or one department. */
    static final class Announcement implements Serializable {
        private static final long serialVersionUID = 1L;
        final int id;
        final NewsType type;
        final Priority priority;
        final String title;
        final String text;
        final String author;
        final LocalDateTime published = LocalDateTime.now();
        /** Department, or 0 for everyone. */
        final int departmentId;
        final LocalDate eventDate;
        final LocalTime eventTime;
        final LinkedHashSet<String> readBy = new LinkedHashSet<>();

        Announcement(int id, NewsType type, Priority priority, String title, String text, String author,
                int departmentId, LocalDate eventDate, LocalTime eventTime) {
            this.id = id;
            this.type = type;
            this.priority = priority;
            this.title = title;
            this.text = text;
            this.author = author;
            this.departmentId = departmentId;
            this.eventDate = eventDate;
            this.eventTime = eventTime;
        }
    }

    /** Kind of recognition. */
    enum Award {
        MONTH("Employee of the Month"), TEAMWORK("Teamwork badge"), QUALITY("Quality badge"),
        INNOVATION("Innovation badge"), SAFETY("Safety badge"), THANKS("Thank-you message");

        private final String label;

        Award(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** Praise for one employee. */
    static final class Recognition implements Serializable {
        private static final long serialVersionUID = 1L;
        final int id;
        final int employeeId;
        final Award award;
        final String message;
        final String from;
        final LocalDate date = LocalDate.now();

        Recognition(int id, int employeeId, Award award, String message, String from) {
            this.id = id;
            this.employeeId = employeeId;
            this.award = award;
            this.message = message;
            this.from = from;
        }
    }

    /** Progress of feedback and requests. */
    enum State {
        NEW("New"), IN_REVIEW("In review"), PLANNED("Planned"), DONE("Done"), DECLINED("Declined");

        private final String label;

        State(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** A suggestion or idea from a user. */
    static final class Feedback implements Serializable {
        private static final long serialVersionUID = 1L;
        final int id;
        final String username;
        final String type;
        final String subject;
        final String text;
        /** True if the name is hidden from the people who answer. */
        final boolean nameHidden;
        final LocalDateTime sent = LocalDateTime.now();
        State state = State.NEW;
        String answer = "";
        LocalDateTime answered;

        Feedback(int id, String username, String type, String subject, String text, boolean nameHidden) {
            this.id = id;
            this.username = username;
            this.type = type;
            this.subject = subject;
            this.text = text;
            this.nameHidden = nameHidden;
        }
    }

    /** Phone, e-mail or bank change waiting for HR. */
    static final class ContactRequest implements Serializable {
        private static final long serialVersionUID = 1L;
        final int id;
        final int employeeId;
        final String phone;
        final String email;
        final String bank;
        final String iban;
        final LocalDateTime sent = LocalDateTime.now();
        State state = State.NEW;
        String note = "";
        String decidedBy = "";
        LocalDateTime decided;

        ContactRequest(int id, int employeeId, String phone, String email, String bank, String iban) {
            this.id = id;
            this.employeeId = employeeId;
            this.phone = phone;
            this.email = email;
            this.bank = bank;
            this.iban = iban;
        }
    }

    /** A person who approves leave while the manager is away. */
    static final class StandIn implements Serializable {
        private static final long serialVersionUID = 1L;
        final String manager;
        final String standIn;
        final LocalDate from;
        final LocalDate to;

        StandIn(String manager, String standIn, LocalDate from, LocalDate to) {
            this.manager = manager;
            this.standIn = standIn;
            this.from = from;
            this.to = to;
        }

        boolean isActive(LocalDate day) {
            return !day.isBefore(from) && !day.isAfter(to);
        }
    }

    /** A problem noted by an auditor; HR data is not changed. */
    static final class Finding implements Serializable {
        private static final long serialVersionUID = 1L;
        final int id;
        final String author;
        final String area;
        final String level;
        final String text;
        final LocalDate date = LocalDate.now();
        State state = State.NEW;
        String response = "";

        Finding(int id, String author, String area, String level, String text) {
            this.id = id;
            this.author = author;
            this.area = area;
            this.level = level;
            this.text = text;
        }
    }

    /** Steps for a person who joins the company. */
    static final class Joining implements Serializable {
        private static final long serialVersionUID = 1L;
        /** Steps every new employee needs. */
        static final String[] STEPS = {"Contract signed", "CPR and passport copied", "Bank account (IBAN) recorded",
            "User account created", "Work equipment issued", "Safety introduction", "Meeting with the manager",
            "Policies read and accepted"};
        final int employeeId;
        final LocalDate started = LocalDate.now();
        /** Step to the person and date that completed it. */
        final LinkedHashMap<String, String> done = new LinkedHashMap<>();

        Joining(int employeeId) {
            this.employeeId = employeeId;
        }

        boolean isComplete() {
            return done.size() >= STEPS.length;
        }
    }
}
