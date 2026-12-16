package hrsystem;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Name: PayrollManager
 * Purpose: Business-logic class for monthly payroll. It builds payslips
 * from pay levels, allowances, attendance and leave; applies overtime and
 * premium rates (Arts. 54, 57, 64); applies only lawful deductions with
 * their legal caps (loans Art. 44, disciplinary deductions Arts. 75 and
 * 78); calculates social insurance contributions (rates flagged for
 * review); runs the approval workflow and produces the Wages Protection
 * System (WPS) file.
 *
 * @author Hussain Alaskari
 * @version 3.0
 */
public class PayrollManager {

    private final HrSystem system;
    private final PolicySettings policy;

    /**
     * Name: PayrollManager Constructor
     * Purpose: Creates the manager for a system.
     *
     * @param system the HR system
     */
    public PayrollManager(HrSystem system) {
        if (system == null) {
            throw new NullPointerException("System cannot be null.");
        }
        this.system = system;
        this.policy = system.getPolicy();
    }

    /**
     * Name: findRun
     * Purpose: Returns the payroll run of a month, or null.
     *
     * @param month the month
     * @return the run or null
     */
    public PayrollRun findRun(YearMonth month) {
        for (PayrollRun run : system.getPayrollRuns()) {
            if (run.getMonth().equals(month)) {
                return run;
            }
        }
        return null;
    }

    /**
     * Name: getRuns
     * Purpose: Returns all payroll runs, newest first.
     *
     * @return the runs
     */
    public List<PayrollRun> getRuns() {
        List<PayrollRun> runs = new ArrayList<>(system.getPayrollRuns());
        runs.sort(Comparator.comparing(PayrollRun::getMonth).reversed());
        return runs;
    }

    /**
     * Name: isPayable
     * Purpose: Tells whether an employee is paid for at least one day of a
     * month.
     *
     * @param employee the employee
     * @param month the month
     * @return true if payable
     */
    public boolean isPayable(Employee employee, YearMonth month) {
        EmployeeProfile p = employee.getProfile();
        if (p.getHireDate() != null && p.getHireDate().isAfter(month.atEndOfMonth())) {
            return false;
        }
        if (p.getSeparationDate() != null && p.getSeparationDate().isBefore(month.atDay(1))) {
            return false;
        }
        return p.getStatus() != HrTypes.EmploymentStatus.ARCHIVED
                && (p.getStatus().isEmployed() || p.getSeparationDate() != null);
    }

