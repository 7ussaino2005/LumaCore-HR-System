package hrsystem;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Name: FinalSettlement
 * Purpose: Business-domain class holding the result of a final
 * settlement calculation: each amount with the legal basis used
 * (end-of-service indemnity, leave encashment, notice compensation,
 * compensation for unjustified termination, outstanding loans), the
 * payment due date and warnings that need HR attention.
 *
 * @author Hussain Alaskari
 * @version 3.0
 */
public class FinalSettlement implements Serializable {

    private static final long serialVersionUID = 1L;

    /** One amount in the settlement. */
    public static class Line implements Serializable {
        private static final long serialVersionUID = 1L;
        private final String item;
        private final double amount;
        private final String basis;

        /**
         * Name: Line Constructor
         * Purpose: Creates a settlement line.
         *
         * @param item description
         * @param amount amount (negative for deductions)
         * @param basis calculation and legal basis
         */
        public Line(String item, double amount, String basis) {
            this.item = item;
            this.amount = Payslip.round(amount);
            this.basis = basis;
        }

        /** @return description */
        public String getItem() {
            return item;
        }

        /** @return amount */
        public double getAmount() {
            return amount;
        }

        /** @return calculation basis */
        public String getBasis() {
            return basis;
        }
    }

    private final LocalDate calculatedOn;
    private final LocalDate dueDate;
    private final double serviceYears;
    private final double wageBase;
    private final ArrayList<Line> lines = new ArrayList<>();
    private final ArrayList<String> warnings = new ArrayList<>();

    /**
     * Name: FinalSettlement Constructor
     * Purpose: Creates an empty settlement.
     *
     * @param dueDate date by which it must be paid (Art. 40(b)(4))
     * @param serviceYears service length in years
     * @param wageBase monthly wage base (Art. 47)
     */
    public FinalSettlement(LocalDate dueDate, double serviceYears, double wageBase) {
        this.calculatedOn = HrDates.today();
        this.dueDate = dueDate;
        this.serviceYears = serviceYears;
        this.wageBase = wageBase;
    }

    void addLine(String item, double amount, String basis) {
        lines.add(new Line(item, amount, basis));
    }

    void addWarning(String warning) {
        warnings.add(warning);
    }

    /** @return calculation date */
    public LocalDate getCalculatedOn() {
        return calculatedOn;
    }

    /** @return payment due date */
    public LocalDate getDueDate() {
        return dueDate;
    }

    /** @return service years */
    public double getServiceYears() {
        return serviceYears;
    }

    /** @return wage base */
    public double getWageBase() {
        return wageBase;
    }

    /** @return read-only lines */
    public List<Line> getLines() {
        return Collections.unmodifiableList(lines);
    }

    /** @return read-only warnings */
    public List<String> getWarnings() {
        return Collections.unmodifiableList(warnings);
    }

    /**
     * Name: getTotal
     * Purpose: Net amount payable to the employee.
     *
     * @return BHD (never negative)
     */
    public double getTotal() {
        double total = 0;
        for (Line line : lines) {
            total += line.getAmount();
        }
        return Payslip.round(Math.max(0, total));
    }

    /**
     * Name: findAmount
     * Purpose: Returns the amount of a line whose description starts with text.
     *
     * @param prefix start of the description
     * @return the amount, or 0
     */
    public double findAmount(String prefix) {
        for (Line line : lines) {
            if (line.getItem().startsWith(prefix)) {
                return line.getAmount();
            }
        }
        return 0;
    }
}
