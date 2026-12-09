package hrsystem;

import java.awt.Color;

/**
 * Name: Badges
 * Purpose: GUI helper class that creates the colour-coded badges used
 * across the system, so a status always has the same colour everywhere:
 * green = good/approved, amber = attention/pending, red = problem,
 * blue = information, grey = neutral, purple = special. Department badges
 * use each department's own colour.
 *
 * @author Hussain Alaskari
 * @version 3.0
 */
public final class Badges {

    /** Green tone. */
    public static final Color[] GREEN = {new Color(220, 252, 231), new Color(22, 101, 52)};
    /** Amber tone. */
    public static final Color[] AMBER = {new Color(254, 243, 199), new Color(146, 64, 14)};
    /** Red tone. */
    public static final Color[] RED = {new Color(254, 226, 226), new Color(153, 27, 27)};
    /** Blue tone. */
    public static final Color[] BLUE = {new Color(219, 234, 254), new Color(30, 64, 175)};
    /** Grey tone. */
    public static final Color[] GREY = {new Color(229, 231, 235), new Color(55, 65, 81)};
    /** Purple tone. */
    public static final Color[] PURPLE = {new Color(237, 233, 254), new Color(91, 33, 182)};
    /** Teal tone. */
    public static final Color[] TEAL = {new Color(204, 251, 241), new Color(17, 94, 89)};

    private Badges() {
    }

    /**
     * Name: of
     * Purpose: Creates a badge in a tone.
     *
     * @param text badge text
     * @param tone one of the tone constants
     * @return the badge
     */
    public static StyledTable.Badge of(String text, Color[] tone) {
        return new StyledTable.Badge(text, tone[0], tone[1]);
    }

    /**
     * Name: color
     * Purpose: Parses a #RRGGBB colour.
     *
     * @param hex the colour text
     * @return the colour
     */
    public static Color color(String hex) {
        try {
            return Color.decode(hex);
        } catch (RuntimeException e) {
            return UITheme.PRIMARY;
        }
    }

    /**
     * Name: soft
     * Purpose: Returns a pale version of a colour for backgrounds.
     *
     * @param c the colour
     * @param amount 0 (original) to 1 (white)
     * @return the pale colour
     */
    public static Color soft(Color c, double amount) {
        return new Color((int) (c.getRed() + (255 - c.getRed()) * amount),
                (int) (c.getGreen() + (255 - c.getGreen()) * amount),
                (int) (c.getBlue() + (255 - c.getBlue()) * amount));
    }

    /**
     * Name: dark
     * Purpose: Returns a darker version of a colour for text.
     *
     * @param c the colour
     * @param amount 0 (original) to 1 (black)
     * @return the darker colour
     */
    public static Color dark(Color c, double amount) {
        return new Color((int) (c.getRed() * (1 - amount)), (int) (c.getGreen() * (1 - amount)),
                (int) (c.getBlue() * (1 - amount)));
    }

    /**
     * Name: department
     * Purpose: Badge in the department's own colour.
     *
     * @param d the department (may be null)
     * @return the badge
     */
    public static StyledTable.Badge department(Department d) {
        if (d == null) {
            return of("Unassigned", GREY);
        }
        Color c = color(d.getColorHex());
        return new StyledTable.Badge(d.getName(), soft(c, 0.82), dark(c, 0.35));
    }

    /**
     * Name: tone
     * Purpose: Tone for an employment status.
     *
     * @param s the status
     * @return the tone
     */
    public static Color[] tone(HrTypes.EmploymentStatus s) {
        switch (s) {
            case ACTIVE:
                return GREEN;
            case PROBATION:
                return BLUE;
            case ON_LEAVE:
                return PURPLE;
            case SUSPENDED:
                return RED;
            case NOTICE_PERIOD:
                return AMBER;
            default:
                return GREY;
        }
    }

    /**
     * Name: status
     * Purpose: Badge for an employment status.
     *
     * @param s the status
     * @return the badge
     */
    public static StyledTable.Badge status(HrTypes.EmploymentStatus s) {
        return of(s.getLabel(), tone(s));
    }

    /**
     * Name: approval
     * Purpose: Badge for an approval status.
     *
     * @param s the status
     * @return the badge
     */
    public static StyledTable.Badge approval(HrTypes.ApprovalStatus s) {
        switch (s) {
            case APPROVED:
                return of(s.getLabel(), GREEN);
            case PENDING:
                return of(s.getLabel(), AMBER);
            case REJECTED:
                return of(s.getLabel(), RED);
            default:
                return of(s.getLabel(), GREY);
        }
    }

