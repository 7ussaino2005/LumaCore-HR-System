package hrsystem;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Name: DashboardStats
 * Purpose: Business-logic class that calculates the figures shown on the
 * dashboard: headcount, departments, nationality mix and Bahrainisation,
 * leave and approvals, expiries, payroll, attendance, holidays,
 * disciplinary cases, activity and work anniversaries. It is calculated
 * on demand from HrSystem and stores nothing.
 *
 * @author Hussain Alaskari
 * @version 3.0
 */
public class DashboardStats {

    private final HrSystem system;
    private final PolicySettings policy;
    private final LeaveManager leave;

    /**
     * Name: DashboardStats Constructor
     * Purpose: Creates the statistics for a system.
     *
     * @param system the HR system
     */
    public DashboardStats(HrSystem system) {
        if (system == null) {
            throw new NullPointerException("System cannot be null.");
        }
        this.system = system;
        this.policy = system.getPolicy();
        this.leave = new LeaveManager(system);
    }

    /** @return employees currently employed (any active status) */
    public List<Employee> getEmployed() {
        List<Employee> list = new ArrayList<>();
        for (Employee e : system.getEmployeesInScope()) {
            if (e.getStatus().isEmployed()) {
                list.add(e);
            }
        }
        return list;
    }

    /** @return number of employees currently employed */
    public int getHeadcount() {
        return getEmployed().size();
    }

    /** @return number of separated or archived employees still on file */
    public int getInactiveCount() {
        return system.getEmployeesInScope().size() - getHeadcount();
    }

    /**
     * Name: getStatusCounts
     * Purpose: Counts employees by displayed status.
     *
     * @return counts per status
     */
    public Map<HrTypes.EmploymentStatus, Integer> getStatusCounts() {
        Map<HrTypes.EmploymentStatus, Integer> map = new EnumMap<>(HrTypes.EmploymentStatus.class);
        for (Employee e : system.getEmployeesInScope()) {
            HrTypes.EmploymentStatus s = leave.effectiveStatus(e);
            map.put(s, map.getOrDefault(s, 0) + 1);
        }
        return map;
    }

    /**
     * Name: getDepartmentCounts
     * Purpose: Counts employed staff per department, in department order.
     *
     * @return department to count
     */
    public Map<Department, Integer> getDepartmentCounts() {
        Map<Department, Integer> map = new LinkedHashMap<>();
        for (Department d : system.getDepartments()) {
            int n = 0;
            for (Employee e : d.getEmployees()) {
                if (e.getStatus().isEmployed()) {
                    n++;
                }
            }
            map.put(d, n);
        }
        return map;
    }

    /**
     * Name: getNationalityCounts
     * Purpose: Counts employed staff by nationality group.
     *
     * @return counts
     */
    public Map<HrTypes.Nationality, Integer> getNationalityCounts() {
        Map<HrTypes.Nationality, Integer> map = new EnumMap<>(HrTypes.Nationality.class);
        for (HrTypes.Nationality n : HrTypes.Nationality.values()) {
            map.put(n, 0);
        }
        for (Employee e : getEmployed()) {
            HrTypes.Nationality n = e.getProfile().getNationality();
            if (n != null) {
                map.put(n, map.get(n) + 1);
            }
        }
        return map;
    }

    /**
     * Name: getForeignNationalities
     * Purpose: Counts employed staff who are not Bahraini by their exact
     * nationality, largest first.
     *
     * @param max most lines to return; the rest is added up in one line
     * @return nationality to count
     */
    public Map<String, Integer> getForeignNationalities(int max) {
        Map<String, Integer> counts = new java.util.TreeMap<>();
        for (Employee e : getEmployed()) {
            EmployeeProfile p = e.getProfile();
            if (p.getNationality() != HrTypes.Nationality.BAHRAINI) {
                String country = Nationalities.normalise(p.getCountryOfNationality());
                counts.merge(country == null || country.trim().isEmpty() ? "Not recorded" : country, 1, Integer::sum);
            }
        }
        List<Map.Entry<String, Integer>> order = new ArrayList<>(counts.entrySet());
        order.sort((a, b) -> b.getValue() - a.getValue());
        Map<String, Integer> result = new LinkedHashMap<>();
        int rest = 0;
        for (int i = 0; i < order.size(); i++) {
            if (i < max - 1 || order.size() <= max) {
                result.put(order.get(i).getKey(), order.get(i).getValue());
            } else {
                rest += order.get(i).getValue();
            }
        }
        if (rest > 0) {
            result.put("All others", rest);
        }
        return result;
    }

