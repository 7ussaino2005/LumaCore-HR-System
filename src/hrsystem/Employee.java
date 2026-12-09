package hrsystem;

import java.io.Serializable;

/**
 * Name: Employee
 * Purpose: Business-domain class that represents and stores the
 * information about one employee in the HR system: ID, first name,
 * last name, gender, living address and pay level.
 *
 * @author Hussain Alaskari
 * @version 2.0
 */
public class Employee implements Serializable {

    private static final long serialVersionUID = 2L;

    /** Unique ID allocated by the system; never changes or re-used. */
    private final int employeeId;

    /** Employee's first name. */
    private String firstName;

    /** Employee's surname / family name. */
    private String lastName;

    /** Employee's gender: 'M' or 'F'. */
    private char gender;

    /** Employee's living address. */
    private String address;

    /** Employee's pay level on the company pay scale (1 to 8). */
    private int payLevel;

    /**
     * Extended HR file (Bahrain HR modules). Null in data saved by
     * version 2; created on first use so old files still load.
     */
    private EmployeeProfile profile;

    /**
     * Name: Employee Constructor
     * Purpose: Creates a new employee with personal information and
     * a pay level. All data is validated before it is stored.
     *
     * @param employeeId unique ID of the employee (greater than 0)
     * @param firstName employee's first name
     * @param lastName employee's last name
     * @param gender employee's gender, M or F
     * @param address employee's residential address
     * @param payLevel employee's pay level, from 1 to 8
     * @throws NullPointerException if a text value is null
     * @throws IllegalArgumentException if any information is invalid
     */
    public Employee(int employeeId, String firstName, String lastName,
            char gender, String address, int payLevel) {

        if (employeeId <= 0) {
            throw new IllegalArgumentException(
                    "Employee ID must be greater than zero.");
        }

        this.employeeId = employeeId;
        setFirstName(firstName);
        setLastName(lastName);
        setGender(gender);
        setAddress(address);
        setPayLevel(payLevel);
    }

    /**
     * Name: getEmployeeId
     * Purpose: Returns the unique employee ID.
     *
     * @return employee ID
     */
    public int getEmployeeId() {
        return employeeId;
    }

    /**
     * Name: getFormattedId
     * Purpose: Returns the employee ID as shown to users, e.g. "EMP-1001".
     *
     * @return the formatted employee ID
     */
    public String getFormattedId() {
        return "EMP-" + employeeId;
    }

    /**
     * Name: getFirstName
     * Purpose: Returns the employee's first name.
     *
     * @return employee's first name
     */
    public String getFirstName() {
        return firstName;
    }

    /**
     * Name: getLastName
     * Purpose: Returns the employee's last name.
     *
     * @return employee's last name
     */
    public String getLastName() {
        return lastName;
    }

    /**
     * Name: getFullName
     * Purpose: Returns the first name and last name together.
     *
     * @return employee's full name
     */
    public String getFullName() {
        return firstName + " " + lastName;
    }

    /**
     * Name: getInitials
     * Purpose: Returns the employee's initials, e.g. "AA" for Ali Ahmed.
     *
     * @return the upper-case initials
     */
    public String getInitials() {
        return ("" + firstName.charAt(0) + lastName.charAt(0)).toUpperCase();
    }

    /**
     * Name: getGender
     * Purpose: Returns the employee's gender.
     *
     * @return M or F
     */
    public char getGender() {
        return gender;
    }

    /**
     * Name: getGenderText
     * Purpose: Returns the gender as a word.
     *
     * @return "Male" or "Female"
     */
    public String getGenderText() {
        return gender == 'M' ? "Male" : "Female";
    }

    /**
     * Name: getAddress
     * Purpose: Returns the employee's address.
     *
     * @return employee's residential address
     */
    public String getAddress() {
        return address;
    }

    /**
     * Name: getPayLevel
     * Purpose: Returns the employee's pay level.
     *
     * @return pay level from 1 to 8
     */
    public int getPayLevel() {
        return payLevel;
    }

    /**
     * Name: getAnnualPay
     * Purpose: Returns the employee's annual salary according to the
     * company pay scale.
     *
     * @return annual salary in BD
     */
    public double getAnnualPay() {
        return PayScale.getAnnualAmount(payLevel);
    }

    /**
     * Name: getFortnightlyPay
     * Purpose: Returns the amount paid to the employee every fortnight
     * (1/26th of the annual salary).
     *
     * @return fortnightly pay in BD
     */
    public double getFortnightlyPay() {
        return PayScale.getFortnightlyAmount(payLevel);
    }

