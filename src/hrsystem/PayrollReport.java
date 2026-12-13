package hrsystem;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * Name: PayrollReport
 * Purpose: Business-domain class that produces the payroll report.
 * Employees are paid once a month, 1/12th of their annual salary. The
 * two-week report of Req-11 (1/26th) can still be produced. The report
 * groups employees by department, lists each
 * employee's name, ID and pay, shows a total for every
 * department and a total for the whole company, and is saved as the
 * plain-text file payroll.txt so it can be printed.
 *
 * @author Hussain Alaskari
 * @version 2.0
 */
public class PayrollReport {

    /** Name of the plain-text report file. */
    public static final String REPORT_FILE = "payroll.txt";

    /** Company name printed in the report heading. */
    private static final String COMPANY = "LUMACORE ENGINEERING";

    /** Width of the report in characters. */
    private static final int WIDTH = 72;

    /** How often the pay in the report is paid. */
    public enum Period {
        /** Once a month: 1/12th of the annual salary. */
        MONTHLY("Monthly", "MONTHLY PAYROLL REPORT", "Monthly Basic Pay",
                "1/12th of the annual pay-scale salary, before allowances and deductions"),
        /** Every two weeks: 1/26th of the annual salary (Req-11). */
        FORTNIGHTLY("Every two weeks (Req-11)", "FORTNIGHTLY PAYROLL REPORT", "Fortnightly Pay",
                "1/26th of the annual pay-scale salary");

        private final String label;
        private final String heading;
        private final String column;
        private final String basis;

        Period(String label, String heading, String column, String basis) {
            this.label = label;
            this.heading = heading;
            this.column = column;
            this.basis = basis;
        }

        /** @return how the pay is calculated */
        public String getBasis() {
            return basis;
        }

