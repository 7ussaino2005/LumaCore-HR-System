package hrsystem;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Name: Contract
 * Purpose: Business-domain class for an employment contract (Arts. 19-21,
 * 96-99): type, dates, probation, notice period and amendments. It
 * enforces the statutory limits from the policy settings, for example
 * that probation cannot exceed three months and notice cannot be less
 * than 30 days, and detects when a fixed-term contract must be treated
 * as indefinite (Art. 98).
 *
 * @author Hussain Alaskari
 * @version 3.0
 */
public class Contract implements Serializable {

    private static final long serialVersionUID = 1L;

    private HrTypes.ContractType type;
    private LocalDate startDate;
    private LocalDate endDate;
    private int probationMonths;
    private int noticeDays;
    private String jobTitle;
    private final ArrayList<HrRecords.ContractAmendment> amendments;
    private LocalDate firstFixedTermStart;
    private boolean probationAlreadyServed;

    /**
     * Name: Contract Constructor
     * Purpose: Creates a contract after checking it against the policy.
     *
     * @param type contract type
     * @param startDate start date
     * @param endDate end date (required for fixed-term), or null
     * @param probationMonths probation months (0 for none)
     * @param noticeDays notice period in days
     * @param jobTitle job title
     * @param policy the HR policy settings
     * @throws NullPointerException if type, start date or policy is null
     * @throws IllegalArgumentException if a value breaks a legal limit
     */
    public Contract(HrTypes.ContractType type, LocalDate startDate, LocalDate endDate,
            int probationMonths, int noticeDays, String jobTitle, PolicySettings policy) {
        this.amendments = new ArrayList<>();
        update(type, startDate, endDate, probationMonths, noticeDays, jobTitle, policy);
        this.firstFixedTermStart = type == HrTypes.ContractType.FIXED_TERM ? startDate : null;
    }

    /**
     * Name: validate
     * Purpose: Checks contract values against the legal limits.
     *
     * @param type contract type
     * @param startDate start date
     * @param endDate end date or null
     * @param probationMonths probation months
     * @param noticeDays notice days
     * @param policy policy settings
     * @return null if valid, otherwise the problem
     */
    public static String validate(HrTypes.ContractType type, LocalDate startDate,
            LocalDate endDate, int probationMonths, int noticeDays, PolicySettings policy) {
        if (type == null) {
            return "Select the contract type.";
        }
        if (startDate == null) {
            return "Enter the contract start date.";
        }
        if (type == HrTypes.ContractType.FIXED_TERM && endDate == null) {
            return "A fixed-term contract needs an end date (Art. 96).";
        }
        if (endDate != null && !endDate.isAfter(startDate)) {
            return "The end date must be after the start date.";
        }
        if (probationMonths < 0) {
            return "Probation cannot be negative.";
        }
        int maxProbation = policy.intValue(PolicySettings.PROBATION_MAX_MONTHS);
        if (probationMonths > maxProbation) {
            return "Probation cannot exceed " + maxProbation + " months (Art. 21(a)).";
        }
        int minNotice = policy.intValue(PolicySettings.NOTICE_MIN_DAYS);
        if (noticeDays < minNotice) {
            return "The notice period cannot be less than " + minNotice + " days (Art. 99(a)).";
        }
        if (noticeDays > 365) {
            return "Enter a notice period of 365 days or less.";
        }
        return null;
    }

    /**
     * Name: update
     * Purpose: Changes the contract terms after validating them.
     *
     * @param type contract type
     * @param startDate start date
     * @param endDate end date or null
     * @param probationMonths probation months
     * @param noticeDays notice days
     * @param jobTitle job title
     * @param policy policy settings
     * @throws NullPointerException if type, start date or policy is null
     * @throws IllegalArgumentException if a value breaks a legal limit
     */
    public final void update(HrTypes.ContractType type, LocalDate startDate,
            LocalDate endDate, int probationMonths, int noticeDays, String jobTitle,
            PolicySettings policy) {
        if (type == null || startDate == null || policy == null) {
            throw new NullPointerException("Contract type, start date and policy are required.");
        }
        String error = validate(type, startDate, endDate, probationMonths, noticeDays, policy);
        if (error != null) {
            throw new IllegalArgumentException(error);
        }
        if (probationAlreadyServed && probationMonths > 0 && this.probationMonths == 0) {
            throw new IllegalArgumentException(
                    "A worker may be placed on probation only once with the same employer (Art. 21(c)).");
        }
        this.type = type;
        this.startDate = startDate;
        this.endDate = type == HrTypes.ContractType.INDEFINITE ? null : endDate;
        this.probationMonths = probationMonths;
        this.noticeDays = noticeDays;
        this.jobTitle = HrRecords.optional(jobTitle);
    }

