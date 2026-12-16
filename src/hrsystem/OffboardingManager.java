package hrsystem;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Name: OffboardingManager
 * Purpose: Business-logic class for resignations and terminations. It
 * checks the separation against the law (probation Art. 21, notice
 * Arts. 99-100, no termination during leave Art. 102, maternity Art. 33,
 * sickness Art. 117, summary dismissal Art. 107), manages the clearance
 * checklist, calculates the final settlement (wage base Art. 47, leave
 * balance Art. 59(d), notice pay Art. 99(b), compensation Arts. 110-111,
 * death grant Art. 113, end-of-service indemnity Art. 116, loans
 * Art. 44(c)) and its due date (Art. 40(b)(4)), and issues the
 * employment certificate.
 *
 * @author Hussain Alaskari
 * @version 3.0
 */
public class OffboardingManager {

    private final HrSystem system;
    private final PolicySettings policy;

    /**
     * Name: OffboardingManager Constructor
     * Purpose: Creates the manager for a system.
     *
     * @param system the HR system
     */
    public OffboardingManager(HrSystem system) {
        if (system == null) {
            throw new NullPointerException("System cannot be null.");
        }
        this.system = system;
        this.policy = system.getPolicy();
    }

    /**
     * Name: findOpenCase
     * Purpose: Returns the open separation case of an employee, or null.
     *
     * @param employeeId the employee
     * @return the case or null
     */
    public OffboardingCase findOpenCase(int employeeId) {
        for (OffboardingCase c : system.getOffboardingCases()) {
            if (c.getEmployeeId() == employeeId && (c.getStage() == OffboardingCase.Stage.IN_PROGRESS
                    || c.getStage() == OffboardingCase.Stage.SETTLEMENT_READY)) {
                return c;
            }
        }
        return null;
    }

