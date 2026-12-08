package hrsystem;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Name: HrSystem
 * Purpose: Business-domain controller class. It owns every employee
 * and department, allocates unique ID numbers and enforces all the
 * business rules of the HR system. It contains no user-interface code:
 * when an operation cannot be performed it throws an exception whose
 * message explains why, and the user interface displays that message.
 *
 * @author Hussain Alaskari
 * @version 2.0
 */
public class HrSystem implements Serializable {

    private static final long serialVersionUID = 2L;

    /** First ID given to an employee. */
    private static final int FIRST_EMPLOYEE_ID = 1001;

    /** First ID given to a department. */
    private static final int FIRST_DEPARTMENT_ID = 101;

    /** Every employee of the company. */
    private final ArrayList<Employee> employees;

    /** Every department of the company. */
    private final ArrayList<Department> departments;

    /** ID for the next new employee. IDs are never re-used. */
    private int nextEmployeeId;

    /** ID for the next new department. IDs are never re-used. */
    private int nextDepartmentId;

    /**
     * Name: HrSystem Constructor
     * Purpose: Creates an empty HR system and initialises the employee
     * and department ID counters.
     */
    public HrSystem() {
        this.employees = new ArrayList<>();
        this.departments = new ArrayList<>();
        this.nextEmployeeId = FIRST_EMPLOYEE_ID;
        this.nextDepartmentId = FIRST_DEPARTMENT_ID;
    }

    // ------------------------------------------------------------------
    // Queries
    // ------------------------------------------------------------------

    /**
     * Name: getEmployees
     * Purpose: Returns a read-only list of all employees.
     *
     * @return list of all employees
     */
    public List<Employee> getEmployees() {
        return Collections.unmodifiableList(employees);
    }

    /**
     * Name: getDepartments
     * Purpose: Returns a read-only list of all departments.
     *
     * @return list of all departments
     */
    public List<Department> getDepartments() {
        return Collections.unmodifiableList(departments);
    }

    /**
     * Name: getNextEmployeeId
     * Purpose: Returns the ID that will be given to the next employee.
     *
     * @return next employee ID
     */
    public int getNextEmployeeId() {
        return nextEmployeeId;
    }

    /**
     * Name: getNextDepartmentId
     * Purpose: Returns the ID that will be given to the next department.
     *
     * @return next department ID
     */
    public int getNextDepartmentId() {
        return nextDepartmentId;
    }

    /**
     * Name: findEmployee
     * Purpose: Searches for an employee using their ID.
     *
     * @param employeeId employee ID to find
     * @return the employee, or null if no employee has that ID
     */
    public Employee findEmployee(int employeeId) {
        for (Employee employee : employees) {
            if (employee.getEmployeeId() == employeeId) {
                return employee;
            }
        }
        return null;
    }

    /**
     * Name: findDepartment
     * Purpose: Searches for a department using its ID.
     *
     * @param departmentId department ID to find
     * @return the department, or null if no department has that ID
     */
    public Department findDepartment(int departmentId) {
        for (Department department : departments) {
            if (department.getDepartmentId() == departmentId) {
                return department;
            }
        }
        return null;
    }

    /**
     * Name: getDepartmentOf
     * Purpose: Finds the department an employee works for.
     *
     * @param employee the employee
     * @return the employee's department, or null if unassigned
     * @throws NullPointerException if employee is null
     */
    public Department getDepartmentOf(Employee employee) {
        if (employee == null) {
            throw new NullPointerException("Employee cannot be null.");
        }
        for (Department department : departments) {
            if (department.hasEmployee(employee)) {
                return department;
            }
        }
        return null;
    }

    /**
     * Name: searchEmployees
     * Purpose: Returns the employees whose name, ID or address contains
     * the search text, optionally limited to one department.
     *
     * @param text text to search for (empty or null matches everyone)
     * @param department department filter, or null for all departments
     * @return matching employees in ID order
     */
    public List<Employee> searchEmployees(String text, Department department) {
        String query = text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
        List<Employee> source = department == null
                ? employees : department.getEmployees();
        List<Employee> result = new ArrayList<>();
        for (Employee employee : source) {
            String haystack = (employee.getFullName() + " "
                    + employee.getFormattedId() + " "
                    + employee.getEmployeeId() + " "
                    + employee.getAddress()).toLowerCase(Locale.ROOT);
            if (query.isEmpty() || haystack.contains(query)) {
                result.add(employee);
            }
        }
        result.sort(Comparator.comparingInt(Employee::getEmployeeId));
        return result;
    }

    /**
     * Name: searchDepartments
     * Purpose: Returns the departments whose name, location or ID
     * contains the search text.
     *
     * @param text text to search for (empty or null matches all)
     * @return matching departments
     */
    public List<Department> searchDepartments(String text) {
        String query = text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
        List<Department> result = new ArrayList<>();
        for (Department department : departments) {
            String haystack = (department.getName() + " "
                    + department.getLocation() + " "
                    + department.getFormattedId()).toLowerCase(Locale.ROOT);
            if (query.isEmpty() || haystack.contains(query)) {
                result.add(department);
            }
        }
        return result;
    }