    /**
     * Name: calculate
     * Purpose: Calculates the payslip of one employee for a month.
     *
     * @param employee the employee
     * @param month the month
     * @return the payslip
     */
    public Payslip calculate(Employee employee, YearMonth month) {
        EmployeeProfile p = employee.getProfile();
        Department dept = system.getDepartmentOf(employee);
        Payslip s = new Payslip(employee.getEmployeeId(), employee.getFullName(),
                dept == null ? "Unassigned" : dept.getName(), p.getNationality() == null ? "Nationality not set" : p.getNationality().getLabel(),
                p.getCpr(), p.getIban());
        LocalDate first = month.atDay(1);
        LocalDate last = month.atEndOfMonth();
        LocalDate from = p.getHireDate() != null && p.getHireDate().isAfter(first) ? p.getHireDate() : first;
        LocalDate to = p.getSeparationDate() != null && p.getSeparationDate().isBefore(last)
                ? p.getSeparationDate() : last;
        double daysInMonth = month.lengthOfMonth();
        double factor = Math.max(0, HrDates.daysInclusive(from, to)) / daysInMonth;
        if (factor < 1) {
            s.addNote("Pro-rated: " + HrDates.daysInclusive(from, to) + " of " + (int) daysInMonth
                    + " days (" + HrDates.format(from) + " - " + HrDates.format(to) + ").");
        }
        s.basic = Payslip.round(employee.getMonthlyBasic() * factor);
        s.housing = Payslip.round(p.getHousingAllowance() * factor);
        s.transport = Payslip.round(p.getTransportAllowance() * factor);
        s.social = Payslip.round(p.getSocialAllowance() * factor);
        s.other = Payslip.round(p.getOtherAllowance() * factor);

        double divisor = policy.value(PolicySettings.DAYS_PER_MONTH);
        double grossMonthly = employee.getMonthlyGross();
        double dailyGross = grossMonthly / divisor;
        double hourly = dailyGross / Math.max(1, policy.value(PolicySettings.DAILY_HOURS));

        // Overtime and premium pay from attendance
        AttendanceManager.MonthSummary att = new AttendanceManager(system)
                .summarise(employee.getEmployeeId(), month);
        double dayPremium = policy.value(PolicySettings.OT_DAY_PREMIUM) / 100.0;
        double nightPremium = policy.value(PolicySettings.OT_NIGHT_PREMIUM) / 100.0;
        s.overtimeHours = att.getOvertimeDayHours() + att.getOvertimeNightHours();
        s.overtimePay = Payslip.round(att.getOvertimeDayHours() * hourly * (1 + dayPremium)
                + att.getOvertimeNightHours() * hourly * (1 + nightPremium));
        if (s.overtimeHours > 0) {
            s.addNote("Overtime: " + LegalRule.format(att.getOvertimeDayHours()) + " h day at +"
                    + LegalRule.format(dayPremium * 100) + "%, " + LegalRule.format(att.getOvertimeNightHours())
                    + " h night at +" + LegalRule.format(nightPremium * 100) + "% (Art. 54).");
        }
        double restPremium = policy.value(PolicySettings.REST_DAY_PREMIUM) / 100.0;
        double holidayPremium = policy.value(PolicySettings.HOLIDAY_PREMIUM) / 100.0;
        s.holidayPay = Payslip.round(att.getRestDayHours() * hourly * restPremium
                + att.getHolidayHours() * hourly * holidayPremium);
        if (s.holidayPay > 0) {
            s.addNote("Rest-day/holiday work: the day's wage is already in the monthly salary; the "
                    + "additional premium is paid (Arts. 57(b), 64).");
        }
        if (att.getCompensatoryHours() > 0) {
            s.addNote(LegalRule.format(att.getCompensatoryHours())
                    + " h of rest-day/holiday work compensated by a replacement day off, at the worker's choice.");
        }

        // Unpaid leave and absence (no wage for time not worked)
        LeaveManager leave = new LeaveManager(system);
        double unpaid = leave.unpaidLeaveDays(employee.getEmployeeId(), from, to);
        double[] sick = leave.sickTierDays(employee.getEmployeeId(), from, to);
        s.unpaidDays = unpaid + sick[2] + att.getAbsent();
        s.unpaidDeduction = Payslip.round(s.unpaidDays * dailyGross);
        if (att.getAbsent() > 0) {
            s.addNote(att.getAbsent() + " day(s) of unexcused absence deducted at the daily wage.");
        }
        s.halfPaySickDays = sick[1];
        s.sickDeduction = Payslip.round(sick[1] * dailyGross * 0.5);
        if (sick[1] + sick[2] > 0) {
            s.addNote("Sick leave beyond 15 days a year: " + LegalRule.format(sick[1])
                    + " day(s) at half pay, " + LegalRule.format(sick[2]) + " unpaid (Art. 65).");
        }

        // Disciplinary deductions (suspension with deduction), capped (Art. 78(4)/(5))
        double discDays = 0;
        for (DisciplinaryCase c : system.getDisciplinaryCases()) {
            if (c.getEmployeeId() == employee.getEmployeeId()
                    && c.getPenalty() == HrTypes.PenaltyType.SUSPENSION
                    && c.getDecisionDate() != null && YearMonth.from(c.getDecisionDate()).equals(month)
                    && c.getStatus() != HrTypes.CaseStatus.CLOSED_NO_ACTION) {
                discDays += c.getDeductionDays();
            }
        }
        double cap = policy.value(PolicySettings.FINE_MAX_DAYS_MONTH);
        if (discDays > cap) {
            s.addNote("Disciplinary deduction capped at " + LegalRule.format(cap)
                    + " days' wage in a month (Art. 78(4)).");
            discDays = cap;
        }
        s.disciplinaryDeduction = Payslip.round(discDays * employee.getStatutoryWageBase() / divisor);

        // Loans and advances, capped (Art. 44(a))
        double gross = s.getGross();
        double normal = 0;
        double housing = 0;
        for (HrRecords.SalaryAdvance a : p.getAdvances()) {
            if (a.getOutstanding() <= 0 || a.getDate().isAfter(last)) {
                continue;
            }
            double instalment = Math.min(a.getMonthlyInstalment(), a.getOutstanding());
            if (a.isHousingLoan()) {
                housing += instalment;
            } else {
                normal += instalment;
            }
        }
        double normalCap = gross * policy.value(PolicySettings.LOAN_DEDUCTION_PCT) / 100.0;
        double housingCap = gross * policy.value(PolicySettings.HOUSING_LOAN_PCT) / 100.0;
        if (normal > normalCap) {
            s.addNote("Loan/advance recovery reduced to " + LegalRule.format(policy.value(
                    PolicySettings.LOAN_DEDUCTION_PCT)) + "% of the wage (Art. 44(a)).");
            normal = normalCap;
        }
        if (housing > housingCap) {
            s.addNote("Housing loan recovery reduced to " + LegalRule.format(policy.value(
                    PolicySettings.HOUSING_LOAN_PCT)) + "% of the wage (Art. 44(a)).");
            housing = housingCap;
        }
        s.loanDeduction = Payslip.round(normal + housing);

        // Social insurance (rates NEED REVIEW - see PolicySettings)
        double sioBase = employee.getStatutoryWageBase() * factor;
        double capValue = policy.value(PolicySettings.SIO_WAGE_CAP);
        if (capValue > 0 && sioBase > capValue) {
            sioBase = capValue;
        }
        HrTypes.Nationality nat = p.getNationality();
        if (nat == HrTypes.Nationality.EXPATRIATE) {
            s.sioEmployee = Payslip.round(sioBase * policy.value(PolicySettings.SIO_EXP_EMPLOYEE_PCT) / 100.0);
            s.sioEmployer = Payslip.round(sioBase * policy.value(PolicySettings.SIO_EXP_EMPLOYER_PCT) / 100.0);
            if (!last.isBefore(policy.getSioEosStart())) {
                double years = p.getHireDate() == null ? 0 : HrDates.serviceYears(p.getHireDate(), last);
                String key = years < policy.value(PolicySettings.EOS_FIRST_YEARS)
                        ? PolicySettings.SIO_EOS_FIRST_PCT : PolicySettings.SIO_EOS_AFTER_PCT;
                s.sioEos = Payslip.round(sioBase * policy.value(key) / 100.0);
            }
        } else {
            s.sioEmployee = Payslip.round(sioBase * policy.value(PolicySettings.SIO_BH_EMPLOYEE_PCT) / 100.0);
            s.sioEmployer = Payslip.round(sioBase * policy.value(PolicySettings.SIO_BH_EMPLOYER_PCT) / 100.0);
            if (nat == null) {
                s.addNote("Nationality not recorded: Bahraini SIO rates applied. Set the nationality in the "
                        + "employee profile.");
            } else if (nat == HrTypes.Nationality.GCC) {
                s.addNote("GCC national: check the GCC insurance-protection extension rates of the home "
                        + "country (Bahraini rates used - needs review).");
            }
        }
        if (p.getIban().isEmpty()) {
            s.addNote("No IBAN recorded - this salary cannot be included in the WPS file.");
        }
        if (s.getTotalDeductions() > s.getGross()) {
            s.addNote("Deductions exceed gross pay; net pay set to zero - review manually.");
        }
        return s;
    }

