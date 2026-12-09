package hrsystem;

import java.io.Serializable;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Name: PolicySettings
 * Purpose: Business-domain "rules engine" holding every configurable
 * legal rule and company HR policy used by the calculations (leave
 * entitlements, notice, overtime, deductions, discipline limits, social
 * insurance rates, end-of-service), plus the working schedule, Ramadan
 * dates, public holidays and document-expiry alert intervals. No legal
 * value is hard-coded in the calculations: they all read it from here.
 * Values verified against the official consolidated text of Bahrain
 * Labour Law No. 36 of 2012 (Legislation and Legal Opinion Commission)
 * are marked VERIFIED; values that could not be verified against an
 * official source are marked NEEDS_REVIEW.
 *
 * @author Hussain Alaskari
 * @version 3.0
 */
public class PolicySettings implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Official consolidated text of the Labour Law (LLOC). */
    public static final String LABOUR_LAW_URL =
            "https://www.lloc.gov.bh/en/Legislation/HTM/K3612";
    /** Labour Law amendments list (LLOC). */
    public static final String AMENDMENTS_URL =
            "https://www.lloc.gov.bh/en/Legislation/Amendments/K3612";
    /** Social Insurance Organization. */
    public static final String SIO_URL = "https://www.sio.gov.bh";
    /** Labour Market Regulatory Authority. */
    public static final String LMRA_URL = "https://www.lmra.gov.bh";
    /** Personal Data Protection Law No. 30 of 2018 (LLOC). */
    public static final String PDPL_URL = "https://www.lloc.gov.bh/FullEn/K3018.docx";
    /** Name of the Labour Law. */
    public static final String LABOUR_LAW = "Labour Law No. 36 of 2012 (as amended)";
    /** Date the official text was checked for this version. */
    public static final LocalDate VERIFIED_ON = LocalDate.of(2026, 12, 9);

    // ---- Rule keys ---------------------------------------------------------
    public static final String PROBATION_MAX_MONTHS = "probation.maxMonths";
    public static final String PROBATION_NOTICE_DAYS = "probation.noticeDays";
    public static final String NOTICE_MIN_DAYS = "notice.minDays";
    public static final String WEEKLY_HOURS_MAX = "hours.weeklyMax";
    public static final String DAILY_HOURS = "hours.daily";
    public static final String DAILY_HOURS_MAX = "hours.dailyMax";
    public static final String RAMADAN_DAILY_HOURS = "hours.ramadanDaily";
    public static final String RAMADAN_WEEKLY_HOURS = "hours.ramadanWeekly";
    public static final String BREAK_MIN_MINUTES = "hours.breakMin";
    public static final String DAILY_SPREAD_MAX = "hours.spreadMax";
    public static final String OT_DAY_PREMIUM = "ot.dayPremium";
    public static final String OT_NIGHT_PREMIUM = "ot.nightPremium";
    public static final String REST_DAY_PREMIUM = "ot.restDayPremium";
    public static final String HOLIDAY_PREMIUM = "ot.holidayPremium";
    public static final String NIGHT_START_HOUR = "ot.nightStart";
    public static final String NIGHT_END_HOUR = "ot.nightEnd";
    public static final String DAYS_PER_MONTH = "pay.daysPerMonth";
    public static final String LATE_GRACE_MINUTES = "att.graceMinutes";
    public static final String ANNUAL_LEAVE_DAYS = "leave.annualDays";
    public static final String ANNUAL_ACCRUAL = "leave.annualAccrual";
    public static final String ANNUAL_WORKING_DAYS = "leave.annualWorkingDays";
    public static final String ANNUAL_MIN_TAKEN = "leave.annualMinTaken";
    public static final String LEAVE_SETTLE_YEARS = "leave.settleYears";
    public static final String EMERGENCY_MAX_YEAR = "leave.emergencyYear";
    public static final String EMERGENCY_MAX_TIME = "leave.emergencyTime";
    public static final String SICK_QUALIFY_MONTHS = "leave.sickQualify";
    public static final String SICK_FULL_DAYS = "leave.sickFull";
    public static final String SICK_HALF_DAYS = "leave.sickHalf";
    public static final String SICK_UNPAID_DAYS = "leave.sickUnpaid";
    public static final String SICK_ACCUMULATION_MAX = "leave.sickAccumulation";
    public static final String MATERNITY_PAID_DAYS = "leave.maternityPaid";
    public static final String MATERNITY_UNPAID_DAYS = "leave.maternityUnpaid";
    public static final String POSTNATAL_NO_WORK_DAYS = "leave.postnatal";
    public static final String CHILD_CARE_MONTHS = "leave.childCareMonths";
    public static final String CHILD_CARE_TIMES = "leave.childCareTimes";
    public static final String PATERNITY_DAYS = "leave.paternity";
    public static final String MARRIAGE_DAYS = "leave.marriage";
    public static final String BEREAVEMENT_DAYS = "leave.bereavement";
    public static final String IDDAH_PAID_DAYS = "leave.iddahPaid";
    public static final String IDDAH_TOTAL_DAYS = "leave.iddahTotal";
    public static final String HAJJ_DAYS = "leave.hajj";
    public static final String HAJJ_SERVICE_YEARS = "leave.hajjYears";
    public static final String LOAN_DEDUCTION_PCT = "pay.loanPct";
    public static final String HOUSING_LOAN_PCT = "pay.housingLoanPct";
    public static final String FINAL_PAY_RESIGN_DAYS = "pay.finalPayDays";
    public static final String LATE_WAGE_COMP_PCT = "pay.lateWagePct";
    public static final String FINE_MAX_DAYS_MONTH = "disc.fineMaxMonth";
    public static final String SUSPENSION_MAX_DAYS = "disc.suspensionMax";
    public static final String SUSPENSION_MAX_DAYS_YEAR = "disc.suspensionYear";
    public static final String INVESTIGATION_START_DAYS = "disc.investigationDays";
    public static final String GRIEVANCE_WORKING_DAYS = "disc.grievanceDays";
    public static final String DISCIPLINE_LIMIT_DAYS = "disc.limitDays";
    public static final String PENALTY_AFTER_PROOF_DAYS = "disc.afterProofDays";
    public static final String MINOR_LIFT_MONTHS = "disc.minorLift";
    public static final String MAJOR_LIFT_MONTHS = "disc.majorLift";
    public static final String REPEAT_WINDOW_MONTHS = "disc.repeatWindow";
    public static final String PRECAUTION_SUSPENSION_DAYS = "disc.precaution";
    public static final String ABSENCE_INTERMITTENT_DAYS = "abs.intermittent";
    public static final String ABSENCE_CONSECUTIVE_DAYS = "abs.consecutive";
    public static final String ABSENCE_WARN_INTERMITTENT = "abs.warnIntermittent";
    public static final String ABSENCE_WARN_CONSECUTIVE = "abs.warnConsecutive";
    public static final String EOS_FIRST_YEARS = "eos.firstYears";
    public static final String EOS_RATE_FIRST = "eos.rateFirst";
    public static final String EOS_RATE_AFTER = "eos.rateAfter";
    public static final String UNFAIR_DAYS_PER_MONTH = "unfair.daysPerMonth";
    public static final String UNFAIR_MIN_MONTHS = "unfair.minMonths";
    public static final String UNFAIR_MAX_MONTHS = "unfair.maxMonths";
    public static final String FIXED_TERM_MAX_YEARS = "contract.fixedMaxYears";
    public static final String REHIRE_GAP_DAYS = "contract.rehireGap";
    public static final String RETIREMENT_AGE = "contract.retirementAge";
    public static final String FILE_RETENTION_YEARS = "data.retentionYears";
    public static final String SIO_BH_EMPLOYEE_PCT = "sio.bhEmployee";
    public static final String SIO_BH_EMPLOYER_PCT = "sio.bhEmployer";
    public static final String SIO_EXP_EMPLOYEE_PCT = "sio.expEmployee";
    public static final String SIO_EXP_EMPLOYER_PCT = "sio.expEmployer";
    public static final String SIO_EOS_FIRST_PCT = "sio.eosFirst";
    public static final String SIO_EOS_AFTER_PCT = "sio.eosAfter";
    public static final String SIO_WAGE_CAP = "sio.wageCap";
    public static final String BAHRAINISATION_TARGET = "lmra.bahrainisation";

    /** All rules in display order. */
    private final LinkedHashMap<String, LegalRule> rules;

    /** Official holidays and occasions (Art. 64). */
    private final ArrayList<PublicHoliday> holidays;

    /** Days before expiry at which document alerts are raised. */
    private int[] documentAlertDays;

    /** Standard start of the working day. */
    private LocalTime workStart;

    /** Standard end of the working day. */
    private LocalTime workEnd;

    /** Weekly rest day (Art. 57(a): Friday unless replaced). */
    private DayOfWeek restDay;

    /** Optional second weekly day off (company policy). */
    private DayOfWeek secondDayOff;

    /** First day of Ramadan for the current year, or null. */
    private LocalDate ramadanStart;

    /** Last day of Ramadan for the current year, or null. */
    private LocalDate ramadanEnd;

    /** Date SIO began collecting expatriate end-of-service contributions. */
    private LocalDate sioEosStart;

    /**
     * Name: PolicySettings Constructor
     * Purpose: Creates the settings with all statutory default values.
     */
    public PolicySettings() {
        rules = new LinkedHashMap<>();
        holidays = new ArrayList<>();
        documentAlertDays = new int[] {90, 60, 30, 7};
        workStart = LocalTime.of(7, 0);
        workEnd = LocalTime.of(15, 30);
        restDay = DayOfWeek.FRIDAY;
        secondDayOff = DayOfWeek.SATURDAY;
        ramadanStart = null;
        ramadanEnd = null;
        sioEosStart = LocalDate.of(2024, 3, 1);
        loadStatutoryRules();
        loadDefaultHolidays();
    }

    /**
     * Name: ensureComplete
     * Purpose: Adds any rule that is missing (for data saved by an older
     * version of the program) without changing customised values.
     */
    public void ensureComplete() {
        PolicySettings fresh = new PolicySettings();
        for (LegalRule rule : fresh.rules.values()) {
            if (!rules.containsKey(rule.getKey())) {
                rules.put(rule.getKey(), rule);
            }
        }
        if (documentAlertDays == null || documentAlertDays.length == 0) {
            documentAlertDays = fresh.documentAlertDays;
        }
        if (workStart == null) {
            workStart = fresh.workStart;
        }
        if (workEnd == null) {
            workEnd = fresh.workEnd;
        }
        if (restDay == null) {
            restDay = fresh.restDay;
        }
        if (sioEosStart == null) {
            sioEosStart = fresh.sioEosStart;
        }
    }

    // ---- Rule access ---------------------------------------------------------

    /**
     * Name: getRules
     * Purpose: Returns every rule in display order.
     *
     * @return read-only collection of rules
     */
    public Collection<LegalRule> getRules() {
        return Collections.unmodifiableCollection(rules.values());
    }

    /**
     * Name: getRule
     * Purpose: Returns one rule.
     *
     * @param key the rule key
     * @return the rule
     * @throws IllegalArgumentException if no such rule exists
     */
    public LegalRule getRule(String key) {
        LegalRule rule = rules.get(key);
        if (rule == null) {
            throw new IllegalArgumentException("Unknown HR rule: " + key);
        }
        return rule;
    }

    /**
     * Name: value
     * Purpose: Returns the current value of a rule.
     *
     * @param key the rule key
     * @return the value
     */
    public double value(String key) {
        return getRule(key).getValue();
    }

    /**
     * Name: intValue
     * Purpose: Returns the current value of a rule rounded to a whole number.
     *
     * @param key the rule key
     * @return the whole-number value
     */
    public int intValue(String key) {
        return (int) Math.round(value(key));
    }

    /**
     * Name: countNeedingReview
     * Purpose: Counts rules that could not be verified conclusively.
     *
     * @return number of rules flagged for manual review
     */
    public int countNeedingReview() {
        int count = 0;
        for (LegalRule rule : rules.values()) {
            if (rule.getVerification() == HrTypes.Verification.NEEDS_REVIEW) {
                count++;
            }
        }
        return count;
    }

    // ---- Schedule ------------------------------------------------------------

    /**
     * Name: getWorkStart
     * Purpose: Returns the standard start time.
     *
     * @return the start time
     */
    public LocalTime getWorkStart() {
        return workStart;
    }

    /**
     * Name: getWorkEnd
     * Purpose: Returns the standard end time.
     *
     * @return the end time
     */
    public LocalTime getWorkEnd() {
        return workEnd;
    }

    /**
     * Name: setWorkingHours
     * Purpose: Changes the standard working day, checking it against the
     * statutory daily maximum (Art. 53).
     *
     * @param start start time
     * @param end end time
     * @throws NullPointerException if a time is null
     * @throws IllegalArgumentException if the day is invalid or too long
     */
    public void setWorkingHours(LocalTime start, LocalTime end) {
        if (start == null || end == null) {
            throw new NullPointerException("Working hours cannot be null.");
        }
        if (!end.isAfter(start)) {
            throw new IllegalArgumentException("The end time must be after the start time.");
        }
        double spread = java.time.Duration.between(start, end).toMinutes() / 60.0;
        if (spread > value(DAILY_SPREAD_MAX)) {
            throw new IllegalArgumentException("The working day cannot span more than "
                    + LegalRule.format(value(DAILY_SPREAD_MAX)) + " hours (Art. 53(b)).");
        }
        double worked = spread - value(BREAK_MIN_MINUTES) / 60.0;
        if (worked > value(DAILY_HOURS_MAX)) {
            throw new IllegalArgumentException("Actual working time cannot exceed "
                    + LegalRule.format(value(DAILY_HOURS_MAX)) + " hours a day (Art. 53(a)).");
        }
        this.workStart = start;
        this.workEnd = end;
    }

    /**
     * Name: getScheduledHours
     * Purpose: Returns the scheduled working hours in a normal day,
     * excluding the statutory break (Art. 52(a)).
     *
     * @return scheduled hours
     */
    public double getScheduledHours() {
        double spread = java.time.Duration.between(workStart, workEnd).toMinutes() / 60.0;
        return Math.max(0, spread - value(BREAK_MIN_MINUTES) / 60.0);
    }

    /**
     * Name: getRestDay
     * Purpose: Returns the weekly rest day.
     *
     * @return the rest day
     */
    public DayOfWeek getRestDay() {
        return restDay;
    }

    /**
     * Name: getSecondDayOff
     * Purpose: Returns the optional second weekly day off.
     *
     * @return the day or null
     */
    public DayOfWeek getSecondDayOff() {
        return secondDayOff;
    }

    /**
     * Name: setDaysOff
     * Purpose: Changes the weekly rest day and optional second day off.
     *
     * @param rest the weekly rest day
     * @param second the second day off, or null for a six-day week
     * @throws NullPointerException if rest is null
     */
    public void setDaysOff(DayOfWeek rest, DayOfWeek second) {
        if (rest == null) {
            throw new NullPointerException("A weekly rest day is required (Art. 57).");
        }
        this.restDay = rest;
        this.secondDayOff = second == rest ? null : second;
    }

    /**
     * Name: isDayOff
     * Purpose: Tells whether a date is a weekly day off.
     *
     * @param date the date
     * @return true on the rest day or second day off
     */
    public boolean isDayOff(LocalDate date) {
        DayOfWeek day = date.getDayOfWeek();
        return day == restDay || day == secondDayOff;
    }

    /**
     * Name: getRamadanStart
     * Purpose: Returns the first day of Ramadan, if set.
     *
     * @return the date or null
     */
    public LocalDate getRamadanStart() {
        return ramadanStart;
    }

    /**
     * Name: getRamadanEnd
     * Purpose: Returns the last day of Ramadan, if set.
     *
     * @return the date or null
     */
    public LocalDate getRamadanEnd() {
        return ramadanEnd;
    }

    /**
     * Name: setRamadan
     * Purpose: Sets the Ramadan dates used for reduced hours (Art. 51(b)).
     *
     * @param start first day, or null to clear
     * @param end last day, or null to clear
     * @throws IllegalArgumentException if end is before start
     */
    public void setRamadan(LocalDate start, LocalDate end) {
        if (start != null && end != null && end.isBefore(start)) {
            throw new IllegalArgumentException("Ramadan end date is before its start date.");
        }
        this.ramadanStart = start;
        this.ramadanEnd = end;
    }

    /**
     * Name: isRamadan
     * Purpose: Tells whether a date falls in the configured Ramadan period.
     *
     * @param date the date
     * @return true during Ramadan
     */
    public boolean isRamadan(LocalDate date) {
        return ramadanStart != null && ramadanEnd != null
                && !date.isBefore(ramadanStart) && !date.isAfter(ramadanEnd);
    }

    /**
     * Name: getSioEosStart
     * Purpose: Returns the date SIO began collecting expatriate
     * end-of-service contributions.
     *
     * @return the date
     */
    public LocalDate getSioEosStart() {
        return sioEosStart;
    }

    // ---- Holidays and alerts ---------------------------------------------------

    /**
     * Name: getHolidays
     * Purpose: Returns the official holidays, sorted by date.
     *
     * @return read-only list of holidays
     */
    public List<PublicHoliday> getHolidays() {
        Collections.sort(holidays);
        return Collections.unmodifiableList(holidays);
    }

    /**
     * Name: addHoliday
     * Purpose: Adds an official holiday.
     *
     * @param holiday the holiday
     * @throws NullPointerException if holiday is null
     * @throws IllegalArgumentException if a holiday already exists on that date
     */
    public void addHoliday(PublicHoliday holiday) {
        if (holiday == null) {
            throw new NullPointerException("Holiday cannot be null.");
        }
        if (findHoliday(holiday.getDate()) != null) {
            throw new IllegalArgumentException("A holiday already exists on "
                    + HrDates.format(holiday.getDate()) + ".");
        }
        holidays.add(holiday);
    }

    /**
     * Name: removeHoliday
     * Purpose: Removes an official holiday.
     *
     * @param holiday the holiday
     */
    public void removeHoliday(PublicHoliday holiday) {
        holidays.remove(holiday);
    }

    /**
     * Name: findHoliday
     * Purpose: Finds the holiday on a date.
     *
     * @param date the date
     * @return the holiday or null
     */
    public PublicHoliday findHoliday(LocalDate date) {
        for (PublicHoliday holiday : holidays) {
            if (holiday.getDate().equals(date)) {
                return holiday;
            }
        }
        return null;
    }

    /**
     * Name: isWorkingDay
     * Purpose: Tells whether a date is a normal working day.
     *
     * @param date the date
     * @return false on days off and official holidays
     */
    public boolean isWorkingDay(LocalDate date) {
        return !isDayOff(date) && findHoliday(date) == null;
    }

    /**
     * Name: getDocumentAlertDays
     * Purpose: Returns the alert intervals for expiring documents.
     *
     * @return copy of the intervals, largest first
     */
    public int[] getDocumentAlertDays() {
        return documentAlertDays.clone();
    }

    /**
     * Name: setDocumentAlertDays
     * Purpose: Changes the document alert intervals.
     *
     * @param days the intervals in days (1 to 365)
     * @throws IllegalArgumentException if empty or out of range
     */
    public void setDocumentAlertDays(int[] days) {
        if (days == null || days.length == 0) {
            throw new IllegalArgumentException("Enter at least one alert interval.");
        }
        int[] copy = days.clone();
        java.util.Arrays.sort(copy);
        for (int d : copy) {
            if (d < 1 || d > 365) {
                throw new IllegalArgumentException("Alert intervals must be between 1 and 365 days.");
            }
        }
        int[] descending = new int[copy.length];
        for (int i = 0; i < copy.length; i++) {
            descending[i] = copy[copy.length - 1 - i];
        }
        documentAlertDays = descending;
    }

    /**
     * Name: getMaxAlertDays
     * Purpose: Returns the largest document alert interval.
     *
     * @return days
     */
    public int getMaxAlertDays() {
        return documentAlertDays[0];
    }

    // ---- Defaults ----------------------------------------------------------------

    /**
     * Name: loadDefaultHolidays
     * Purpose: Adds the expected 2027 official holidays. Islamic holiday
     * dates depend on moon sighting and are announced by the Government,
     * so every entry is marked as not verified until HR confirms it.
     */
    private void loadDefaultHolidays() {
        Object[][] list = {
            {2027, 1, 1, "New Year's Day"},
            {2027, 3, 10, "Eid Al Fitr (expected)"},
            {2027, 3, 11, "Eid Al Fitr Holiday (expected)"},
            {2027, 3, 12, "Eid Al Fitr Holiday (expected)"},
            {2027, 5, 1, "Labour Day"},
            {2027, 5, 16, "Arafat Day (expected)"},
            {2027, 5, 17, "Eid Al Adha (expected)"},
            {2027, 5, 18, "Eid Al Adha Holiday (expected)"},
            {2027, 5, 19, "Eid Al Adha Holiday (expected)"},
            {2027, 6, 6, "Islamic New Year (expected)"},
            {2027, 6, 14, "Ashura (expected)"},
            {2027, 6, 15, "Ashura Holiday (expected)"},
            {2027, 8, 15, "Prophet's Birthday (expected)"},
            {2027, 12, 16, "National Day"},
            {2027, 12, 17, "National Day Holiday"}
        };
        for (Object[] h : list) {
            holidays.add(new PublicHoliday(LocalDate.of((Integer) h[0], (Integer) h[1],
                    (Integer) h[2]), (String) h[3], false));
        }
        holidays.add(new PublicHoliday(LocalDate.of(2026, 12, 16), "National Day", false));
        holidays.add(new PublicHoliday(LocalDate.of(2026, 12, 17), "National Day Holiday", false));
    }

    /**
     * Name: add
     * Purpose: Adds a rule verified against the official Labour Law text.
     */
    private void law(String key, String name, String description,
            HrTypes.RuleCategory category, String appliesTo, String article,
            String method, String unit, double value, Double min, Double max) {
        rules.put(key, new LegalRule(key, name, description, category, appliesTo,
                LABOUR_LAW, article, LABOUR_LAW_URL, LocalDate.of(2012, 9, 26),
                VERIFIED_ON, method, unit, value, min, max,
                HrTypes.Verification.VERIFIED, null));
    }

    /**
     * Name: review
     * Purpose: Adds a rule that could not be verified conclusively.
     */
    private void review(String key, String name, String description,
            HrTypes.RuleCategory category, String appliesTo, String law,
            String article, String source, String method, String unit,
            double value, String note) {
        rules.put(key, new LegalRule(key, name, description, category, appliesTo,
                law, article, source, null, null, method, unit, value, null, null,
                HrTypes.Verification.NEEDS_REVIEW, note));
    }

    /**
     * Name: loadStatutoryRules
     * Purpose: Loads every rule with its statutory default value.
     */
    private void loadStatutoryRules() {
        final HrTypes.RuleCategory S = HrTypes.RuleCategory.STATUTORY;
        final HrTypes.RuleCategory R = HrTypes.RuleCategory.EMPLOYEE_RIGHT;
        final HrTypes.RuleCategory E = HrTypes.RuleCategory.EMPLOYER_DISCRETION;
        final HrTypes.RuleCategory C = HrTypes.RuleCategory.COMPANY_POLICY;
        final String all = "All private-sector workers";

        // Contracts and probation
        law(PROBATION_MAX_MONTHS, "Maximum probation period",
                "Probation must be stated expressly in the contract and may not exceed three "
                + "months (up to six months only for occupations set by ministerial order). "
                + "A worker may be placed on probation only once with the same employer.",
                S, all, "Art. 21(a), 21(c)", "Probation end = start date + months",
                "months", 3, null, 3.0);
        law(PROBATION_NOTICE_DAYS, "Notice to end contract during probation",
                "Either party may end the contract during probation with at least one day's notice.",
                R, all, "Art. 21(b)", "Minimum days of notice", "days", 1, 1.0, null);
        law(NOTICE_MIN_DAYS, "Minimum notice period",
                "Either party may end an indefinite contract with at least 30 days' written "
                + "notice. The employer may agree a longer period. Notice not served must be "
                + "compensated with the wage for the period.",
                R, all, "Art. 99(a), 99(b), 100", "Days of written notice", "days", 30, 30.0, null);
        law(FIXED_TERM_MAX_YEARS, "Fixed-term contract limit",
                "A contract is treated as indefinite if it exceeds five years (original plus "
                + "renewals) or continues after expiry without express renewal.",
                S, all, "Art. 98", "Total fixed-term years before conversion", "years", 5, null, 5.0);
        law(REHIRE_GAP_DAYS, "Continuity of service on re-hire",
                "Contracts with the same worker separated by less than 30 days are one contract.",
                R, all, "Art. 118", "Gap below which service is continuous", "days", 30, 30.0, null);
        law(RETIREMENT_AGE, "Retirement age",
                "The employer may end the contract without compensation when the worker reaches "
                + "60, unless agreed otherwise.", E, all, "Art. 115", "Age in years", "years",
                60, 60.0, null);

        // Working hours
        law(WEEKLY_HOURS_MAX, "Maximum weekly working hours",
                "Actual working time may not exceed 48 hours a week.", S, all, "Art. 51(a)",
                "Sum of actual working hours in a week", "hours", 48, null, 48.0);
        law(DAILY_HOURS, "Standard daily working hours",
                "Actual working time may not exceed 8 hours a day unless otherwise agreed, up to "
                + "a maximum of 10 hours.", S, all, "Art. 53(a)", "Hours per day", "hours", 8,
                null, 10.0);
        law(DAILY_HOURS_MAX, "Absolute daily maximum (by agreement)",
                "Even by agreement, actual working time may not exceed 10 hours a day.",
                S, all, "Art. 53(a)", "Hours per day", "hours", 10, null, 10.0);
        law(RAMADAN_DAILY_HOURS, "Ramadan daily hours (Muslim workers)",
                "A Muslim worker may not work more than 6 hours a day during Ramadan.",
                R, "Muslim workers", "Art. 51(b)", "Hours per day in Ramadan", "hours", 6,
                null, 6.0);
        law(RAMADAN_WEEKLY_HOURS, "Ramadan weekly hours (Muslim workers)",
                "A Muslim worker may not work more than 36 hours a week during Ramadan.",
                R, "Muslim workers", "Art. 51(b)", "Hours per week in Ramadan", "hours", 36,
                null, 36.0);
        law(BREAK_MIN_MINUTES, "Minimum rest break",
                "Working hours must include breaks for prayer, meals and rest totalling at least "
                + "30 minutes, so that no worker works more than 6 consecutive hours. Breaks are "
                + "not counted as working time.", R, all, "Art. 52(a)", "Minutes per day",
                "minutes", 30, 30.0, null);
        law(DAILY_SPREAD_MAX, "Maximum spread of the working day",
                "From the start to the end of the working day may not exceed 11 hours.",
                S, all, "Art. 53(b)", "Hours from start to finish", "hours", 11, null, 11.0);

        // Overtime and rest days
        law(OT_DAY_PREMIUM, "Overtime premium (daytime)",
                "Each overtime hour is paid at the normal wage plus at least 25% for daytime hours.",
                R, all, "Art. 54", "Hourly wage x (1 + premium)", "%", 25, 25.0, null);
        law(OT_NIGHT_PREMIUM, "Overtime premium (night-time)",
                "Each overtime hour is paid at the normal wage plus at least 50% for night hours.",
                R, all, "Art. 54", "Hourly wage x (1 + premium)", "%", 50, 50.0, null);
        law(REST_DAY_PREMIUM, "Work on the weekly rest day",
                "The worker receives the day's wage plus an additional 150%, or another day off, "
                + "at the worker's choice. Not more than two consecutive rest days without "
                + "written consent.", R, all, "Art. 57(b)", "Daily wage x premium (extra)", "%",
                150, 150.0, null);
        law(HOLIDAY_PREMIUM, "Work on an official holiday",
                "The worker receives the day's wage plus an additional 150%, or another day off, "
                + "at the worker's choice. A holiday falling on the rest day is compensated with "
                + "another day.", R, all, "Art. 64", "Daily wage x premium (extra)", "%", 150,
                150.0, null);
        review(NIGHT_START_HOUR, "Night-time starts at",
                "Hour from which overtime counts as night-time for the 50% premium.",
                C, all, LABOUR_LAW, "Art. 54", LABOUR_LAW_URL, "24-hour clock", "o'clock", 19,
                "The Law does not define night hours. Confirm the definition with the Ministry "
                + "of Labour or a ministerial decision before relying on it.");
        review(NIGHT_END_HOUR, "Night-time ends at",
                "Hour at which night-time overtime ends.", C, all, LABOUR_LAW, "Art. 54",
                LABOUR_LAW_URL, "24-hour clock", "o'clock", 6,
                "The Law does not define night hours - see the night-time start rule.");
        review(DAYS_PER_MONTH, "Days used to derive the daily wage",
                "Monthly wage divided by this number gives the daily wage (used for leave "
                + "encashment, unpaid days and overtime).", C, all, LABOUR_LAW, "Art. 47",
                LABOUR_LAW_URL, "Daily wage = monthly wage / days", "days", 30,
                "The Law does not set the divisor in the articles reviewed; 30 is common "
                + "practice. Confirm before use in disputes.");
        rules.put(LATE_GRACE_MINUTES, new LegalRule(LATE_GRACE_MINUTES, "Late arrival grace period",
                "Minutes after the start time before an arrival is recorded as late.", C,
                all, "Internal policy", "-", "Company policy", null, null,
                "Minutes", "minutes", 10, 0.0, 60.0, HrTypes.Verification.VERIFIED,
                "Internal company policy - not a legal requirement."));

        // Leave
        law(ANNUAL_LEAVE_DAYS, "Annual leave entitlement",
                "A worker with at least one year of service is entitled to at least 30 days' "
                + "paid annual leave; with less than a year, leave in proportion to service. "
                + "The worker cannot waive the right.", R, all, "Art. 58",
                "30 days per year, accrued monthly", "days/year", 30, 30.0, null);
        law(ANNUAL_ACCRUAL, "Annual leave accrual rate",
                "Annual leave accrues at two and a half days for each month of service.",
                R, all, "Art. 58", "Days per month of service", "days/month", 2.5, 2.5, null);
        review(ANNUAL_WORKING_DAYS, "Count annual leave in working days",
                "1 = annual and emergency leave are charged in working days (rest days and "
                + "official holidays are not deducted); 0 = charged in calendar days.",
                C, all, LABOUR_LAW, "Art. 58", LABOUR_LAW_URL, "1 = working days, 0 = calendar days",
                "flag", 1, "Art. 58 states \"thirty days\" without saying whether rest days count; "
                + "sources differ. Hajj leave is expressly in working days (Art. 67). Confirm "
                + "the counting method with the Ministry of Labour.");
        law(ANNUAL_MIN_TAKEN, "Annual leave that must be taken",
                "In all cases the worker must take at least 15 days of annual leave a year, "
                + "including at least 6 consecutive days.", S, all, "Art. 59(a)",
                "Days taken per year", "days", 15, 15.0, null);
        law(LEAVE_SETTLE_YEARS, "Settlement of leave balance",
                "The employer must settle the leave balance and its wage at most every two years. "
                + "On termination the worker is paid for any unused balance.", S, all,
                "Art. 59(c), 59(d)", "Maximum years before settlement", "years", 2, null, 2.0);
        law(EMERGENCY_MAX_YEAR, "Emergency (casual) leave per year",
                "A worker may be absent for an emergency for up to 6 days a year, deducted from "
                + "annual leave.", R, all, "Art. 59(b)", "Days per year", "days", 6, 6.0, null);
        law(EMERGENCY_MAX_TIME, "Emergency leave per occasion",
                "Emergency leave may not exceed 2 days at a time.", R, all, "Art. 59(b)",
                "Days per occasion", "days", 2, 2.0, null);
        law(SICK_QUALIFY_MONTHS, "Service required for sick leave",
                "Sick leave is due after three months' continuous service, on a certificate from "
                + "a government health centre or an approved clinic.", R, all, "Art. 65",
                "Months of continuous service", "months", 3, null, 3.0);
        law(SICK_FULL_DAYS, "Sick leave on full pay",
                "First tier of sick leave in a year: 15 days on full pay.", R, all, "Art. 65(1)",
                "Days per calendar year", "days", 15, 15.0, null);
        law(SICK_HALF_DAYS, "Sick leave on half pay",
                "Second tier: 20 days on half pay.", R, all, "Art. 65(2)",
                "Days per calendar year", "days", 20, 20.0, null);
        law(SICK_UNPAID_DAYS, "Sick leave without pay",
                "Third tier: 20 days without pay.", R, all, "Art. 65(3)",
                "Days per calendar year", "days", 20, 20.0, null);
        law(SICK_ACCUMULATION_MAX, "Maximum accumulated sick leave",
                "The balance of paid and half-paid sick leave may be accumulated up to 240 days.",
                E, all, "Art. 65", "Days", "days", 240, null, 240.0);
        law(MATERNITY_PAID_DAYS, "Paid maternity leave",
                "60 days on full pay covering the periods before and after delivery, on an "
                + "approved medical certificate.", R, "Female workers", "Art. 32(a)",
                "Calendar days", "days", 60, 60.0, null);
        law(MATERNITY_UNPAID_DAYS, "Additional unpaid maternity leave",
                "A further 15 days of unpaid leave may be taken in addition to paid maternity leave.",
                R, "Female workers", "Art. 32(a)", "Calendar days", "days", 15, 15.0, null);
        law(POSTNATAL_NO_WORK_DAYS, "No work after delivery",
                "A female worker may not be employed during the 40 days following delivery.",
                S, "Female workers", "Art. 32(b)", "Days after delivery", "days", 40, 40.0, null);
        law(CHILD_CARE_MONTHS, "Unpaid child-care leave per occasion",
                "Unpaid leave to care for a child under six, up to six months each time.",
                R, "Female workers", "Art. 34", "Months per occasion", "months", 6, 6.0, null);
        law(CHILD_CARE_TIMES, "Child-care leave occasions",
                "Child-care leave may be taken three times during the period of service.",
                R, "Female workers", "Art. 34", "Times per service", "times", 3, 3.0, null);
        law(PATERNITY_DAYS, "Paternity leave",
                "One day's paid leave when a child is born to the worker.", R, "Male workers",
                "Art. 63(b)", "Days per birth", "days", 1, 1.0, null);
        law(MARRIAGE_DAYS, "Marriage leave",
                "Three days' paid leave on the worker's marriage, once.", R, all,
                "Art. 63(a)(1)", "Days, once during service", "days", 3, 3.0, null);
        law(BEREAVEMENT_DAYS, "Bereavement leave",
                "Three days' paid leave on the death of a spouse or a relative up to the fourth "
                + "degree, or a relative of the spouse up to the second degree.", R, all,
                "Art. 63(a)(2)-(3)", "Days per bereavement", "days", 3, 3.0, null);
        law(IDDAH_PAID_DAYS, "Iddah leave on full pay",
                "A widowed Muslim female worker is entitled to one month's paid leave.",
                R, "Muslim female workers", "Art. 63(c)", "Calendar days", "days", 30, 30.0, null);
        law(IDDAH_TOTAL_DAYS, "Total Iddah period",
                "She may complete the Iddah (three months and ten days) from annual leave, or "
                + "unpaid leave if there is no balance.", R, "Muslim female workers",
                "Art. 63(c)", "Calendar days", "days", 130, 130.0, null);
        law(HAJJ_DAYS, "Hajj leave",
                "A Muslim worker with five years' continuous service is entitled to 14 working "
                + "days' paid leave for Hajj, once during service (unless already taken with "
                + "another employer).", R, "Muslim workers", "Art. 67", "Working days, once",
                "days", 14, 14.0, null);
        law(HAJJ_SERVICE_YEARS, "Service required for Hajj leave",
                "Five years of continuous service with the employer.", R, "Muslim workers",
                "Art. 67", "Years", "years", 5, null, 5.0);

        // Wages and deductions
        law(LOAN_DEDUCTION_PCT, "Maximum loan / advance deduction",
                "The employer may not deduct more than 10% of the wage to repay a loan or wages "
                + "paid in advance, and may not charge interest.", S, all, "Art. 44(a)",
                "% of monthly wage", "%", 10, null, 10.0);
        law(HOUSING_LOAN_PCT, "Maximum housing-loan deduction",
                "For housing loans the deduction may rise to 25% of the wage with the worker's "
                + "written consent.", S, all, "Art. 44(a)", "% of monthly wage", "%", 25, null, 25.0);
        law(FINAL_PAY_RESIGN_DAYS, "Final pay after resignation",
                "Wages and dues are paid immediately on termination; if the worker left of their "
                + "own accord, within 7 days.", S, all, "Art. 40(b)(4)", "Days to pay",
                "days", 7, null, 7.0);
        law(LATE_WAGE_COMP_PCT, "Compensation for late wages",
                "Late wages attract compensation of 6% a year for up to six months, rising by 1% "
                + "a month thereafter, up to 12% a year.", R, all, "Art. 40(c)",
                "% per year of the late wage", "%", 6, 6.0, null);

        // Discipline
        law(FINE_MAX_DAYS_MONTH, "Maximum wage deduction for penalties per month",
                "A fine for one violation may not exceed five days' wage, and total deductions "
                + "for fines in one month may not exceed five days' wage.", S, all, "Art. 78(4)",
                "Days of wage", "days", 5, null, 5.0);
        law(SUSPENSION_MAX_DAYS, "Maximum suspension per violation / month",
                "Suspension for one violation may not exceed five days, and suspension in one "
                + "month may not exceed five days.", S, all, "Art. 75(4), 78(5)", "Days", "days",
                5, null, 5.0);
        law(SUSPENSION_MAX_DAYS_YEAR, "Maximum suspension per year",
                "Suspension with deduction may not exceed one month in a year.", S, all,
                "Art. 75(4)", "Days per year", "days", 30, null, 30.0);
        law(INVESTIGATION_START_DAYS, "Investigation must start within",
                "No penalty without written notice of the allegation, a hearing and a recorded "
                + "investigation, which must begin within 7 days of discovering the violation.",
                S, all, "Art. 76(a)", "Days from discovery", "days", 7, null, 7.0);
        law(GRIEVANCE_WORKING_DAYS, "Grievance period",
                "The worker may submit a written grievance within 7 working days of being notified "
                + "of the penalty decision.", R, all, "Art. 76(d)", "Working days", "days", 7,
                7.0, null);
        law(DISCIPLINE_LIMIT_DAYS, "Time limit to hold a worker accountable",
                "No accountability for a violation known to the employer for more than 30 days, "
                + "except violations that are criminal offences.", S, all, "Art. 78(6)",
                "Days from employer's knowledge", "days", 30, null, 30.0);
        law(PENALTY_AFTER_PROOF_DAYS, "Time limit after the violation is proven",
                "No penalty for a violation proven more than 15 days earlier.", S, all,
                "Art. 78(7)", "Days from proof", "days", 15, null, 15.0);
        law(MINOR_LIFT_MONTHS, "Lifting warnings",
                "Verbal and written warnings are lifted after six months if conduct is satisfactory.",
                R, all, "Art. 77(a)", "Months", "months", 6, null, 6.0);
        law(MAJOR_LIFT_MONTHS, "Lifting other penalties",
                "Suspension, deferred increment and deferred promotion are lifted after one year.",
                R, all, "Art. 77(b)", "Months", "months", 12, null, 12.0);
        law(REPEAT_WINDOW_MONTHS, "Repeat-violation window",
                "The penalty may be increased if the same type of violation is repeated within "
                + "six months of the previous penalty.", E, all, "Art. 79", "Months", "months",
                6, null, 6.0);
        law(PRECAUTION_SUSPENSION_DAYS, "Precautionary suspension",
                "A worker accused of a violation may be suspended on full pay for up to 60 days.",
                E, all, "Art. 80", "Days, with pay", "days", 60, null, 60.0);
        law(ABSENCE_INTERMITTENT_DAYS, "Unexcused absence - intermittent",
                "Dismissal without notice is possible after more than 20 intermittent days of "
                + "unexcused absence in a year, preceded by a written warning after 10 days.",
                E, all, "Art. 107(4)", "Days per year", "days", 20, 20.0, null);
        law(ABSENCE_CONSECUTIVE_DAYS, "Unexcused absence - consecutive",
                "Or more than 10 consecutive days, preceded by a written warning after 5 days.",
                E, all, "Art. 107(4)", "Consecutive days", "days", 10, 10.0, null);
        law(ABSENCE_WARN_INTERMITTENT, "Written warning - intermittent absence",
                "Written warning required after 10 intermittent days of absence.", S, all,
                "Art. 107(4)", "Days", "days", 10, null, 10.0);
        law(ABSENCE_WARN_CONSECUTIVE, "Written warning - consecutive absence",
                "Written warning required after 5 consecutive days of absence.", S, all,
                "Art. 107(4)", "Days", "days", 5, null, 5.0);

        // End of service and compensation
        law(EOS_FIRST_YEARS, "End-of-service: initial period",
                "Workers not covered by the Social Insurance Law receive half a month's wage for "
                + "each of the first three years, and one month's wage for each later year, "
                + "pro rata for part years.", R, "Workers not covered by social insurance",
                "Art. 116", "Years at the lower rate", "years", 3, null, 3.0);
        law(EOS_RATE_FIRST, "End-of-service rate (first years)",
                "Half a month's wage per year for the first three years.",
                R, "Workers not covered by social insurance", "Art. 116", "Months of wage per year",
                "months/year", 0.5, 0.5, null);
        law(EOS_RATE_AFTER, "End-of-service rate (later years)",
                "One month's wage per year after the first three years.",
                R, "Workers not covered by social insurance", "Art. 116", "Months of wage per year",
                "months/year", 1, 1.0, null);
        law(UNFAIR_DAYS_PER_MONTH, "Compensation for unjustified termination",
                "Termination of an indefinite contract after three months without a valid reason: "
                + "two days' wage per month of service, minimum one month, maximum twelve months; "
                + "plus half again if the dismissal is arbitrary under Arts. 104-105.",
                R, all, "Art. 111(b), 111(e)", "Days of wage per month of service", "days", 2,
                2.0, null);
        law(UNFAIR_MIN_MONTHS, "Unjustified termination - minimum",
                "Minimum compensation of one month's wage.", R, all, "Art. 111(b)",
                "Months of wage", "months", 1, 1.0, null);
        law(UNFAIR_MAX_MONTHS, "Unjustified termination - maximum",
                "Maximum compensation of twelve months' wage (before the arbitrary-dismissal uplift).",
                R, all, "Art. 111(b)", "Months of wage", "months", 12, 12.0, null);

        // Records and data
        law(FILE_RETENTION_YEARS, "Employee file retention",
                "The employer must keep a file for each worker and retain it for at least two years "
                + "after the contract ends. Access is limited to persons authorised by law.",
                S, all, "Art. 68, 70", "Years after separation", "years", 2, 2.0, null);

        // Social insurance and LMRA (could not be verified from an official page)
        review(SIO_BH_EMPLOYEE_PCT, "SIO contribution - Bahraini employee",
                "Employee share of social insurance (pension and unemployment) for Bahraini workers.",
                S, "Bahraini workers", "Social Insurance Law (Decree-Law 24/1976) as amended",
                "-", SIO_URL, "% of insurable wage", "%", 8,
                "Secondary sources state 7% pension + 1% unemployment. Confirm with SIO.");
        review(SIO_BH_EMPLOYER_PCT, "SIO contribution - employer (Bahraini worker)",
                "Employer share of social insurance for Bahraini workers.", S, "Bahraini workers",
                "Social Insurance Law as amended", "-", SIO_URL, "% of insurable wage", "%", 18,
                "Reported by SIO officials as 17% in 2025 rising to 18% in 2026 and 1% a year "
                + "to 2028. The breakdown (pension / injury / unemployment) varies between "
                + "sources. Confirm with SIO.");
        review(SIO_EXP_EMPLOYEE_PCT, "SIO contribution - expatriate employee",
                "Employee share for non-Bahraini workers.", S, "Expatriate workers",
                "Social Insurance Law as amended", "-", SIO_URL, "% of insurable wage", "%", 1,
                "Secondary sources state 1% unemployment insurance. Confirm with SIO.");
        review(SIO_EXP_EMPLOYER_PCT, "SIO contribution - employer (expatriate worker)",
                "Employer share for non-Bahraini workers (work injury and unemployment).",
                S, "Expatriate workers", "Social Insurance Law as amended", "-", SIO_URL,
                "% of insurable wage", "%", 4,
                "Secondary sources state 3% work injury + 1% unemployment. Confirm with SIO.");
        review(SIO_EOS_FIRST_PCT, "SIO end-of-service contribution (years 1-3)",
                "Monthly employer contribution funding expatriate end-of-service benefits, "
                + "replacing the Art. 116 lump sum for service from 1 March 2024.",
                S, "Expatriate workers", "SIO end-of-service scheme (Resolution 109 of 2023, "
                + "as reported)", "-", SIO_URL, "% of wage", "%", 4.2,
                "Rates (4.2% then 8.4%) and the start date come from secondary sources and "
                + "could not be confirmed on sio.gov.bh. Verify before relying on them.");
        review(SIO_EOS_AFTER_PCT, "SIO end-of-service contribution (year 4 onwards)",
                "Monthly employer contribution after three years of service.", S,
                "Expatriate workers", "SIO end-of-service scheme (as reported)", "-", SIO_URL,
                "% of wage", "%", 8.4, "See the years 1-3 rule.");
        review(SIO_WAGE_CAP, "Maximum insurable monthly wage",
                "Upper limit of the monthly wage on which contributions are calculated.",
                S, "All insured workers", "Social Insurance Law as amended", "-", SIO_URL,
                "BHD per month (0 = no cap applied)", "BHD", 0,
                "The current cap could not be verified. Enter the SIO figure to apply it.");
        review(BAHRAINISATION_TARGET, "Bahrainisation target",
                "Target percentage of Bahraini employees used by the dashboard indicator.",
                C, "Company", "LMRA Bahrainisation requirements", "-", LMRA_URL,
                "% of employees", "%", 25,
                "Bahrainisation percentages depend on the company's sector and LMRA rules. "
                + "Set the figure that applies to this company.");
    }

    /**
     * Name: getRuleMap
     * Purpose: Returns the rules keyed by key (used by tests).
     *
     * @return read-only map
     */
    public Map<String, LegalRule> getRuleMap() {
        return Collections.unmodifiableMap(rules);
    }
}
