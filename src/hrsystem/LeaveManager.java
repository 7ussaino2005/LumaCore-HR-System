package hrsystem;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Name: LeaveManager
 * Purpose: Business-logic class for the leave module. It calculates leave
 * balances and entitlements from the configurable rules in PolicySettings
 * (Labour Law No. 36 of 2012, Arts. 32, 34, 58, 59, 63, 65 and 67),
 * validates requests, runs the approval workflow and writes the audit log.
 * It holds no data of its own: everything is stored in HrSystem.
 *
 * @author Hussain Alaskari
 * @version 3.0
 */
public class LeaveManager {

    private final HrSystem system;
    private final PolicySettings policy;

    /**
     * Name: LeaveBalance
     * Purpose: Read-only summary of an employee's annual leave position.
     */
    public static class LeaveBalance {
        private final double accrued;
        private final double taken;
        private final double pending;
        private final double encashed;

        LeaveBalance(double accrued, double taken, double pending, double encashed) {
            this.accrued = accrued;
            this.taken = taken;
            this.pending = pending;
            this.encashed = encashed;
        }

        /** @return days earned since the hire date */
        public double getAccrued() {
            return accrued;
        }

        /** @return approved annual and emergency days */
        public double getTaken() {
            return taken;
        }

        /** @return days in requests still waiting for approval */
        public double getPending() {
            return pending;
        }

        /** @return days already paid out (Art. 59(c)) */
        public double getEncashed() {
            return encashed;
        }

        /** @return days remaining (accrued minus taken and encashed) */
        public double getRemaining() {
            return Payslip.round(accrued - taken - encashed);
        }

        /** @return days remaining after pending requests */
        public double getAvailable() {
            return Payslip.round(getRemaining() - pending);
        }
    }

    /**
     * Name: LeaveManager Constructor
     * Purpose: Creates the manager for a system.
     *
     * @param system the HR system
     */
    public LeaveManager(HrSystem system) {
        if (system == null) {
            throw new NullPointerException("System cannot be null.");
        }
        this.system = system;
        this.policy = system.getPolicy();
    }

    /**
     * Name: countDays
     * Purpose: Counts the chargeable days of a leave period. Annual,
     * emergency and Hajj leave are counted in working days when the policy
     * says so (rest days and official holidays are not charged); all other
     * leave types run in calendar days.
     *
     * @param type leave type
     * @param start first day
     * @param end last day
     * @return chargeable days
     */
    public double countDays(HrTypes.LeaveType type, LocalDate start, LocalDate end) {
        if (start == null || end == null || end.isBefore(start)) {
            return 0;
        }
        boolean working = type == HrTypes.LeaveType.HAJJ
                || ((type == HrTypes.LeaveType.ANNUAL || type == HrTypes.LeaveType.EMERGENCY)
                && policy.intValue(PolicySettings.ANNUAL_WORKING_DAYS) == 1);
        return working ? HrDates.workingDays(start, end, policy) : HrDates.daysInclusive(start, end);
    }

    /**
     * Name: getAnnualBalance
     * Purpose: Calculates the annual leave balance on a date. Leave accrues
     * at 2.5 days for each full month of service (30 days a year, Art. 58).
     * Emergency leave is deducted from annual leave (Art. 59(b)).
     *
     * @param employee the employee
     * @param asOf the date
     * @return the balance
     */
    public LeaveBalance getAnnualBalance(Employee employee, LocalDate asOf) {
        EmployeeProfile profile = employee.getProfile();
        LocalDate hire = profile.getHireDate();
        double accrued = 0;
        if (hire != null && !asOf.isBefore(hire)) {
            LocalDate stop = profile.getSeparationDate() != null
                    && profile.getSeparationDate().isBefore(asOf) ? profile.getSeparationDate() : asOf;
            accrued = HrDates.fullMonths(hire, stop.plusDays(1))
                    * policy.value(PolicySettings.ANNUAL_ACCRUAL);
        }
        double taken = 0;
        double pending = 0;
        for (LeaveRequest r : requestsOf(employee.getEmployeeId())) {
            if (r.getType() != HrTypes.LeaveType.ANNUAL && r.getType() != HrTypes.LeaveType.EMERGENCY) {
                continue;
            }
            if (r.getStatus() == HrTypes.ApprovalStatus.APPROVED) {
                taken += r.getDays();
            } else if (r.getStatus() == HrTypes.ApprovalStatus.PENDING) {
                pending += r.getDays();
            }
        }
        return new LeaveBalance(Payslip.round(accrued), taken, pending,
                profile.getLeaveDaysEncashed());
    }

