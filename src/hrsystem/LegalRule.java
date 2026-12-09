package hrsystem;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * Name: LegalRule
 * Purpose: Business-domain class describing one configurable legal rule
 * or HR policy parameter (for example the minimum notice period). It
 * records where the rule comes from (law, article, official source),
 * when it was last verified, how it is calculated, and the statutory
 * minimum and maximum, so a company policy can never fall below a
 * mandatory employee protection.
 *
 * @author Hussain Alaskari
 * @version 3.0
 */
public class LegalRule implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String key;
    private final String name;
    private final String description;
    private final HrTypes.RuleCategory category;
    private final String appliesTo;
    private final String law;
    private final String article;
    private final String source;
    private final LocalDate effectiveDate;
    private LocalDate verifiedDate;
    private final String method;
    private final String unit;
    private final Double statutoryMin;
    private final Double statutoryMax;
    private final double statutoryValue;
    private double value;
    private HrTypes.Verification verification;
    private String reviewNote;

    /**
     * Name: LegalRule Constructor
     * Purpose: Creates a rule. The current value starts at the statutory
     * (default) value.
     *
     * @param key unique key used by the calculations
     * @param name short rule name
     * @param description legal description
     * @param category category of the rule
     * @param appliesTo employee category the rule applies to
     * @param law the law or regulation
     * @param article article number(s)
     * @param source official source reference (URL)
     * @param effectiveDate date the rule took effect, or null
     * @param verifiedDate date last verified, or null
     * @param method calculation method in words
     * @param unit unit of the value, e.g. "days"
     * @param defaultValue statutory / default value
     * @param statutoryMin minimum allowed value, or null
     * @param statutoryMax maximum allowed value, or null
     * @param verification verification status
     * @param reviewNote note explaining any doubt, or null
     * @throws NullPointerException if key, name or category is null
     */
    public LegalRule(String key, String name, String description,
            HrTypes.RuleCategory category, String appliesTo, String law,
            String article, String source, LocalDate effectiveDate,
            LocalDate verifiedDate, String method, String unit,
            double defaultValue, Double statutoryMin, Double statutoryMax,
            HrTypes.Verification verification, String reviewNote) {
        if (key == null || name == null || category == null) {
            throw new NullPointerException("Rule key, name and category are required.");
        }
        this.key = key;
        this.name = name;
        this.description = description;
        this.category = category;
        this.appliesTo = appliesTo;
        this.law = law;
        this.article = article;
        this.source = source;
        this.effectiveDate = effectiveDate;
        this.verifiedDate = verifiedDate;
        this.method = method;
        this.unit = unit;
        this.statutoryValue = defaultValue;
        this.value = defaultValue;
        this.statutoryMin = statutoryMin;
        this.statutoryMax = statutoryMax;
        this.verification = verification;
        this.reviewNote = reviewNote;
    }

    /**
     * Name: getKey
     * Purpose: Returns the unique key.
     *
     * @return the key
     */
    public String getKey() {
        return key;
    }

    /**
     * Name: getName
     * Purpose: Returns the rule name.
     *
     * @return the name
     */
    public String getName() {
        return name;
    }

    /**
     * Name: getDescription
     * Purpose: Returns the legal description.
     *
     * @return the description
     */
    public String getDescription() {
        return description;
    }

    /**
     * Name: getCategory
     * Purpose: Returns the rule category.
     *
     * @return the category
     */
    public HrTypes.RuleCategory getCategory() {
        return category;
    }

    /**
     * Name: getAppliesTo
     * Purpose: Returns the employee category the rule applies to.
     *
     * @return applicable employees
     */
    public String getAppliesTo() {
        return appliesTo;
    }

    /**
     * Name: getLaw
     * Purpose: Returns the law or regulation.
     *
     * @return the law
     */
    public String getLaw() {
        return law;
    }

    /**
     * Name: getArticle
     * Purpose: Returns the article reference.
     *
     * @return the article
     */
    public String getArticle() {
        return article;
    }

    /**
     * Name: getSource
     * Purpose: Returns the official source reference.
     *
     * @return the source
     */
    public String getSource() {
        return source;
    }

    /**
     * Name: getEffectiveDate
     * Purpose: Returns the effective date.
     *
     * @return the date or null
     */
    public LocalDate getEffectiveDate() {
        return effectiveDate;
    }

    /**
     * Name: getVerifiedDate
     * Purpose: Returns the date the rule was last verified.
     *
     * @return the date or null
     */
    public LocalDate getVerifiedDate() {
        return verifiedDate;
    }

    /**
     * Name: getMethod
     * Purpose: Returns the calculation method.
     *
     * @return the method
     */
    public String getMethod() {
        return method;
    }

    /**
     * Name: getUnit
     * Purpose: Returns the unit of the value.
     *
     * @return the unit
     */
    public String getUnit() {
        return unit;
    }

    /**
     * Name: getStatutoryMin
     * Purpose: Returns the minimum allowed value.
     *
     * @return the minimum or null
     */
    public Double getStatutoryMin() {
        return statutoryMin;
    }

    /**
     * Name: getStatutoryMax
     * Purpose: Returns the maximum allowed value.
     *
     * @return the maximum or null
     */
    public Double getStatutoryMax() {
        return statutoryMax;
    }

    /**
     * Name: getStatutoryValue
     * Purpose: Returns the statutory (default) value.
     *
     * @return the default value
     */
    public double getStatutoryValue() {
        return statutoryValue;
    }

    /**
     * Name: getValue
     * Purpose: Returns the value currently used by the calculations.
     *
     * @return the value
     */
    public double getValue() {
        return value;
    }

    /**
     * Name: getVerification
     * Purpose: Returns the verification status.
     *
     * @return the status
     */
    public HrTypes.Verification getVerification() {
        return verification;
    }

    /**
     * Name: getReviewNote
     * Purpose: Returns the note explaining any doubt.
     *
     * @return the note or null
     */
    public String getReviewNote() {
        return reviewNote;
    }

    /**
     * Name: checkValue
     * Purpose: Checks whether a value is allowed by the statutory limits.
     *
     * @param newValue the proposed value
     * @return null if allowed, otherwise the reason it is not
     */
    public String checkValue(double newValue) {
        if (Double.isNaN(newValue) || Double.isInfinite(newValue) || newValue < 0) {
            return "Enter a valid non-negative number.";
        }
        if (statutoryMin != null && newValue < statutoryMin) {
            return name + " cannot be set below the statutory minimum of "
                    + format(statutoryMin) + " " + unit + " (" + article + ").";
        }
        if (statutoryMax != null && newValue > statutoryMax) {
            return name + " cannot exceed the statutory maximum of "
                    + format(statutoryMax) + " " + unit + " (" + article + ").";
        }
        return null;
    }

    /**
     * Name: setValue
     * Purpose: Changes the value used by the calculations.
     *
     * @param newValue the new value
     * @throws IllegalArgumentException if the value breaks a statutory limit
     */
    public void setValue(double newValue) {
        String error = checkValue(newValue);
        if (error != null) {
            throw new IllegalArgumentException(error);
        }
        this.value = newValue;
    }

    /**
     * Name: markVerified
     * Purpose: Records that HR has verified the rule against the
     * official source on a date.
     *
     * @param date the verification date
     * @param note an optional note
     * @throws NullPointerException if date is null
     */
    public void markVerified(LocalDate date, String note) {
        if (date == null) {
            throw new NullPointerException("Verification date cannot be null.");
        }
        this.verifiedDate = date;
        this.verification = HrTypes.Verification.VERIFIED;
        if (note != null && !note.trim().isEmpty()) {
            this.reviewNote = note.trim();
        }
    }

    /**
     * Name: isCustomised
     * Purpose: Tells whether the company has changed the value from the
     * statutory default (for example a more generous leave policy).
     *
     * @return true if the value differs from the statutory default
     */
    public boolean isCustomised() {
        return Math.abs(value - statutoryValue) > 0.0001;
    }

    /**
     * Name: format
     * Purpose: Formats a number without unnecessary decimals.
     *
     * @param number the number
     * @return the text
     */
    public static String format(double number) {
        if (Math.abs(number - Math.rint(number)) < 0.0001) {
            return String.valueOf((long) Math.rint(number));
        }
        return String.valueOf(Math.round(number * 100.0) / 100.0);
    }

    /**
     * Name: getDisplayValue
     * Purpose: Returns the value with its unit.
     *
     * @return e.g. "30 days"
     */
    public String getDisplayValue() {
        return format(value) + " " + unit;
    }

    @Override
    public String toString() {
        return name;
    }
}
