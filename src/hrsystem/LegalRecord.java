package hrsystem;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.LinkedHashMap;

/**
 * Name: LegalRecord
 * Purpose: Business-domain parent class of all legal records. A record
 * belongs to one topic and works out its own status and the three texts
 * shown in the table, so the page can treat every kind the same way
 * (inheritance and polymorphism).
 *
 * @author Hussain Alaskari
 * @version 7.0
 */
abstract class LegalRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    /** What has to happen with a record. */
    enum Status {
        OPEN("To do"), OVERDUE("Overdue"), DONE("Complete");

        private final String label;

        Status(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    final int id;
    /** The employee, or 0 if the record is about the company. */
    final int employeeId;
    final String createdBy;
    final LocalDateTime created = HrDates.now();

    LegalRecord(int id, int employeeId, String createdBy) {
        this.id = id;
        this.employeeId = employeeId;
        this.createdBy = createdBy;
    }

    /** @return the topic this record belongs to */
    abstract LegalTopic getTopic();

    /** @return the three texts of the table row */
    abstract String[] getCells();

    /** @return the status at this moment */
    abstract Status getStatus();

    static Status untilDone(boolean done, LocalDateTime deadline) {
        if (done) {
            return Status.DONE;
        }
        return deadline != null && HrDates.now().isAfter(deadline) ? Status.OVERDUE : Status.OPEN;
    }

    static String text(LocalDate date) {
        return date == null ? "-" : HrDates.format(date);
    }

    /** An accident at work (Art. 86). */
    static final class Injury extends LegalRecord {
        private static final long serialVersionUID = 1L;
        static final int REPORT_HOURS = 24;
        static final String[] OFFICES = {"Police station", "Ministry of Labour", "Ministry of Health"};

        final LocalDateTime known;
        final String place;
        final String description;
        final String treatment;
        final boolean death;
        /** Office to the time it was told. */
        final LinkedHashMap<String, LocalDateTime> reported = new LinkedHashMap<>();
        /** Office to the reference number it gave. */
        final LinkedHashMap<String, String> references = new LinkedHashMap<>();

        Injury(int id, int employeeId, String by, LocalDateTime known, String place, String description,
                String treatment, boolean death) {
            super(id, employeeId, by);
            this.known = known;
            this.place = place;
            this.description = description;
            this.treatment = treatment;
            this.death = death;
        }

        LocalDateTime getDeadline() {
            return known.plusHours(REPORT_HOURS);
        }

        boolean wasLate() {
            for (LocalDateTime time : reported.values()) {
                if (time.isAfter(getDeadline())) {
                    return true;
                }
            }
            return false;
        }

        @Override
        LegalTopic getTopic() {
            return LegalTopic.INJURY;
        }

        @Override
        String[] getCells() {
            return new String[] {(death ? "Death: " : "") + description, reported.size() + " of " + OFFICES.length
                    + (wasLate() ? " (late)" : ""), HrDates.format(getDeadline())};
        }

        @Override
        Status getStatus() {
            return untilDone(reported.size() == OFFICES.length, getDeadline());
        }
    }

    /** A medical check. Only fitness for work is kept, not the illness. */
    static final class MedicalCheck extends LegalRecord {
        private static final long serialVersionUID = 1L;
        static final String[] TYPES = {"Before starting work", "Regular check", "After a work injury",
            "Occupational disease"};
        static final String[] RESULTS = {"Fit for work", "Fit with limits", "Not fit for work"};

        final String type;
        final LocalDate date;
        final String clinic;
        final String result;
        final String limits;
        final LocalDate next;
        /** True after a newer check was recorded for the same employee. */
        boolean replaced;

        MedicalCheck(int id, int employeeId, String by, String type, LocalDate date, String clinic, String result,
                String limits, LocalDate next) {
            super(id, employeeId, by);
            this.type = type;
            this.date = date;
            this.clinic = clinic;
            this.result = result;
            this.limits = limits;
            this.next = next;
        }

        @Override
        LegalTopic getTopic() {
            return LegalTopic.MEDICAL;
        }

        @Override
        String[] getCells() {
            return new String[] {type, result, text(next)};
        }

        @Override
        Status getStatus() {
            return untilDone(replaced || next == null || !next.isBefore(HrDates.today()),
                    next == null ? null : next.atTime(LocalTime.MAX));
        }
    }

    /** A request of a person about their own data. */
    static final class PrivacyRequest extends LegalRecord {
        private static final long serialVersionUID = 1L;
        static final String[] TYPES = {"See my data", "Correct my data", "Delete my data", "Stop using my data"};
        /** Company target in working days; the legal limit must be confirmed. */
        static final int TARGET_DAYS = 15;

        final String type;
        final String text;
        final LocalDate answerBefore;
        String answer = "";

        PrivacyRequest(int id, int employeeId, String by, String type, String text, LocalDate answerBefore) {
            super(id, employeeId, by);
            this.type = type;
            this.text = text;
            this.answerBefore = answerBefore;
        }

        @Override
        LegalTopic getTopic() {
            return LegalTopic.PRIVACY;
        }

        @Override
        String[] getCells() {
            return new String[] {type, answer.isEmpty() ? "-" : answer, text(answerBefore)};
        }

        @Override
        Status getStatus() {
            return untilDone(!answer.isEmpty(), answerBefore.atTime(LocalTime.MAX));
        }
    }

    /** Personal data that was lost or seen by the wrong person. */
    static final class Breach extends LegalRecord {
        private static final long serialVersionUID = 1L;
        static final int REPORT_HOURS = 72;

        final LocalDateTime found;
        final String description;
        final int people;
        LocalDateTime reported;
        String outcome = "";

        Breach(int id, String by, LocalDateTime found, String description, int people) {
            super(id, 0, by);
            this.found = found;
            this.description = description;
            this.people = people;
        }

        LocalDateTime getDeadline() {
            return found.plusHours(REPORT_HOURS);
        }

        @Override
        LegalTopic getTopic() {
            return LegalTopic.BREACH;
        }

        @Override
        String[] getCells() {
            return new String[] {description, String.valueOf(people), HrDates.format(getDeadline())};
        }

        @Override
        Status getStatus() {
            return untilDone(reported != null, getDeadline());
        }
    }

    /** A salary that was not paid, or only partly. */
    static final class UnpaidSalary extends LegalRecord {
        private static final long serialVersionUID = 1L;
        static final String[] REASONS = {"Unpaid leave", "Bank account problem", "Absent from work",
            "Employment ended", "Court order", "Other"};

        final YearMonth month;
        final double amount;
        final String reason;
        final String proof;
        LocalDate solved;

        UnpaidSalary(int id, int employeeId, String by, YearMonth month, double amount, String reason, String proof) {
            super(id, employeeId, by);
            this.month = month;
            this.amount = amount;
            this.reason = reason;
            this.proof = proof;
        }

        @Override
        LegalTopic getTopic() {
            return LegalTopic.UNPAID;
        }

        @Override
        String[] getCells() {
            return new String[] {month.toString(), reason, PayScale.formatMonthly(amount)};
        }

        @Override
        Status getStatus() {
            return untilDone(solved != null, null);
        }
    }

    /** Paid breaks of a mother (Art. 35). */
    static final class NursingBreak extends LegalRecord {
        private static final long serialVersionUID = 1L;

        final LocalDate birth;
        final LocalTime first;
        final LocalTime second;

        NursingBreak(int id, int employeeId, String by, LocalDate birth, LocalTime first, LocalTime second) {
            super(id, employeeId, by);
            this.birth = birth;
            this.first = first;
            this.second = second;
        }

        /** @return minutes of each of the two breaks on a day: 60, 30 or 0 */
        int getMinutes(LocalDate day) {
            if (day.isBefore(birth.plusMonths(6))) {
                return 60;
            }
            return day.isBefore(birth.plusYears(1)) ? 30 : 0;
        }

        @Override
        LegalTopic getTopic() {
            return LegalTopic.BREAKS;
        }

        @Override
        String[] getCells() {
            int minutes = getMinutes(HrDates.today());
            return new String[] {minutes == 0 ? "None" : "2 x " + minutes + " minutes, paid", first + ", " + second,
                text(birth.plusYears(1))};
        }

        @Override
        Status getStatus() {
            return getMinutes(HrDates.today()) == 0 ? Status.DONE : Status.OPEN;
        }
    }

    /** Hazards explained and equipment given to an employee. */
    static final class Safety extends LegalRecord {
        private static final long serialVersionUID = 1L;

        final String hazard;
        final String equipment;
        LocalDate trained;

        Safety(int id, int employeeId, String by, String hazard, String equipment, LocalDate trained) {
            super(id, employeeId, by);
            this.hazard = hazard;
            this.equipment = equipment;
            this.trained = trained;
        }

        @Override
        LegalTopic getTopic() {
            return LegalTopic.SAFETY;
        }

        @Override
        String[] getCells() {
            return new String[] {hazard, equipment, text(trained)};
        }

        @Override
        Status getStatus() {
            return untilDone(trained != null, null);
        }
    }

    /** Work rules or a list of penalties sent to the Ministry (Art. 74). */
    static final class WorkRules extends LegalRecord {
        private static final long serialVersionUID = 1L;
        static final String[] ANSWERS = {"Waiting", "Approved", "Objected"};

        final String title;
        final LocalDate sent;
        String answer = ANSWERS[0];
        LocalDate displayed;

        WorkRules(int id, String by, String title, LocalDate sent) {
            super(id, 0, by);
            this.title = title;
            this.sent = sent;
        }

        /** Rules count from approval, or one month after sending without an objection. */
        boolean isInForce(LocalDate day) {
            return answer.equals("Approved") || answer.equals("Waiting") && !day.isBefore(sent.plusMonths(1));
        }

        @Override
        LegalTopic getTopic() {
            return LegalTopic.WORK_RULES;
        }

        @Override
        String[] getCells() {
            boolean silent = answer.equals("Waiting") && isInForce(HrDates.today());
            return new String[] {title, silent ? "No answer for one month: in force" : answer, text(displayed)};
        }

        @Override
        Status getStatus() {
            return untilDone(isInForce(HrDates.today()) && displayed != null, null);
        }
    }

    /** A promise not to compete after leaving (Art. 73). */
    static final class NonCompete extends LegalRecord {
        private static final long serialVersionUID = 1L;
        static final int MAX_MONTHS = 12;

        final LocalDate signed;
        final int months;
        final String work;
        final String place;
        /** Last day of work, set when the employee leaves. */
        LocalDate left;

        NonCompete(int id, int employeeId, String by, LocalDate signed, int months, String work, String place) {
            super(id, employeeId, by);
            this.signed = signed;
            this.months = months;
            this.work = work;
            this.place = place;
        }

        @Override
        LegalTopic getTopic() {
            return LegalTopic.NON_COMPETE;
        }

        @Override
        String[] getCells() {
            return new String[] {work, place, left == null ? months + " months after leaving"
                    : text(left.plusMonths(months))};
        }

        @Override
        Status getStatus() {
            return left != null && left.plusMonths(months).isBefore(HrDates.today()) ? Status.DONE : Status.OPEN;
        }
    }
}