    /**
     * Name: check
     * Purpose: Checks a planned separation and returns warnings. Hard
     * legal breaches throw an exception instead.
     *
     * @param employee the employee
     * @param type separation type
     * @param noticeDate notice (or decision) date
     * @param lastDay last working day
     * @param summaryGround Art. 107 ground (1-11) for summary dismissal
     * @param noticeServed true if the notice period is worked or honoured
     * @return warnings
     * @throws IllegalArgumentException if the separation is unlawful as entered
     */
    public List<String> check(Employee employee, HrTypes.SeparationType type, LocalDate noticeDate,
            LocalDate lastDay, int summaryGround, boolean noticeServed) {
        List<String> w = new ArrayList<>();
        if (type == null || noticeDate == null || lastDay == null) {
            throw new IllegalArgumentException("Choose the separation type and both dates.");
        }
        if (lastDay.isBefore(noticeDate)) {
            throw new IllegalArgumentException("The last working day cannot be before the notice date.");
        }
        EmployeeProfile p = employee.getProfile();
        if (!p.getStatus().isEmployed()) {
            throw new IllegalArgumentException(employee.getFullName() + " is not currently employed.");
        }
        Contract contract = p.getContract();
        boolean byEmployer = type == HrTypes.SeparationType.TERMINATION_WITH_NOTICE
                || type == HrTypes.SeparationType.SUMMARY_DISMISSAL
                || type == HrTypes.SeparationType.PROBATION_TERMINATION
                || type == HrTypes.SeparationType.UNJUSTIFIED_TERMINATION
                || type == HrTypes.SeparationType.CLOSURE;
        long noticeGiven = HrDates.daysInclusive(noticeDate, lastDay) - 1;
        int noticeRequired = contract == null ? policy.intValue(PolicySettings.NOTICE_MIN_DAYS)
                : Math.max(contract.getNoticeDays(), policy.intValue(PolicySettings.NOTICE_MIN_DAYS));
        switch (type) {
            case PROBATION_TERMINATION: {
                if (contract == null || !contract.isInProbation(noticeDate)) {
                    throw new IllegalArgumentException("The employee is not in a probation period on "
                            + "the notice date (Art. 21).");
                }
                int min = policy.intValue(PolicySettings.PROBATION_NOTICE_DAYS);
                if (noticeGiven < min) {
                    throw new IllegalArgumentException("During probation either party must give at "
                            + "least " + min + " day's notice (Art. 21(b)).");
                }
                break;
            }
            case SUMMARY_DISMISSAL:
                if (summaryGround < 1 || summaryGround > 11) {
                    throw new IllegalArgumentException("Choose the Art. 107 ground (1-11) that "
                            + "justifies dismissal without notice.");
                }
                if (summaryGround == 4) {
                    AttendanceManager att = new AttendanceManager(system);
                    if (att.absenceWarning(employee.getEmployeeId(), noticeDate.getYear()) == null) {
                        w.add("Ground 4 (absence): attendance records do not show more than 20 "
                                + "intermittent or 10 consecutive unexcused absences this year.");
                    }
                    w.add("Ground 4 requires a prior written warning after 10 intermittent or 5 "
                            + "consecutive days of absence (Art. 107(4)).");
                }
                if (summaryGround == 2) {
                    w.add("Ground 2 requires the authorities to be informed within two working days of "
                            + "learning of the serious loss (Art. 107(2)).");
                }
                w.add("Disciplinary dismissal must follow the investigation procedure (Arts. 76, 108).");
                break;
            case RESIGNATION:
            case TERMINATION_WITH_NOTICE:
            case UNJUSTIFIED_TERMINATION:
            case CLOSURE:
                if (contract != null && contract.isInProbation(noticeDate)) {
                    w.add("The employee is still in probation - consider 'Termination during "
                            + "Probation' (Art. 21).");
                }
                if (noticeServed && noticeGiven < noticeRequired) {
                    throw new IllegalArgumentException("The notice period is " + noticeRequired
                            + " days but only " + noticeGiven + " days are given. Untick 'notice served' "
                            + "to pay (or recover) wages in lieu (Art. 99(b)).");
                }
                if (!noticeServed) {
                    w.add(type == HrTypes.SeparationType.RESIGNATION
                            ? "Notice not served by the employee. The employer may waive it "
                            + "(Art. 103); compensation can only be claimed through the court (Art. 112)."
                            : "Notice not served - wages for the notice period are added to the "
                            + "settlement (Art. 99(b)).");
                }
                break;
            case CONTRACT_EXPIRY:
                if (contract == null || contract.getType() != HrTypes.ContractType.FIXED_TERM) {
                    throw new IllegalArgumentException("Contract expiry applies only to fixed-term contracts.");
                }
                if (contract.getEndDate() != null && lastDay.isBefore(contract.getEndDate())) {
                    w.add("The last day is before the contract end date ("
                            + HrDates.format(contract.getEndDate()) + "): early termination by the "
                            + "employer may require compensation for the remaining period (Art. 111(c)).");
                }
                break;
            case RETIREMENT:
                if (p.getDateOfBirth() == null
                        || HrDates.age(p.getDateOfBirth(), lastDay)
                        < policy.intValue(PolicySettings.RETIREMENT_AGE)) {
                    w.add("The employee has not reached " + policy.intValue(PolicySettings.RETIREMENT_AGE)
                            + " on the last day, or the date of birth is missing (Art. 115).");
                }
                break;
            default:
                break;
        }
        if (byEmployer) {
            LeaveManager leave = new LeaveManager(system);
            LeaveRequest onLeave = leave.getLeaveOn(employee.getEmployeeId(), noticeDate);
            if (onLeave != null) {
                if (onLeave.getType() == HrTypes.LeaveType.MATERNITY
                        || onLeave.getType() == HrTypes.LeaveType.MATERNITY_UNPAID) {
                    throw new IllegalArgumentException("A female worker may not be dismissed during "
                            + "maternity leave (Art. 33).");
                }
                if (type != HrTypes.SeparationType.SUMMARY_DISMISSAL) {
                    throw new IllegalArgumentException("The employee is on " + onLeave.getType().getLabel()
                            + " on the notice date. The contract may not be terminated during leave and "
                            + "notice runs only from the day after the leave ends (Art. 102).");
                }
            }
            for (LeaveRequest r : leave.requestsOf(employee.getEmployeeId())) {
                if (r.getType() == HrTypes.LeaveType.SICK && r.getStatus() == HrTypes.ApprovalStatus.APPROVED
                        && !r.getEndDate().isBefore(noticeDate.minusDays(30))) {
                    w.add("Recent sick leave: a contract may not be ended because of sickness until "
                            + "sick and annual leave are exhausted, with 15 days' notice (Art. 117).");
                    break;
                }
            }
            w.add("Termination must not be for a reason listed in Art. 104 (e.g. pregnancy, union "
                    + "activity, a complaint, or taking legal leave), or it is arbitrary dismissal.");
        }
        if (type == HrTypes.SeparationType.UNJUSTIFIED_TERMINATION) {
            w.add("Compensation under Art. 111 is added to the settlement.");
        }
        return w;
    }

