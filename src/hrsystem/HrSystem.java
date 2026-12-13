package hrsystem;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.Serializable;
import java.time.LocalDate;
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
 * @version 5.0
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

    // ---- Bahrain HR modules (version 3). Null in files saved by version 2;
    // ---- created by ensureModules() so old data still loads unchanged.

    /** Leave requests (all statuses). */
    private ArrayList<LeaveRequest> leaveRequests;

    /** Daily attendance records. */
    private ArrayList<AttendanceRecord> attendance;

    /** Monthly payroll runs. */
    private ArrayList<PayrollRun> payrollRuns;

    /** Disciplinary cases. */
    private ArrayList<DisciplinaryCase> disciplinaryCases;

    /** Offboarding (separation) cases. */
    private ArrayList<OffboardingCase> offboardingCases;

    /** Legal rules, company policies, schedule and holidays. */
    private PolicySettings policy;

    /** User accounts. */
    private ArrayList<UserAccount> users;

    /** Audit log of important actions. */
    private ArrayList<AuditEntry> auditLog;

    /** Next IDs for leave requests, cases and exits (never re-used). */
    private int nextLeaveId;
    private int nextCaseId;
    private int nextExitId;

    // ---- Version 4 modules (null in files saved by version 3) ----

    /** Company details for the letterhead, numbering and security options. */
    private CompanySettings company;

    /** Confidential complaints and their investigations. */
    private ArrayList<Complaint> complaints;

    /** Issued letters and certificates (register). */
    private ArrayList<IssuedLetter> letters;

    /** Letter / certificate requests from employees. */
    private ArrayList<IssuedLetter.Request> letterRequests;

    /** Company cars, motorbikes and fuel cards. */
    private ArrayList<FleetItem> fleetItems;

    /** Who held each fleet item and when. */
    private ArrayList<FleetItem.Assignment> fleetAssignments;

    /** News, recognition, feedback and requests (null before version 6). */
    private Workspace workspace;

    private int nextComplaintId;
    private int nextFleetId;
    private int nextRequestId;

    /** User currently signed in (not saved). */
    private transient UserAccount currentUser;

    /** Administrator behind a "View as User" copy (not saved). */
    private transient UserAccount previewer;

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
        ensureModules();
    }

    /**
     * Name: readObject
     * Purpose: Restores a saved system. Data saved by version 2 has no HR
     * module data, so the missing parts are created without changing any
     * existing employee or department.
     *
     * @param in the stream being read
     * @throws IOException if reading fails
     * @throws ClassNotFoundException if a class is missing
     */
    private void readObject(ObjectInputStream in) throws IOException, ClassNotFoundException {
        in.defaultReadObject();
        ensureModules();
    }

    /**
     * Name: ensureModules
     * Purpose: Creates any missing module collections, settings and the
     * default administrator account.
     */
    private void ensureModules() {
        if (leaveRequests == null) {
            leaveRequests = new ArrayList<>();
        }
        if (attendance == null) {
            attendance = new ArrayList<>();
        }
        if (payrollRuns == null) {
            payrollRuns = new ArrayList<>();
        }
        if (disciplinaryCases == null) {
            disciplinaryCases = new ArrayList<>();
        }
        if (offboardingCases == null) {
            offboardingCases = new ArrayList<>();
        }
        if (policy == null) {
            policy = new PolicySettings();
        } else {
            policy.ensureComplete();
        }
        if (auditLog == null) {
            auditLog = new ArrayList<>();
        }
        if (users == null) {
            users = new ArrayList<>();
        }
        if (users.isEmpty()) {
            // The original administrator account of the program.
            users.add(new UserAccount("Hussain Alaskari", "Hussain Alaskari",
                    HrTypes.Role.ADMIN, "3300", 0));
        }
        if (nextLeaveId <= 0) {
            nextLeaveId = 1;
        }
        if (nextCaseId <= 0) {
            nextCaseId = 1;
        }
        if (nextExitId <= 0) {
            nextExitId = 1;
        }
        if (company == null) {
            company = new CompanySettings();
        }
        if (complaints == null) {
            complaints = new ArrayList<>();
        }
        if (letters == null) {
            letters = new ArrayList<>();
        }
        if (letterRequests == null) {
            letterRequests = new ArrayList<>();
        }
        if (fleetItems == null) {
            fleetItems = new ArrayList<>();
        }
        if (fleetAssignments == null) {
            fleetAssignments = new ArrayList<>();
        }
        if (workspace == null) {
            workspace = new Workspace();
        }
        nextComplaintId = Math.max(1, nextComplaintId);
        nextFleetId = Math.max(1, nextFleetId);
        nextRequestId = Math.max(1, nextRequestId);
    }

    // ------------------------------------------------------------------
    // Users, audit and module data
    // ------------------------------------------------------------------

    /**
     * Name: previewCopy
     * Purpose: Copies the whole system in memory and signs the selected
     * user in on the copy, for "View as User". No password is needed and
     * the real data cannot be reached from the copy.
     *
     * @param target the account to look through
     * @return the copy
     * @throws IOException if the copy cannot be made
     * @throws SecurityException unless an administrator is signed in
     */
    HrSystem previewCopy(UserAccount target) throws IOException {
        if (currentUser == null || currentUser.getRole() != HrTypes.Role.ADMIN || !currentUser.isActive()) {
            throw new SecurityException("Only a System Administrator can preview another account.");
        }
        java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
        try (java.io.ObjectOutputStream out = new java.io.ObjectOutputStream(bytes)) {
            out.writeObject(this);
        }
        HrSystem copy;
        try {
            copy = DataManager.readSafely(new java.io.ByteArrayInputStream(bytes.toByteArray()));
        } catch (ClassNotFoundException exception) {
            throw new IOException("The preview could not be prepared.", exception);
        }
        copy.currentUser = copy.findUser(target.getUsername());
        copy.previewer = copy.findUser(currentUser.getUsername());
        return copy;
    }

    /** @return the administrator behind a preview copy, otherwise null */
    UserAccount getPreviewer() {
        return previewer;
    }

    /**
     * Name: getPolicy
     * Purpose: Returns the legal rules and HR policy settings.
     *
     * @return the settings
     */
    public PolicySettings getPolicy() {
        return policy;
    }

    /**
     * Name: getCurrentUser
     * Purpose: Returns the signed-in user, or null.
     *
     * @return the user
     */
    public UserAccount getCurrentUser() {
        return currentUser;
    }

    /**
     * Name: getCurrentUserName
     * Purpose: Returns the display name of the signed-in user.
     *
     * @return the name, or "system"
     */
    public String getCurrentUserName() {
        return currentUser == null ? "system" : currentUser.getDisplayName();
    }

    /**
     * Name: setCurrentUser
     * Purpose: Records who is signed in (used for the audit log).
     *
     * @param user the user, or null when signing out
     */
    public void setCurrentUser(UserAccount user) {
        this.currentUser = user;
    }

    /**
     * Name: can
     * Purpose: Tells whether the signed-in user has a permission. When
     * nobody is signed in (tests, start-up) everything is allowed.
     *
     * @param permission the permission
     * @return true if allowed
     */
    public boolean can(UserAccount.Permission permission) {
        return currentUser == null || currentUser.can(permission)
                || permission == UserAccount.Permission.APPROVE_LEAVE && isStandIn(currentUser);
    }

    /** Department of the employee linked to an account, or null. */
    Department departmentOf(UserAccount user) {
        Employee e = user == null ? null : findEmployee(user.getEmployeeId());
        return e == null ? null : getDepartmentOf(e);
    }

    /** Tells whether a manager named this active user as stand-in for today. */
    private boolean isStandIn(UserAccount user) {
        if (user.isActive() && user.getEmployeeId() > 0) {
            for (Workspace.StandIn s : workspace.standIns) {
                UserAccount manager = findUser(s.manager);
                if (s.standIn.equals(user.getUsername()) && s.isActive(HrDates.today()) && manager != null
                        && manager.isActive() && manager.getRole() == HrTypes.Role.DEPARTMENT_MANAGER
                        && manager.can(UserAccount.Permission.APPROVE_LEAVE)
                        && departmentOf(user) != null && departmentOf(user) == departmentOf(manager)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Name: require
     * Purpose: Throws if the signed-in user lacks a permission.
     *
     * @param permission the permission
     * @throws SecurityException if not allowed
     */
    public void require(UserAccount.Permission permission) {
        if (!can(permission)) {
            audit("DENIED", "-", "Attempted action requiring " + permission);
            throw new SecurityException("You do not have permission to perform this action.");
        }
    }

    /**
     * Name: getUsers
     * Purpose: Returns all user accounts.
     *
     * @return read-only list
     */
    public List<UserAccount> getUsers() {
        return Collections.unmodifiableList(users);
    }

    /**
     * Name: findUser
     * Purpose: Finds a user by username (case-insensitive).
     *
     * @param username the username
     * @return the user or null
     */
    public UserAccount findUser(String username) {
        if (username == null) {
            return null;
        }
        for (UserAccount u : users) {
            if (u.getUsername().equalsIgnoreCase(username.trim())) {
                return u;
            }
        }
        return null;
    }

    /**
     * Name: addUser
     * Purpose: Adds a user account.
     *
     * @param user the user
     * @throws NullPointerException if user is null
     * @throws IllegalArgumentException if the username is taken
     */
    public void addUser(UserAccount user) {
        if (user == null) {
            throw new NullPointerException("User cannot be null.");
        }
        require(UserAccount.Permission.MANAGE_USERS);
        if (findUser(user.getUsername()) != null) {
            throw new IllegalArgumentException("The username \"" + user.getUsername()
                    + "\" is already taken.");
        }
        users.add(user);
        audit("CREATE", "USER " + user.getUsername(), "Role: " + user.getRole().getLabel());
    }

    /**
     * Name: removeUser
     * Purpose: Removes a user account. The last administrator cannot be
     * removed, and users cannot remove themselves.
     *
     * @param user the user
     * @throws IllegalStateException if the removal is not allowed
     */
    public void removeUser(UserAccount user) {
        require(UserAccount.Permission.MANAGE_USERS);
        if (user == currentUser) {
            throw new IllegalStateException("You cannot delete your own account.");
        }
        if (user.getRole() == HrTypes.Role.ADMIN && countAdmins() <= 1) {
            throw new IllegalStateException("The last administrator account cannot be deleted.");
        }
        users.remove(user);
        audit("DELETE", "USER " + user.getUsername(), "User account deleted");
    }

    /**
     * Name: countAdmins
     * Purpose: Counts active administrator accounts.
     *
     * @return number of administrators
     */
    public int countAdmins() {
        int count = 0;
        for (UserAccount u : users) {
            if (u.getRole() == HrTypes.Role.ADMIN && u.isActive() && !u.isAdminLocked()) {
                count++;
            }
        }
        return count;
    }

    /**
     * Name: audit
     * Purpose: Adds an entry to the audit log.
     *
     * @param action action, e.g. "UPDATE"
     * @param record record affected
     * @param details description
     */
    public void audit(String action, String record, String details) {
        PreviewMode.requireWritable();
        auditLog.add(new AuditEntry(getCurrentUserName(), action, record, details));
    }

    /**
     * Name: keepAuditOf
     * Purpose: Adds the audit entries of another copy of the system that
     * are missing here. Used after a restore or Clean Start, so that going
     * back to older data never hides what was done in the meantime.
     *
     * @param other the system that was replaced
     * @return the number of entries added
     */
    int keepAuditOf(HrSystem other) {
        java.util.Set<String> known = new java.util.HashSet<>();
        for (AuditEntry a : auditLog) {
            known.add(auditKey(a));
        }
        int added = 0;
        for (AuditEntry a : other.auditLog) {
            if (known.add(auditKey(a))) {
                auditLog.add(a);
                added++;
            }
        }
        auditLog.sort(Comparator.comparing(AuditEntry::getTime));
        return added;
    }

    private static String auditKey(AuditEntry a) {
        return a.getTime() + "|" + a.getUser() + "|" + a.getAction() + "|" + a.getRecord() + "|" + a.getDetails();
    }

    /**
     * Name: getAuditLog
     * Purpose: Returns the audit log, newest first.
     *
     * @return read-only list
     */
    public List<AuditEntry> getAuditLog() {
        ArrayList<AuditEntry> copy = new ArrayList<>(auditLog);
        Collections.reverse(copy);
        return Collections.unmodifiableList(copy);
    }

    /**
     * Name: timeline
     * Purpose: Adds an event to an employee's timeline.
     *
     * @param employee the employee
     * @param category category
     * @param description description
     */
    public void timeline(Employee employee, String category, String description) {
        if (employee != null) {
            employee.getProfile().addEvent(new HrRecords.TimelineEvent(HrDates.now(),
                    category, description, getCurrentUserName()));
        }
    }

    /** @return read-only leave requests */
    public List<LeaveRequest> getLeaveRequests() {
        return Collections.unmodifiableList(leaveRequests);
    }

    /** @return read-only attendance records */
    public List<AttendanceRecord> getAttendance() {
        return Collections.unmodifiableList(attendance);
    }

    /** @return read-only payroll runs */
    public List<PayrollRun> getPayrollRuns() {
        return Collections.unmodifiableList(payrollRuns);
    }

    /** @return read-only disciplinary cases */
    public List<DisciplinaryCase> getDisciplinaryCases() {
        return Collections.unmodifiableList(disciplinaryCases);
    }

    /** @return read-only offboarding cases */
    public List<OffboardingCase> getOffboardingCases() {
        return Collections.unmodifiableList(offboardingCases);
    }

    /** @return company details, numbering and security options */
    public CompanySettings getCompany() {
        return company;
    }

    /** @return read-only complaints (use ComplaintManager to filter by access) */
    List<Complaint> getComplaintsUnfiltered() {
        return Collections.unmodifiableList(complaints);
    }

    /** @return read-only letter register */
    public List<IssuedLetter> getLetters() {
        return Collections.unmodifiableList(letters);
    }

    /** @return read-only letter requests */
    public List<IssuedLetter.Request> getLetterRequests() {
        return Collections.unmodifiableList(letterRequests);
    }

    /** @return read-only fleet items */
    public List<FleetItem> getFleetItems() {
        return Collections.unmodifiableList(fleetItems);
    }

    /** @return read-only fleet hand-over history */
    public List<FleetItem.Assignment> getFleetAssignments() {
        return Collections.unmodifiableList(fleetAssignments);
    }

    /**
     * Name: findUserForEmployee
     * Purpose: Finds the active account linked to an employee.
     *
     * @param employeeId the employee
     * @return the account or null
     */
    public UserAccount findUserForEmployee(int employeeId) {
        for (UserAccount u : users) {
            if (employeeId > 0 && u.getEmployeeId() == employeeId && u.isActive()) {
                return u;
            }
        }
        return null;
    }

    /**
     * Name: findAccountOf
     * Purpose: Finds the account linked to an employee whatever its
     * status, so that a second one is never created.
     *
     * @param employeeId the employee
     * @return the account or null
     */
    public UserAccount findAccountOf(int employeeId) {
        for (UserAccount u : users) {
            if (employeeId > 0 && u.getEmployeeId() == employeeId) {
                return u;
            }
        }
        return null;
    }

    /**
     * Name: isInScope
     * Purpose: Record-level access check. A Department Manager, and a
     * self-service employee who was given extra permissions, may act only
     * on employees of their own department; every other staff role sees
     * the whole company.
     *
     * @param employeeId the employee being acted on
     * @return true if the signed-in user may act on that employee
     */
    public boolean isInScope(int employeeId) {
        if (!isDepartmentScoped()) {
            return true;
        }
        Employee own = findEmployee(currentUser.getEmployeeId());
        Employee target = findEmployee(employeeId);
        Department mine = own == null ? null : getDepartmentOf(own);
        return mine != null && target != null && mine == getDepartmentOf(target);
    }

    /** @return true if the signed-in user is limited to one department */
    public boolean isDepartmentScoped() {
        return currentUser != null && (currentUser.getRole() == HrTypes.Role.DEPARTMENT_MANAGER
                || currentUser.getRole() == HrTypes.Role.EMPLOYEE);
    }

    /**
     * Name: getEmployeesInScope
     * Purpose: Returns the employees the signed-in user may see.
     *
     * @return a new list
     */
    public List<Employee> getEmployeesInScope() {
        ArrayList<Employee> list = new ArrayList<>(employees);
        if (isDepartmentScoped()) {
            list.removeIf(e -> !isInScope(e.getEmployeeId()));
        }
        return list;
    }

    /**
     * Name: getDepartmentsInScope
     * Purpose: Returns the departments the signed-in user may see.
     *
     * @return a new list
     */
    public List<Department> getDepartmentsInScope() {
        ArrayList<Department> list = new ArrayList<>(departments);
        if (isDepartmentScoped()) {
            Employee own = findEmployee(currentUser.getEmployeeId());
            Department mine = own == null ? null : getDepartmentOf(own);
            list.removeIf(d -> d != mine);
        }
        return list;
    }

    /**
     * Name: requireScope
     * Purpose: Throws when the employee is outside the user's scope.
     *
     * @param employeeId the employee
     */
    public void requireScope(int employeeId) {
        if (!isInScope(employeeId)) {
            audit("DENIED", "EMP " + employeeId, "Outside the user's department scope");
            throw new SecurityException("This employee is outside the department you manage.");
        }
    }

    // Package-private mutable access for the module managers.

    Workspace workspace() {
        return workspace;
    }

    ArrayList<Complaint> complaintList() {
        return complaints;
    }

    ArrayList<IssuedLetter> letterList() {
        return letters;
    }

    ArrayList<IssuedLetter.Request> requestList() {
        return letterRequests;
    }

    ArrayList<FleetItem> fleetList() {
        return fleetItems;
    }

    ArrayList<FleetItem.Assignment> fleetAssignmentList() {
        return fleetAssignments;
    }

    int takeComplaintId() {
        return nextComplaintId++;
    }

    int takeFleetId() {
        return nextFleetId++;
    }

    int takeRequestId() {
        return nextRequestId++;
    }

    ArrayList<LeaveRequest> leaveList() {
        return leaveRequests;
    }

    ArrayList<AttendanceRecord> attendanceList() {
        return attendance;
    }

    ArrayList<PayrollRun> payrollList() {
        return payrollRuns;
    }

    ArrayList<DisciplinaryCase> caseList() {
        return disciplinaryCases;
    }

    ArrayList<OffboardingCase> exitList() {
        return offboardingCases;
    }

    int takeLeaveId() {
        return nextLeaveId++;
    }

    int takeCaseId() {
        return nextCaseId++;
    }

    int takeExitId() {
        return nextExitId++;
    }

    /**
     * Name: findEmployeeOrThrow
     * Purpose: Finds an employee or throws (for the module managers).
     *
     * @param employeeId employee ID
     * @return the employee
     * @throws IllegalArgumentException if not found
     */
    Employee findEmployeeOrThrow(int employeeId) {
        return requireEmployee(employeeId);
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
     * Name: getCompanyMonthlyTotal
     * Purpose: Calculates the total monthly basic pay for the company.
     *
     * @return company monthly total in BD, rounded to the fils
     */
    public double getCompanyMonthlyTotal() {
        double total = 0.0;
        for (Department department : departments) {
            total += department.getMonthlyTotal();
        }
        return Math.round(total * 1000.0) / 1000.0;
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
        require(UserAccount.Permission.ADD_EMPLOYEES);

        Employee employee = new Employee(nextEmployeeId, firstName,
                lastName, gender, address, payLevel);
        employees.add(employee);
        nextEmployeeId++;
        audit("CREATE", employee.getFormattedId(), "Employee " + employee.getFullName() + " added");
        timeline(employee, "Employment", "Employee record created");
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
        require(UserAccount.Permission.ADD_EMPLOYEES);

        Department department = requireDepartment(departmentId);
        Employee employee = addEmployee(firstName, lastName, gender,
                address, payLevel);
        department.addEmployee(employee);
        timeline(employee, "Employment", "Joined " + department.getName());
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
        require(UserAccount.Permission.EDIT_EMPLOYEES);

        Employee employee = requireEmployee(employeeId);
        if (payLevel != employee.getPayLevel()) {
            require(UserAccount.Permission.VIEW_SALARY);
        }

        // Validate everything first by building a temporary employee.
        Employee checked = new Employee(employeeId, firstName, lastName,
                gender, address, payLevel);

        int oldLevel = employee.getPayLevel();
        double oldGross = employee.getMonthlyGross();
        employee.setFirstName(checked.getFirstName());
        employee.setLastName(checked.getLastName());
        employee.setGender(checked.getGender());
        employee.setAddress(checked.getAddress());
        employee.setPayLevel(checked.getPayLevel());
        if (oldLevel != employee.getPayLevel()) {
            employee.getProfile().addSalaryChange(new HrRecords.SalaryChange(HrDates.today(),
                    oldGross, employee.getMonthlyGross(), "Pay level changed from " + oldLevel
                    + " to " + employee.getPayLevel(), getCurrentUserName()));
            timeline(employee, employee.getPayLevel() > oldLevel ? "Promotion" : "Salary",
                    "Pay level changed from " + oldLevel + " to " + employee.getPayLevel());
        }
        audit("UPDATE", employee.getFormattedId(), "Employee details updated");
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
        require(UserAccount.Permission.DELETE_EMPLOYEES);
        Employee employee = requireEmployee(employeeId);
        Department department = getDepartmentOf(employee);
        if (department != null) {
            if (department.isHead(employee)) {
                department.removeHead();
            }
            department.removeEmployee(employee);
        }
        employees.remove(employee);
        purgeRecordsOf(employee.getEmployeeId());
        audit("DELETE", employee.getFormattedId(), "Employee " + employee.getFullName()
                + " deleted with all related HR records");
        return employee;
    }

    /**
     * Name: purgeRecordsOf
     * Purpose: Removes the HR module records of a deleted employee and
     * deactivates any linked self-service account.
     *
     * @param employeeId the employee ID
     */
    private void purgeRecordsOf(int employeeId) {
        leaveRequests.removeIf(r -> r.getEmployeeId() == employeeId);
        attendance.removeIf(r -> r.getEmployeeId() == employeeId);
        disciplinaryCases.removeIf(c -> c.getEmployeeId() == employeeId);
        offboardingCases.removeIf(c -> c.getEmployeeId() == employeeId);
        WorkspaceManager.purge(workspace, employeeId);
        for (UserAccount u : users) {
            if (u.getEmployeeId() == employeeId && u.getRole() != HrTypes.Role.ADMIN) {
                u.update(u.getDisplayName(), u.getRole(), u.getEmployeeId(), false);
            }
        }
    }

    /**
     * Name: getRetentionEnd
     * Purpose: Returns the earliest date a separated employee's file may
     * be deleted (Art. 68: kept at least two years after separation).
     *
     * @param employee the employee
     * @return the date, or null if still employed / unknown
     */
    public LocalDate getRetentionEnd(Employee employee) {
        LocalDate separated = employee.getProfile().getSeparationDate();
        return separated == null ? null : separated.plusYears(
                policy.intValue(PolicySettings.FILE_RETENTION_YEARS));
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
        require(UserAccount.Permission.ADD_EMPLOYEES);
        Department department = new Department(nextDepartmentId, name, location);
        departments.add(department);
        nextDepartmentId++;
        audit("CREATE", department.getFormattedId(), "Department " + department.getName() + " added");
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
        require(UserAccount.Permission.EDIT_EMPLOYEES);

        Department department = requireDepartment(departmentId);
        Department checked = new Department(departmentId, name, location);
        department.setName(checked.getName());
        department.setLocation(checked.getLocation());
        audit("UPDATE", department.getFormattedId(), "Department details updated");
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
        require(UserAccount.Permission.DELETE_EMPLOYEES);
        Department department = requireDepartment(departmentId);
        if (department.getEmployeeCount() > 0) {
            throw new IllegalStateException(department.getName()
                    + " still has " + department.getEmployeeCount()
                    + " employee(s). Move or delete them before "
                    + "deleting the department.");
        }
        departments.remove(department);
        audit("DELETE", department.getFormattedId(), "Department " + department.getName() + " deleted");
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
        require(UserAccount.Permission.EDIT_EMPLOYEES);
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
        timeline(employee, "Transfer", (oldDepartment == null ? "Assigned to "
                : "Transferred from " + oldDepartment.getName() + " to ") + newDepartment.getName());
        audit("UPDATE", employee.getFormattedId(), "Assigned to " + newDepartment.getName());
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
        require(UserAccount.Permission.EDIT_EMPLOYEES);
        Employee employee = requireEmployee(employeeId);
        Department department = requireDepartment(departmentId);
        department.setHead(employee);
        timeline(employee, "Promotion", "Appointed head of " + department.getName());
        audit("UPDATE", department.getFormattedId(), "Head set to " + employee.getFullName());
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
        require(UserAccount.Permission.EDIT_EMPLOYEES);
        Department department = requireDepartment(departmentId);
        Employee old = department.getHead();
        department.removeHead();
        if (old != null) {
            timeline(old, "Employment", "No longer head of " + department.getName());
            audit("UPDATE", department.getFormattedId(), "Head " + old.getFullName() + " removed");
        }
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