    /** @return percentage of employed staff who are Bahraini */
    public double getBahrainisationRate() {
        int total = getHeadcount();
        if (total == 0) {
            return 0;
        }
        return Math.round(getNationalityCounts().get(HrTypes.Nationality.BAHRAINI) * 1000.0 / total) / 10.0;
    }

    /** @return the Bahrainisation target from the policy (needs review) */
    public double getBahrainisationTarget() {
        return policy.value(PolicySettings.BAHRAINISATION_TARGET);
    }

    /** @return {male, female} employed counts */
    public int[] getGenderCounts() {
        int m = 0;
        int f = 0;
        for (Employee e : getEmployed()) {
            if (e.getGender() == 'F') {
                f++;
            } else {
                m++;
            }
        }
        return new int[] {m, f};
    }

    /** @return employees on approved leave today */
    public List<Employee> getOnLeaveToday() {
        List<Employee> list = new ArrayList<>();
        for (Employee e : getEmployed()) {
            if (leave.getLeaveOn(e.getEmployeeId(), HrDates.today()) != null) {
                list.add(e);
            }
        }
        return list;
    }

    /** @return number of pending leave requests */
    public int getPendingApprovals() {
        return leave.getPending().size();
    }

    /**
     * Name: countExpiring
     * Purpose: Counts document or contract alerts of a category.
     *
     * @param category "Documents", "Contracts" or "Probation"
     * @return the count
     */
    public int countExpiring(String category) {
        int n = 0;
        for (AlertCenter.Alert a : new AlertCenter(system).documentAlerts()) {
            if (a.getCategory().equals(category)) {
                n++;
            }
        }
        return n;
    }

    /**
     * Name: getMonthlyPayroll
     * Purpose: Returns the net payroll of the current month's run, or the
     * estimated gross payroll if it has not been run yet.
     *
     * @return {amount, 1 if from a run or 0 if estimated}
     */
    public double[] getMonthlyPayroll() {
        PayrollRun run = new PayrollManager(system).findRun(YearMonth.from(HrDates.today()));
        if (run != null) {
            return new double[] {run.getTotalNet(), 1};
        }
        double total = 0;
        for (Employee e : getEmployed()) {
            total += e.getMonthlyGross();
        }
        return new double[] {Payslip.round(total), 0};
    }

    /**
     * Name: getPayrollByDepartment
     * Purpose: Estimated monthly gross pay per department.
     *
     * @return department to amount
     */
    public Map<Department, Double> getPayrollByDepartment() {
        Map<Department, Double> map = new LinkedHashMap<>();
        for (Department d : system.getDepartments()) {
            double total = 0;
            for (Employee e : d.getEmployees()) {
                if (e.getStatus().isEmployed()) {
                    total += e.getMonthlyGross();
                }
            }
            map.put(d, Payslip.round(total));
        }
        return map;
    }

    /**
     * Name: getPayrollTrend
     * Purpose: Net payroll of the last few months that have a run.
     *
     * @param months number of months
     * @return month to net amount (0 if no run)
     */
    public Map<YearMonth, Double> getPayrollTrend(int months) {
        Map<YearMonth, Double> map = new LinkedHashMap<>();
        PayrollManager pm = new PayrollManager(system);
        YearMonth now = YearMonth.from(HrDates.today());
        for (int i = months - 1; i >= 0; i--) {
            YearMonth m = now.minusMonths(i);
            PayrollRun run = pm.findRun(m);
            map.put(m, run == null ? 0.0 : run.getTotalNet());
        }
        return map;
    }

    /**
     * Name: getEstimatedNet
     * Purpose: Estimates the net payroll of a month that has no payroll
     * run: monthly gross pay of everyone employed in that month, minus
     * the employee social insurance share. Overtime, leave and other
     * deductions are not included, so this is only a guide.
     *
     * @param month the month
     * @return estimated net pay in BHD
     */
    public double getEstimatedNet(YearMonth month) {
        LocalDate first = month.atDay(1);
        LocalDate last = month.atEndOfMonth();
        double total = 0;
        for (Employee e : system.getEmployeesInScope()) {
            EmployeeProfile p = e.getProfile();
            if (p.getStatus() == HrTypes.EmploymentStatus.ARCHIVED
                    || (p.getHireDate() != null && p.getHireDate().isAfter(last))
                    || (p.getSeparationDate() != null && p.getSeparationDate().isBefore(first))
                    || (p.getSeparationDate() == null && !p.getStatus().isEmployed())) {
                continue;
            }
            double sioPct = policy.value(p.getNationality() == HrTypes.Nationality.EXPATRIATE
                    ? PolicySettings.SIO_EXP_EMPLOYEE_PCT : PolicySettings.SIO_BH_EMPLOYEE_PCT);
            total += e.getMonthlyGross() - e.getStatutoryWageBase() * sioPct / 100.0;
        }
        return Math.round(total * 1000) / 1000.0;
    }