    /**
     * Name: daysUsed
     * Purpose: Totals approved (and optionally pending) days of one leave
     * type that start in a calendar year.
     *
     * @param employeeId the employee
     * @param type leave type
     * @param year calendar year, or 0 for the whole service
     * @param includePending true to count pending requests too
     * @param ignore request to leave out of the total (may be null)
     * @return days used
     */
    public double daysUsed(int employeeId, HrTypes.LeaveType type, int year,
            boolean includePending, LeaveRequest ignore) {
        double total = 0;
        for (LeaveRequest r : requestsOf(employeeId)) {
            if (r == ignore || r.getType() != type) {
                continue;
            }
            boolean counts = r.getStatus() == HrTypes.ApprovalStatus.APPROVED
                    || (includePending && r.getStatus() == HrTypes.ApprovalStatus.PENDING);
            if (counts && (year == 0 || r.getStartDate().getYear() == year)) {
                total += r.getDays();
            }
        }
        return total;
    }

    /**
     * Name: countRequests
     * Purpose: Counts approved or pending requests of a type.
     *
     * @param employeeId the employee
     * @param type leave type
     * @param ignore request to leave out (may be null)
     * @return the number of requests
     */
    private int countRequests(int employeeId, HrTypes.LeaveType type, LeaveRequest ignore) {
        int count = 0;
        for (LeaveRequest r : requestsOf(employeeId)) {
            if (r != ignore && r.getType() == type && r.isActive()) {
                count++;
            }
        }
        return count;
    }

    /**
     * Name: requestsOf
     * Purpose: Returns all requests of one employee, oldest first.
     *
     * @param employeeId the employee
     * @return the requests
     */
    public List<LeaveRequest> requestsOf(int employeeId) {
        List<LeaveRequest> result = new ArrayList<>();
        for (LeaveRequest r : system.getLeaveRequests()) {
            if (r.getEmployeeId() == employeeId) {
                result.add(r);
            }
        }
        result.sort(Comparator.comparing(LeaveRequest::getStartDate));
        return result;
    }

