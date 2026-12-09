package hrsystem;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Name: AttendanceRecord
 * Purpose: Business-domain class for one employee's attendance on one
 * day: check-in and check-out times, status and notes. Lateness, early
 * departure, worked hours and overtime are calculated from it by
 * AttendanceManager using the working schedule in the policy settings.
 *
 * @author Hussain Alaskari
 * @version 3.0
 */
public class AttendanceRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    private final int employeeId;
    private final LocalDate date;
    private LocalTime checkIn;
    private LocalTime checkOut;
    private HrTypes.AttendanceStatus status;
    private String note;
    private String recordedBy;
    private boolean compensatoryDayChosen;

    /**
     * Name: AttendanceRecord Constructor
     * Purpose: Creates an attendance record after validation.
     *
     * @param employeeId employee ID
     * @param date the day
     * @param status attendance status
     * @param checkIn check-in time (required when present)
     * @param checkOut check-out time (required when present)
     * @param note note
     * @param recordedBy user who recorded it
     * @throws NullPointerException if date or status is null
     * @throws IllegalArgumentException if the times are invalid
     */
    public AttendanceRecord(int employeeId, LocalDate date, HrTypes.AttendanceStatus status,
            LocalTime checkIn, LocalTime checkOut, String note, String recordedBy) {
        if (date == null) {
            throw new NullPointerException("Attendance date cannot be null.");
        }
        this.employeeId = employeeId;
        this.date = date;
        update(status, checkIn, checkOut, note, recordedBy);
    }

    /**
     * Name: update
     * Purpose: Changes the record after validation.
     *
     * @param status attendance status
     * @param checkIn check-in time
     * @param checkOut check-out time
     * @param note note
     * @param recordedBy user who recorded it
     * @throws NullPointerException if status is null
     * @throws IllegalArgumentException if the times are invalid
     */
    public final void update(HrTypes.AttendanceStatus status, LocalTime checkIn,
            LocalTime checkOut, String note, String recordedBy) {
        if (status == null) {
            throw new NullPointerException("Attendance status cannot be null.");
        }
        boolean worked = status == HrTypes.AttendanceStatus.PRESENT
                || status == HrTypes.AttendanceStatus.REST_DAY_WORK
                || status == HrTypes.AttendanceStatus.HOLIDAY_WORK;
        if (worked && (checkIn == null || checkOut == null)) {
            throw new IllegalArgumentException("Enter both check-in and check-out times.");
        }
        if (worked && !checkOut.isAfter(checkIn)) {
            throw new IllegalArgumentException("Check-out must be after check-in "
                    + "(shifts crossing midnight should be split into two records).");
        }
        if (date.isAfter(HrDates.today())) {
            throw new IllegalArgumentException("Attendance cannot be recorded for a future date.");
        }
        this.status = status;
        this.checkIn = worked ? checkIn : null;
        this.checkOut = worked ? checkOut : null;
        this.note = HrRecords.optional(note);
        this.recordedBy = HrRecords.optional(recordedBy);
    }

    /** @return employee ID */
    public int getEmployeeId() {
        return employeeId;
    }

    /** @return the day */
    public LocalDate getDate() {
        return date;
    }

    /** @return check-in time or null */
    public LocalTime getCheckIn() {
        return checkIn;
    }

    /** @return check-out time or null */
    public LocalTime getCheckOut() {
        return checkOut;
    }

    /** @return the status */
    public HrTypes.AttendanceStatus getStatus() {
        return status;
    }

    /** @return the note */
    public String getNote() {
        return note;
    }

    /** @return who recorded it */
    public String getRecordedBy() {
        return recordedBy;
    }

    /**
     * Name: isCompensatoryDayChosen
     * Purpose: For rest-day or holiday work: true if the worker chose a
     * day off instead of the 150% additional pay (Arts. 57(b), 64).
     *
     * @return true if a substitute day was chosen
     */
    public boolean isCompensatoryDayChosen() {
        return compensatoryDayChosen;
    }

    /**
     * Name: setCompensatoryDayChosen
     * Purpose: Records the worker's choice between extra pay and a day off.
     *
     * @param value true for a substitute day off
     */
    public void setCompensatoryDayChosen(boolean value) {
        this.compensatoryDayChosen = value;
    }

    /**
     * Name: getSpanMinutes
     * Purpose: Minutes between check-in and check-out.
     *
     * @return minutes, or 0 if not worked
     */
    public long getSpanMinutes() {
        if (checkIn == null || checkOut == null) {
            return 0;
        }
        return java.time.Duration.between(checkIn, checkOut).toMinutes();
    }
}
