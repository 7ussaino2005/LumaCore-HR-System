package hrsystem;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Name: Department
 * Purpose: Business-domain class that represents a department of the
 * company. It stores the department ID, name, location, the list of
 * employees who work for it and the (optional) department head.
 *
 * @author Hussain Alaskari
 * @version 2.0
 */
public class Department implements Serializable {

    private static final long serialVersionUID = 2L;

    /** Unique ID allocated by the system; never changes. */
    private final int departmentId;

    /** Department name, e.g. "Finance". */
    private String name;

    /** Physical location of the department, e.g. "Manama". */
    private String location;

    /** Employees who currently work for this department. */
    private final ArrayList<Employee> employees;

    /** Head of the department, or null when there is no head. */
    private Employee head;

    /** Colour used for the department everywhere (#RRGGBB), or null. */
    private String colorHex;

    /** Distinct, accessible colours assigned to new departments. */
    private static final String[] PALETTE = {
        "#2563EB", "#16A34A", "#DB2777", "#EA580C", "#7C3AED",
        "#0891B2", "#CA8A04", "#DC2626", "#4F46E5", "#059669",
        "#C026D3", "#0D9488", "#9333EA", "#65A30D", "#E11D48", "#0284C7"
    };

    /**
     * Name: Department Constructor
     * Purpose: Creates a new department with an empty employee list
     * and no department head.
     *
     * @param departmentId unique department ID (greater than 0)
     * @param name department name
     * @param location department location
     * @throws NullPointerException if the name or location is null
     * @throws IllegalArgumentException if the ID, name or location
     * is invalid
     */
    public Department(int departmentId, String name, String location) {

        if (departmentId <= 0) {
            throw new IllegalArgumentException(
                    "Department ID must be greater than zero.");
        }

        this.departmentId = departmentId;
        this.employees = new ArrayList<>();
        this.head = null;

        setName(name);
        setLocation(location);
    }

    /**
     * Name: getDepartmentId
     * Purpose: Returns the unique department ID.
     *
     * @return department ID
     */
    public int getDepartmentId() {
        return departmentId;
    }

    /**
     * Name: getFormattedId
     * Purpose: Returns the department ID as shown to users, e.g. "DEP-101".
     *
     * @return the formatted department ID
     */
    public String getFormattedId() {
        return "DEP-" + departmentId;
    }

    /**
     * Name: getName
     * Purpose: Returns the department name.
     *
     * @return department name
     */
    public String getName() {
        return name;
    }

    /**
     * Name: getLocation
     * Purpose: Returns the department location.
     *
     * @return department location
     */
    public String getLocation() {
        return location;
    }

    /**
     * Name: getEmployees
     * Purpose: Returns a read-only view of the employees assigned to
     * the department. Employees must be added or removed through
     * addEmployee and removeEmployee so the business rules are kept.
     *
     * @return unmodifiable list of department employees
     */
    public List<Employee> getEmployees() {
        return Collections.unmodifiableList(employees);
    }

    /**
     * Name: getEmployeeCount
     * Purpose: Returns how many employees work for the department.
     *
     * @return number of employees
     */
    public int getEmployeeCount() {
        return employees.size();
    }

    /**
     * Name: hasEmployee
     * Purpose: Checks whether an employee works for this department.
     *
     * @param employee the employee to look for
     * @return true if the employee is in this department
     */
    public boolean hasEmployee(Employee employee) {
        return employees.contains(employee);
    }

    /**
     * Name: getHead
     * Purpose: Returns the current department head.
     *
     * @return department head, or null if no head is assigned
     */
    public Employee getHead() {
        return head;
    }

    /**
     * Name: isHead
     * Purpose: Checks whether an employee is the head of this department.
     *
     * @param employee the employee to check
     * @return true if the employee is the department head
     */
    public boolean isHead(Employee employee) {
        return employee != null && employee == head;
    }

    /**
     * Name: getFortnightlyTotal
     * Purpose: Calculates the total fortnightly pay for all employees
     * in the department.
     *
     * @return department fortnightly total in BD
     */
    public double getFortnightlyTotal() {
        double total = 0.0;
        for (Employee employee : employees) {
            total += employee.getFortnightlyPay();
        }
        return Math.round(total * 100.0) / 100.0;
    }

    /**
     * Name: getMonthlyTotal
     * Purpose: Calculates the total monthly basic pay for all employees
     * in the department.
     *
     * @return department monthly total in BD, rounded to the fils
     */
    public double getMonthlyTotal() {
        double total = 0.0;
        for (Employee employee : employees) {
            total += employee.getMonthlyBasic();
        }
        return Math.round(total * 1000.0) / 1000.0;
    }