    /**
     * Name: validate
     * Purpose: Checks a leave request against the law and the policy and
     * returns the chargeable days. The message of the exception names the
     * article that is not met.
     *
     * @param employee the employee
     * @param type leave type
     * @param start first day
     * @param end last day
     * @param ignore existing request being re-checked (may be null)
     * @return chargeable days
     * @throws IllegalArgumentException if the request is not allowed
     */
    public double validate(Employee employee, HrTypes.LeaveType type, LocalDate start,
            LocalDate end, LeaveRequest ignore) {
        if (type == null || start == null || end == null) {
            throw new IllegalArgumentException("Choose a leave type and both dates.");
        }
        if (end.isBefore(start)) {
            throw new IllegalArgumentException("The last day cannot be before the first day.");
        }
        EmployeeProfile p = employee.getProfile();
        if (!p.getStatus().isEmployed()) {
            throw new IllegalArgumentException(employee.getFullName() + " is not currently employed.");
        }
        if (p.getHireDate() != null && start.isBefore(p.getHireDate())) {
            throw new IllegalArgumentException("Leave cannot start before the hire date ("
                    + HrDates.format(p.getHireDate()) + ").");
        }
        if (start.isBefore(HrDates.today().minusYears(1))) {
            throw new IllegalArgumentException("Leave more than a year in the past cannot be recorded.");
        }
        for (LeaveRequest r : requestsOf(employee.getEmployeeId())) {
            if (r != ignore && r.isActive() && r.overlaps(start, end)) {
                throw new IllegalArgumentException("These dates overlap " + r.getFormattedId() + " ("
                        + r.getType().getLabel() + ", " + HrDates.format(r.getStartDate()) + " - "
                        + HrDates.format(r.getEndDate()) + ").");
            }
        }
        double days = countDays(type, start, end);
        if (days <= 0) {
            throw new IllegalArgumentException("The selected dates are all rest days or public "
                    + "holidays, so no leave is charged.");
        }
        int year = start.getYear();
        boolean female = employee.getGender() == 'F';
        long serviceMonths = p.getHireDate() == null ? 0 : HrDates.fullMonths(p.getHireDate(), start);
        switch (type) {
            case ANNUAL: {
                LeaveBalance balance = getAnnualBalance(employee, end);
                double available = balance.getRemaining() - pendingExcluding(employee, ignore);
                if (days > available + 1e-9) {
                    throw new IllegalArgumentException("Not enough annual leave: " + days
                            + " days requested, " + LegalRule.format(Math.max(0, available))
                            + " available (Art. 58: 2.5 days per month of service).");
                }
                break;
            }
            case EMERGENCY: {
                int maxTime = policy.intValue(PolicySettings.EMERGENCY_MAX_TIME);
                int maxYear = policy.intValue(PolicySettings.EMERGENCY_MAX_YEAR);
                if (days > maxTime) {
                    throw new IllegalArgumentException("Emergency leave may not exceed " + maxTime
                            + " days at a time (Art. 59(b)).");
                }
                double used = daysUsed(employee.getEmployeeId(), type, year, true, ignore);
                if (used + days > maxYear) {
                    throw new IllegalArgumentException("Emergency leave is limited to " + maxYear
                            + " days a year (Art. 59(b)); " + LegalRule.format(used) + " already used.");
                }
                LeaveBalance balance = getAnnualBalance(employee, end);
                if (days > balance.getRemaining() - pendingExcluding(employee, ignore) + 1e-9) {
                    throw new IllegalArgumentException("Emergency leave is deducted from annual "
                            + "leave and the annual balance is not enough (Art. 59(b)).");
                }
                break;
            }
            case SICK: {
                int qualify = policy.intValue(PolicySettings.SICK_QUALIFY_MONTHS);
                if (serviceMonths < qualify) {
                    throw new IllegalArgumentException("Sick leave is due after " + qualify
                            + " months' continuous service (Art. 65).");
                }
                double max = policy.value(PolicySettings.SICK_FULL_DAYS)
                        + policy.value(PolicySettings.SICK_HALF_DAYS)
                        + policy.value(PolicySettings.SICK_UNPAID_DAYS);
                double used = daysUsed(employee.getEmployeeId(), type, year, true, ignore);
                if (used + days > max) {
                    throw new IllegalArgumentException("The sick leave entitlement for " + year
                            + " is " + LegalRule.format(max) + " days (Art. 65); "
                            + LegalRule.format(used) + " already used. Consider Art. 117 before "
                            + "any decision on continued sickness.");
                }
                break;
            }
            case MATERNITY:
            case MATERNITY_UNPAID: {
                requireFemale(female, type);
                String key = type == HrTypes.LeaveType.MATERNITY
                        ? PolicySettings.MATERNITY_PAID_DAYS : PolicySettings.MATERNITY_UNPAID_DAYS;
                int max = policy.intValue(key);
                if (days > max) {
                    throw new IllegalArgumentException(type.getLabel() + " is " + max
                            + " days (Art. 32(a)).");
                }
                break;
            }
            case CHILD_CARE: {
                requireFemale(female, type);
                int maxMonths = policy.intValue(PolicySettings.CHILD_CARE_MONTHS);
                if (end.isAfter(start.plusMonths(maxMonths).minusDays(1))) {
                    throw new IllegalArgumentException("Child care leave may not exceed " + maxMonths
                            + " months at a time (Art. 34).");
                }
                int times = policy.intValue(PolicySettings.CHILD_CARE_TIMES);
                if (countRequests(employee.getEmployeeId(), type, ignore) >= times) {
                    throw new IllegalArgumentException("Child care leave may be taken at most "
                            + times + " times during service (Art. 34).");
                }
                break;
            }
            case PATERNITY:
                if (female) {
                    throw new IllegalArgumentException("Paternity leave is for male workers (Art. 63(b)).");
                }
                checkMax(days, PolicySettings.PATERNITY_DAYS, "Art. 63(b)", type);
                break;
            case MARRIAGE:
                checkMax(days, PolicySettings.MARRIAGE_DAYS, "Art. 63(a)(1)", type);
                break;
            case BEREAVEMENT:
                checkMax(days, PolicySettings.BEREAVEMENT_DAYS, "Art. 63(a)", type);
                break;
            case IDDAH:
                requireFemale(female, type);
                if (!p.isMuslimProvisions()) {
                    throw new IllegalArgumentException("Iddah leave applies to Muslim female workers "
                            + "(Art. 63(c)). Record this in the profile (with the employee's consent) "
                            + "first, or use another leave type.");
                }
                checkMax(days, PolicySettings.IDDAH_TOTAL_DAYS, "Art. 63(c)", type);
                break;
            case HAJJ: {
                if (!p.isMuslimProvisions()) {
                    throw new IllegalArgumentException("Hajj leave applies to Muslim workers (Art. 67). "
                            + "Record this in the profile (with the employee's consent) first.");
                }
                int years = policy.intValue(PolicySettings.HAJJ_SERVICE_YEARS);
                if (p.getHireDate() == null || HrDates.serviceYears(p.getHireDate(), start) < years) {
                    throw new IllegalArgumentException("Hajj leave needs " + years
                            + " years' continuous service (Art. 67).");
                }
                if (p.isHajjTakenElsewhere() || countRequests(employee.getEmployeeId(), type, ignore) > 0) {
                    throw new IllegalArgumentException("Hajj leave is granted once during service (Art. 67).");
                }
                checkMax(days, PolicySettings.HAJJ_DAYS, "Art. 67", type);
                break;
            }
            default:
                break;
        }
        return days;
    }

