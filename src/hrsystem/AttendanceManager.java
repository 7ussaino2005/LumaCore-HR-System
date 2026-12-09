package hrsystem;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Name: AttendanceManager
 * Purpose: Business-logic class for attendance. It records daily
 * attendance and works out lateness, early departure, overtime (day and
 * night, Art. 54), Ramadan hours (Art. 51(b)), work on the weekly rest day
 * (Art. 57) and on public holidays (Art. 64), break deduction (Art. 52),
 * daily limits (Art. 53) and unexcused absence warnings (Art. 107(4)).
 *
 * @author Hussain Alaskari
 * @version 3.0
 */
public class AttendanceManager {

    private final HrSystem system;
    private final PolicySettings policy;

    /**
     * Name: DayResult
     * Purpose: Calculated figures for one attendance record.
     */
    public static class DayResult {
        long lateMinutes;
        long earlyMinutes;
        double workedHours;
        double scheduledHours;
        double overtimeDayHours;
        double overtimeNightHours;
        double restDayHours;
        double holidayHours;
        final List<String> flags = new ArrayList<>();

        /** @return minutes late after the grace period */
        public long getLateMinutes() {
            return lateMinutes;
        }

        /** @return minutes left before the scheduled end */
        public long getEarlyMinutes() {
            return earlyMinutes;
        }

        /** @return hours actually worked, breaks excluded */
        public double getWorkedHours() {
            return workedHours;
        }

        /** @return hours scheduled that day */
        public double getScheduledHours() {
            return scheduledHours;
        }

        /** @return overtime hours in the day period */
        public double getOvertimeDayHours() {
            return overtimeDayHours;
        }

        /** @return overtime hours in the night period */
        public double getOvertimeNightHours() {
            return overtimeNightHours;
        }

        /** @return hours worked on the weekly rest day */
        public double getRestDayHours() {
            return restDayHours;
        }

        /** @return hours worked on a public holiday */
        public double getHolidayHours() {
            return holidayHours;
        }

        /** @return compliance flags for the day */
        public List<String> getFlags() {
            return flags;
        }
    }

    /**
     * Name: MonthSummary
     * Purpose: Totals for one employee in one month.
     */
    public static class MonthSummary {
        int present;
        int absent;
        int excused;
        int lateDays;
        long lateMinutes;
        long earlyMinutes;
        double overtimeDayHours;
        double overtimeNightHours;
        double restDayHours;
        double holidayHours;
        double compensatoryHours;
        int scheduledDays;
        final List<String> flags = new ArrayList<>();

        /** @return days present (including rest-day and holiday work) */
        public int getPresent() {
            return present;
        }

        /** @return unexcused absences */
        public int getAbsent() {
            return absent;
        }

        /** @return excused absences */
        public int getExcused() {
            return excused;
        }

        /** @return days with lateness */
        public int getLateDays() {
            return lateDays;
        }

        /** @return total minutes late */
        public long getLateMinutes() {
            return lateMinutes;
        }

        /** @return total minutes of early departure */
        public long getEarlyMinutes() {
            return earlyMinutes;
        }

        /** @return day overtime hours */
        public double getOvertimeDayHours() {
            return overtimeDayHours;
        }

        /** @return night overtime hours */
        public double getOvertimeNightHours() {
            return overtimeNightHours;
        }

        /** @return paid rest-day hours */
        public double getRestDayHours() {
            return restDayHours;
        }

        /** @return paid holiday hours */
        public double getHolidayHours() {
            return holidayHours;
        }

        /** @return rest-day/holiday hours taken as a replacement day off */
        public double getCompensatoryHours() {
            return compensatoryHours;
        }

        /** @return working days in the month */
        public int getScheduledDays() {
            return scheduledDays;
        }

        /** @return compliance flags */
        public List<String> getFlags() {
            return flags;
        }

        /** @return attendance rate in percent of recorded working days */
        public double getAttendanceRate() {
            int recorded = present + absent + excused;
            return recorded == 0 ? 0 : Math.round(present * 1000.0 / recorded) / 10.0;
        }
    }

    /**
     * Name: AttendanceManager Constructor
     * Purpose: Creates the manager for a system.
     *
     * @param system the HR system
     */
    public AttendanceManager(HrSystem system) {
        if (system == null) {
            throw new NullPointerException("System cannot be null.");
        }
        this.system = system;
        this.policy = system.getPolicy();
    }

    /**
     * Name: find
     * Purpose: Returns the record of an employee on a date, or null.
     *
     * @param employeeId the employee
     * @param date the date
     * @return the record or null
     */
    public AttendanceRecord find(int employeeId, LocalDate date) {
        for (AttendanceRecord r : system.getAttendance()) {
            if (r.getEmployeeId() == employeeId && r.getDate().equals(date)) {
                return r;
            }
        }
        return null;
    }