    /**
     * Name: preview
     * Purpose: Calculates payslips for every payable employee without
     * saving anything.
     *
     * @param month the month
     * @return payslips
     */
    public List<Payslip> preview(YearMonth month) {
        List<Payslip> list = new ArrayList<>();
        List<Employee> employees = new ArrayList<>(system.getEmployees());
        employees.sort(Comparator.comparingInt(Employee::getEmployeeId));
        for (Employee e : employees) {
            if (isPayable(e, month)) {
                list.add(calculate(e, month));
            }
        }
        return list;
    }

    /**
     * Name: run
     * Purpose: Creates (or recalculates) the draft payroll of a month.
     *
     * @param month the month
     * @return the draft run
     * @throws SecurityException without MANAGE_PAYROLL
     * @throws IllegalStateException if the month is already approved, or is
     * in the future
     */
    public PayrollRun run(YearMonth month) {
        system.require(UserAccount.Permission.MANAGE_PAYROLL);
        LegalManager.checkPayRole(system, false);
        if (month == null) {
            throw new IllegalArgumentException("Choose a month.");
        }
        if (month.isAfter(YearMonth.from(HrDates.today()).plusMonths(1))) {
            throw new IllegalStateException("Payroll can only be prepared up to one month ahead.");
        }
        PayrollRun existing = findRun(month);
        if (existing != null && existing.getStatus() != HrTypes.PayrollStatus.DRAFT) {
            throw new IllegalStateException("The payroll for " + month + " is already "
                    + existing.getStatus().getLabel().toLowerCase() + " and cannot be recalculated.");
        }
        List<Payslip> slips = preview(month);
        if (slips.isEmpty()) {
            throw new IllegalStateException("No employees are payable for " + month + ".");
        }
        if (existing != null) {
            for (Payslip old : existing.getPayslips()) {
                Payslip fresh = null;
                for (Payslip s : slips) {
                    if (s.getEmployeeId() == old.getEmployeeId()) {
                        fresh = s;
                    }
                }
                if (fresh != null && old.getBonus() > 0) {
                    fresh.bonus = old.getBonus();
                    fresh.addNote("Bonus carried over from the previous draft.");
                }
            }
            system.payrollList().remove(existing);
        }
        PayrollRun run = new PayrollRun(month, slips, system.getCurrentUserName());
        if (existing != null) {
            run.keepEditorsOf(existing);
        }
        run.addEditor(system.getCurrentUser());
        system.payrollList().add(run);
        system.audit(existing == null ? "CREATE" : "UPDATE", "PAYROLL " + month,
                slips.size() + " payslips, net total " + LegalRule.format(run.getTotalNet()) + " BHD");
        return run;
    }