    private double pendingExcluding(Employee employee, LeaveRequest ignore) {
        double pending = 0;
        for (LeaveRequest r : requestsOf(employee.getEmployeeId())) {
            if (r != ignore && r.getStatus() == HrTypes.ApprovalStatus.PENDING
                    && (r.getType() == HrTypes.LeaveType.ANNUAL
                    || r.getType() == HrTypes.LeaveType.EMERGENCY)) {
                pending += r.getDays();
            }
        }
        return pending;
    }

    private void requireFemale(boolean female, HrTypes.LeaveType type) {
        if (!female) {
            throw new IllegalArgumentException(type.getLabel() + " applies to female workers ("
                    + type.getArticle() + ").");
        }
    }

    private void checkMax(double days, String key, String article, HrTypes.LeaveType type) {
        double max = policy.value(key);
        if (days > max) {
            throw new IllegalArgumentException(type.getLabel() + " is limited to "
                    + LegalRule.format(max) + " days (" + article + ").");
        }
    }

    /**
     * Name: submit
     * Purpose: Creates a pending leave request after validation. HR staff
     * need MANAGE_LEAVE; a self-service user may only apply for themself.
     *
     * @param employeeId the employee
     * @param type leave type
     * @param start first day
     * @param end last day
     * @param reason reason
     * @param attachment supporting document (required for sick leave)
     * @return the new request
     * @throws SecurityException without permission
     * @throws IllegalArgumentException if the request is not allowed
     */
    public LeaveRequest submit(int employeeId, HrTypes.LeaveType type, LocalDate start,
            LocalDate end, String reason, String attachment) {
        requireSelfOr(employeeId, UserAccount.Permission.MANAGE_LEAVE);
        Employee employee = system.findEmployeeOrThrow(employeeId);
        if (type == HrTypes.LeaveType.SICK && HrRecords.optional(attachment).isEmpty()) {
            throw new IllegalArgumentException("Sick leave needs a medical certificate from a "
                    + "government health centre or approved clinic (Art. 65). Enter its reference.");
        }
        double days = validate(employee, type, start, end, null);
        LeaveRequest request = new LeaveRequest(system.takeLeaveId(), employeeId, type, start, end,
                days, reason, attachment, system.getCurrentUserName());
        system.leaveList().add(request);
        system.audit("CREATE", request.getFormattedId(), type.getLabel() + " for "
                + employee.getFullName() + ", " + LegalRule.format(days) + " days");
        system.timeline(employee, "Leave", type.getLabel() + " requested: "
                + HrDates.format(start) + " - " + HrDates.format(end));
        return request;
    }