    /**
     * Name: record
     * Purpose: Records (or replaces) the attendance of an employee for a
     * day. "Present" on a rest day or public holiday is recorded
     * automatically as rest-day or holiday work.
     *
     * @param employeeId the employee
     * @param date the date
     * @param status attendance status
     * @param checkIn check-in time (null if absent)
     * @param checkOut check-out time (null if absent)
     * @param note note
     * @param compensatoryDay true if the worker chose a replacement day off
     * instead of the 150% premium (Arts. 57(b) and 64)
     * @return compliance warnings for the day (may be empty)
     * @throws SecurityException without MANAGE_ATTENDANCE
     * @throws IllegalArgumentException if the data is invalid
     */
    public List<String> record(int employeeId, LocalDate date, HrTypes.AttendanceStatus status,
            LocalTime checkIn, LocalTime checkOut, String note, boolean compensatoryDay) {
        system.require(UserAccount.Permission.MANAGE_ATTENDANCE);
        system.requireScope(employeeId);
        Employee employee = system.findEmployeeOrThrow(employeeId);
        EmployeeProfile p = employee.getProfile();
        if (date == null) {
            throw new IllegalArgumentException("Enter the date.");
        }
        if (p.getHireDate() != null && date.isBefore(p.getHireDate())) {
            throw new IllegalArgumentException("The date is before the hire date.");
        }
        if (!p.getStatus().isEmployed() && p.getSeparationDate() != null
                && date.isAfter(p.getSeparationDate())) {
            throw new IllegalArgumentException("The employee had left by this date.");
        }
        if (status == HrTypes.AttendanceStatus.PRESENT) {
            if (policy.findHoliday(date) != null) {
                status = HrTypes.AttendanceStatus.HOLIDAY_WORK;
            } else if (policy.isDayOff(date)) {
                status = HrTypes.AttendanceStatus.REST_DAY_WORK;
            }
        }
        if (status == HrTypes.AttendanceStatus.ABSENT
                && new LeaveManager(system).getLeaveOn(employeeId, date) != null) {
            throw new IllegalArgumentException("The employee is on approved leave on this date.");
        }
        AttendanceRecord existing = find(employeeId, date);
        if (existing == null) {
            existing = new AttendanceRecord(employeeId, date, status, checkIn, checkOut, note,
                    system.getCurrentUserName());
            system.attendanceList().add(existing);
            system.audit("CREATE", employee.getFormattedId(), "Attendance " + HrDates.format(date)
                    + ": " + status.getLabel());
        } else {
            existing.update(status, checkIn, checkOut, note, system.getCurrentUserName());
            system.audit("UPDATE", employee.getFormattedId(), "Attendance " + HrDates.format(date)
                    + " changed to " + status.getLabel());
        }
        existing.setCompensatoryDayChosen(compensatoryDay);
        List<String> warnings = new ArrayList<>(analyse(existing).getFlags());
        String absence = absenceWarning(employeeId, date.getYear());
        if (absence != null && status == HrTypes.AttendanceStatus.ABSENT) {
            warnings.add(absence);
        }
        if (status == HrTypes.AttendanceStatus.REST_DAY_WORK && workedPreviousRestDay(employeeId, date)) {
            warnings.add("Second consecutive rest day worked: more than two in a row needs the "
                    + "worker's written consent (Art. 57(b)).");
        }
        return warnings;
    }

    private boolean workedPreviousRestDay(int employeeId, LocalDate date) {
        for (int i = 1; i <= 7; i++) {
            LocalDate d = date.minusDays(i);
            if (d.getDayOfWeek() == policy.getRestDay()) {
                AttendanceRecord r = find(employeeId, d);
                return r != null && r.getStatus() == HrTypes.AttendanceStatus.REST_DAY_WORK;
            }
        }
        return false;
    }

    /**
     * Name: delete
     * Purpose: Deletes an attendance record.
     *
     * @param record the record
     * @throws SecurityException without MANAGE_ATTENDANCE
     */
    public void delete(AttendanceRecord record) {
        system.require(UserAccount.Permission.MANAGE_ATTENDANCE);
        system.requireScope(record.getEmployeeId());
        system.attendanceList().remove(record);
        system.audit("DELETE", "EMP-" + record.getEmployeeId(), "Attendance "
                + HrDates.format(record.getDate()) + " deleted");
    }

    /**
     * Name: isRamadanHours
     * Purpose: Tells whether reduced Ramadan hours apply to an employee on
     * a date (Art. 51(b) applies to Muslim workers).
     *
     * @param employee the employee
     * @param date the date
     * @return true if Ramadan hours apply
     */
    public boolean isRamadanHours(Employee employee, LocalDate date) {
        return policy.isRamadan(date) && employee.getProfile().isMuslimProvisions();
    }