    /**
     * Name: checkClosure
     * Purpose: Checks the Art. 110 rule: the Ministry of Labour must be told
     * at least 30 days before the employee receives the notice.
     *
     * @param ministryTold the day the Ministry was told
     * @param noticeDate the day of the employee's notice
     * @throws IllegalArgumentException if the Ministry was not told in time
     */
    static void checkClosure(LocalDate ministryTold, LocalDate noticeDate) {
        if (ministryTold == null) {
            throw new IllegalArgumentException("Enter the date the Ministry of Labour was told (Art. 110).");
        }
        if (noticeDate.isBefore(ministryTold.plusDays(30))) {
            throw new IllegalArgumentException("The Ministry must be told at least 30 days before the employee. "
                    + "The earliest notice date is " + HrDates.format(ministryTold.plusDays(30)) + " (Art. 110).");
        }
    }

    /**
     * Name: startClosure
     * Purpose: Opens a separation case for closure or downsizing.
     *
     * @param employeeId the employee
     * @param ministryTold the day the Ministry was told
     * @param noticeDate the day of the employee's notice
     * @param lastDay last working day
     * @param reason the reason given to the Ministry
     * @param noticeServed true if the notice period is worked
     * @return the new case
     */
    public OffboardingCase startClosure(int employeeId, LocalDate ministryTold, LocalDate noticeDate, LocalDate lastDay,
            String reason, boolean noticeServed) {
        checkClosure(ministryTold, noticeDate);
        return open(employeeId, HrTypes.SeparationType.CLOSURE, noticeDate, lastDay, "Ministry told on "
                + HrDates.format(ministryTold) + ". " + HrRecords.optional(reason), 0, noticeServed, false);
    }

    /**
     * Name: start
     * Purpose: Starts a separation case and moves the employee to the
     * notice period.
     *
     * @param employeeId the employee
     * @param type separation type
     * @param noticeDate notice date
     * @param lastDay last working day
     * @param reason reason
     * @param summaryGround Art. 107 ground, or 0
     * @param noticeServed true if notice is served
     * @param arbitrary true if the termination is arbitrary (Arts. 104-105)
     * @return the case
     * @throws SecurityException without EDIT_EMPLOYEES
     * @throws IllegalArgumentException if not allowed
     */
    public OffboardingCase start(int employeeId, HrTypes.SeparationType type, LocalDate noticeDate,
            LocalDate lastDay, String reason, int summaryGround, boolean noticeServed, boolean arbitrary) {
        if (type == HrTypes.SeparationType.CLOSURE) {
            throw new IllegalArgumentException("Enter the date the Ministry of Labour was told (Art. 110).");
        }
        return open(employeeId, type, noticeDate, lastDay, reason, summaryGround, noticeServed, arbitrary);
    }

    private OffboardingCase open(int employeeId, HrTypes.SeparationType type, LocalDate noticeDate,
            LocalDate lastDay, String reason, int summaryGround, boolean noticeServed, boolean arbitrary) {
        system.require(UserAccount.Permission.EDIT_EMPLOYEES);
        Employee employee = system.findEmployeeOrThrow(employeeId);
        if (findOpenCase(employeeId) != null) {
            throw new IllegalArgumentException(employee.getFullName() + " already has an open separation case.");
        }
        check(employee, type, noticeDate, lastDay, summaryGround, noticeServed);
        OffboardingCase c = new OffboardingCase(system.takeExitId(), employeeId, type, noticeDate,
                lastDay, reason, type == HrTypes.SeparationType.SUMMARY_DISMISSAL ? summaryGround : 0,
                noticeServed, system.getCurrentUserName());
        c.setArbitrary(arbitrary);
        system.exitList().add(c);
        if (type != HrTypes.SeparationType.DEATH) {
            employee.getProfile().setStatus(HrTypes.EmploymentStatus.NOTICE_PERIOD);
        }
        system.audit("CREATE", c.getFormattedId(), type.getLabel() + " for " + employee.getFullName()
                + ", last day " + HrDates.format(lastDay));
        system.timeline(employee, "Separation", type.getLabel() + " - last working day "
                + HrDates.format(lastDay));
        return c;
    }