    /**
     * Name: decide
     * Purpose: Approves or rejects a pending request. Approval re-checks
     * the entitlement, because balances may have changed since submission.
     *
     * @param request the request
     * @param approve true to approve, false to reject
     * @param note decision note (required for a rejection)
     * @throws SecurityException without APPROVE_LEAVE
     * @throws IllegalArgumentException if the leave is no longer allowed
     */
    public void decide(LeaveRequest request, boolean approve, String note) {
        system.require(UserAccount.Permission.APPROVE_LEAVE);
        system.requireScope(request.getEmployeeId());
        UserAccount user = system.getCurrentUser();
        if (user != null && user.getEmployeeId() == request.getEmployeeId()) {
            throw new SecurityException("You cannot approve or reject your own leave request.");
        }
        Employee employee = system.findEmployeeOrThrow(request.getEmployeeId());
        if (approve) {
            validate(employee, request.getType(), request.getStartDate(), request.getEndDate(), request);
        }
        request.decide(approve ? HrTypes.ApprovalStatus.APPROVED : HrTypes.ApprovalStatus.REJECTED,
                system.getCurrentUserName(), note);
        system.audit(approve ? "APPROVE" : "REJECT", request.getFormattedId(),
                request.getType().getLabel() + " for " + employee.getFullName()
                + (HrRecords.optional(note).isEmpty() ? "" : " - " + note));
        system.timeline(employee, "Leave", request.getType().getLabel() + " "
                + (approve ? "approved" : "rejected") + " by " + system.getCurrentUserName());
    }

    /**
     * Name: cancel
     * Purpose: Cancels a pending or approved request that has not started.
     *
     * @param request the request
     * @param note reason
     * @throws SecurityException without permission
     * @throws IllegalStateException if the leave has already started
     */
    public void cancel(LeaveRequest request, String note) {
        requireSelfOr(request.getEmployeeId(), UserAccount.Permission.MANAGE_LEAVE);
        if (request.getStatus() == HrTypes.ApprovalStatus.APPROVED
                && !request.getStartDate().isAfter(HrDates.today())
                && !system.can(UserAccount.Permission.APPROVE_LEAVE)) {
            throw new IllegalStateException("Leave that has started can only be cancelled by an approver.");
        }
        request.decide(HrTypes.ApprovalStatus.CANCELLED, system.getCurrentUserName(), note);
        system.audit("CANCEL", request.getFormattedId(), HrRecords.optional(note));
    }

    /**
     * Name: requireSelfOr
     * Purpose: Allows an action for HR staff with a permission, or for a
     * self-service user acting on their own record.
     *
     * @param employeeId the employee concerned
     * @param permission the HR permission
     * @throws SecurityException otherwise
     */
    private void requireSelfOr(int employeeId, UserAccount.Permission permission) {
        UserAccount user = system.getCurrentUser();
        if (user != null && user.getEmployeeId() > 0 && user.getEmployeeId() == employeeId) {
            return;
        }
        if (user != null && user.getRole() == HrTypes.Role.EMPLOYEE && !user.can(permission)) {
            system.audit("DENIED", "EMP-" + employeeId, "Self-service user acted on another employee");
            throw new SecurityException("You can only manage your own leave.");
        }
        system.require(permission);
        system.requireScope(employeeId);
    }