    /**
     * Name: attendance
     * Purpose: Badge for an attendance status.
     *
     * @param s the status
     * @return the badge
     */
    public static StyledTable.Badge attendance(HrTypes.AttendanceStatus s) {
        switch (s) {
            case PRESENT:
                return of(s.getLabel(), GREEN);
            case ABSENT:
                return of(s.getLabel(), RED);
            case EXCUSED:
                return of(s.getLabel(), AMBER);
            default:
                return of(s.getLabel(), PURPLE);
        }
    }

    /**
     * Name: severity
     * Purpose: Badge for an alert severity.
     *
     * @param s the severity
     * @return the badge
     */
    public static StyledTable.Badge severity(AlertCenter.Severity s) {
        switch (s) {
            case CRITICAL:
                return of(s.getLabel(), RED);
            case WARNING:
                return of(s.getLabel(), AMBER);
            default:
                return of(s.getLabel(), BLUE);
        }
    }

    /**
     * Name: expiry
     * Purpose: Badge for days to expiry.
     *
     * @param days days left (negative = expired)
     * @return the badge
     */
    public static StyledTable.Badge expiry(long days) {
        if (days == Long.MAX_VALUE) {
            return of("No expiry", GREY);
        }
        if (days < 0) {
            return of("Expired", RED);
        }
        if (days <= 7) {
            return of(days + " days", RED);
        }
        if (days <= 30) {
            return of(days + " days", AMBER);
        }
        if (days <= 90) {
            return of(days + " days", BLUE);
        }
        return of("Valid", GREEN);
    }

    /**
     * Name: caseStatus
     * Purpose: Badge for a disciplinary case status.
     *
     * @param s the status
     * @return the badge
     */
    public static StyledTable.Badge caseStatus(HrTypes.CaseStatus s) {
        switch (s) {
            case OPEN:
                return of(s.getLabel(), AMBER);
            case INVESTIGATION:
                return of(s.getLabel(), BLUE);
            case DECIDED:
                return of(s.getLabel(), RED);
            case GRIEVANCE:
                return of(s.getLabel(), PURPLE);
            default:
                return of(s.getLabel(), GREY);
        }
    }

    /**
     * Name: verification
     * Purpose: Badge for the verification status of a legal rule.
     *
     * @param v the status
     * @return the badge
     */
    public static StyledTable.Badge verification(HrTypes.Verification v) {
        return v == HrTypes.Verification.VERIFIED ? of("Verified", GREEN) : of("Needs review", AMBER);
    }

    /**
     * Name: category
     * Purpose: Badge for a rule category.
     *
     * @param c the category
     * @return the badge
     */
    public static StyledTable.Badge category(HrTypes.RuleCategory c) {
        switch (c) {
            case STATUTORY:
                return of("Statutory", RED);
            case EMPLOYEE_RIGHT:
                return of("Employee right", BLUE);
            case EMPLOYER_DISCRETION:
                return of("Employer discretion", PURPLE);
            case COMPANY_POLICY:
                return of("Company policy", GREY);
            default:
                return of("Above statutory", TEAL);
        }
    }

    /**
     * Name: payroll
     * Purpose: Badge for a payroll status.
     *
     * @param s the status
     * @return the badge
     */
    public static StyledTable.Badge payroll(HrTypes.PayrollStatus s) {
        switch (s) {
            case PAID:
                return of(s.getLabel(), GREEN);
            case APPROVED:
                return of(s.getLabel(), BLUE);
            default:
                return of(s.getLabel(), AMBER);
        }
    }

    /**
     * Name: nationality
     * Purpose: Badge for a nationality group.
     *
     * @param n the nationality
     * @return the badge
     */
    public static StyledTable.Badge nationality(HrTypes.Nationality n) {
        switch (n) {
            case BAHRAINI:
                return of("Bahraini", RED);
            case GCC:
                return of("GCC", TEAL);
            default:
                return of("Expat", GREY);
        }
    }

    /**
     * Name: stage
     * Purpose: Badge for an offboarding stage.
     *
     * @param s the stage
     * @return the badge
     */
    public static StyledTable.Badge stage(OffboardingCase.Stage s) {
        switch (s) {
            case IN_PROGRESS:
                return of(s.getLabel(), AMBER);
            case SETTLEMENT_READY:
                return of(s.getLabel(), BLUE);
            case COMPLETED:
                return of(s.getLabel(), GREEN);
            default:
                return of(s.getLabel(), GREY);
        }
    }
}