    /**
     * Name: analyse
     * Purpose: Calculates lateness, overtime and compliance flags for one
     * record.
     *
     * @param record the record
     * @return the calculated figures
     */
    public DayResult analyse(AttendanceRecord record) {
        DayResult result = new DayResult();
        Employee employee = system.findEmployee(record.getEmployeeId());
        boolean ramadan = employee != null && isRamadanHours(employee, record.getDate());
        double scheduled = ramadan ? policy.value(PolicySettings.RAMADAN_DAILY_HOURS)
                : policy.getScheduledHours();
        LocalTime start = policy.getWorkStart();
        LocalTime end = ramadan ? start.plusMinutes(Math.round(scheduled * 60)) : policy.getWorkEnd();
        result.scheduledHours = scheduled;
        if (record.getCheckIn() == null || record.getCheckOut() == null) {
            result.scheduledHours = record.getStatus() == HrTypes.AttendanceStatus.ABSENT ? scheduled : 0;
            return result;
        }
        long span = record.getSpanMinutes();
        long breakMinutes = span > 6 * 60 ? policy.intValue(PolicySettings.BREAK_MIN_MINUTES) : 0;
        double worked = Math.max(0, span - breakMinutes) / 60.0;
        result.workedHours = round2(worked);
        HrTypes.AttendanceStatus status = record.getStatus();
        if (status == HrTypes.AttendanceStatus.REST_DAY_WORK) {
            result.restDayHours = result.workedHours;
        } else if (status == HrTypes.AttendanceStatus.HOLIDAY_WORK) {
            result.holidayHours = result.workedHours;
        } else {
            long grace = policy.intValue(PolicySettings.LATE_GRACE_MINUTES);
            long late = Duration.between(start, record.getCheckIn()).toMinutes();
            result.lateMinutes = late > grace ? late : 0;
            long early = Duration.between(record.getCheckOut(), end).toMinutes();
            result.earlyMinutes = Math.max(0, early);
            double overtime = Math.max(0, worked - scheduled);
            if (overtime > 0) {
                double night = Math.min(overtime, nightMinutes(record.getCheckIn(),
                        record.getCheckOut()) / 60.0);
                result.overtimeNightHours = round2(night);
                result.overtimeDayHours = round2(overtime - night);
            }
        }
        double dailyMax = ramadan ? policy.value(PolicySettings.RAMADAN_DAILY_HOURS)
                : policy.value(PolicySettings.DAILY_HOURS_MAX);
        if (!ramadan && worked > dailyMax + 1e-9) {
            result.flags.add(HrDates.format(record.getDate()) + ": " + round2(worked)
                    + " hours worked, above the " + LegalRule.format(dailyMax)
                    + "-hour daily limit including overtime (Art. 53(a)).");
        }
        if (ramadan && worked > scheduled + 1e-9) {
            result.flags.add(HrDates.format(record.getDate()) + ": Ramadan working hours exceeded "
                    + "(Art. 51(b)); extra time is paid as overtime.");
        }
        if (span / 60.0 > policy.value(PolicySettings.DAILY_SPREAD_MAX) + 1e-9) {
            result.flags.add(HrDates.format(record.getDate()) + ": time between start and end of "
                    + "work exceeds " + LegalRule.format(policy.value(PolicySettings.DAILY_SPREAD_MAX))
                    + " hours (Art. 53(b)).");
        }
        return result;
    }

    /**
     * Name: nightMinutes
     * Purpose: Counts the minutes of a shift inside the night period set in
     * the policy (default 19:00 to 06:00; flagged for review).
     *
     * @param in check-in
     * @param out check-out
     * @return minutes at night
     */
    long nightMinutes(LocalTime in, LocalTime out) {
        int nightStart = policy.intValue(PolicySettings.NIGHT_START_HOUR) * 60;
        int nightEnd = policy.intValue(PolicySettings.NIGHT_END_HOUR) * 60;
        int a = in.getHour() * 60 + in.getMinute();
        int b = out.getHour() * 60 + out.getMinute();
        long minutes = 0;
        minutes += overlap(a, b, 0, nightEnd);
        minutes += overlap(a, b, nightStart, 24 * 60);
        return minutes;
    }

    private static long overlap(int a, int b, int c, int d) {
        return Math.max(0, Math.min(b, d) - Math.max(a, c));
    }

    private static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    /**
     * Name: recordsFor
     * Purpose: Returns the records of an employee in a month, by date.
     *
     * @param employeeId the employee
     * @param month the month
     * @return the records
     */
    public List<AttendanceRecord> recordsFor(int employeeId, YearMonth month) {
        List<AttendanceRecord> list = new ArrayList<>();
        for (AttendanceRecord r : system.getAttendance()) {
            if (r.getEmployeeId() == employeeId && YearMonth.from(r.getDate()).equals(month)) {
                list.add(r);
            }
        }
        list.sort(Comparator.comparing(AttendanceRecord::getDate));
        return list;
    }