    /**
     * Name: setBonus
     * Purpose: Sets a bonus on a draft payslip.
     *
     * @param run the draft run
     * @param employeeId the employee
     * @param amount the bonus (BHD)
     * @param reason reason
     * @throws IllegalStateException if the run is not a draft
     * @throws IllegalArgumentException for an invalid amount
     */
    public void setBonus(PayrollRun run, int employeeId, double amount, String reason) {
        system.require(UserAccount.Permission.MANAGE_PAYROLL);
        if (run.getStatus() != HrTypes.PayrollStatus.DRAFT) {
            throw new IllegalStateException("Only a draft payroll can be changed.");
        }
        if (Double.isNaN(amount) || amount < 0 || amount > 100000) {
            throw new IllegalArgumentException("Enter a bonus between 0 and 100,000 BHD.");
        }
        Payslip slip = run.findPayslip(employeeId);
        if (slip == null) {
            throw new IllegalArgumentException("That employee is not in this payroll.");
        }
        slip.bonus = Payslip.round(amount);
        run.addEditor(system.getCurrentUser());
        slip.addNote("Bonus " + LegalRule.format(amount) + " BHD: " + HrRecords.optional(reason));
        system.audit("UPDATE", "PAYROLL " + run.getMonth(), "Bonus for " + slip.getEmployeeName()
                + " set to " + LegalRule.format(amount));
    }

