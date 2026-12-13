package hrsystem;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Name: PayrollRun
 * Purpose: Business-domain class for one month's payroll: the payslips,
 * totals and the approval / payment workflow (draft, approved, paid).
 * An approved run is locked so payroll history cannot be changed.
 *
 * @author Hussain Alaskari
 * @version 3.0
 */
public class PayrollRun implements Serializable {

    private static final long serialVersionUID = 1L;

    private final YearMonth month;
    private final LocalDateTime createdAt;
    private final String createdBy;

    /**
     * Usernames of everyone who prepared or changed the draft. Null in
     * runs saved before version 5.1.
     */
    private java.util.ArrayList<String> editors;
    private HrTypes.PayrollStatus status;
    private String approvedBy;
    private LocalDateTime approvedAt;
    private LocalDate paidDate;
    private final ArrayList<Payslip> payslips;

    /**
     * Name: PayrollRun Constructor
     * Purpose: Creates a draft payroll run.
     *
     * @param month the payroll month
     * @param payslips calculated payslips
     * @param createdBy user who calculated it
     * @throws NullPointerException if month or payslips is null
     */
    public PayrollRun(YearMonth month, List<Payslip> payslips, String createdBy) {
        if (month == null || payslips == null) {
            throw new NullPointerException("Payroll month and payslips are required.");
        }
        this.month = month;
        this.payslips = new ArrayList<>(payslips);
        this.createdBy = HrRecords.optional(createdBy);
        this.createdAt = HrDates.now();
        this.status = HrTypes.PayrollStatus.DRAFT;
    }

    /**
     * Name: addEditor
     * Purpose: Remembers who prepared or changed the draft, so the same
     * person cannot approve it. The username is kept because a display
     * name can be changed.
     *
     * @param user the account, or null for start-up code
     */
    void addEditor(UserAccount user) {
        if (editors == null) {
            editors = new java.util.ArrayList<>();
        }
        if (user != null && !editors.contains(user.getUsername())) {
            editors.add(user.getUsername());
        }
    }

    /** Copies the editors of the draft that this run replaces. */
    void keepEditorsOf(PayrollRun old) {
        if (old.editors != null) {
            editors = new java.util.ArrayList<>(old.editors);
        }
    }

    /**
     * Name: wasEditedBy
     * Purpose: Tells whether a user worked on this draft.
     *
     * @param user the account
     * @return true if the user prepared or changed it
     */
    public boolean wasEditedBy(UserAccount user) {
        if (editors == null) {
            return createdBy.equals(user.getDisplayName());
        }
        return editors.contains(user.getUsername());
    }

    /**
     * Name: approve
     * Purpose: Approves and locks the payroll.
     *
     * @param user approver
     * @throws IllegalStateException if not a draft
     */
    public void approve(String user) {
        if (status != HrTypes.PayrollStatus.DRAFT) {
            throw new IllegalStateException("Only a draft payroll can be approved.");
        }
        status = HrTypes.PayrollStatus.APPROVED;
        approvedBy = HrRecords.optional(user);
        approvedAt = HrDates.now();
    }

    /**
     * Name: markPaid
     * Purpose: Records that salaries were paid through the WPS.
     *
     * @param date payment date
     * @throws IllegalStateException if not approved
     * @throws NullPointerException if date is null
     */
    public void markPaid(LocalDate date) {
        if (date == null) {
            throw new NullPointerException("Payment date cannot be null.");
        }
        if (status != HrTypes.PayrollStatus.APPROVED) {
            throw new IllegalStateException("Approve the payroll before marking it as paid.");
        }
        status = HrTypes.PayrollStatus.PAID;
        paidDate = date;
    }

    /** @return the month */
    public YearMonth getMonth() {
        return month;
    }

    /** @return creation time */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /** @return who created it */
    public String getCreatedBy() {
        return createdBy;
    }

    /** @return status */
    public HrTypes.PayrollStatus getStatus() {
        return status;
    }

    /** @return approver or null */
    public String getApprovedBy() {
        return approvedBy;
    }

    /** @return approval time or null */
    public LocalDateTime getApprovedAt() {
        return approvedAt;
    }

    /** @return payment date or null */
    public LocalDate getPaidDate() {
        return paidDate;
    }

    /** @return read-only payslips */
    public List<Payslip> getPayslips() {
        return Collections.unmodifiableList(payslips);
    }

    /**
     * Name: findPayslip
     * Purpose: Finds the payslip of an employee.
     *
     * @param employeeId employee ID
     * @return the payslip or null
     */
    public Payslip findPayslip(int employeeId) {
        for (Payslip p : payslips) {
            if (p.getEmployeeId() == employeeId) {
                return p;
            }
        }
        return null;
    }

    /**
     * Name: getTotalGross
     * Purpose: Total gross pay.
     *
     * @return BHD
     */
    public double getTotalGross() {
        double t = 0;
        for (Payslip p : payslips) {
            t += p.getGross();
        }
        return Payslip.round(t);
    }

    /**
     * Name: getTotalNet
     * Purpose: Total net pay.
     *
     * @return BHD
     */
    public double getTotalNet() {
        double t = 0;
        for (Payslip p : payslips) {
            t += p.getNet();
        }
        return Payslip.round(t);
    }

    /**
     * Name: getTotalDeductions
     * Purpose: Total deductions.
     *
     * @return BHD
     */
    public double getTotalDeductions() {
        double t = 0;
        for (Payslip p : payslips) {
            t += p.getTotalDeductions();
        }
        return Payslip.round(t);
    }

    /**
     * Name: getTotalEmployerCost
     * Purpose: Total employer cost including social insurance.
     *
     * @return BHD
     */
    public double getTotalEmployerCost() {
        double t = 0;
        for (Payslip p : payslips) {
            t += p.getEmployerCost();
        }
        return Payslip.round(t);
    }

    /**
     * Name: getWpsDueDate
     * Purpose: Last day of the payroll month, the date by which salaries
     * should be transferred (Art. 40(b)(1): at least once a month).
     *
     * @return the due date
     */
    public LocalDate getWpsDueDate() {
        return month.atEndOfMonth();
    }
}
