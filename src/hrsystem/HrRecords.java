package hrsystem;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Name: HrRecords
 * Purpose: Business-domain container for the small records kept in an
 * employee's file (Art. 68): documents, timeline events, salary changes,
 * HR notes, company assets, training, performance reviews, salary
 * advances, contract amendments and exit-clearance items. Each record
 * validates its data when created.
 *
 * @author Hussain Alaskari
 * @version 3.0
 */
public final class HrRecords {

    /**
     * Name: HrRecords Constructor
     * Purpose: Private constructor - this class only holds nested records.
     */
    private HrRecords() {
    }

    /**
     * Name: require
     * Purpose: Checks that a text value is present.
     *
     * @param value the value
     * @param field the field name used in the message
     * @return the trimmed value
     * @throws NullPointerException if value is null
     * @throws IllegalArgumentException if value is blank
     */
    static String require(String value, String field) {
        if (value == null) {
            throw new NullPointerException(field + " cannot be null.");
        }
        if (value.trim().isEmpty()) {
            throw new IllegalArgumentException(field + " is required.");
        }
        return value.trim();
    }

    /**
     * Name: optional
     * Purpose: Trims an optional text value.
     *
     * @param value the value, may be null
     * @return the trimmed value or ""
     */
    static String optional(String value) {
        return value == null ? "" : value.trim();
    }

    /** An identity or employment document with an expiry date. */
    public static class EmployeeDocument implements Serializable {
        private static final long serialVersionUID = 1L;
        private final HrTypes.DocumentType type;
        private String number;
        private LocalDate issueDate;
        private LocalDate expiryDate;
        private String attachment;
        private String notes;

        /**
         * Name: EmployeeDocument Constructor
         * Purpose: Creates a document record.
         *
         * @param type document type
         * @param number document number
         * @param issueDate issue date or null
         * @param expiryDate expiry date or null (no expiry)
         * @param attachment path of a scanned copy, or empty
         * @param notes notes
         * @throws NullPointerException if type is null
         * @throws IllegalArgumentException if the dates are inconsistent
         */
        public EmployeeDocument(HrTypes.DocumentType type, String number,
                LocalDate issueDate, LocalDate expiryDate, String attachment, String notes) {
            if (type == null) {
                throw new NullPointerException("Document type cannot be null.");
            }
            this.type = type;
            update(number, issueDate, expiryDate, attachment, notes);
        }

        /**
         * Name: update
         * Purpose: Changes the document details.
         *
         * @param number document number
         * @param issueDate issue date or null
         * @param expiryDate expiry date or null
         * @param attachment attachment path or empty
         * @param notes notes
         * @throws IllegalArgumentException if the dates are inconsistent
         */
        public final void update(String number, LocalDate issueDate, LocalDate expiryDate,
                String attachment, String notes) {
            if (issueDate != null && expiryDate != null && expiryDate.isBefore(issueDate)) {
                throw new IllegalArgumentException("Expiry date cannot be before the issue date.");
            }
            if (type == HrTypes.DocumentType.CPR && number != null
                    && !number.trim().isEmpty() && !number.trim().matches("\\d{9}")) {
                throw new IllegalArgumentException("A CPR number must have exactly 9 digits.");
            }
            this.number = optional(number);
            this.issueDate = issueDate;
            this.expiryDate = expiryDate;
            this.attachment = optional(attachment);
            this.notes = optional(notes);
        }

        /** @return the document type */
        public HrTypes.DocumentType getType() {
            return type;
        }

        /** @return the document number */
        public String getNumber() {
            return number;
        }

        /** @return the issue date or null */
        public LocalDate getIssueDate() {
            return issueDate;
        }

        /** @return the expiry date or null */
        public LocalDate getExpiryDate() {
            return expiryDate;
        }

        /** @return the attachment path or "" */
        public String getAttachment() {
            return attachment;
        }

        /** @return the notes */
        public String getNotes() {
            return notes;
        }

        /**
         * Name: daysToExpiry
         * Purpose: Days until the document expires.
         *
         * @return days (negative if expired), or Long.MAX_VALUE if no expiry
         */
        public long daysToExpiry() {
            return expiryDate == null ? Long.MAX_VALUE : HrDates.daysUntil(expiryDate);
        }

        /**
         * Name: isExpired
         * Purpose: Tells whether the document has expired.
         *
         * @return true if the expiry date has passed
         */
        public boolean isExpired() {
            return expiryDate != null && expiryDate.isBefore(HrDates.today());
        }
    }

