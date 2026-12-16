package hrsystem;

import hrsystem.UserAccount.Permission;

/**
 * Name: PageAccess
 * Purpose: Business-domain class that decides, in one place, which pages
 * the signed-in user may open. The sidebar uses it to show or hide items
 * and the main window uses it again before any page is shown, so a page
 * cannot be reached through a card, an alert or the feature finder.
 *
 * @author Hussain Alaskari
 * @version 5.0
 */
public final class PageAccess {

    private PageAccess() {
    }

    private static boolean isEmployee(HrSystem s) {
        return s.getCurrentUser() != null && s.getCurrentUser().getRole() == HrTypes.Role.EMPLOYEE;
    }

    private static boolean any(HrSystem s, Permission... permissions) {
        for (Permission p : permissions) {
            if (s.can(p)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Name: mayOpen
     * Purpose: Tells whether a page is available to the signed-in user.
     *
     * @param s the HR system
     * @param page the page key used by PageNavigator.navigate
     * @return true if allowed
     */
    public static boolean mayOpen(HrSystem s, String page) {
        boolean self = isEmployee(s);
        boolean linked = s.getCurrentUser() != null && s.getCurrentUser().getEmployeeId() > 0;
        switch (page) {
            case "dashboard":
            case "leave":
            case "policies":
                return true;
            case "notifications":
            case "news":
            case "calendar":
            case "people":
            case "recognition":
            case "feedback":
            case "profile":
            case "settings":
                return true;
            case "myAttendance":
                return linked;
            case "approvals":
                return any(s, Permission.APPROVE_LEAVE, Permission.APPROVE_PAYROLL, Permission.MANAGE_RECORDS,
                        Permission.ISSUE_LETTERS);
            case "legal":
                return linked || any(s, Permission.MANAGE_RECORDS, Permission.VIEW_SALARY);
            case "joining":
                return s.can(Permission.MANAGE_RECORDS);
            case "findings":
                return s.can(Permission.VIEW_AUDIT);
            case "employees":
            case "departments":
            case "staff":
                return s.can(Permission.VIEW_EMPLOYEES);
            case "documents":
                return s.can(Permission.VIEW_DOCUMENTS);
            case "attendance":
                return any(s, Permission.VIEW_ATTENDANCE, Permission.MANAGE_ATTENDANCE);
            case "letters":
                return self || s.can(Permission.ISSUE_LETTERS);
            case "fleet":
                return s.can(Permission.MANAGE_FLEET);
            case "payroll":
                return self || s.can(Permission.VIEW_SALARY);
            case "payrollReport":
                return s.can(Permission.VIEW_SALARY);
            case "discipline":
                return any(s, Permission.MANAGE_DISCIPLINE, Permission.DECIDE_DISCIPLINE);
            case "complaints":
                return self || linked || any(s, Permission.MANAGE_COMPLAINTS, Permission.INVESTIGATE);
            case "offboarding":
                return s.can(Permission.MANAGE_RECORDS);
            case "users":
                return s.can(Permission.MANAGE_USERS);
            case "audit":
                return s.can(Permission.VIEW_AUDIT);
            case "company":
                return s.can(Permission.MANAGE_SETTINGS);
            case "backup":
                return s.can(Permission.MANAGE_BACKUPS);
            default:
                return false;
        }
    }

    /**
     * Name: isPersonal
     * Purpose: Tells whether a page shows only the user's own records.
     * That is the case for self-service employees, unless they were given
     * a staff permission that belongs to the page.
     *
     * @param s the HR system
     * @param page the page key
     * @return true for a "My ..." page
     */
    public static boolean isPersonal(HrSystem s, String page) {
        if (!isEmployee(s)) {
            return false;
        }
        switch (page) {
            case "leave":
                return !any(s, Permission.APPROVE_LEAVE, Permission.MANAGE_LEAVE);
            case "letters":
                return !s.can(Permission.ISSUE_LETTERS);
            case "payroll":
                return !s.can(Permission.VIEW_SALARY);
            case "legal":
                return !any(s, Permission.MANAGE_RECORDS, Permission.VIEW_SALARY);
            case "complaints":
                return !any(s, Permission.MANAGE_COMPLAINTS, Permission.INVESTIGATE);
            default:
                return true;
        }
    }

    /**
     * Name: maySeePay
     * Purpose: Tells whether the pay of an employee may be shown: always
     * to people with the salary permission, otherwise only your own.
     *
     * @param s the HR system
     * @param e the employee
     * @return true if pay may be shown
     */
    public static boolean maySeePay(HrSystem s, Employee e) {
        return s.can(Permission.VIEW_SALARY) || (e != null && s.getCurrentUser() != null
                && s.getCurrentUser().getEmployeeId() == e.getEmployeeId());
    }
}
