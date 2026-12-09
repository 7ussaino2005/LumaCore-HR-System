package hrsystem;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Name: IssuedLetter
 * Purpose: Architecture-domain class recording one letter or certificate
 * issued on the company letterhead (the "letter register"). The issued
 * PDF and Word files are kept read-only and the PDF's SHA-256 hash is
 * stored, so a copy presented later can be checked against the register.
 * Issued letters are never deleted; a wrong letter is revoked with a
 * reason and a new one is issued.
 *
 * @author Hussain Alaskari
 * @version 4.0
 */
public class IssuedLetter implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Kinds of letter the system can prepare. */
    public enum Type {
        SALARY_CERTIFICATE("Salary Certificate", "شهادة راتب", true),
        EMPLOYMENT_CERTIFICATE("Employment Certificate", "شهادة عمل", false),
        EXPERIENCE_CERTIFICATE("Experience Certificate", "شهادة خبرة", false),
        NO_OBJECTION("No Objection Certificate", "شهادة عدم ممانعة", false),
        SALARY_TRANSFER("Salary Transfer Letter", "خطاب تحويل راتب", true);

        private final String label;
        private final String arabic;
        private final boolean showsSalary;

        Type(String label, String arabic, boolean showsSalary) {
            this.label = label;
            this.arabic = arabic;
            this.showsSalary = showsSalary;
        }

        /** @return Arabic title */
        public String getArabic() {
            return arabic;
        }

        /** @return true if the letter states the salary */
        public boolean showsSalary() {
            return showsSalary;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** Language of the letter body. */
    public enum Language {
        ENGLISH("English"), ARABIC("Arabic"), BILINGUAL("English + Arabic");

        private final String label;

        Language(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** Status of an employee's request. */
    public enum RequestStatus {
        PENDING("Pending"), ISSUED("Issued"), REJECTED("Rejected"), CANCELLED("Cancelled");

        private final String label;

        RequestStatus(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** An employee's request for a letter, handled by HR. */
    public static class Request implements Serializable {

        private static final long serialVersionUID = 1L;

        private final int id;
        private final int employeeId;
        private final Type type;
        private final String addressedTo;
        private final String purpose;
        private final Language language;
        private final LocalDateTime requestedAt;
        private final String requestedBy;
        private RequestStatus status = RequestStatus.PENDING;
        private String decidedBy;
        private LocalDateTime decidedAt;
        private String note;
        private String letterReference;

        Request(int id, int employeeId, Type type, String addressedTo, String purpose, Language language,
                String requestedBy) {
            this.id = id;
            this.employeeId = employeeId;
            this.type = type;
            this.addressedTo = addressedTo;
            this.purpose = purpose;
            this.language = language;
            this.requestedBy = requestedBy;
            this.requestedAt = HrDates.now();
        }

        void close(RequestStatus status, String by, String note, String letterReference) {
            this.status = status;
            this.decidedBy = by;
            this.decidedAt = HrDates.now();
            this.note = note;
            this.letterReference = letterReference;
        }

        public int getId() {
            return id;
        }

        public int getEmployeeId() {
            return employeeId;
        }

        public Type getType() {
            return type;
        }

        public String getAddressedTo() {
            return addressedTo;
        }

        public String getPurpose() {
            return purpose;
        }

        public Language getLanguage() {
            return language;
        }

        public LocalDateTime getRequestedAt() {
            return requestedAt;
        }

        public String getRequestedBy() {
            return requestedBy;
        }

        public RequestStatus getStatus() {
            return status;
        }

        public String getDecidedBy() {
            return decidedBy;
        }

        public LocalDateTime getDecidedAt() {
            return decidedAt;
        }

        public String getNote() {
            return note == null ? "" : note;
        }

        public String getLetterReference() {
            return letterReference;
        }
    }

    private final String reference;
    private final Type type;
    private final int employeeId;
    private final String addressedTo;
    private final String purpose;
    private final Language language;
    private final String issuedBy;
    private final LocalDateTime issuedAt;
    private final String pdfPath;
    private final String docxPath;
    private final String sha256;
    private final String summary;
    private boolean revoked;
    private String revokedReason;
    private String revokedBy;

    IssuedLetter(String reference, Type type, int employeeId, String addressedTo, String purpose,
            Language language, String issuedBy, String pdfPath, String docxPath, String sha256, String summary) {
        this.reference = reference;
        this.type = type;
        this.employeeId = employeeId;
        this.addressedTo = addressedTo;
        this.purpose = purpose;
        this.language = language;
        this.issuedBy = issuedBy;
        this.issuedAt = HrDates.now();
        this.pdfPath = pdfPath;
        this.docxPath = docxPath;
        this.sha256 = sha256;
        this.summary = summary;
    }

    void revoke(String reason, String by) {
        this.revoked = true;
        this.revokedReason = reason;
        this.revokedBy = by;
    }

    public String getReference() {
        return reference;
    }

    public Type getType() {
        return type;
    }

    public int getEmployeeId() {
        return employeeId;
    }

    public String getAddressedTo() {
        return addressedTo;
    }

    public String getPurpose() {
        return purpose;
    }

    public Language getLanguage() {
        return language;
    }

    public String getIssuedBy() {
        return issuedBy;
    }

    public LocalDateTime getIssuedAt() {
        return issuedAt;
    }

    public String getPdfPath() {
        return pdfPath;
    }

    public String getDocxPath() {
        return docxPath;
    }

    public String getSha256() {
        return sha256;
    }

    /** @return short description, e.g. the salary stated */
    public String getSummary() {
        return summary == null ? "" : summary;
    }

    public boolean isRevoked() {
        return revoked;
    }

    public String getRevokedReason() {
        return revokedReason == null ? "" : revokedReason;
    }

    public String getRevokedBy() {
        return revokedBy;
    }
}
