package hrsystem;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;

/**
 * Name: DepartmentDetailsPanel
 * Purpose: Application-domain screen showing one department. Besides
 * Edit (Req-5) and Delete (Req-8) it lets the user designate the
 * department head from a drop-down of the department's employees
 * (Req-7) and assign any other employee to the department using a
 * drop-down (Req-6). "Staff List" opens the list of employees in the
 * department (Req-10).
 *
 * @author Hussain Alaskari
 * @version 2.0
 */
public class DepartmentDetailsPanel extends PagePanel {

    private static final long serialVersionUID = 1L;

    /** Department currently displayed. */
    private Department department;

    /** Card with the department's information. */
    private final CardPanel infoCard = new CardPanel(new BorderLayout());

    /** Drop-down of department members for choosing the head. */
    private final JComboBox<Employee> headCombo = new JComboBox<>();

    /** Drop-down of employees from other departments. */
    private final JComboBox<Employee> assignCombo = new JComboBox<>();

    /** Message under the head drop-down. */
    private final JLabel headHint = UITheme.label(" ", Font.PLAIN, 13, UITheme.TEXT_MUTED);

    /** Button that removes the current head. */
    private final JButton removeHeadButton = UITheme.button("Remove Head",
            UITheme.ButtonStyle.SECONDARY);

