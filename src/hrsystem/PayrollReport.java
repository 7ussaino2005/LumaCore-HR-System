package hrsystem;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * Name: PayrollReport
 * Purpose: Business-domain class that produces the fortnightly payroll
 * report. Every fortnight employees are paid 1/26th of their annual
 * salary. The report groups employees by department, lists each
 * employee's name, ID and two-week pay, shows a total for every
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

    /** The HR system the report is produced from. */
    private final HrSystem system;

    /**
     * Name: PayrollReport Constructor
     * Purpose: Creates a payroll report for an HR system.
     *
     * @param system HR system used for the report
     * @throws NullPointerException if system is null
     */
    public PayrollReport(HrSystem system) {
        if (system == null) {
            throw new NullPointerException("HR system cannot be null.");
        }
        this.system = system;
    }

    /**
     * Name: getFortnightlyPay
     * Purpose: Calculates an employee's pay for two weeks.
     *
     * @param employee the employee
     * @return fortnightly pay in BD
     * @throws NullPointerException if employee is null
     */
    public double getFortnightlyPay(Employee employee) {
        if (employee == null) {
            throw new NullPointerException("Employee cannot be null.");
        }
        return employee.getFortnightlyPay();
    }

    /**
     * Name: calculateDepartmentTotal
     * Purpose: Calculates the total fortnightly pay of a department.
     *
     * @param department department to calculate
     * @return department fortnightly total in BD
     * @throws NullPointerException if department is null
     */
    public double calculateDepartmentTotal(Department department) {
        if (department == null) {
            throw new NullPointerException("Department cannot be null.");
        }
        return department.getFortnightlyTotal();
    }

    /**
     * Name: calculateCompanyTotal
     * Purpose: Calculates the total fortnightly pay for the company.
     *
     * @return company fortnightly total in BD
     */
    public double calculateCompanyTotal() {
        return system.getCompanyFortnightlyTotal();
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
        out.append(center("FORTNIGHTLY PAYROLL REPORT")).append('\n');
        out.append(line).append('\n');
        out.append("Generated : ").append(date).append('\n');
        out.append("Pay basis : 1/26th of the annual pay-scale salary\n");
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
                    "Employee Name", "Employee ID", "Fortnightly Pay"));
            out.append(thin).append('\n');

            if (department.getEmployeeCount() == 0) {
                out.append("  (No employees in this department)\n");
            }
            for (Employee employee : department.getEmployees()) {
                out.append(String.format("%-38s %-14s %18s%n",
                        clip(employee.getFullName(), 38),
                        employee.getFormattedId(),
                        PayScale.formatAmount(getFortnightlyPay(employee))));
            }
            out.append(thin).append('\n');
            out.append(String.format("%-53s %18s%n",
                    "DEPARTMENT TOTAL (" + department.getEmployeeCount() + " employees)",
                    PayScale.formatAmount(calculateDepartmentTotal(department))));
            out.append('\n');
        }

        out.append(line).append('\n');
        out.append(String.format("%-53s %18s%n", "COMPANY TOTAL ("
                + system.getEmployees().size() + " employees)",
                PayScale.formatAmount(calculateCompanyTotal())));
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