    /**
     * Name: getPending
     * Purpose: Returns the pending requests the user may see, oldest first.
     *
     * @return pending requests
     */
    public List<LeaveRequest> getPending() {
        List<LeaveRequest> result = new ArrayList<>();
        for (LeaveRequest r : system.getLeaveRequests()) {
            if (r.getStatus() == HrTypes.ApprovalStatus.PENDING
                    && system.isInScope(r.getEmployeeId())) {
                result.add(r);
            }
        }
        result.sort(Comparator.comparing(LeaveRequest::getRequestedAt));
        return result;
    }

    /**
     * Name: getLeaveOn
     * Purpose: Returns the approved leave covering a date, or null.
     *
     * @param employeeId the employee
     * @param date the date
     * @return the leave, or null
     */
    public LeaveRequest getLeaveOn(int employeeId, LocalDate date) {
        for (LeaveRequest r : system.getLeaveRequests()) {
            if (r.getEmployeeId() == employeeId && r.getStatus() == HrTypes.ApprovalStatus.APPROVED
                    && r.covers(date)) {
                return r;
            }
        }
        return null;
    }

    /**
     * Name: effectiveStatus
     * Purpose: Works out the status to display today: an active employee
     * on approved leave shows as On Leave, and one still inside the
     * probation period of their contract shows as Probation.
     *
     * @param employee the employee
     * @return the status to display
     */
    public HrTypes.EmploymentStatus effectiveStatus(Employee employee) {
        HrTypes.EmploymentStatus status = employee.getStatus();
        if (status == HrTypes.EmploymentStatus.ACTIVE || status == HrTypes.EmploymentStatus.PROBATION) {
            if (getLeaveOn(employee.getEmployeeId(), HrDates.today()) != null) {
                return HrTypes.EmploymentStatus.ON_LEAVE;
            }
            Contract contract = employee.getProfile().getContract();
            if (contract != null) {
                return contract.isInProbation(HrDates.today())
                        ? HrTypes.EmploymentStatus.PROBATION : HrTypes.EmploymentStatus.ACTIVE;
            }
        }
        return status;
    }

    /**
     * Name: sickTierDays
     * Purpose: Splits the approved sick-leave days that fall inside a
     * period into the three pay tiers of Art. 65 (full, half and unpaid),
     * counting from the start of the calendar year.
     *
     * @param employeeId the employee
     * @param from first day of the period
     * @param to last day of the period
     * @return {fullPayDays, halfPayDays, unpaidDays}
     */
    public double[] sickTierDays(int employeeId, LocalDate from, LocalDate to) {
        double full = policy.value(PolicySettings.SICK_FULL_DAYS);
        double half = policy.value(PolicySettings.SICK_HALF_DAYS);
        double[] result = new double[3];
        int counter = 0;
        LocalDate yearStart = from.withDayOfYear(1);
        for (LeaveRequest r : requestsOf(employeeId)) {
            if (r.getType() != HrTypes.LeaveType.SICK || r.getStatus() != HrTypes.ApprovalStatus.APPROVED) {
                continue;
            }
            for (LocalDate d = r.getStartDate(); !d.isAfter(r.getEndDate()); d = d.plusDays(1)) {
                if (d.isBefore(yearStart) || d.getYear() != from.getYear()) {
                    continue;
                }
                counter++;
                if (d.isBefore(from) || d.isAfter(to)) {
                    continue;
                }
                if (counter <= full) {
                    result[0]++;
                } else if (counter <= full + half) {
                    result[1]++;
                } else {
                    result[2]++;
                }
            }
        }
        return result;
    }