    /**
     * Name: getAttendanceToday
     * Purpose: Attendance figures for today.
     *
     * @return {present, absent, late, notRecorded}
     */
    public int[] getAttendanceToday() {
        AttendanceManager att = new AttendanceManager(system);
        int present = 0;
        int absent = 0;
        int late = 0;
        int missing = 0;
        LocalDate today = HrDates.today();
        boolean working = policy.isWorkingDay(today);
        for (Employee e : getEmployed()) {
            AttendanceRecord r = att.find(e.getEmployeeId(), today);
            if (r == null) {
                if (working && leave.getLeaveOn(e.getEmployeeId(), today) == null) {
                    missing++;
                }
                continue;
            }
            if (r.getStatus() == HrTypes.AttendanceStatus.ABSENT) {
                absent++;
            } else if (r.getStatus() != HrTypes.AttendanceStatus.EXCUSED) {
                present++;
                if (att.analyse(r).getLateMinutes() > 0) {
                    late++;
                }
            }
        }
        return new int[] {present, absent, late, missing};
    }

    /**
     * Name: getMonthAttendanceRate
     * Purpose: Attendance rate of all staff this month.
     *
     * @return percent of recorded working days attended
     */
    public double getMonthAttendanceRate() {
        AttendanceManager att = new AttendanceManager(system);
        YearMonth month = YearMonth.from(HrDates.today());
        int present = 0;
        int recorded = 0;
        for (Employee e : getEmployed()) {
            AttendanceManager.MonthSummary s = att.summarise(e.getEmployeeId(), month);
            present += s.getPresent();
            recorded += s.getPresent() + s.getAbsent() + s.getExcused();
        }
        return recorded == 0 ? 0 : Math.round(present * 1000.0 / recorded) / 10.0;
    }

    /**
     * Name: getUpcomingHolidays
     * Purpose: Next public holidays from today.
     *
     * @param count how many
     * @return holidays
     */
    public List<PublicHoliday> getUpcomingHolidays(int count) {
        List<PublicHoliday> list = new ArrayList<>();
        for (PublicHoliday h : policy.getHolidays()) {
            if (!h.getDate().isBefore(HrDates.today()) && list.size() < count) {
                list.add(h);
            }
        }
        return list;
    }

    /** @return number of disciplinary cases still in progress */
    public int getOpenDisciplinaryCount() {
        return new DisciplineManager(system).getOpenCases().size();
    }

    /** @return number of open offboarding cases */
    public int getOpenOffboardingCount() {
        int n = 0;
        for (OffboardingCase c : system.getOffboardingCases()) {
            if (c.getStage() == OffboardingCase.Stage.IN_PROGRESS
                    || c.getStage() == OffboardingCase.Stage.SETTLEMENT_READY) {
                n++;
            }
        }
        return n;
    }

    /**
     * Name: getRecentActivity
     * Purpose: Latest audit entries.
     *
     * @param count how many
     * @return entries, newest first
     */
    public List<AuditEntry> getRecentActivity(int count) {
        List<AuditEntry> all = system.getAuditLog();
        return new ArrayList<>(all.subList(0, Math.min(count, all.size())));
    }

    /**
     * Name: getAnniversaries
     * Purpose: Work anniversaries in the next days.
     *
     * @param days look-ahead window
     * @return rows {employee name, years, date}
     */
    public List<Object[]> getAnniversaries(int days) {
        List<Object[]> list = new ArrayList<>();
        LocalDate today = HrDates.today();
        for (Employee e : getEmployed()) {
            LocalDate hire = e.getProfile().getHireDate();
            if (hire == null) {
                continue;
            }
            LocalDate next = hire.withYear(today.getYear());
            if (next.isBefore(today)) {
                next = next.plusYears(1);
            }
            int years = next.getYear() - hire.getYear();
            if (years > 0 && !next.isAfter(today.plusDays(days))) {
                list.add(new Object[] {e, years, next});
            }
        }
        list.sort((a, b) -> ((LocalDate) a[2]).compareTo((LocalDate) b[2]));
        return list;
    }

    /** @return average service of employed staff in years */
    public double getAverageService() {
        double total = 0;
        int n = 0;
        for (Employee e : getEmployed()) {
            if (e.getProfile().getHireDate() != null) {
                total += HrDates.serviceYears(e.getProfile().getHireDate(), HrDates.today());
                n++;
            }
        }
        return n == 0 ? 0 : Math.round(total / n * 10.0) / 10.0;
    }
}