    /**
     * Name: DepartmentDetailsPanel Constructor
     * Purpose: Builds the department details screen.
     *
     * @param navigator object used for navigation and saving
     */
    public DepartmentDetailsPanel(PageNavigator navigator) {
        super(navigator, "Departments");

        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);
        bar.setBorder(BorderFactory.createEmptyBorder(0, 0, 22, 0));
        JButton back = actionButton("Back to List", SidebarIcon.ARROW_LEFT,
                UITheme.ButtonStyle.LINK);
        back.setForeground(UITheme.TEXT_MUTED);
        back.addActionListener(e -> getNavigator().showDepartmentList());
        bar.add(back, BorderLayout.WEST);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 18, 0));
        buttons.setOpaque(false);
        JButton staff = actionButton("Staff List", SidebarIcon.LIST,
                UITheme.ButtonStyle.SECONDARY);
        staff.setPreferredSize(new Dimension(140, 46));
        staff.addActionListener(e -> getNavigator().showDepartmentStaff(department));
        JButton edit = actionButton("Edit", SidebarIcon.EDIT, UITheme.ButtonStyle.PRIMARY);
        edit.setPreferredSize(new Dimension(110, 46));
        edit.addActionListener(e -> editDepartment());
        JButton delete = actionButton("Delete", SidebarIcon.TRASH, UITheme.ButtonStyle.DANGER);
        delete.setPreferredSize(new Dimension(126, 46));
        delete.addActionListener(e -> deleteDepartment());
        buttons.add(staff);
        buttons.add(gate(edit, UserAccount.Permission.EDIT_EMPLOYEES));
        buttons.add(gate(delete, UserAccount.Permission.DELETE_EMPLOYEES));
        bar.add(buttons, BorderLayout.EAST);
        getContent().add(bar, BorderLayout.NORTH);

        JPanel stack = new JPanel();
        stack.setOpaque(false);
        stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));
        stack.add(infoCard);
        stack.add(javax.swing.Box.createVerticalStrut(20));
        stack.add(gate(buildManageCard(), UserAccount.Permission.EDIT_EMPLOYEES));

        JPanel holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.add(stack, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(holder);
        UITheme.styleScrollPane(scroll, UITheme.PAGE);
        getContent().add(scroll, BorderLayout.CENTER);
    }

    /**
     * Name: buildManageCard
     * Purpose: Creates the card with the head and assignment controls.
     *
     * @return the card
     */
    private JPanel buildManageCard() {
        CardPanel card = new CardPanel(new GridBagLayout());
        card.setBorder(BorderFactory.createEmptyBorder(24, 30, 28, 30));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridwidth = 3;
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;

        c.gridy = 0;
        card.add(UITheme.label("Department Head", Font.BOLD, 17, UITheme.TEXT), c);
        c.gridy = 1;
        c.insets = new Insets(4, 0, 12, 0);
        card.add(UITheme.label("Only an employee of this department can be its head.",
                Font.PLAIN, 13, UITheme.TEXT_MUTED), c);

        UITheme.styleComboBox(headCombo, "Select department head");
        headCombo.setPreferredSize(new Dimension(300, 44));
        JButton setHead = actionButton("Set as Head", SidebarIcon.STAR,
                UITheme.ButtonStyle.PRIMARY);
        setHead.addActionListener(e -> setHead());
        removeHeadButton.addActionListener(e -> removeHead());
        c.gridy = 2;
        c.gridwidth = 1;
        c.insets = new Insets(0, 0, 0, 12);
        card.add(headCombo, c);
        c.gridx = 1;
        c.weightx = 0;
        c.fill = GridBagConstraints.NONE;
        setHead.setPreferredSize(new Dimension(150, 44));
        card.add(setHead, c);
        c.gridx = 2;
        c.insets = new Insets(0, 0, 0, 0);
        removeHeadButton.setPreferredSize(new Dimension(130, 44));
        card.add(removeHeadButton, c);
        c.gridx = 0;
        c.gridy = 3;
        c.gridwidth = 3;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(8, 0, 0, 0);
        card.add(headHint, c);

        JPanel divider = new JPanel();
        divider.setBackground(UITheme.BORDER);
        divider.setPreferredSize(new Dimension(10, 1));
        c.gridy = 4;
        c.insets = new Insets(22, 0, 22, 0);
        card.add(divider, c);

        c.gridy = 5;
        c.insets = new Insets(0, 0, 0, 0);
        card.add(UITheme.label("Assign Employee", Font.BOLD, 17, UITheme.TEXT), c);
        c.gridy = 6;
        c.insets = new Insets(4, 0, 12, 0);
        card.add(UITheme.label("Moves an employee from their current department into "
                + "this one. An employee can only be in one department at a time.",
                Font.PLAIN, 13, UITheme.TEXT_MUTED), c);
        UITheme.styleComboBox(assignCombo, "Select employee to assign");
        assignCombo.setPreferredSize(new Dimension(300, 44));
        JButton assign = actionButton("Assign to Department", SidebarIcon.PLUS,
                UITheme.ButtonStyle.PRIMARY);
        assign.setPreferredSize(new Dimension(230, 44));
        assign.addActionListener(e -> assignEmployee());
        c.gridy = 7;
        c.gridwidth = 1;
        c.insets = new Insets(0, 0, 0, 12);
        card.add(assignCombo, c);
        c.gridx = 1;
        c.gridwidth = 2;
        c.weightx = 0;
        c.fill = GridBagConstraints.NONE;
        c.insets = new Insets(0, 0, 0, 0);
        card.add(assign, c);
        return card;
    }

    /**
     * Name: setDepartment
     * Purpose: Chooses which department the screen displays.
     *
     * @param department the department to show
     * @throws NullPointerException if department is null
     */
    public void setDepartment(Department department) {
        if (department == null) {
            throw new NullPointerException("Department cannot be null.");
        }
        this.department = department;
        refresh();
    }

    /**
     * Name: refresh
     * Purpose: Redraws the department's information and refills the
     * drop-down lists.
     */
    @Override
    public void refresh() {
        if (department == null
                || getSystem().findDepartment(department.getDepartmentId()) == null) {
            department = null;
            infoCard.removeAll();
            return;
        }
        Employee head = department.getHead();
        boolean pay = can(UserAccount.Permission.VIEW_SALARY);
        infoCard.removeAll();
        infoCard.add(profileHeader(new AvatarIcon(SidebarIcon.of(SidebarIcon.USERS,
                UITheme.PRIMARY, 38), 80, UITheme.PRIMARY_SOFT), department.getName(),
                department.getFormattedId()), BorderLayout.NORTH);
        infoCard.add(detailGrid(
                "Location", department.getLocation(),
                "Department Head", head == null ? "No head assigned" : head.getFullName()
                + " (" + head.getFormattedId() + ")",
                "Employees", String.valueOf(department.getEmployeeCount()),
                "Fortnightly Payroll", !pay ? "Restricted" : PayScale.formatAmount(department.getFortnightlyTotal()),
                "Annual Payroll", !pay ? "Restricted" : PayScale.formatAmount(department.getAnnualTotal()),
                "Average Annual Pay", !pay ? "Restricted" : department.getEmployeeCount() == 0 ? "-"
                : PayScale.formatAmount(department.getAnnualTotal()
                        / department.getEmployeeCount())), BorderLayout.CENTER);
        infoCard.revalidate();
        infoCard.repaint();

        headCombo.removeAllItems();
        headCombo.addItem(null);
        for (Employee member : department.getEmployees()) {
            headCombo.addItem(member);
        }
        headCombo.setSelectedItem(head);
        headCombo.setEnabled(department.getEmployeeCount() > 0);
        removeHeadButton.setEnabled(head != null);
        headHint.setText(department.getEmployeeCount() == 0
                ? "This department has no employees yet - assign staff below first."
                : head == null ? "This department currently has no head."
                : "Current head: " + head.getFullName());

        assignCombo.removeAllItems();
        assignCombo.addItem(null);
        List<Employee> others = new ArrayList<>();
        for (Employee employee : getSystem().getEmployees()) {
            if (!department.hasEmployee(employee)) {
                others.add(employee);
            }
        }
        others.sort((a, b) -> a.getFullName().compareToIgnoreCase(b.getFullName()));
        for (Employee employee : others) {
            assignCombo.addItem(employee);
        }
    }

    /**
     * Name: setHead
     * Purpose: Designates the selected employee as department head.
     */
    private void setHead() {
        Employee chosen = (Employee) headCombo.getSelectedItem();
        if (chosen == null) {
            AppDialog.showError(this, "Department Head",
                    "Please select an employee of " + department.getName() + " first.");
            return;
        }
        try {
            getSystem().assignDepartmentHead(chosen.getEmployeeId(),
                    department.getDepartmentId());
            getNavigator().dataChanged();
            AppDialog.showMessage(this, "Department Head", chosen.getFullName()
                    + " is now the head of " + department.getName() + ".",
                    AppDialog.Kind.SUCCESS);
        } catch (RuntimeException exception) {
            AppDialog.showError(this, "Department Head", exception.getMessage());
        }
    }

    /**
     * Name: removeHead
     * Purpose: Removes the current department head after confirmation.
     */
    private void removeHead() {
        Employee head = department.getHead();
        if (head == null) {
            return;
        }
        final int id = department.getDepartmentId();
        if (AppDialog.confirm(this, "Remove Department Head", "Remove "
                + head.getFullName() + " as head of " + department.getName()
                + "? They will stay in the department as a staff member.",
                "Remove Head", true, () -> getSystem().removeDepartmentHead(id),
                "Department head removed!")) {
            getNavigator().dataChanged();
        }
    }

    /**
     * Name: assignEmployee
     * Purpose: Moves the selected employee into this department. If they
     * head another department the user must confirm giving up that role
     * and may choose a replacement head (Req-6).
     */
    private void assignEmployee() {
        Employee chosen = (Employee) assignCombo.getSelectedItem();
        if (chosen == null) {
            AppDialog.showError(this, "Assign Employee",
                    "Please select the employee to assign first.");
            return;
        }
        HrSystem system = getSystem();
        Department old = system.getDepartmentOf(chosen);
        try {
            if (old != null && old.isHead(chosen)) {
                boolean agreed = AppDialog.confirm(this, "Department Head",
                        chosen.getFullName() + " is the head of " + old.getName()
                        + ". A department head cannot change department.\n\n"
                        + "Remove them as head of " + old.getName() + " and move them to "
                        + department.getName() + "?", "Remove Head & Move", true,
                        () -> system.removeDepartmentHead(old.getDepartmentId()), null);
                if (!agreed) {
                    return;
                }
            }
            system.assignEmployeeToDepartment(chosen.getEmployeeId(),
                    department.getDepartmentId());
            if (old != null && old.getHead() == null && old.getEmployeeCount() > 0
                    && old != department) {
                Employee newHead = AppDialog.choose(this, "Choose New Head",
                        old.getName() + " no longer has a head. Choose a new department "
                        + "head now, or skip to do it later.", old.getEmployees(),
                        "Select new department head", "Set as Head");
                if (newHead != null) {
                    system.assignDepartmentHead(newHead.getEmployeeId(),
                            old.getDepartmentId());
                }
            }
            getNavigator().dataChanged();
            AppDialog.showMessage(this, "Assign Employee", chosen.getFullName()
                    + " has been assigned to " + department.getName()
                    + (old == null ? "." : " (moved from " + old.getName() + ")."),
                    AppDialog.Kind.SUCCESS);
        } catch (RuntimeException exception) {
            getNavigator().dataChanged();
            AppDialog.showError(this, "Assign Employee", exception.getMessage());
        }
    }

    /**
     * Name: editDepartment
     * Purpose: Opens the Edit Department dialog.
     */
    private void editDepartment() {
        if (department == null) {
            return;
        }
        DepartmentFormDialog dialog = new DepartmentFormDialog(
                SwingUtilities.getWindowAncestor(this), getSystem(), department);
        if (dialog.open()) {
            getNavigator().dataChanged();
        }
    }

    /**
     * Name: deleteDepartment
     * Purpose: Deletes the department after confirmation. A department
     * that still has employees cannot be deleted (Req-8).
     */
    private void deleteDepartment() {
        if (department == null) {
            return;
        }
        if (department.getEmployeeCount() > 0) {
            AppDialog.showError(this, "Delete Department", department.getName()
                    + " cannot be deleted because it still has "
                    + department.getEmployeeCount() + " employee(s).\n\nMove them to "
                    + "another department or delete them first.");
            return;
        }
        final int id = department.getDepartmentId();
        boolean deleted = AppDialog.confirm(this, "Delete Department",
                "Are you sure you want to delete " + department.getName()
                + " (" + department.getFormattedId() + ")? This action cannot be undone.",
                "Delete", true, () -> getSystem().deleteDepartment(id),
                "Department deleted successfully!");
        if (deleted) {
            department = null;
            getNavigator().dataChanged();
            getNavigator().showDepartmentList();
        }
    }
}