        /** @return the title of the pay column */
        public String getColumn() {
            return column;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** The HR system the report is produced from. */
    private final HrSystem system;

    /** The pay period of the report. */
    private final Period period;

    /**
     * Name: PayrollReport Constructor
     * Purpose: Creates the monthly payroll report for an HR system.
     *
     * @param system HR system used for the report
     * @throws NullPointerException if system is null
     */
    public PayrollReport(HrSystem system) {
        this(system, Period.MONTHLY);
    }

    /**
     * Name: PayrollReport Constructor
     * Purpose: Creates a payroll report for a chosen pay period.
     *
     * @param system HR system used for the report
     * @param period monthly or every two weeks
     * @throws NullPointerException if system or period is null
     */
    public PayrollReport(HrSystem system, Period period) {
        if (system == null) {
            throw new NullPointerException("HR system cannot be null.");
        }
        if (period == null) {
            throw new NullPointerException("Pay period cannot be null.");
        }
        this.system = system;
        this.period = period;
    }

    /**
     * Name: getPay
     * Purpose: Calculates an employee's pay for the period of the report.
     *
     * @param employee the employee
     * @return pay for one period in BD
     * @throws NullPointerException if employee is null
     */
    public double getPay(Employee employee) {
        if (employee == null) {
            throw new NullPointerException("Employee cannot be null.");
        }
        return period == Period.MONTHLY ? employee.getMonthlyBasic() : employee.getFortnightlyPay();
    }

    /**
     * Name: calculateDepartmentTotal
     * Purpose: Calculates the total pay of a department for the period.
     *
     * @param department department to calculate
     * @return department total in BD
     * @throws NullPointerException if department is null
     */
    public double calculateDepartmentTotal(Department department) {
        if (department == null) {
            throw new NullPointerException("Department cannot be null.");
        }
        return period == Period.MONTHLY ? department.getMonthlyTotal() : department.getFortnightlyTotal();
    }

    /**
     * Name: calculateCompanyTotal
     * Purpose: Calculates the total pay of the company for the period.
     *
     * @return company total in BD
     */
    public double calculateCompanyTotal() {
        return period == Period.MONTHLY ? system.getCompanyMonthlyTotal() : system.getCompanyFortnightlyTotal();
    }

    /**
     * Name: format
     * Purpose: Formats an amount: monthly pay is exact to the fils.
     *
     * @param amount amount in BD
     * @return the formatted amount
     */
    public String format(double amount) {
        return period == Period.MONTHLY ? PayScale.formatMonthly(amount) : PayScale.formatAmount(amount);
    }

    /**
     * Name: buildReport
     * Purpose: Creates the complete text of the payroll report.
     *
     * @return the report text
     */
    public String buildReport() {
        StringBuilder out = new StringBuilder();
        String line = repeat('=', WIDTH);
        String thin = repeat('-', WIDTH);
        String date = new SimpleDateFormat("dd/MM/yyyy HH:mm").format(new Date());

        out.append(line).append('\n');
        out.append(center(COMPANY)).append('\n');
        out.append(center(period.heading)).append('\n');
        out.append(line).append('\n');
        out.append("Generated : ").append(date).append('\n');
        out.append("Pay basis : ").append(period.basis.replace(", ", ",\n            ")).append('\n');
        out.append("Totals    : ").append(system.getDepartments().size())
                .append(" departments, ").append(system.getEmployees().size())
                .append(" employees\n\n");

        int number = 1;
        for (Department department : system.getDepartments()) {
            out.append(line).append('\n');
            out.append(String.format("DEPARTMENT %d: %s (%s)%n", number++,
                    department.getName().toUpperCase(), department.getFormattedId()));
            out.append("Location  : ").append(department.getLocation()).append('\n');
            Employee head = department.getHead();
            out.append("Head      : ")
                    .append(head == null ? "Not assigned" : head.getFullName())
                    .append('\n');
            out.append(thin).append('\n');
            out.append(String.format("%-38s %-14s %18s%n",
                    "Employee Name", "Employee ID", period.column));
            out.append(thin).append('\n');

            if (department.getEmployeeCount() == 0) {
                out.append("  (No employees in this department)\n");
            }
            for (Employee employee : department.getEmployees()) {
                out.append(String.format("%-38s %-14s %18s%n",
                        clip(employee.getFullName(), 38),
                        employee.getFormattedId(),
                        format(getPay(employee))));
            }
            out.append(thin).append('\n');
            out.append(String.format("%-53s %18s%n",
                    "DEPARTMENT TOTAL (" + department.getEmployeeCount() + " employees)",
                    format(calculateDepartmentTotal(department))));
            out.append('\n');
        }

        out.append(line).append('\n');
        out.append(String.format("%-53s %18s%n", "COMPANY TOTAL ("
                + system.getEmployees().size() + " employees)",
                format(calculateCompanyTotal())));
        out.append(line).append('\n');
        out.append(center("*** End of Report ***")).append('\n');
        return out.toString();
    }

    /**
     * Name: generatePayrollReport
     * Purpose: Writes the report to payroll.txt in the working folder.
     *
     * @return the file that was written
     * @throws IOException if the file cannot be written
     */
    public File generatePayrollReport() throws IOException {
        PreviewMode.requireWritable();
        system.require(UserAccount.Permission.VIEW_SALARY);
        return writeReport(new File(REPORT_FILE));
    }

    /**
     * Name: writeReport
     * Purpose: Writes the report to the given plain-text file.
     *
     * @param file file to write
     * @return the file that was written
     * @throws NullPointerException if file is null
     * @throws IOException if the file cannot be written
     */
    public File writeReport(File file) throws IOException {
        if (file == null) {
            throw new NullPointerException("Report file cannot be null.");
        }
        try (PrintWriter writer = new PrintWriter(file, "UTF-8")) {
            writer.print(buildReport().replace("\n", System.lineSeparator()));
            if (writer.checkError()) {
                throw new IOException("Error while writing " + file.getName());
            }
        }
        return file;
    }

    /**
     * Name: repeat
     * Purpose: Builds a string made of one character repeated.
     *
     * @param c character to repeat
     * @param count how many times
     * @return the repeated characters
     */
    private static String repeat(char c, int count) {
        StringBuilder builder = new StringBuilder(count);
        for (int i = 0; i < count; i++) {
            builder.append(c);
        }
        return builder.toString();
    }

    /**
     * Name: center
     * Purpose: Centres text within the report width.
     *
     * @param text text to centre
     * @return the padded text
     */
    private static String center(String text) {
        int padding = Math.max(0, (WIDTH - text.length()) / 2);
        return repeat(' ', padding) + text;
    }

    /**
     * Name: clip
     * Purpose: Shortens text that is too long for its column.
     *
     * @param text the text
     * @param max maximum length
     * @return the text, shortened if necessary
     */
    private static String clip(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max - 3) + "...";
    }
}