    /** One entry in an employee's activity timeline. */
    public static class TimelineEvent implements Serializable {
        private static final long serialVersionUID = 1L;
        private final LocalDateTime time;
        private final String category;
        private final String description;
        private final String user;

        /**
         * Name: TimelineEvent Constructor
         * Purpose: Creates a timeline event.
         *
         * @param time when it happened
         * @param category short category, e.g. "Leave"
         * @param description what happened
         * @param user who did it
         * @throws NullPointerException if time is null
         */
        public TimelineEvent(LocalDateTime time, String category, String description,
                String user) {
            if (time == null) {
                throw new NullPointerException("Event time cannot be null.");
            }
            this.time = time;
            this.category = require(category, "Category");
            this.description = require(description, "Description");
            this.user = optional(user);
        }

        /** @return when it happened */
        public LocalDateTime getTime() {
            return time;
        }

        /** @return the category */
        public String getCategory() {
            return category;
        }

        /** @return the description */
        public String getDescription() {
            return description;
        }

        /** @return who did it */
        public String getUser() {
            return user;
        }
    }

    /** A change of salary, allowance or pay level. */
    public static class SalaryChange implements Serializable {
        private static final long serialVersionUID = 1L;
        private final LocalDate effectiveDate;
        private final double oldMonthly;
        private final double newMonthly;
        private final String reason;
        private final String approvedBy;

        /**
         * Name: SalaryChange Constructor
         * Purpose: Creates a salary change record.
         *
         * @param effectiveDate date the change applies
         * @param oldMonthly previous total monthly pay
         * @param newMonthly new total monthly pay
         * @param reason reason, e.g. "Promotion"
         * @param approvedBy approver
         * @throws NullPointerException if the date is null
         */
        public SalaryChange(LocalDate effectiveDate, double oldMonthly, double newMonthly,
                String reason, String approvedBy) {
            if (effectiveDate == null) {
                throw new NullPointerException("Effective date cannot be null.");
            }
            this.effectiveDate = effectiveDate;
            this.oldMonthly = oldMonthly;
            this.newMonthly = newMonthly;
            this.reason = require(reason, "Reason");
            this.approvedBy = optional(approvedBy);
        }

        /** @return the effective date */
        public LocalDate getEffectiveDate() {
            return effectiveDate;
        }

        /** @return the old monthly pay */
        public double getOldMonthly() {
            return oldMonthly;
        }

        /** @return the new monthly pay */
        public double getNewMonthly() {
            return newMonthly;
        }

        /** @return the reason */
        public String getReason() {
            return reason;
        }

        /** @return the approver */
        public String getApprovedBy() {
            return approvedBy;
        }
    }

    /** An internal HR note on an employee (confidential). */
    public static class HrNote implements Serializable {
        private static final long serialVersionUID = 1L;
        private final LocalDateTime time;
        private final String author;
        private final String text;
        private final boolean confidential;

        /**
         * Name: HrNote Constructor
         * Purpose: Creates a note.
         *
         * @param time when written
         * @param author who wrote it
         * @param text the note
         * @param confidential true if visible to HR managers only
         * @throws NullPointerException if time is null
         */
        public HrNote(LocalDateTime time, String author, String text, boolean confidential) {
            if (time == null) {
                throw new NullPointerException("Note time cannot be null.");
            }
            this.time = time;
            this.author = optional(author);
            this.text = require(text, "Note");
            this.confidential = confidential;
        }

        /** @return when written */
        public LocalDateTime getTime() {
            return time;
        }

        /** @return the author */
        public String getAuthor() {
            return author;
        }

        /** @return the text */
        public String getText() {
            return text;
        }

        /** @return true if confidential */
        public boolean isConfidential() {
            return confidential;
        }
    }

    /** A company asset assigned to an employee. */
    public static class AssetAssignment implements Serializable {
        private static final long serialVersionUID = 1L;
        private final String asset;
        private final String serial;
        private final LocalDate assignedDate;
        private LocalDate returnedDate;
        private String condition;

        /**
         * Name: AssetAssignment Constructor
         * Purpose: Records an asset given to an employee.
         *
         * @param asset asset description, e.g. "Laptop"
         * @param serial serial or tag number
         * @param assignedDate date assigned
         * @throws NullPointerException if the date is null
         */
        public AssetAssignment(String asset, String serial, LocalDate assignedDate) {
            if (assignedDate == null) {
                throw new NullPointerException("Assigned date cannot be null.");
            }
            this.asset = require(asset, "Asset");
            this.serial = optional(serial);
            this.assignedDate = assignedDate;
            this.condition = "";
        }

