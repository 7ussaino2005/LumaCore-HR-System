package hrsystem;

/**
 * Name: PayScale
 * Purpose: Foundation-domain class that holds the company-wide pay
 * scale agreement. Every employee is paid exactly one of the eight
 * annual amounts listed here. Employees are paid once a month (1/12th
 * of that amount); the two-week amount (1/26th) is kept for Req-11.
 *
 * @author Hussain Alaskari
 * @version 2.0
 */
public final class PayScale {

    /** The lowest valid pay level. */
    public static final int MIN_LEVEL = 1;

    /** The highest valid pay level. */
    public static final int MAX_LEVEL = 8;

    /** Number of fortnightly pay periods in one year. */
    public static final int FORTNIGHTS_PER_YEAR = 26;

    /** Annual amounts (BD) for levels 1 to 8, stored at index level - 1. */
    private static final double[] ANNUAL_AMOUNTS = {
        44245.75, 48670.32, 53537.35, 58891.09,
        64780.20, 71258.22, 80946.95, 96336.34
    };

    /**
     * Name: PayScale Constructor
     * Purpose: Private constructor - this utility class is never
     * instantiated.
     */
    private PayScale() {
    }

    /**
     * Name: isValidLevel
     * Purpose: Checks whether a number is a valid pay level.
     *
     * @param level the pay level to check
     * @return true if the level is between 1 and 8, otherwise false
     */
    public static boolean isValidLevel(int level) {
        return level >= MIN_LEVEL && level <= MAX_LEVEL;
    }

    /**
     * Name: getAnnualAmount
     * Purpose: Returns the annual salary for a pay level.
     * Input: a pay level. Output: the annual salary in BD.
     *
     * @param level pay level from 1 to 8
     * @return the annual salary in BD
     * @throws IllegalArgumentException if the level is outside 1 to 8
     */
    public static double getAnnualAmount(int level) {
        try {
            return ANNUAL_AMOUNTS[level - 1];
        } catch (ArrayIndexOutOfBoundsException exception) {
            throw new IllegalArgumentException(
                    "Pay level must be between " + MIN_LEVEL
                    + " and " + MAX_LEVEL + ".", exception);
        }
    }

    /**
     * Name: getFortnightlyAmount
     * Purpose: Returns the amount paid every two weeks for a pay
     * level (1/26th of the annual salary), rounded to 2 decimals so
     * that report totals always add up exactly.
     *
     * @param level pay level from 1 to 8
     * @return the fortnightly pay in BD
     * @throws IllegalArgumentException if the level is outside 1 to 8
     */
    public static double getFortnightlyAmount(int level) {
        double fortnightly = getAnnualAmount(level) / FORTNIGHTS_PER_YEAR;
        return Math.round(fortnightly * 100.0) / 100.0;
    }

    /**
     * Name: formatAmount
     * Purpose: Formats an amount of money for display, e.g.
     * "BD 44,245.75".
     *
     * @param amount amount in BD
     * @return the formatted amount
     */
    public static String formatAmount(double amount) {
        return String.format("BD %,.2f", amount);
    }

    /**
     * Name: formatMonthly
     * Purpose: Formats a monthly amount to the fils, e.g. "BD 4,461.446".
     *
     * @param amount amount in BD
     * @return the formatted amount
     */
    public static String formatMonthly(double amount) {
        return String.format("BD %,.3f", amount);
    }

    /**
     * Name: describeLevel
     * Purpose: Returns a readable description of a pay level, used
     * in drop-down lists, e.g. "Level 3  -  BD 53,537.35 / year".
     *
     * @param level pay level from 1 to 8
     * @return the description of the level
     * @throws IllegalArgumentException if the level is outside 1 to 8
     */
    public static String describeLevel(int level) {
        return "Level " + level + "  -  "
                + formatAmount(getAnnualAmount(level)) + " / year";
    }
}