    /**
     * Name: renew
     * Purpose: Renews a fixed-term contract by express agreement (Art. 96(b)).
     * The probation period is not repeated (Art. 21(c)).
     *
     * @param newEndDate the new end date
     * @param by who recorded the renewal
     * @param policy policy settings
     * @throws IllegalStateException if the contract is not fixed-term
     * @throws IllegalArgumentException if the new end date is invalid
     */
    public void renew(LocalDate newEndDate, String by, PolicySettings policy) {
        if (type != HrTypes.ContractType.FIXED_TERM) {
            throw new IllegalStateException("Only fixed-term contracts can be renewed.");
        }
        if (newEndDate == null || !newEndDate.isAfter(endDate)) {
            throw new IllegalArgumentException("The new end date must be after the current end date.");
        }
        LocalDate old = endDate;
        endDate = newEndDate;
        probationAlreadyServed = true;
        probationMonths = 0;
        amendments.add(new HrRecords.ContractAmendment(HrDates.today(),
                "Renewed: end date changed from " + HrDates.format(old) + " to "
                + HrDates.format(newEndDate), by));
        if (exceedsFixedTermLimit(policy)) {
            amendments.add(new HrRecords.ContractAmendment(HrDates.today(),
                    "Total fixed-term duration exceeds "
                    + policy.intValue(PolicySettings.FIXED_TERM_MAX_YEARS)
                    + " years - the contract is treated as indefinite (Art. 98(3)).", by));
        }
    }

    /**
     * Name: addAmendment
     * Purpose: Records an amendment to the contract.
     *
     * @param amendment the amendment
     * @throws NullPointerException if amendment is null
     */
    public void addAmendment(HrRecords.ContractAmendment amendment) {
        if (amendment == null) {
            throw new NullPointerException("Amendment cannot be null.");
        }
        amendments.add(amendment);
    }

    /** @return the contract type */
    public HrTypes.ContractType getType() {
        return type;
    }

    /** @return the start date */
    public LocalDate getStartDate() {
        return startDate;
    }

    /** @return the end date or null */
    public LocalDate getEndDate() {
        return endDate;
    }

    /** @return probation months */
    public int getProbationMonths() {
        return probationMonths;
    }

    /** @return notice days */
    public int getNoticeDays() {
        return noticeDays;
    }

    /** @return job title */
    public String getJobTitle() {
        return jobTitle;
    }

    /** @return read-only list of amendments */
    public List<HrRecords.ContractAmendment> getAmendments() {
        return Collections.unmodifiableList(amendments);
    }

    /**
     * Name: getProbationEnd
     * Purpose: Returns the last day of probation.
     *
     * @return the date, or null if there is no probation
     */
    public LocalDate getProbationEnd() {
        return probationMonths <= 0 ? null : startDate.plusMonths(probationMonths).minusDays(1);
    }

    /**
     * Name: isInProbation
     * Purpose: Tells whether a date falls within probation.
     *
     * @param date the date
     * @return true during probation
     */
    public boolean isInProbation(LocalDate date) {
        LocalDate end = getProbationEnd();
        return end != null && !date.isBefore(startDate) && !date.isAfter(end);
    }

    /**
     * Name: exceedsFixedTermLimit
     * Purpose: Checks Art. 98: a fixed-term contract running (with
     * renewals) for more than five years is treated as indefinite.
     *
     * @param policy policy settings
     * @return true if the limit is exceeded
     */
    public boolean exceedsFixedTermLimit(PolicySettings policy) {
        if (type != HrTypes.ContractType.FIXED_TERM || endDate == null) {
            return false;
        }
        LocalDate first = firstFixedTermStart != null ? firstFixedTermStart : startDate;
        return endDate.isAfter(first.plusYears(
                policy.intValue(PolicySettings.FIXED_TERM_MAX_YEARS)));
    }

    /**
     * Name: isExpiredWithoutRenewal
     * Purpose: Checks Art. 98(4): work continuing after the end date
     * without express renewal makes the contract indefinite.
     *
     * @param stillEmployed true if the employee is still working
     * @return true if the contract has passed its end date
     */
    public boolean isExpiredWithoutRenewal(boolean stillEmployed) {
        return stillEmployed && type == HrTypes.ContractType.FIXED_TERM && endDate != null
                && endDate.isBefore(HrDates.today());
    }

    /**
     * Name: daysToExpiry
     * Purpose: Days until a fixed-term contract ends.
     *
     * @return days, or Long.MAX_VALUE for open-ended contracts
     */
    public long daysToExpiry() {
        return endDate == null ? Long.MAX_VALUE : HrDates.daysUntil(endDate);
    }

    /**
     * Name: convertToIndefinite
     * Purpose: Converts the contract to indefinite as required by Art. 98.
     *
     * @param by who recorded the change
     */
    public void convertToIndefinite(String by) {
        if (type == HrTypes.ContractType.INDEFINITE) {
            return;
        }
        type = HrTypes.ContractType.INDEFINITE;
        endDate = null;
        amendments.add(new HrRecords.ContractAmendment(HrDates.today(),
                "Converted to an indefinite-term contract (Art. 98).", by));
    }
}