        /**
         * Name: markReturned
         * Purpose: Records the return of the asset.
         *
         * @param date return date
         * @param condition condition on return
         * @throws NullPointerException if date is null
         * @throws IllegalArgumentException if the date is before assignment
         */
        public void markReturned(LocalDate date, String condition) {
            if (date == null) {
                throw new NullPointerException("Return date cannot be null.");
            }
            if (date.isBefore(assignedDate)) {
                throw new IllegalArgumentException("Return date cannot be before the assigned date.");
            }
            this.returnedDate = date;
            this.condition = optional(condition);
        }

        /** @return the asset */
        public String getAsset() {
            return asset;
        }

        /** @return the serial */
        public String getSerial() {
            return serial;
        }

        /** @return the assigned date */
        public LocalDate getAssignedDate() {
            return assignedDate;
        }

        /** @return the return date or null */
        public LocalDate getReturnedDate() {
            return returnedDate;
        }

        /** @return the condition on return */
        public String getCondition() {
            return condition;
        }

        /** @return true if returned */
        public boolean isReturned() {
            return returnedDate != null;
        }
    }

    /** A training course attended by an employee. */
    public static class TrainingRecord implements Serializable {
        private static final long serialVersionUID = 1L;
        private final String course;
        private final String provider;
        private final LocalDate completed;
        private final LocalDate certificateExpiry;

        /**
         * Name: TrainingRecord Constructor
         * Purpose: Creates a training record.
         *
         * @param course course name
         * @param provider provider
         * @param completed completion date
         * @param certificateExpiry certificate expiry or null
         * @throws NullPointerException if completed is null
         */
        public TrainingRecord(String course, String provider, LocalDate completed,
                LocalDate certificateExpiry) {
            if (completed == null) {
                throw new NullPointerException("Completion date cannot be null.");
            }
            this.course = require(course, "Course");
            this.provider = optional(provider);
            this.completed = completed;
            this.certificateExpiry = certificateExpiry;
        }

        /** @return the course */
        public String getCourse() {
            return course;
        }

        /** @return the provider */
        public String getProvider() {
            return provider;
        }

        /** @return the completion date */
        public LocalDate getCompleted() {
            return completed;
        }

        /** @return the certificate expiry or null */
        public LocalDate getCertificateExpiry() {
            return certificateExpiry;
        }
    }

    /** A performance review. */
    public static class PerformanceReview implements Serializable {
        private static final long serialVersionUID = 1L;
        private final LocalDate date;
        private final int rating;
        private final String reviewer;
        private final String comments;

        /**
         * Name: PerformanceReview Constructor
         * Purpose: Creates a performance review.
         *
         * @param date review date
         * @param rating rating from 1 (poor) to 5 (outstanding)
         * @param reviewer reviewer name
         * @param comments comments
         * @throws NullPointerException if date is null
         * @throws IllegalArgumentException if the rating is out of range
         */
        public PerformanceReview(LocalDate date, int rating, String reviewer, String comments) {
            if (date == null) {
                throw new NullPointerException("Review date cannot be null.");
            }
            if (rating < 1 || rating > 5) {
                throw new IllegalArgumentException("Rating must be between 1 and 5.");
            }
            this.date = date;
            this.rating = rating;
            this.reviewer = optional(reviewer);
            this.comments = optional(comments);
        }

        /** @return the date */
        public LocalDate getDate() {
            return date;
        }

        /** @return the rating 1-5 */
        public int getRating() {
            return rating;
        }

        /** @return the reviewer */
        public String getReviewer() {
            return reviewer;
        }

        /** @return the comments */
        public String getComments() {
            return comments;
        }

        /**
         * Name: getRatingText
         * Purpose: Describes the rating in words.
         *
         * @return e.g. "4 - Exceeds expectations"
         */
        public String getRatingText() {
            String[] words = {"", "Unsatisfactory", "Needs improvement", "Meets expectations",
                "Exceeds expectations", "Outstanding"};
            return rating + " - " + words[rating];
        }
    }

    /** A salary advance or loan repaid by monthly deductions (Art. 44). */
    public static class SalaryAdvance implements Serializable {
        private static final long serialVersionUID = 1L;
        private final LocalDate date;
        private final double amount;
        private final double monthlyInstalment;
        private final boolean housingLoan;
        private final boolean writtenConsent;
        private double repaid;