    /**
     * Name: isDepartmentNameTaken
     * Purpose: Checks whether another department already uses a name
     * (ignoring case), so duplicate departments are not created.
     *
     * @param name the department name to check
     * @param ignoreDepartmentId ID of a department to ignore (the one
     * being edited), or 0 to check all departments
     * @return true if the name is already used
     */
    public boolean isDepartmentNameTaken(String name, int ignoreDepartmentId) {
        String wanted = Validator.normaliseSpaces(name);
        for (Department department : departments) {
            if (department.getDepartmentId() != ignoreDepartmentId
                    && department.getName().equalsIgnoreCase(wanted)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Name: getCompanyFortnightlyTotal
     * Purpose: Calculates the total fortnightly pay for the company.
     *
     * @return company fortnightly total in BD
     */
    public double getCompanyFortnightlyTotal() {
        double total = 0.0;
        for (Department department : departments) {
            total += department.getFortnightlyTotal();
        }
        return Math.round(total * 100.0) / 100.0;
    }

    /**
     * Name: getCompanyAnnualTotal
     * Purpose: Calculates the total annual pay for the company.
     *
     * @return company annual total in BD
     */
    public double getCompanyAnnualTotal() {
        double total = 0.0;
        for (Employee employee : employees) {
            total += employee.getAnnualPay();
        }
        return total;
    }

    // ------------------------------------------------------------------
    // Employees
    // ------------------------------------------------------------------

    /**
     * Name: addEmployee
     * Purpose: Creates a new employee with an automatically generated,
     * never re-used ID and adds them to the system.
     *
     * @param firstName employee's first name
     * @param lastName employee's last name
     * @param gender employee's gender, M or F
     * @param address employee's residential address
     * @param payLevel employee's pay level from 1 to 8
     * @return the new employee
     * @throws NullPointerException if a text value is null
     * @throws IllegalArgumentException if any information is invalid
     */
    public Employee addEmployee(String firstName, String lastName,
            char gender, String address, int payLevel) {

        Employee employee = new Employee(nextEmployeeId, firstName,
                lastName, gender, address, payLevel);
        employees.add(employee);
        nextEmployeeId++;
        return employee;
    }

    /**
     * Name: addEmployee
     * Purpose: Creates a new employee and assigns them to a department
     * in one step. Nothing is changed if any value is invalid.
     *
     * @param firstName employee's first name
     * @param lastName employee's last name
     * @param gender employee's gender, M or F
     * @param address employee's residential address
     * @param payLevel employee's pay level from 1 to 8
     * @param departmentId ID of the department the employee joins
     * @return the new employee
     * @throws IllegalArgumentException if any information is invalid
     * or the department does not exist
     */
    public Employee addEmployee(String firstName, String lastName,
            char gender, String address, int payLevel, int departmentId) {

        Department department = requireDepartment(departmentId);
        Employee employee = addEmployee(firstName, lastName, gender,
                address, payLevel);
        department.addEmployee(employee);
        return employee;
    }

    /**
     * Name: updateEmployee
     * Purpose: Updates the editable information of an existing
     * employee (everything except the ID). All new values are checked
     * first, so either every change is saved or none is.
     *
     * @param employeeId ID of the employee to update
     * @param firstName new first name
     * @param lastName new last name
     * @param gender new gender, M or F
     * @param address new address
     * @param payLevel new pay level from 1 to 8
     * @return the updated employee
     * @throws IllegalArgumentException if the employee does not exist
     * or any new information is invalid
     */
    public Employee updateEmployee(int employeeId, String firstName,
            String lastName, char gender, String address, int payLevel) {

        Employee employee = requireEmployee(employeeId);

        // Validate everything first by building a temporary employee.
        Employee checked = new Employee(employeeId, firstName, lastName,
                gender, address, payLevel);

        employee.setFirstName(checked.getFirstName());
        employee.setLastName(checked.getLastName());
        employee.setGender(checked.getGender());
        employee.setAddress(checked.getAddress());
        employee.setPayLevel(checked.getPayLevel());
        return employee;
    }

    /**
     * Name: deleteEmployee
     * Purpose: Deletes an employee from their department and from the
     * system. If they were a department head, that department is left
     * without a head. The employee's ID is never re-used.
     *
     * @param employeeId ID of the employee to delete
     * @return the deleted employee
     * @throws IllegalArgumentException if the employee does not exist
     */
    public Employee deleteEmployee(int employeeId) {
        Employee employee = requireEmployee(employeeId);
        Department department = getDepartmentOf(employee);
        if (department != null) {
            if (department.isHead(employee)) {
                department.removeHead();
            }
            department.removeEmployee(employee);
        }
        employees.remove(employee);
        return employee;
    }

    // ------------------------------------------------------------------
    // Departments
    // ------------------------------------------------------------------

    /**
     * Name: addDepartment
     * Purpose: Creates a new department with an automatically
     * generated ID. A new department has no employees and no head.
     *
     * @param name department name
     * @param location department location
     * @return the new department
     * @throws NullPointerException if the name or location is null
     * @throws IllegalArgumentException if the name or location is invalid
     */
    public Department addDepartment(String name, String location) {
        Department department = new Department(nextDepartmentId, name, location);
        departments.add(department);
        nextDepartmentId++;
        return department;
    }

    /**
     * Name: updateDepartment
     * Purpose: Updates the name and location of an existing department
     * (everything except the ID).
     *
     * @param departmentId ID of the department to update
     * @param name new department name
     * @param location new department location
     * @return the updated department
     * @throws IllegalArgumentException if the department does not exist
     * or the new name or location is invalid
     */
    public Department updateDepartment(int departmentId, String name,
            String location) {

        Department department = requireDepartment(departmentId);
        Department checked = new Department(departmentId, name, location);
        department.setName(checked.getName());
        department.setLocation(checked.getLocation());
        return department;
    }

    /**
     * Name: deleteDepartment
     * Purpose: Deletes a department, but only when it has no employees.
     *
     * @param departmentId ID of the department to delete
     * @return the deleted department
     * @throws IllegalArgumentException if the department does not exist
     * @throws IllegalStateException if the department still has employees
     */
    public Department deleteDepartment(int departmentId) {
        Department department = requireDepartment(departmentId);
        if (department.getEmployeeCount() > 0) {
            throw new IllegalStateException(department.getName()
                    + " still has " + department.getEmployeeCount()
                    + " employee(s). Move or delete them before "
                    + "deleting the department.");
        }
        departments.remove(department);
        return department;
    }

    /**
     * Name: assignEmployeeToDepartment
     * Purpose: Assigns an employee to a department. An employee can
     * only be in one department, so they are removed from their
     * previous department. A department head cannot be moved until
     * their head role has been removed.
     *
     * @param employeeId employee ID
     * @param departmentId ID of the new department
     * @throws IllegalArgumentException if the employee or department
     * does not exist
     * @throws IllegalStateException if the employee is the head of
     * their current department
     */
    public void assignEmployeeToDepartment(int employeeId, int departmentId) {
        Employee employee = requireEmployee(employeeId);
        Department newDepartment = requireDepartment(departmentId);
        Department oldDepartment = getDepartmentOf(employee);

        if (oldDepartment == newDepartment) {
            return; // already there - nothing to change
        }
        if (oldDepartment != null) {
            if (oldDepartment.isHead(employee)) {
                throw new IllegalStateException(employee.getFullName()
                        + " is the head of " + oldDepartment.getName()
                        + ". Remove them as head before moving them to "
                        + "another department.");
            }
            oldDepartment.removeEmployee(employee);
        }
        newDepartment.addEmployee(employee);
    }

    /**
     * Name: assignDepartmentHead
     * Purpose: Designates an employee as the head of a department.
     * The employee must already work for that department.
     *
     * @param employeeId employee ID
     * @param departmentId department ID
     * @throws IllegalArgumentException if the employee or department
     * does not exist, or the employee is not in the department
     */
    public void assignDepartmentHead(int employeeId, int departmentId) {
        Employee employee = requireEmployee(employeeId);
        Department department = requireDepartment(departmentId);
        department.setHead(employee);
    }

    /**
     * Name: removeDepartmentHead
     * Purpose: Removes the current head of a department. The employee
     * stays in the department as a normal member.
     *
     * @param departmentId department ID
     * @throws IllegalArgumentException if the department does not exist
     */
    public void removeDepartmentHead(int departmentId) {
        requireDepartment(departmentId).removeHead();
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    /**
     * Name: requireEmployee
     * Purpose: Finds an employee or throws an exception if not found.
     *
     * @param employeeId employee ID
     * @return the employee
     * @throws IllegalArgumentException if no employee has that ID
     */
    private Employee requireEmployee(int employeeId) {
        Employee employee = findEmployee(employeeId);
        if (employee == null) {
            throw new IllegalArgumentException(
                    "Employee EMP-" + employeeId + " was not found.");
        }
        return employee;
    }

    /**
     * Name: requireDepartment
     * Purpose: Finds a department or throws an exception if not found.
     *
     * @param departmentId department ID
     * @return the department
     * @throws IllegalArgumentException if no department has that ID
     */
    private Department requireDepartment(int departmentId) {
        Department department = findDepartment(departmentId);
        if (department == null) {
            throw new IllegalArgumentException(
                    "Department DEP-" + departmentId + " was not found.");
        }
        return department;
    }
}