    /**
     * Name: setCleared
     * Purpose: Ticks or unticks a clearance item.
     *
     * @param c the case
     * @param index item index
     * @param cleared new value
     */
    public void setCleared(OffboardingCase c, int index, boolean cleared) {
        system.require(UserAccount.Permission.EDIT_EMPLOYEES);
        requireOpen(c);
        HrRecords.ClearanceItem item = c.getChecklist().get(index);
        item.setCleared(cleared, system.getCurrentUserName());
        c.log((cleared ? "Cleared: " : "Re-opened: ") + item.getItem());
        system.audit("UPDATE", c.getFormattedId(), (cleared ? "Cleared " : "Re-opened ") + item.getItem());
    }

    /**
     * Name: calculate
     * Purpose: Calculates the final settlement without saving it.
     *
     * @param c the case
     * @return the settlement
     */
    public FinalSettlement calculate(OffboardingCase c) {
        Employee employee = system.findEmployeeOrThrow(c.getEmployeeId());
        EmployeeProfile p = employee.getProfile();
        LocalDate last = c.getLastWorkingDay();
        LocalDate hire = p.getHireDate();
        double divisor = policy.value(PolicySettings.DAYS_PER_MONTH);
        double wage = employee.getStatutoryWageBase();
        double daily = wage / divisor;
        double years = hire == null ? 0 : HrDates.serviceYears(hire, last.plusDays(1));
        boolean resigned = c.getType() == HrTypes.SeparationType.RESIGNATION;
        LocalDate due = resigned ? last.plusDays(policy.intValue(PolicySettings.FINAL_PAY_RESIGN_DAYS)) : last;
        FinalSettlement s = new FinalSettlement(due, Payslip.round(years), wage);
        if (hire == null) {
            s.addWarning("No hire date recorded: service-based amounts cannot be calculated.");
        }
        if (p.getSocialAllowance() == 0 && p.getNationality() == HrTypes.Nationality.BAHRAINI) {
            s.addWarning("No social allowance recorded - Art. 47 wage base is the basic wage only.");
        }

        // Salary for the final month (days not yet paid by payroll)
        PayrollManager payroll = new PayrollManager(system);
        PayrollRun run = payroll.findRun(java.time.YearMonth.from(last));
        if (run == null || run.findPayslip(employee.getEmployeeId()) == null) {
            double dailyGross = employee.getMonthlyGross() / divisor;
            int days = last.getDayOfMonth();
            if (hire != null && java.time.YearMonth.from(hire).equals(java.time.YearMonth.from(last))) {
                days = (int) HrDates.daysInclusive(hire, last);
            }
            s.addLine("Salary for " + days + " day(s) of " + java.time.YearMonth.from(last),
                    Payslip.round(days * dailyGross), "Art. 40(b)(4) - not yet in a payroll run");
        } else {
            s.addWarning("The final month is already in the " + run.getMonth() + " payroll - salary "
                    + "for that month is not repeated here.");
        }

        // Annual leave balance (Art. 59(d))
        LeaveManager.LeaveBalance balance = new LeaveManager(system).getAnnualBalance(employee, last);
        double leaveDays = Math.max(0, balance.getRemaining());
        if (leaveDays > 0) {
            s.addLine("Unused annual leave: " + LegalRule.format(leaveDays) + " days",
                    Payslip.round(leaveDays * daily), "Art. 59(d), wage base Art. 47");
        } else if (balance.getRemaining() < 0) {
            s.addWarning("Leave taken exceeds leave earned by " + LegalRule.format(-balance.getRemaining())
                    + " days. Recovery from dues needs the employee's agreement.");
        }

        // Notice pay in lieu (Art. 99(b))
        if (!c.isNoticeServed() && (c.getType() == HrTypes.SeparationType.TERMINATION_WITH_NOTICE
                || c.getType() == HrTypes.SeparationType.UNJUSTIFIED_TERMINATION
                || c.getType() == HrTypes.SeparationType.CLOSURE)) {
            Contract contract = p.getContract();
            int required = contract == null ? policy.intValue(PolicySettings.NOTICE_MIN_DAYS)
                    : Math.max(contract.getNoticeDays(), policy.intValue(PolicySettings.NOTICE_MIN_DAYS));
            long given = HrDates.daysInclusive(c.getNoticeDate(), last) - 1;
            long remaining = Math.max(0, required - given);
            if (remaining > 0) {
                s.addLine("Wages in lieu of notice: " + remaining + " days", Payslip.round(remaining * daily),
                        "Art. 99(b), wage base Art. 47");
            }
        }

        // Compensation for unjustified termination (Art. 111)
        boolean closure = c.getType() == HrTypes.SeparationType.CLOSURE;
        if ((c.getType() == HrTypes.SeparationType.UNJUSTIFIED_TERMINATION || closure) && hire != null) {
            Contract contract = p.getContract();
            long months = HrDates.fullMonths(hire, last);
            if (hire.plusMonths(months).isBefore(last)) {
                months++; // Art. 111(f): part of a month counts as a full month
            }
            double comp;
            String basis;
            if (contract != null && contract.getType() != HrTypes.ContractType.INDEFINITE
                    && contract.getEndDate() != null) {
                double remainingMonths = Math.max(0, HrDates.daysInclusive(last.plusDays(1),
                        contract.getEndDate()) / divisor);
                comp = remainingMonths * wage;
                basis = "Art. 111(c): wages for the remaining contract period";
                s.addWarning("A lower agreed amount is allowed only if it is at least 3 months' wage or the "
                        + "remaining period, whichever is less (Art. 111(c)).");
            } else if (months <= 3) {
                comp = c.isArbitrary() ? wage : 0;
                basis = "Art. 111(a): first three months - one month's wage only if arbitrary";
            } else {
                double perMonth = policy.value(PolicySettings.UNFAIR_DAYS_PER_MONTH);
                comp = months * perMonth * daily;
                comp = Math.max(comp, policy.value(PolicySettings.UNFAIR_MIN_MONTHS) * wage);
                comp = Math.min(comp, policy.value(PolicySettings.UNFAIR_MAX_MONTHS) * wage);
                basis = "Art. 111(b): " + LegalRule.format(perMonth) + " days' wage x " + months
                        + " months (min 1, max 12 months' wage)";
            }
            if (closure) {
                comp = comp / 2;
                basis = "Art. 110: half of " + basis;
            }
            if (comp > 0) {
                s.addLine(closure ? "Compensation for closure or downsizing"
                        : "Compensation for termination without valid reason", Payslip.round(comp), basis);
            }
            if (!closure && c.isArbitrary() && comp > 0 && months > 3) {
                s.addLine("Additional compensation - arbitrary dismissal", Payslip.round(comp * 0.5),
                        "Art. 111(e): half of the compensation");
            }
        }

        // Death grant (Art. 113(a))
        if (c.getType() == HrTypes.SeparationType.DEATH && years >= 1) {
            s.addLine("Grant to the worker's family (two months' wage)", Payslip.round(2 * employee
                    .getMonthlyGross()), "Art. 113(a) - service of at least one year");
            s.addWarning("Check whether the two months are calculated on the full wage or the Art. 47 "
                    + "wage base (needs review).");
        }

        // End-of-service indemnity (Art. 116)
        if (p.getNationality() == HrTypes.Nationality.EXPATRIATE && hire != null) {
            LocalDate sioStart = policy.getSioEosStart();
            LocalDate indemnityEnd = last.isBefore(sioStart) ? last.plusDays(1) : sioStart;
            double indemnityYears = hire.isBefore(indemnityEnd) ? HrDates.serviceYears(hire, indemnityEnd) : 0;
            double firstYears = policy.value(PolicySettings.EOS_FIRST_YEARS);
            double first = Math.min(indemnityYears, firstYears);
            double after = Math.max(0, indemnityYears - firstYears);
            double amount = (first * policy.value(PolicySettings.EOS_RATE_FIRST)
                    + after * policy.value(PolicySettings.EOS_RATE_AFTER)) * wage;
            if (amount > 0) {
                s.addLine("End-of-service indemnity: " + LegalRule.format(Payslip.round(indemnityYears))
                        + " years to " + HrDates.format(indemnityEnd.minusDays(1)), Payslip.round(amount),
                        "Art. 116: 1/2 month per year (first 3), 1 month per later year");
            }
            if (!last.isBefore(sioStart)) {
                s.addWarning("Service from " + HrDates.format(sioStart) + " is covered by the SIO "
                        + "end-of-service contributions; the SIO pays that part (needs review).");
            }
        } else if (p.getNationality() == null) {
            s.addWarning("Nationality not recorded, so the Art. 116 indemnity could not be assessed. "
                    + "Set the nationality and recalculate.");
        } else if (p.getNationality() != HrTypes.Nationality.EXPATRIATE) {
            s.addWarning(p.getNationality().getLabel() + " employees are covered by social insurance, "
                    + "so no Art. 116 indemnity is paid by the employer.");
        }

        // Pay owed by the employer for absence on notice (Art. 99(c)) is part of normal salary.
        // Loans and advances (Art. 44(c))
        double loans = p.getOutstandingAdvances();
        if (loans > 0) {
            s.addLine("Outstanding loans / salary advances", -Payslip.round(loans), "Art. 44(c)");
        }
        int assets = p.getUnreturnedAssets();
        if (assets > 0) {
            s.addWarning(assets + " company asset(s) not returned. A deduction for loss or damage needs "
                    + "a proper investigation - it is not deducted automatically.");
        }
        if (c.getClearedCount() < c.getChecklist().size()) {
            s.addWarning("Clearance is not complete (" + c.getClearedCount() + " of "
                    + c.getChecklist().size() + " items).");
        }
        if (c.getType() == HrTypes.SeparationType.SUMMARY_DISMISSAL) {
            s.addWarning("Dismissal under Art. 107 removes notice and compensation, but earned wages, "
                    + "leave balance and indemnity remain due.");
        }
        s.addWarning("Payment due " + HrDates.format(due) + (resigned ? " (within 7 days of resignation)"
                : " (immediately on termination)") + " - Art. 40(b)(4). Late payment attracts "
                + "compensation under Art. 40(c).");
        return s;
    }

