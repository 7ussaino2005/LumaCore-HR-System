package hrsystem;

/**
 * Name: HrTypes
 * Purpose: Business-domain container for the fixed lists (enumerations)
 * used by the HR modules: nationality, employment status, contract
 * types, leave types, attendance, discipline, offboarding, documents,
 * user roles and legal-rule categories. Each value has a readable label
 * for the user interface. Article references point to Bahrain Labour
 * Law No. 36 of 2012 for the Private Sector.
 *
 * @author Hussain Alaskari
 * @version 3.0
 */
public final class HrTypes {

    /**
     * Name: HrTypes Constructor
     * Purpose: Private constructor - this class only holds enumerations.
     */
    private HrTypes() {
    }

    /** Nationality group, which decides social insurance and EOSB rules. */
    public enum Nationality {
        /** Bahraini citizen (covered by SIO pension and unemployment). */
        BAHRAINI("Bahraini"),
        /** Citizen of another GCC state. */
        GCC("GCC National"),
        /** Expatriate worker (LMRA work permit required). */
        EXPATRIATE("Expatriate");

        private final String label;

        Nationality(String label) {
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

    /** Employment status of an employee. */
    public enum EmploymentStatus {
        /** Working normally. */
        ACTIVE("Active"),
        /** Within the probation period (Art. 21). */
        PROBATION("Probation"),
        /** Currently on approved leave. */
        ON_LEAVE("On Leave"),
        /** Temporarily suspended (Art. 75 or Art. 80). */
        SUSPENDED("Suspended"),
        /** Serving a notice period (Art. 99). */
        NOTICE_PERIOD("Notice Period"),
        /** Employment has ended. */
        TERMINATED("Separated"),
        /** Record archived after separation (Art. 68 retention). */
        ARCHIVED("Archived");

        private final String label;

        EmploymentStatus(String label) {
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

        /**
         * Name: isEmployed
         * Purpose: Tells whether the person is still employed.
         *
         * @return true unless separated or archived
         */
        public boolean isEmployed() {
            return this != TERMINATED && this != ARCHIVED;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** Type of employment contract (Arts. 96 - 98). */
    public enum ContractType {
        /** Contract without an end date. */
        INDEFINITE("Indefinite term"),
        /** Contract that ends on a set date (Art. 96). */
        FIXED_TERM("Fixed term"),
        /** Contract for completing a specific task (Art. 97). */
        SPECIFIC_TASK("Specific task");

        private final String label;

        ContractType(String label) {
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

    /** Types of leave recognised by the system. */
    public enum LeaveType {
        /** Annual leave, Art. 58-59. */
        ANNUAL("Annual Leave", "Art. 58", true),
        /** Casual / emergency leave, deducted from annual leave, Art. 59(b). */
        EMERGENCY("Emergency (Casual) Leave", "Art. 59(b)", true),
        /** Sick leave in paid / half-paid / unpaid tiers, Art. 65. */
        SICK("Sick Leave", "Art. 65", true),
        /** Paid maternity leave, Art. 32(a). */
        MATERNITY("Maternity Leave", "Art. 32(a)", true),
        /** Additional unpaid maternity leave, Art. 32(a). */
        MATERNITY_UNPAID("Maternity Leave (Unpaid)", "Art. 32(a)", false),
        /** Unpaid leave to care for a child under six, Art. 34. */
        CHILD_CARE("Child Care Leave (Unpaid)", "Art. 34", false),
        /** Paid leave on the birth of a child, Art. 63(b). */
        PATERNITY("Paternity Leave", "Art. 63(b)", true),
        /** Paid marriage leave, once, Art. 63(a)(1). */
        MARRIAGE("Marriage Leave", "Art. 63(a)(1)", true),
        /** Paid bereavement leave, Art. 63(a)(2)-(3). */
        BEREAVEMENT("Bereavement Leave", "Art. 63(a)", true),
        /** Iddah leave for a widowed Muslim female worker, Art. 63(c). */
        IDDAH("Iddah Leave", "Art. 63(c)", true),
        /** Hajj leave, once after five years, Art. 67. */
        HAJJ("Hajj Leave", "Art. 67", true),
        /** Unpaid leave granted at the employer's discretion. */
        UNPAID("Unpaid Leave", "Company policy", false);

        private final String label;
        private final String article;
        private final boolean paid;

        LeaveType(String label, String article, boolean paid) {
            this.label = label;
            this.article = article;
            this.paid = paid;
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

        /**
         * Name: getArticle
         * Purpose: Returns the legal reference for this leave type.
         *
         * @return article reference
         */
        public String getArticle() {
            return article;
        }

        /**
         * Name: isPaid
         * Purpose: Tells whether the leave is normally paid.
         *
         * @return true if paid
         */
        public boolean isPaid() {
            return paid;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** Approval status of a leave request or other request. */
    public enum ApprovalStatus {
        /** Waiting for a decision. */
        PENDING("Pending"),
        /** Approved. */
        APPROVED("Approved"),
        /** Rejected. */
        REJECTED("Rejected"),
        /** Withdrawn by the requester or HR. */
        CANCELLED("Cancelled");

        private final String label;

        ApprovalStatus(String label) {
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

    /** Daily attendance status. */
    public enum AttendanceStatus {
        /** Attended work. */
        PRESENT("Present"),
        /** Absent without approved leave. */
        ABSENT("Absent"),
        /** Absent with a documented excuse that is not leave. */
        EXCUSED("Excused Absence"),
        /** Worked on the weekly rest day (Art. 57(b)). */
        REST_DAY_WORK("Worked Rest Day"),
        /** Worked on a public holiday (Art. 64). */
        HOLIDAY_WORK("Worked Public Holiday");

        private final String label;

        AttendanceStatus(String label) {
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

    /** Disciplinary penalties permitted by Art. 75. */
    public enum PenaltyType {
        /** Art. 75(1). */
        VERBAL_WARNING("Verbal Warning", "Art. 75(1)"),
        /** Art. 75(2). */
        WRITTEN_WARNING("Written Warning", "Art. 75(2)"),
        /** A final written warning (internal escalation of Art. 75(2)). */
        FINAL_WARNING("Final Written Warning", "Art. 75(2)"),
        /** Art. 75(3) - only where an increment scheme exists. */
        DEFER_INCREMENT("Defer Annual Increment", "Art. 75(3)"),
        /** Art. 75(4) and Art. 78(5). */
        SUSPENSION("Suspension with Pay Deduction", "Art. 75(4)"),
        /** Art. 75(5). */
        DEFER_PROMOTION("Defer Promotion", "Art. 75(5)"),
        /** Art. 75(6) - dismissal only in accordance with the Law. */
        DISMISSAL("Dismissal", "Art. 75(6), 107");

        private final String label;
        private final String article;

        PenaltyType(String label, String article) {
            this.label = label;
            this.article = article;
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

        /**
         * Name: getArticle
         * Purpose: Returns the legal reference.
         *
         * @return article reference
         */
        public String getArticle() {
            return article;
        }

        /**
         * Name: isMinor
         * Purpose: Minor penalties may be investigated orally (Art. 76(a))
         * and are lifted after six months (Art. 77(a)).
         *
         * @return true for verbal and written warnings
         */
        public boolean isMinor() {
            return this == VERBAL_WARNING || this == WRITTEN_WARNING
                    || this == FINAL_WARNING;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** Stage of a disciplinary case. */
    public enum CaseStatus {
        /** Allegation recorded, employee not yet notified. */
        OPEN("Open"),
        /** Employee notified in writing and investigation under way. */
        INVESTIGATION("Under Investigation"),
        /** Decision issued. */
        DECIDED("Decision Issued"),
        /** Employee filed a grievance (Art. 76(d)). */
        GRIEVANCE("Grievance Filed"),
        /** Closed with no penalty. */
        CLOSED_NO_ACTION("Closed - No Action"),
        /** Penalty lifted after the Art. 77 period. */
        LIFTED("Penalty Lifted");

        private final String label;

        CaseStatus(String label) {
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

        /**
         * Name: isActive
         * Purpose: Tells whether the case still needs action.
         *
         * @return true while open, under investigation or in grievance
         */
        public boolean isActive() {
            return this == OPEN || this == INVESTIGATION || this == GRIEVANCE;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** How employment ends. */
    public enum SeparationType {
        /** Employee resigns with notice (Art. 99). */
        RESIGNATION("Resignation"),
        /** Employer ends an indefinite contract with notice (Art. 99). */
        TERMINATION_WITH_NOTICE("Termination with Notice"),
        /** Summary dismissal on an Art. 107 ground. */
        SUMMARY_DISMISSAL("Dismissal without Notice (Art. 107)"),
        /** Termination during probation (Art. 21(b)). */
        PROBATION_TERMINATION("Termination during Probation"),
        /** Fixed-term contract reaches its end date (Art. 96). */
        CONTRACT_EXPIRY("Contract Expiry"),
        /** Worker reached the age of 60 (Art. 115). */
        RETIREMENT("Retirement (Age 60)"),
        /** Death of the worker (Art. 113). */
        DEATH("Death of Worker"),
        /** Termination without a legitimate reason (Art. 111). */
        UNJUSTIFIED_TERMINATION("Termination without Valid Reason"),
        /** The company closes, shrinks or changes its production system (Art. 110). */
        CLOSURE("Closure or Downsizing (Art. 110)");

        private final String label;

        SeparationType(String label) {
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

    /** Employee document types tracked for expiry. */
    public enum DocumentType {
        /** Bahrain Central Population Register card. */
        CPR("CPR Card"),
        /** Passport. */
        PASSPORT("Passport"),
        /** LMRA work permit. */
        WORK_PERMIT("Work Permit"),
        /** Residence permit. */
        RESIDENCE_PERMIT("Residence Permit"),
        /** Signed employment contract. */
        CONTRACT("Employment Contract"),
        /** Professional licence. */
        LICENCE("Professional Licence"),
        /** Medical fitness certificate. */
        MEDICAL("Medical Certificate"),
        /** Any other document. */
        OTHER("Other Document");

        private final String label;

        DocumentType(String label) {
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

    /** User roles for access control. */
    public enum Role {
        /** Full access including users, settings and audit log. */
        ADMIN("System Administrator"),
        /** All HR functions including approvals and salaries. */
        HR_MANAGER("HR Manager"),
        /** Day-to-day HR work; salaries and discipline decisions hidden. */
        HR_OFFICER("HR Officer"),
        /** Payroll and salary information. */
        PAYROLL_OFFICER("Payroll Officer"),
        /** Views staff, approves leave and attendance for own department only. */
        DEPARTMENT_MANAGER("Department Manager"),
        /** Works on the complaint investigations assigned to them. */
        INVESTIGATION_OFFICER("Investigation Officer"),
        /** Legal rules, compliance reports and the audit log. */
        COMPLIANCE_OFFICER("Compliance Officer"),
        /** Reads records and the audit log; cannot change anything. */
        AUDITOR("Read-Only Auditor"),
        /** Self-service: own profile and own leave requests only. */
        EMPLOYEE("Employee (Self-service)");

        private final String label;

        Role(String label) {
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

    /** Category of a legal rule or HR policy. */
    public enum RuleCategory {
        /** Mandatory statutory requirement. */
        STATUTORY("Mandatory Statutory Requirement"),
        /** Right that belongs to the employee. */
        EMPLOYEE_RIGHT("Employee Legal Right"),
        /** Decision the law leaves to the employer. */
        EMPLOYER_DISCRETION("Employer Right / Discretion"),
        /** Optional internal company policy. */
        COMPANY_POLICY("Internal Company Policy"),
        /** Benefit above the statutory minimum. */
        ABOVE_STATUTORY("Benefit Above Statutory Minimum");

        private final String label;

        RuleCategory(String label) {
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

    /** How well a legal rule has been verified. */
    public enum Verification {
        /** Checked against the official text. */
        VERIFIED("Verified (official text)"),
        /** Could not be verified conclusively - manual review needed. */
        NEEDS_REVIEW("Needs manual review");

        private final String label;

        Verification(String label) {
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

    /** Status of a monthly payroll run. */
    public enum PayrollStatus {
        /** Calculated, can still be recalculated. */
        DRAFT("Draft"),
        /** Approved, locked against changes. */
        APPROVED("Approved"),
        /** Marked as paid through the WPS. */
        PAID("Paid");

        private final String label;

        PayrollStatus(String label) {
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
}