    /**
     * Name: summarise
     * Purpose: Totals an employee's attendance for a month and checks the
     * weekly hours limit (Art. 51(a)).
     *
     * @param employeeId the employee
     * @param month the month
     * @return the summary
     */
    public MonthSummary summarise(int employeeId, YearMonth month) {
        MonthSummary s = new MonthSummary();
        s.scheduledDays = HrDates.workingDays(month.atDay(1), month.atEndOfMonth(), policy);
        double weekHours = 0;
        int week = -1;
        for (AttendanceRecord r : recordsFor(employeeId, month)) {
            DayResult d = analyse(r);
            switch (r.getStatus()) {
                case ABSENT:
                    s.absent++;
                    break;
                case EXCUSED:
                    s.excused++;
                    break;
                default:
                    s.present++;
                    break;
            }
            if (d.lateMinutes > 0) {
                s.lateDays++;
                s.lateMinutes += d.lateMinutes;
            }
            s.earlyMinutes += d.earlyMinutes;
            s.overtimeDayHours += d.overtimeDayHours;
            s.overtimeNightHours += d.overtimeNightHours;
            if (r.isCompensatoryDayChosen()) {
                s.compensatoryHours += d.restDayHours + d.holidayHours;
            } else {
                s.restDayHours += d.restDayHours;
                s.holidayHours += d.holidayHours;
            }
            s.flags.addAll(d.flags);
            int w = r.getDate().get(java.time.temporal.IsoFields.WEEK_OF_WEEK_BASED_YEAR);
            if (w != week) {
                week = w;
                weekHours = 0;
            }
            weekHours += d.workedHours;
            double weekMax = policy.value(PolicySettings.WEEKLY_HOURS_MAX);
            if (weekHours > weekMax + 1e-9 && weekHours - d.workedHours <= weekMax + 1e-9) {
                s.flags.add("Week of " + HrDates.format(r.getDate()) + ": more than "
                        + LegalRule.format(weekMax) + " hours worked (Art. 51(a)).");
            }
        }
        s.overtimeDayHours = round2(s.overtimeDayHours);
        s.overtimeNightHours = round2(s.overtimeNightHours);
        s.restDayHours = round2(s.restDayHours);
        s.holidayHours = round2(s.holidayHours);
        return s;
    }

    /**
     * Name: absenceCounts
     * Purpose: Counts unexcused absences in a year: the total and the
     * longest run of consecutive working days (Art. 107(4)).
     *
     * @param employeeId the employee
     * @param year the year
     * @return {total, longestConsecutive}
     */
    public int[] absenceCounts(int employeeId, int year) {
        List<LocalDate> dates = new ArrayList<>();
        for (AttendanceRecord r : system.getAttendance()) {
            if (r.getEmployeeId() == employeeId && r.getDate().getYear() == year
                    && r.getStatus() == HrTypes.AttendanceStatus.ABSENT) {
                dates.add(r.getDate());
            }
        }
        dates.sort(null);
        int longest = 0;
        int run = 0;
        LocalDate previous = null;
        for (LocalDate d : dates) {
            if (previous != null && HrDates.addWorkingDays(previous, 1, policy).equals(d)) {
                run++;
            } else {
                run = 1;
            }
            longest = Math.max(longest, run);
            previous = d;
        }
        return new int[] {dates.size(), longest};
    }

    /**
     * Name: absenceWarning
     * Purpose: Returns the Art. 107(4) action point reached, or null.
     *
     * @param employeeId the employee
     * @param year the year
     * @return the warning text, or null
     */
    public String absenceWarning(int employeeId, int year) {
        int[] c = absenceCounts(employeeId, year);
        int dismissInter = policy.intValue(PolicySettings.ABSENCE_INTERMITTENT_DAYS);
        int dismissCons = policy.intValue(PolicySettings.ABSENCE_CONSECUTIVE_DAYS);
        int warnInter = policy.intValue(PolicySettings.ABSENCE_WARN_INTERMITTENT);
        int warnCons = policy.intValue(PolicySettings.ABSENCE_WARN_CONSECUTIVE);
        if (c[0] > dismissInter || c[1] > dismissCons) {
            return c[0] + " unexcused absences (longest run " + c[1] + "): dismissal without notice "
                    + "is possible only if a written warning was issued at the earlier threshold "
                    + "(Art. 107(4)).";
        }
        if (c[0] >= warnInter || c[1] >= warnCons) {
            return c[0] + " unexcused absences (longest run " + c[1] + "): issue the written "
                    + "warning required by Art. 107(4).";
        }
        return null;
    }
}