    /**
     * Name: getProfile
     * Purpose: Returns the extended HR file of the employee, creating an
     * empty one the first time (for data saved by an older version).
     *
     * @return the profile (never null)
     */
    public EmployeeProfile getProfile() {
        if (profile == null) {
            profile = new EmployeeProfile();
        }
        return profile;
    }

    /**
     * Name: hasProfileDetails
     * Purpose: Tells whether extended HR details have been recorded.
     *
     * @return true if a profile exists with at least a hire date or CPR
     */
    public boolean hasProfileDetails() {
        return profile != null && (profile.getHireDate() != null
                || !profile.getCpr().isEmpty());
    }

    /**
     * Name: getMonthlyBasic
     * Purpose: Returns the monthly basic salary derived from the pay
     * scale (annual amount / 12), rounded to the fils (3 decimals).
     *
     * @return monthly basic salary in BHD
     */
    public double getMonthlyBasic() {
        return Math.round(getAnnualPay() / 12.0 * 1000.0) / 1000.0;
    }

    /**
     * Name: getMonthlyGross
     * Purpose: Returns the monthly basic salary plus all allowances.
     *
     * @return monthly gross pay in BHD
     */
    public double getMonthlyGross() {
        return Math.round((getMonthlyBasic() + getProfile().getTotalAllowances())
                * 1000.0) / 1000.0;
    }

    /**
     * Name: getStatutoryWageBase
     * Purpose: Returns the wage used for end-of-service, leave
     * encashment and notice compensation: last basic wage plus the
     * social allowance, if any (Art. 47).
     *
     * @return monthly wage base in BHD
     */
    public double getStatutoryWageBase() {
        return Math.round((getMonthlyBasic() + getProfile().getSocialAllowance())
                * 1000.0) / 1000.0;
    }

    /**
     * Name: getStatus
     * Purpose: Returns the employment status.
     *
     * @return the status
     */
    public HrTypes.EmploymentStatus getStatus() {
        return getProfile().getStatus();
    }

    /**
     * Name: setFirstName
     * Purpose: Changes the employee's first name.
     *
     * @param firstName new first name
     * @throws NullPointerException if the first name is null
     * @throws IllegalArgumentException if the first name is invalid
     */
    public void setFirstName(String firstName) {
        if (firstName == null) {
            throw new NullPointerException("First name cannot be null.");
        }
        String error = Validator.checkPersonName(firstName, "First name");
        if (error != null) {
            throw new IllegalArgumentException(error + ".");
        }
        this.firstName = Validator.normaliseSpaces(firstName);
    }

    /**
     * Name: setLastName
     * Purpose: Changes the employee's last name.
     *
     * @param lastName new last name
     * @throws NullPointerException if the last name is null
     * @throws IllegalArgumentException if the last name is invalid
     */
    public void setLastName(String lastName) {
        if (lastName == null) {
            throw new NullPointerException("Last name cannot be null.");
        }
        String error = Validator.checkPersonName(lastName, "Last name");
        if (error != null) {
            throw new IllegalArgumentException(error + ".");
        }
        this.lastName = Validator.normaliseSpaces(lastName);
    }

    /**
     * Name: setGender
     * Purpose: Changes the employee's gender.
     *
     * @param gender new gender, M or F (lower case is accepted)
     * @throws IllegalArgumentException if gender is not M or F
     */
    public void setGender(char gender) {
        if (Validator.checkGender(gender) != null) {
            throw new IllegalArgumentException("Gender must be M or F.");
        }
        this.gender = Character.toUpperCase(gender);
    }

    /**
     * Name: setAddress
     * Purpose: Changes the employee's residential address.
     *
     * @param address new residential address
     * @throws NullPointerException if the address is null
     * @throws IllegalArgumentException if the address is invalid
     */
    public void setAddress(String address) {
        if (address == null) {
            throw new NullPointerException("Address cannot be null.");
        }
        String error = Validator.checkAddress(address);
        if (error != null) {
            throw new IllegalArgumentException(error + ".");
        }
        this.address = Validator.normaliseSpaces(address);
    }

    /**
     * Name: setPayLevel
     * Purpose: Changes the employee's pay level.
     *
     * @param payLevel new pay level from 1 to 8
     * @throws IllegalArgumentException if the pay level is outside 1 to 8
     */
    public void setPayLevel(int payLevel) {
        if (!PayScale.isValidLevel(payLevel)) {
            throw new IllegalArgumentException(
                    "Pay level must be between 1 and 8.");
        }
        this.payLevel = payLevel;
    }

    /**
     * Name: toString
     * Purpose: Returns the full name and ID, used in drop-down lists.
     *
     * @return e.g. "Ali Ahmed (EMP-1001)"
     */
    @Override
    public String toString() {
        return getFullName() + " (" + getFormattedId() + ")";
    }
}
