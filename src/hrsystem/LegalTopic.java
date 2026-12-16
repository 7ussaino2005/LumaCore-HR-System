package hrsystem;

/**
 * Name: LegalTopic
 * Purpose: Foundation-domain list of the subjects on the Legal Records
 * page. Each topic knows its title, the rule it comes from, its icon and
 * the headings of its table.
 *
 * @author Hussain Alaskari
 * @version 7.0
 */
enum LegalTopic {
    INJURY("Work Injuries", "Art. 86: report a work injury to the police and both ministries within 24 hours",
            SidebarIcon.ALERT, "Accident", "Reported to", "Report before"),
    CONTRACT("Employment Contracts", "Arts. 19-20: a written contract in Arabic, with a copy for each party",
            SidebarIcon.FILE, "Contract", "Still missing", "Ends"),
    PRIVACY("Privacy Requests", "Law 30 of 2018: people may see, correct or object to the use of their data",
            SidebarIcon.LOCK, "Request", "Answer", "Answer before"),
    BREACH("Data Breaches", "Report a data breach to the authority within 72 hours",
            SidebarIcon.SHIELD, "What happened", "People affected", "Report before"),
    LATE_PAY("Late Salaries", "Art. 40(c): 6% a year for late wages, rising to 12%",
            SidebarIcon.CLOCK, "Payroll", "Delay", "Compensation"),
    UNPAID("Unpaid Salary Reasons", "Wages Protection System: explain every salary that was not paid in full",
            SidebarIcon.PAYROLL, "Salary month", "Reason", "Amount not paid"),
    BREAKS("Breastfeeding Breaks", "Art. 35: paid breaks until the child is one year old",
            SidebarIcon.USER_CIRCLE, "Break today", "Time of the breaks", "Ends"),
    MEDICAL("Medical Checks", "Art. 171: a medical check before work starts, and a medical file",
            SidebarIcon.CHECK, "Check", "Result", "Next check"),
    EQUAL_PAY("Equal Pay", "Art. 39: no difference in pay because of sex, origin, language, religion or belief",
            SidebarIcon.USERS, "Women", "Men", "Difference"),
    SAFETY("Safety Register", "Arts. 166-169: explain hazards and give free protective equipment",
            SidebarIcon.AWARD, "Hazard", "Protective equipment", "Training date"),
    MIDDAY("Summer Midday Work", "No outdoor work from 12:00 to 16:00 between 15 June and 31 August",
            SidebarIcon.IDEA, "Date", "Working time", "Minutes at midday"),
    WORK_RULES("Work Rules Approval", "Art. 74: rules are approved by the Ministry and displayed (10 or more workers)",
            SidebarIcon.BOOK, "Rules", "Ministry", "Displayed on"),
    NON_COMPETE("Non-Compete Agreements", "Art. 73: at most one year, limited in place and type of work",
            SidebarIcon.EXIT, "Type of work", "Place", "Ends");

    private final String title;
    private final String law;
    private final int icon;
    private final String[] headings;

    LegalTopic(String title, String law, int icon, String... headings) {
        this.title = title;
        this.law = law;
        this.icon = icon;
        this.headings = headings;
    }

    String getTitle() {
        return title;
    }

    String getLaw() {
        return law;
    }

    int getIcon() {
        return icon;
    }

    String getHeading(int index) {
        return headings[index];
    }

    /** True for the topics that show salaries. */
    boolean showsPay() {
        return this == LATE_PAY || this == UNPAID || this == EQUAL_PAY;
    }

    /** True if the user adds the records; the others are worked out. */
    boolean canAdd() {
        return this != CONTRACT && this != LATE_PAY && this != EQUAL_PAY;
    }

    @Override
    public String toString() {
        return title;
    }
}
