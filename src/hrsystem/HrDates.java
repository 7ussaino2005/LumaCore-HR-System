package hrsystem;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

/**
 * Name: HrDates
 * Purpose: Foundation-domain utility for dates used by the HR modules:
 * a replaceable "today" (so calculations can be tested), parsing and
 * formatting in the formats used in Bahrain (dd/MM/yyyy), service-length
 * calculations and working-day counting.
 *
 * @author Hussain Alaskari
 * @version 3.0
 */
public final class HrDates {

    /** Display format, e.g. 09 Dec 2026. */
    private static final DateTimeFormatter DISPLAY =
            DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);

    /** Input format, e.g. 09/12/2026. */
    private static final DateTimeFormatter INPUT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.ENGLISH);

    /** Date-time display format. */
    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm", Locale.ENGLISH);

    /** Fixed date used instead of the clock, or null for the real date. */
    private static LocalDate fixedToday;

    /**
     * Name: HrDates Constructor
     * Purpose: Private constructor - utility class.
     */
    private HrDates() {
    }

    /**
     * Name: today
     * Purpose: Returns today's date (or the fixed test date).
     *
     * @return today
     */
    public static LocalDate today() {
        return fixedToday != null ? fixedToday : LocalDate.now();
    }

    /**
     * Name: now
     * Purpose: Returns the current date and time.
     *
     * @return now
     */
    public static LocalDateTime now() {
        return fixedToday != null ? fixedToday.atTime(LocalTime.now())
                : LocalDateTime.now();
    }

    /**
     * Name: setFixedToday
     * Purpose: Fixes "today" to a date (for testing), or null to use the clock.
     *
     * @param date the date or null
     */
    public static void setFixedToday(LocalDate date) {
        fixedToday = date;
    }

    /**
     * Name: format
     * Purpose: Formats a date for display.
     *
     * @param date the date, may be null
     * @return the text, or "-" if null
     */
    public static String format(LocalDate date) {
        return date == null ? "-" : DISPLAY.format(date);
    }

    /**
     * Name: formatInput
     * Purpose: Formats a date for an input field (dd/MM/yyyy).
     *
     * @param date the date, may be null
     * @return the text, or "" if null
     */
    public static String formatInput(LocalDate date) {
        return date == null ? "" : INPUT.format(date);
    }

    /**
     * Name: format
     * Purpose: Formats a date-time for display.
     *
     * @param time the date-time, may be null
     * @return the text, or "-" if null
     */
    public static String format(LocalDateTime time) {
        return time == null ? "-" : DATE_TIME.format(time);
    }

    /**
     * Name: parse
     * Purpose: Parses a date typed as dd/MM/yyyy (or yyyy-MM-dd).
     *
     * @param text the text
     * @return the date, or null if the text is empty
     * @throws IllegalArgumentException if the text is not a valid date
     */
    public static LocalDate parse(String text) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        String value = text.trim();
        try {
            if (value.matches("\\d{4}-\\d{2}-\\d{2}")) {
                return LocalDate.parse(value);
            }
            if (value.matches("\\d{1,2}/\\d{1,2}/\\d{4}")) {
                String[] p = value.split("/");
                return LocalDate.of(Integer.parseInt(p[2]), Integer.parseInt(p[1]),
                        Integer.parseInt(p[0]));
            }
            return LocalDate.parse(value, INPUT);
        } catch (java.time.DateTimeException
                | NumberFormatException exception) {
            throw new IllegalArgumentException("\"" + value
                    + "\" is not a valid date. Use dd/mm/yyyy.", exception);
        }
    }

    /**
     * Name: parseTime
     * Purpose: Parses a time typed as HH:mm.
     *
     * @param text the text
     * @return the time, or null if empty
     * @throws IllegalArgumentException if the text is not a valid time
     */
    public static LocalTime parseTime(String text) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        try {
            String value = text.trim();
            if (value.matches("\\d:\\d{2}")) {
                value = "0" + value;
            }
            return LocalTime.parse(value);
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException("\"" + text.trim()
                    + "\" is not a valid time. Use HH:mm, e.g. 07:30.", exception);
        }
    }

    /**
     * Name: daysInclusive
     * Purpose: Counts calendar days from start to end, both included.
     *
     * @param start first day
     * @param end last day
     * @return number of days (0 if end is before start)
     */
    public static long daysInclusive(LocalDate start, LocalDate end) {
        if (start == null || end == null || end.isBefore(start)) {
            return 0;
        }
        return ChronoUnit.DAYS.between(start, end) + 1;
    }

    /**
     * Name: workingDays
     * Purpose: Counts working days (excluding days off and official
     * holidays) from start to end, both included.
     *
     * @param start first day
     * @param end last day
     * @param policy settings that define days off and holidays
     * @return number of working days
     */
    public static int workingDays(LocalDate start, LocalDate end, PolicySettings policy) {
        int count = 0;
        if (start == null || end == null) {
            return 0;
        }
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            if (policy.isWorkingDay(d)) {
                count++;
            }
        }
        return count;
    }

    /**
     * Name: addWorkingDays
     * Purpose: Returns the date a number of working days after a date.
     *
     * @param start the starting date
     * @param days working days to add
     * @param policy settings that define working days
     * @return the resulting date
     */
    public static LocalDate addWorkingDays(LocalDate start, int days, PolicySettings policy) {
        LocalDate d = start;
        int added = 0;
        while (added < days) {
            d = d.plusDays(1);
            if (policy.isWorkingDay(d)) {
                added++;
            }
        }
        return d;
    }

    /**
     * Name: serviceYears
     * Purpose: Returns the length of service in years, with fractions.
     *
     * @param from start of service
     * @param to end of service
     * @return years (0 if dates are missing)
     */
    public static double serviceYears(LocalDate from, LocalDate to) {
        if (from == null || to == null || to.isBefore(from)) {
            return 0;
        }
        return ChronoUnit.DAYS.between(from, to.plusDays(1)) / 365.0;
    }

    /**
     * Name: fullMonths
     * Purpose: Counts complete months between two dates.
     *
     * @param from start date
     * @param to end date
     * @return complete months (0 if dates are missing)
     */
    public static long fullMonths(LocalDate from, LocalDate to) {
        if (from == null || to == null || to.isBefore(from)) {
            return 0;
        }
        return ChronoUnit.MONTHS.between(from, to.plusDays(1));
    }

    /**
     * Name: describeService
     * Purpose: Describes a period as years and months.
     *
     * @param from start date
     * @param to end date
     * @return e.g. "3 years 2 months"
     */
    public static String describeService(LocalDate from, LocalDate to) {
        if (from == null || to == null || to.isBefore(from)) {
            return "-";
        }
        Period p = Period.between(from, to);
        StringBuilder sb = new StringBuilder();
        if (p.getYears() > 0) {
            sb.append(p.getYears()).append(p.getYears() == 1 ? " year" : " years");
        }
        if (p.getMonths() > 0) {
            sb.append(sb.length() > 0 ? " " : "").append(p.getMonths())
                    .append(p.getMonths() == 1 ? " month" : " months");
        }
        if (sb.length() == 0) {
            sb.append(p.getDays()).append(p.getDays() == 1 ? " day" : " days");
        }
        return sb.toString();
    }

    /**
     * Name: age
     * Purpose: Returns a person's age in whole years on a date.
     *
     * @param birth date of birth
     * @param on the date
     * @return age in years, or -1 if unknown
     */
    public static int age(LocalDate birth, LocalDate on) {
        if (birth == null || on == null) {
            return -1;
        }
        return Period.between(birth, on).getYears();
    }

    /**
     * Name: daysUntil
     * Purpose: Days from today until a date (negative if in the past).
     *
     * @param date the date
     * @return days
     */
    public static long daysUntil(LocalDate date) {
        return ChronoUnit.DAYS.between(today(), date);
    }
}