        /**
         * Name: SalaryAdvance Constructor
         * Purpose: Creates an advance. Interest is not allowed (Art. 44(a)).
         *
         * @param date date granted
         * @param amount amount in BHD
         * @param monthlyInstalment monthly deduction in BHD
         * @param housingLoan true for a housing loan (higher limit)
         * @param writtenConsent true if the worker consented in writing
         * @throws NullPointerException if date is null
         * @throws IllegalArgumentException if the amounts are invalid
         */
        public SalaryAdvance(LocalDate date, double amount, double monthlyInstalment,
                boolean housingLoan, boolean writtenConsent) {
            if (date == null) {
                throw new NullPointerException("Advance date cannot be null.");
            }
            if (amount <= 0 || monthlyInstalment <= 0 || monthlyInstalment > amount) {
                throw new IllegalArgumentException(
                        "Enter a positive amount and an instalment no larger than the amount.");
            }
            if (housingLoan && !writtenConsent) {
                throw new IllegalArgumentException(
                        "A housing-loan deduction above 10% needs the worker's written consent (Art. 44(a)).");
            }
            this.date = date;
            this.amount = amount;
            this.monthlyInstalment = monthlyInstalment;
            this.housingLoan = housingLoan;
            this.writtenConsent = writtenConsent;
            this.repaid = 0;
        }

        /** @return date granted */
        public LocalDate getDate() {
            return date;
        }

        /** @return the amount */
        public double getAmount() {
            return amount;
        }

        /** @return the monthly instalment */
        public double getMonthlyInstalment() {
            return monthlyInstalment;
        }

        /** @return true for a housing loan */
        public boolean isHousingLoan() {
            return housingLoan;
        }

        /** @return true if the worker consented in writing */
        public boolean hasWrittenConsent() {
            return writtenConsent;
        }

        /** @return amount repaid so far */
        public double getRepaid() {
            return repaid;
        }

        /** @return outstanding balance */
        public double getOutstanding() {
            return Math.max(0, Math.round((amount - repaid) * 1000.0) / 1000.0);
        }

        /**
         * Name: recordRepayment
         * Purpose: Records a repayment.
         *
         * @param value amount repaid
         */
        public void recordRepayment(double value) {
            repaid = Math.min(amount, repaid + Math.max(0, value));
        }
    }

    /** A change to an employment contract. */
    public static class ContractAmendment implements Serializable {
        private static final long serialVersionUID = 1L;
        private final LocalDate date;
        private final String description;
        private final String by;

        /**
         * Name: ContractAmendment Constructor
         * Purpose: Records a contract amendment.
         *
         * @param date effective date
         * @param description what changed
         * @param by who recorded it
         * @throws NullPointerException if date is null
         */
        public ContractAmendment(LocalDate date, String description, String by) {
            if (date == null) {
                throw new NullPointerException("Amendment date cannot be null.");
            }
            this.date = date;
            this.description = require(description, "Amendment description");
            this.by = optional(by);
        }

        /** @return the date */
        public LocalDate getDate() {
            return date;
        }

        /** @return what changed */
        public String getDescription() {
            return description;
        }

        /** @return who recorded it */
        public String getBy() {
            return by;
        }
    }

    /** One item on the exit clearance checklist. */
    public static class ClearanceItem implements Serializable {
        private static final long serialVersionUID = 1L;
        private final String item;
        private boolean cleared;
        private String clearedBy;
        private LocalDate clearedDate;

        /**
         * Name: ClearanceItem Constructor
         * Purpose: Creates a checklist item.
         *
         * @param item description, e.g. "IT access revoked"
         */
        public ClearanceItem(String item) {
            this.item = require(item, "Clearance item");
            this.clearedBy = "";
        }

        /**
         * Name: setCleared
         * Purpose: Marks the item as cleared or not.
         *
         * @param value true if cleared
         * @param user who cleared it
         */
        public void setCleared(boolean value, String user) {
            this.cleared = value;
            this.clearedBy = value ? optional(user) : "";
            this.clearedDate = value ? HrDates.today() : null;
        }

        /** @return the description */
        public String getItem() {
            return item;
        }

        /** @return true if cleared */
        public boolean isCleared() {
            return cleared;
        }

        /** @return who cleared it */
        public String getClearedBy() {
            return clearedBy;
        }

        /** @return when cleared, or null */
        public LocalDate getClearedDate() {
            return clearedDate;
        }
    }
}
