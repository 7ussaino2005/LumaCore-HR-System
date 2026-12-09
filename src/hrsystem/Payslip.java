package hrsystem;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Name: Payslip
 * Purpose: Business-domain class holding one employee's calculated pay
 * for a month: basic salary, allowances, overtime, bonuses, legally
 * permitted deductions (unpaid leave, half-pay sick days, loan
 * instalments within Art. 44 limits, disciplinary deductions within
 * Art. 78 limits, employee social insurance), net pay and the employer's
 * social insurance cost. Values are frozen when the payroll is approved.
 *
 * @author Hussain Alaskari
 * @version 3.0
 */
public class Payslip implements Serializable {

    private static final long serialVersionUID = 1L;

    private final int employeeId;
    private final String employeeName;
    private final String departmentName;
    private final String nationality;
    private final String cpr;
    private final String iban;
    double basic;
    double housing;
    double transport;
    double social;
    double other;
    double overtimeHours;
    double overtimePay;
    double holidayPay;
    double bonus;
    double unpaidDays;
    double unpaidDeduction;
    double halfPaySickDays;
    double sickDeduction;
    double loanDeduction;
    double disciplinaryDeduction;
    double sioEmployee;
    double sioEmployer;
    double sioEos;
    private final ArrayList<String> notes = new ArrayList<>();

    /**
     * Name: Payslip Constructor
     * Purpose: Creates an empty payslip for an employee.
     *
     * @param employeeId employee ID
     * @param employeeName employee name
     * @param departmentName department name
     * @param nationality nationality label
     * @param cpr CPR number
     * @param iban IBAN for the Wages Protection System
     */
    public Payslip(int employeeId, String employeeName, String departmentName,
            String nationality, String cpr, String iban) {
        this.employeeId = employeeId;
        this.employeeName = HrRecords.optional(employeeName);
        this.departmentName = HrRecords.optional(departmentName);
        this.nationality = HrRecords.optional(nationality);
        this.cpr = HrRecords.optional(cpr);
        this.iban = HrRecords.optional(iban);
    }

    /**
     * Name: round
     * Purpose: Rounds an amount to fils (3 decimals).
     *
     * @param value the amount
     * @return the rounded amount
     */
    static double round(double value) {
        return Math.round(value * 1000.0) / 1000.0;
    }

    /**
     * Name: addNote
     * Purpose: Adds an explanatory note (e.g. a capped deduction).
     *
     * @param note the note
     */
    void addNote(String note) {
        if (note != null && !note.trim().isEmpty()) {
            notes.add(note.trim());
        }
    }

    /** @return employee ID */
    public int getEmployeeId() {
        return employeeId;
    }

    /** @return employee name */
    public String getEmployeeName() {
        return employeeName;
    }

    /** @return department name */
    public String getDepartmentName() {
        return departmentName;
    }

    /** @return nationality label */
    public String getNationality() {
        return nationality;
    }

    /** @return CPR */
    public String getCpr() {
        return cpr;
    }

    /** @return IBAN */
    public String getIban() {
        return iban;
    }

    /** @return basic salary */
    public double getBasic() {
        return basic;
    }

    /** @return housing allowance */
    public double getHousing() {
        return housing;
    }

    /** @return transport allowance */
    public double getTransport() {
        return transport;
    }

    /** @return social allowance */
    public double getSocial() {
        return social;
    }

    /** @return other allowances */
    public double getOther() {
        return other;
    }

    /** @return overtime hours */
    public double getOvertimeHours() {
        return overtimeHours;
    }

    /** @return overtime pay */
    public double getOvertimePay() {
        return overtimePay;
    }

    /** @return extra pay for rest-day / holiday work */
    public double getHolidayPay() {
        return holidayPay;
    }

    /** @return bonus */
    public double getBonus() {
        return bonus;
    }

    /** @return unpaid days */
    public double getUnpaidDays() {
        return unpaidDays;
    }

    /** @return unpaid-leave deduction */
    public double getUnpaidDeduction() {
        return unpaidDeduction;
    }

    /** @return half-pay sick days */
    public double getHalfPaySickDays() {
        return halfPaySickDays;
    }

    /** @return half-pay sick deduction */
    public double getSickDeduction() {
        return sickDeduction;
    }

    /** @return loan / advance deduction */
    public double getLoanDeduction() {
        return loanDeduction;
    }

    /** @return disciplinary deduction */
    public double getDisciplinaryDeduction() {
        return disciplinaryDeduction;
    }

    /** @return employee SIO contribution */
    public double getSioEmployee() {
        return sioEmployee;
    }

    /** @return employer SIO contribution */
    public double getSioEmployer() {
        return sioEmployer;
    }

    /** @return employer end-of-service contribution to SIO (expatriates) */
    public double getSioEos() {
        return sioEos;
    }

    /** @return read-only notes */
    public List<String> getNotes() {
        return Collections.unmodifiableList(notes);
    }

    /**
     * Name: getAllowances
     * Purpose: Total allowances.
     *
     * @return BHD
     */
    public double getAllowances() {
        return round(housing + transport + social + other);
    }

    /**
     * Name: getGross
     * Purpose: Gross earnings.
     *
     * @return BHD
     */
    public double getGross() {
        return round(basic + getAllowances() + overtimePay + holidayPay + bonus);
    }

    /**
     * Name: getTotalDeductions
     * Purpose: Total deductions from the employee's pay.
     *
     * @return BHD
     */
    public double getTotalDeductions() {
        return round(unpaidDeduction + sickDeduction + loanDeduction
                + disciplinaryDeduction + sioEmployee);
    }

    /**
     * Name: getNet
     * Purpose: Net pay transferred through the WPS.
     *
     * @return BHD (never negative)
     */
    public double getNet() {
        return round(Math.max(0, getGross() - getTotalDeductions()));
    }

    /**
     * Name: getEmployerCost
     * Purpose: Gross pay plus the employer's social insurance cost.
     *
     * @return BHD
     */
    public double getEmployerCost() {
        return round(getGross() + sioEmployer + sioEos);
    }
}
