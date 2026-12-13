package hrsystem;

import java.awt.BorderLayout;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/**
 * Name: EmployeeDetailsPanel
 * Purpose: Application-domain screen showing one employee's details,
 * matching the employee profile design. It offers "Back to List",
 * "Edit" (Req-4, Req-6) and "Delete" (Req-9) actions.
 *
 * @author Hussain Alaskari
 * @version 2.0
 */
public class EmployeeDetailsPanel extends PagePanel {

    private static final long serialVersionUID = 1L;

    /** Employee currently displayed. */
    private Employee employee;

    /** Card holding the employee's information. */
    private final EmployeeRecordPanel record;
    private final CardPanel card = new CardPanel(new BorderLayout());

    /**
     * Name: EmployeeDetailsPanel Constructor
     * Purpose: Builds the details screen.
     *
     * @param navigator object used for navigation and saving
     */
    public EmployeeDetailsPanel(PageNavigator navigator) {
        super(navigator, "Employees");

        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);
        bar.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 0, 22, 0));
        JButton back = actionButton("Back to List", SidebarIcon.ARROW_LEFT,
                UITheme.ButtonStyle.LINK);
        back.setForeground(UITheme.TEXT_MUTED);
        back.addActionListener(e -> getNavigator().showEmployeeList());
        bar.add(back, BorderLayout.WEST);

        JPanel buttons = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 18, 0));
        buttons.setOpaque(false);
        JButton edit = actionButton("Edit", SidebarIcon.EDIT, UITheme.ButtonStyle.PRIMARY);
        edit.setPreferredSize(new java.awt.Dimension(110, 46));
        edit.addActionListener(e -> editEmployee());
        JButton delete = actionButton("Delete", SidebarIcon.TRASH, UITheme.ButtonStyle.DANGER);
        delete.setPreferredSize(new java.awt.Dimension(126, 46));
        delete.addActionListener(e -> deleteEmployee());
        buttons.add(gate(edit, UserAccount.Permission.EDIT_EMPLOYEES));
        buttons.add(gate(delete, UserAccount.Permission.DELETE_EMPLOYEES));
        bar.add(buttons, BorderLayout.EAST);

        getContent().add(bar, BorderLayout.NORTH);
        JPanel holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.add(card, BorderLayout.NORTH);
        record = new EmployeeRecordPanel(navigator);
        record.setBorder(javax.swing.BorderFactory.createEmptyBorder(16, 0, 0, 0));
        holder.add(record, BorderLayout.CENTER);
        getContent().add(scrollable(holder), BorderLayout.CENTER);
    }

    /**
     * Name: setEmployee
     * Purpose: Chooses which employee the screen displays.
     *
     * @param employee the employee to show
     * @throws NullPointerException if employee is null
     */
    public void setEmployee(Employee employee) {
        if (employee == null) {
            throw new NullPointerException("Employee cannot be null.");
        }
        this.employee = employee;
        refresh();
    }

    /**
     * Name: refresh
     * Purpose: Redraws the card with the employee's latest details, or
     * returns to the list if the employee no longer exists.
     */
    @Override
    public void refresh() {
        if (employee == null || getSystem().findEmployee(employee.getEmployeeId()) == null) {
            employee = null;
            card.removeAll();
            return;
        }
        Department department = getSystem().getDepartmentOf(employee);
        String role;
        if (department == null) {
            role = "Not assigned";
        } else if (department.isHead(employee)) {
            role = "Department Head";
        } else {
            role = "Staff Member";
        }
        boolean pay = PageAccess.maySeePay(getSystem(), employee);
        card.removeAll();
        card.add(profileHeader(AvatarPainter.of(getSystem().findAccountOf(employee.getEmployeeId()),
                employee.getFullName(), 80),
                employee.getFullName(), employee.getFormattedId()), BorderLayout.NORTH);
        card.add(detailGrid(4,
                "Department", department == null ? "Not assigned" : department.getName(),
                "Position", role,
                "Gender", employee.getGenderText(),
                "Location", department == null ? "-" : department.getLocation(),
                "Address", employee.getAddress(),
                "Pay Level", pay ? "Level " + employee.getPayLevel() + " of " + PayScale.MAX_LEVEL : "Restricted",
                "Annual Pay", pay ? PayScale.formatAmount(employee.getAnnualPay()) : "Restricted",
                "Monthly Basic Pay", pay ? PayScale.formatMonthly(employee.getMonthlyBasic()) : "Restricted"),
                BorderLayout.CENTER);
        record.show(employee);
        card.revalidate();
        card.repaint();
    }

    /**
     * Name: editEmployee
     * Purpose: Opens the Edit Employee dialog for this employee.
     */
    private void editEmployee() {
        if (employee == null) {
            return;
        }
        EmployeeFormDialog dialog = new EmployeeFormDialog(
                SwingUtilities.getWindowAncestor(this), getSystem(), employee, null);
        if (dialog.open()) {
            getNavigator().dataChanged();
        } else {
            refresh(); // a head role may have changed even if cancelled later
        }
    }

    /**
     * Name: deleteEmployee
     * Purpose: Asks for confirmation and deletes this employee.
     */
    private void deleteEmployee() {
        if (employee == null) {
            return;
        }
        Department department = getSystem().getDepartmentOf(employee);
        String message = "Are you sure you want to delete " + employee.getFullName()
                + " (" + employee.getFormattedId() + ")? This action cannot be undone.";
        if (department != null && department.isHead(employee)) {
            message += "\n\n" + employee.getFirstName() + " is the head of "
                    + department.getName() + ", which will be left without a head.";
        }
        final int id = employee.getEmployeeId();
        boolean deleted = AppDialog.confirm(this, "Delete Employee", message, "Delete",
                true, () -> getSystem().deleteEmployee(id), "Employee deleted successfully!");
        if (deleted) {
            employee = null;
            getNavigator().dataChanged();
            getNavigator().showEmployeeList();
        }
    }
}