    /**
     * Name: getAnnualTotal
     * Purpose: Calculates the total annual pay for all employees in
     * the department.
     *
     * @return department annual total in BD
     */
    public double getAnnualTotal() {
        double total = 0.0;
        for (Employee employee : employees) {
            total += employee.getAnnualPay();
        }
        return total;
    }

    /**
     * Name: setName
     * Purpose: Changes the department name.
     *
     * @param name new department name
     * @throws NullPointerException if the name is null
     * @throws IllegalArgumentException if the name is invalid
     */
    public void setName(String name) {
        if (name == null) {
            throw new NullPointerException("Department name cannot be null.");
        }
        String error = Validator.checkDepartmentName(name);
        if (error != null) {
            throw new IllegalArgumentException(error + ".");
        }
        this.name = Validator.normaliseSpaces(name);
    }

    /**
     * Name: setLocation
     * Purpose: Changes the department location.
     *
     * @param location new department location
     * @throws NullPointerException if the location is null
     * @throws IllegalArgumentException if the location is invalid
     */
    public void setLocation(String location) {
        if (location == null) {
            throw new NullPointerException("Location cannot be null.");
        }
        String error = Validator.checkLocation(location);
        if (error != null) {
            throw new IllegalArgumentException(error + ".");
        }
        this.location = Validator.normaliseSpaces(location);
    }

    /**
     * Name: addEmployee
     * Purpose: Adds an employee to the department. An employee cannot
     * be added more than once.
     *
     * @param employee employee to add
     * @throws NullPointerException if the employee is null
     */
    public void addEmployee(Employee employee) {
        if (employee == null) {
            throw new NullPointerException("Employee cannot be null.");
        }
        if (!employees.contains(employee)) {
            employees.add(employee);
        }
    }

    /**
     * Name: removeEmployee
     * Purpose: Removes an employee from the department. The current
     * department head cannot be removed - the head role must be
     * removed first.
     *
     * @param employee employee to remove
     * @throws NullPointerException if the employee is null
     * @throws IllegalStateException if the employee is the current head
     */
    public void removeEmployee(Employee employee) {
        if (employee == null) {
            throw new NullPointerException("Employee cannot be null.");
        }
        if (employee == head) {
            throw new IllegalStateException(employee.getFullName()
                    + " is the head of " + name
                    + " and cannot be removed from it.");
        }
        employees.remove(employee);
    }

    /**
     * Name: setHead
     * Purpose: Designates an employee as department head. The employee
     * must already belong to the department. Any previous head simply
     * becomes a normal member of the department.
     *
     * @param employee employee to designate as head
     * @throws NullPointerException if the employee is null
     * @throws IllegalArgumentException if the employee does not belong
     * to this department
     */
    public void setHead(Employee employee) {
        if (employee == null) {
            throw new NullPointerException("Department head cannot be null.");
        }
        if (!employees.contains(employee)) {
            throw new IllegalArgumentException(employee.getFullName()
                    + " must be an employee of " + name
                    + " before becoming its head.");
        }
        this.head = employee;
    }

    /**
     * Name: removeHead
     * Purpose: Removes the current department head. The employee
     * remains in the department.
     */
    public void removeHead() {
        this.head = null;
    }

    /**
     * Name: getColorHex
     * Purpose: Returns the department colour. A suitable colour is
     * assigned automatically from a palette (based on the ID) the first
     * time it is needed, and can be customised.
     *
     * @return colour as #RRGGBB
     */
    public String getColorHex() {
        if (colorHex == null) {
            colorHex = PALETTE[(departmentId - 1) % PALETTE.length];
        }
        return colorHex;
    }

    /**
     * Name: setColorHex
     * Purpose: Customises the department colour.
     *
     * @param hex colour as #RRGGBB
     * @throws NullPointerException if hex is null
     * @throws IllegalArgumentException if hex is not a valid colour
     */
    public void setColorHex(String hex) {
        if (hex == null) {
            throw new NullPointerException("Colour cannot be null.");
        }
        if (!hex.matches("#[0-9A-Fa-f]{6}")) {
            throw new IllegalArgumentException("Enter a colour as #RRGGBB.");
        }
        this.colorHex = hex.toUpperCase();
    }

    /**
     * Name: getPalette
     * Purpose: Returns the colours offered when customising a department.
     *
     * @return copy of the palette
     */
    public static String[] getPalette() {
        return PALETTE.clone();
    }

    /**
     * Name: toString
     * Purpose: Returns the department name, used in drop-down lists.
     *
     * @return department name
     */
    @Override
    public String toString() {
        return name;
    }
}