    /**
     * Name: approve
     * Purpose: Approves a draft payroll and records the loan repayments.
     *
     * @param run the run
     * @throws SecurityException without APPROVE_PAYROLL
     */
    public void approve(PayrollRun run) {
        system.require(UserAccount.Permission.APPROVE_PAYROLL);
        LegalManager.checkPayRole(system, true);
        if (system.getCurrentUser() != null && run.wasEditedBy(system.getCurrentUser())) {
            system.audit("DENIED", "PAYROLL " + run.getMonth(), "Tried to approve a payroll they prepared or changed");
            throw new SecurityException("You prepared or changed this payroll, so another person must approve it "
                    + "(segregation of duties). A System Administrator, HR Manager or Payroll Officer can do this.");
        }
        run.approve(system.getCurrentUserName());
        for (Payslip slip : run.getPayslips()) {
            Employee e = system.findEmployee(slip.getEmployeeId());
            if (e == null || slip.getLoanDeduction() <= 0) {
                continue;
            }
            double left = slip.getLoanDeduction();
            for (HrRecords.SalaryAdvance a : e.getProfile().getAdvances()) {
                if (left <= 0) {
                    break;
                }
                double pay = Math.min(left, Math.min(a.getMonthlyInstalment(), a.getOutstanding()));
                if (pay > 0) {
                    a.recordRepayment(pay);
                    left -= pay;
                }
            }
        }
        system.audit("APPROVE", "PAYROLL " + run.getMonth(), "Net total "
                + LegalRule.format(run.getTotalNet()) + " BHD");
    }

    /**
     * Name: markPaid
     * Purpose: Marks an approved payroll as paid and records it in each
     * employee's timeline.
     *
     * @param run the run
     * @param date payment date
     */
    public void markPaid(PayrollRun run, LocalDate date) {
        system.require(UserAccount.Permission.MANAGE_PAYROLL);
        run.markPaid(date);
        String warning = date.isAfter(run.getWpsDueDate())
                ? " (late - compensation may be due under Art. 40(c))" : "";
        system.audit("UPDATE", "PAYROLL " + run.getMonth(), "Marked paid on "
                + HrDates.format(date) + warning);
    }

    /**
     * Name: deleteDraft
     * Purpose: Deletes a draft payroll.
     *
     * @param run the run
     * @throws IllegalStateException if the run is not a draft
     */
    public void deleteDraft(PayrollRun run) {
        system.require(UserAccount.Permission.MANAGE_PAYROLL);
        if (run.getStatus() != HrTypes.PayrollStatus.DRAFT) {
            throw new IllegalStateException("Approved and paid payrolls are kept as records.");
        }
        system.payrollList().remove(run);
        system.audit("DELETE", "PAYROLL " + run.getMonth(), "Draft deleted");
    }

    /**
     * Name: wpsRows
     * Purpose: Builds the rows of the salary transfer file for the Wages
     * Protection System. The exact bank file layout differs between banks
     * and is flagged for review; this is a generic CSV.
     *
     * @param run the run
     * @return rows including a header row
     */
    public List<String[]> wpsRows(PayrollRun run) {
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[] {"Employee ID", "CPR", "Employee Name", "IBAN", "Basic", "Allowances",
            "Deductions", "Net Salary", "Currency", "Salary Month"});
        for (Payslip s : run.getPayslips()) {
            rows.add(new String[] {String.format("EMP-%03d", s.getEmployeeId()), s.getCpr(),
                s.getEmployeeName(), s.getIban(), money(s.getBasic()), money(s.getAllowances()
                + s.getOvertimePay() + s.getHolidayPay() + s.getBonus()),
                money(s.getTotalDeductions()), money(s.getNet()), "BHD", run.getMonth().toString()});
        }
        return rows;
    }

    /**
     * Name: wpsProblems
     * Purpose: Lists payslips that cannot be paid through WPS.
     *
     * @param run the run
     * @return problems (empty if none)
     */
    public List<String> wpsProblems(PayrollRun run) {
        List<String> problems = new ArrayList<>();
        for (Payslip s : run.getPayslips()) {
            if (s.getIban().isEmpty()) {
                problems.add(s.getEmployeeName() + ": no IBAN");
            }
            if (s.getCpr().isEmpty()) {
                problems.add(s.getEmployeeName() + ": no CPR number");
            }
        }
        return problems;
    }

    /**
     * Name: money
     * Purpose: Formats an amount with 3 decimals (fils).
     *
     * @param value the amount
     * @return the text
     */
    public static String money(double value) {
        return String.format(java.util.Locale.ROOT, "%.3f", value);
    }
}