    /**
     * Name: unpaidLeaveDays
     * Purpose: Counts the calendar days of unpaid leave inside a period:
     * unpaid leave, unpaid maternity leave, child care leave and the unpaid
     * part of iddah leave beyond the paid days (Art. 63(c)).
     *
     * @param employeeId the employee
     * @param from first day
     * @param to last day
     * @return unpaid days
     */
    public double unpaidLeaveDays(int employeeId, LocalDate from, LocalDate to) {
        double days = 0;
        int iddahPaid = policy.intValue(PolicySettings.IDDAH_PAID_DAYS);
        for (LeaveRequest r : requestsOf(employeeId)) {
            if (r.getStatus() != HrTypes.ApprovalStatus.APPROVED) {
                continue;
            }
            HrTypes.LeaveType t = r.getType();
            LocalDate unpaidFrom;
            if (t == HrTypes.LeaveType.UNPAID || t == HrTypes.LeaveType.MATERNITY_UNPAID
                    || t == HrTypes.LeaveType.CHILD_CARE) {
                unpaidFrom = r.getStartDate();
            } else if (t == HrTypes.LeaveType.IDDAH) {
                unpaidFrom = r.getStartDate().plusDays(iddahPaid);
            } else {
                continue;
            }
            LocalDate a = unpaidFrom.isAfter(from) ? unpaidFrom : from;
            LocalDate b = r.getEndDate().isBefore(to) ? r.getEndDate() : to;
            if (!b.isBefore(a)) {
                days += HrDates.daysInclusive(a, b);
            }
        }
        return days;
    }

    /**
     * Name: getEntitlementSummary
     * Purpose: Describes the remaining entitlement for each leave type in
     * a year, for the leave page and the employee's self-service view.
     *
     * @param employee the employee
     * @param year the year
     * @return lines of the form {type, entitlement, used, remaining}
     */
    public List<String[]> getEntitlementSummary(Employee employee, int year) {
        List<String[]> rows = new ArrayList<>();
        int id = employee.getEmployeeId();
        LeaveBalance annual = getAnnualBalance(employee, HrDates.today());
        rows.add(new String[] {"Annual Leave", LegalRule.format(annual.getAccrued()) + " accrued",
            LegalRule.format(annual.getTaken() + annual.getEncashed()),
            LegalRule.format(annual.getRemaining())});
        double emergency = daysUsed(id, HrTypes.LeaveType.EMERGENCY, year, false, null);
        int emergencyMax = policy.intValue(PolicySettings.EMERGENCY_MAX_YEAR);
        rows.add(new String[] {"Emergency Leave", emergencyMax + " / year",
            LegalRule.format(emergency), LegalRule.format(Math.max(0, emergencyMax - emergency))});
        double sickMax = policy.value(PolicySettings.SICK_FULL_DAYS)
                + policy.value(PolicySettings.SICK_HALF_DAYS) + policy.value(PolicySettings.SICK_UNPAID_DAYS);
        double sick = daysUsed(id, HrTypes.LeaveType.SICK, year, false, null);
        rows.add(new String[] {"Sick Leave", LegalRule.format(sickMax) + " / year (15 full, 20 half, 20 unpaid)",
            LegalRule.format(sick), LegalRule.format(Math.max(0, sickMax - sick))});
        if (employee.getGender() == 'F') {
            rows.add(new String[] {"Maternity Leave",
                policy.intValue(PolicySettings.MATERNITY_PAID_DAYS) + " paid + "
                + policy.intValue(PolicySettings.MATERNITY_UNPAID_DAYS) + " unpaid", "-", "Per birth"});
        } else {
            rows.add(new String[] {"Paternity Leave", policy.intValue(PolicySettings.PATERNITY_DAYS)
                + " day per birth", "-", "Per birth"});
        }
        boolean hajjDone = employee.getProfile().isHajjTakenElsewhere()
                || countRequests(id, HrTypes.LeaveType.HAJJ, null) > 0;
        rows.add(new String[] {"Hajj Leave", policy.intValue(PolicySettings.HAJJ_DAYS)
            + " working days once (after " + policy.intValue(PolicySettings.HAJJ_SERVICE_YEARS)
            + " years)", hajjDone ? "Taken" : "-", hajjDone ? "0" : "Eligible if criteria met"});
        return rows;
    }
}