    /**
     * Name: saveSettlement
     * Purpose: Calculates and stores the settlement on the case.
     *
     * @param c the case
     * @return the settlement
     */
    public FinalSettlement saveSettlement(OffboardingCase c) {
        system.require(UserAccount.Permission.MANAGE_PAYROLL);
        requireOpen(c);
        FinalSettlement s = calculate(c);
        c.setSettlement(s);
        c.setStage(OffboardingCase.Stage.SETTLEMENT_READY);
        c.log("Final settlement calculated: " + LegalRule.format(s.getTotal()) + " BHD");
        system.audit("UPDATE", c.getFormattedId(), "Settlement " + LegalRule.format(s.getTotal()) + " BHD");
        return s;
    }

    /**
     * Name: complete
     * Purpose: Completes the separation: the employee is marked as
     * separated, the leave balance is settled and pending leave is cancelled.
     *
     * @param c the case
     * @throws IllegalStateException if clearance or settlement is missing
     */
    public void complete(OffboardingCase c) {
        system.require(UserAccount.Permission.EDIT_EMPLOYEES);
        requireOpen(c);
        if (c.getSettlement() == null) {
            throw new IllegalStateException("Calculate the final settlement first.");
        }
        if (c.getClearedCount() < c.getChecklist().size()) {
            throw new IllegalStateException("Complete the clearance checklist first ("
                    + c.getClearedCount() + " of " + c.getChecklist().size() + " cleared).");
        }
        Employee employee = system.findEmployeeOrThrow(c.getEmployeeId());
        EmployeeProfile p = employee.getProfile();
        LeaveManager.LeaveBalance balance = new LeaveManager(system).getAnnualBalance(employee,
                c.getLastWorkingDay());
        p.setLeaveSettlement(c.getLastWorkingDay(), Math.max(0, balance.getRemaining()));
        for (LeaveRequest r : new LeaveManager(system).requestsOf(employee.getEmployeeId())) {
            if (r.getStatus() == HrTypes.ApprovalStatus.PENDING
                    || (r.getStatus() == HrTypes.ApprovalStatus.APPROVED
                    && r.getStartDate().isAfter(c.getLastWorkingDay()))) {
                r.decide(HrTypes.ApprovalStatus.CANCELLED, system.getCurrentUserName(), "Employment ended");
            }
        }
        for (HrRecords.SalaryAdvance a : p.getAdvances()) {
            if (a.getOutstanding() > 0) {
                a.recordRepayment(a.getOutstanding());
            }
        }
        p.recordSeparation(c.getLastWorkingDay(), c.getType());
        c.setStage(OffboardingCase.Stage.COMPLETED);
        c.log("Separation completed");
        system.audit("UPDATE", c.getFormattedId(), "Separation completed for " + employee.getFullName());
        system.timeline(employee, "Separation", "Separation completed (" + c.getType().getLabel() + ")");
    }

