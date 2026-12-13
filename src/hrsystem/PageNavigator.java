package hrsystem;

/**
 * Name: PageNavigator
 * Purpose: Application-domain interface implemented by the main
 * dashboard window. Screens (pages) use it to move between each other
 * and to report that data has changed, without depending on the
 * window class itself.
 *
 * @author Hussain Alaskari
 * @version 2.0
 */
public interface PageNavigator {

    /**
     * Name: getSystem
     * Purpose: Returns the HR system the screens display and change.
     *
     * @return the HR system
     */
    HrSystem getSystem();

    /**
     * Name: showEmployeeList
     * Purpose: Shows the list of employees.
     */
    void showEmployeeList();

    /**
     * Name: showEmployeeDetails
     * Purpose: Shows the details screen of one employee.
     *
     * @param employee the employee to show
     */
    void showEmployeeDetails(Employee employee);

    /**
     * Name: showDepartmentList
     * Purpose: Shows the list of departments.
     */
    void showDepartmentList();

    /**
     * Name: showDepartmentDetails
     * Purpose: Shows the details screen of one department.
     *
     * @param department the department to show
     */
    void showDepartmentDetails(Department department);

    /**
     * Name: showDepartmentStaff
     * Purpose: Shows the staff list screen for a department.
     *
     * @param department the department to select, or null
     */
    void showDepartmentStaff(Department department);

    /**
     * Name: dataChanged
     * Purpose: Saves the data to file and refreshes every screen after
     * something has been added, edited or deleted.
     */
    void dataChanged();

    /**
     * Name: navigate
     * Purpose: Opens a module page by its key (see AlertCenter.PAGE_*).
     *
     * @param pageKey the page key
     */
    default void navigate(String pageKey) {
        showEmployeeList();
    }

    /**
     * Name: showEmployeeProfile
     * Purpose: Opens an employee's profile on a given tab.
     *
     * @param employee the employee
     * @param tab tab title, or null for the first tab
     */
    default void showEmployeeProfile(Employee employee, String tab) {
        showEmployeeDetails(employee);
    }

    /**
     * Name: openProfile
     * Purpose: Opens the personal profile page of an employee.
     *
     * @param employee the employee
     */
    default void openProfile(Employee employee) {
        showEmployeeDetails(employee);
    }

    /**
     * Name: restyle
     * Purpose: Builds the window again after the user changed its colours,
     * text size or picture.
     */
    default void restyle() {
        dataChanged();
    }
}