    /**
     * Name: withdraw
     * Purpose: Withdraws a separation (e.g. a resignation withdrawn with
     * the employer's agreement).
     *
     * @param c the case
     * @param reason reason
     */
    public void withdraw(OffboardingCase c, String reason) {
        system.require(UserAccount.Permission.EDIT_EMPLOYEES);
        requireOpen(c);
        Employee employee = system.findEmployeeOrThrow(c.getEmployeeId());
        employee.getProfile().setStatus(HrTypes.EmploymentStatus.ACTIVE);
        c.setStage(OffboardingCase.Stage.WITHDRAWN);
        c.log("Withdrawn: " + HrRecords.optional(reason));
        system.audit("UPDATE", c.getFormattedId(), "Separation withdrawn");
        system.timeline(employee, "Separation", "Separation withdrawn");
    }

    /**
     * Name: certificate
     * Purpose: Produces the text of an employment (service) certificate.
     * It states facts only and contains no salary unless requested.
     *
     * @param employee the employee
     * @param includeSalary true to include the monthly wage
     * @return the certificate text
     */
    public String certificate(Employee employee, boolean includeSalary) {
        EmployeeProfile p = employee.getProfile();
        Department d = system.getDepartmentOf(employee);
        StringBuilder sb = new StringBuilder();
        sb.append("TO WHOM IT MAY CONCERN\n\n");
        sb.append("This is to certify that ").append(employee.getGender() == 'F' ? "Ms. " : "Mr. ")
                .append(employee.getFullName());
        if (!p.getCpr().isEmpty()) {
            sb.append(" (CPR ").append(p.getCpr()).append(")");
        }
        boolean left = p.getSeparationDate() != null && !p.getStatus().isEmployed();
        sb.append(left ? " was employed by " : " is employed by ").append("LumaCore Engineering");
        if (!p.getJobTitle().isEmpty()) {
            sb.append(" as ").append(p.getJobTitle());
        }
        if (d != null) {
            sb.append(" in the ").append(d.getName()).append(" department");
        }
        if (p.getHireDate() != null) {
            sb.append(left ? " from " : " since ").append(HrDates.format(p.getHireDate()));
        }
        if (left) {
            sb.append(" to ").append(HrDates.format(p.getSeparationDate()));
        }
        sb.append(".\n\n");
        if (includeSalary) {
            sb.append("Monthly gross salary: ").append(PayrollManager.money(employee.getMonthlyGross()))
                    .append(" BHD.\n\n");
        }
        sb.append("This certificate is issued at the employee's request without any liability on the "
                + "company.\n\nIssued on ").append(HrDates.format(HrDates.today())).append("\nHuman Resources");
        system.audit("EXPORT", employee.getFormattedId(), "Employment certificate issued"
                + (includeSalary ? " (with salary)" : ""));
        for (OffboardingCase c : system.getOffboardingCases()) {
            if (c.getEmployeeId() == employee.getEmployeeId() && c.getCertificateIssued() == null) {
                c.setCertificateIssued(HrDates.today());
            }
        }
        return sb.toString();
    }

    private void requireOpen(OffboardingCase c) {
        if (c.getStage() == OffboardingCase.Stage.COMPLETED || c.getStage() == OffboardingCase.Stage.WITHDRAWN) {
            throw new IllegalStateException("This case is " + c.getStage().getLabel().toLowerCase() + ".");
        }
    }
}
