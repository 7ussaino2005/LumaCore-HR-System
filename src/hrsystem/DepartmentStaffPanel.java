package hrsystem;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

/**
 * Name: DepartmentStaffPanel
 * Purpose: Application-domain screen for Req-10. The user picks a
 * department from a JComboBox and the employees currently assigned to
 * it are listed in a scrollable JTextArea with their name, ID and
 * annual pay (the head is marked).
 *
 * @author Hussain Alaskari
 * @version 2.0
 */
public class DepartmentStaffPanel extends PagePanel {

    private static final long serialVersionUID = 1L;

    private final JComboBox<Department> departmentCombo = new JComboBox<>();
    private final JTextArea staffArea = new JTextArea();
    private final JLabel countLabel = UITheme.label(" ", Font.PLAIN, 14, UITheme.TEXT_MUTED);

    /** True while the drop-down is being refilled. */
    private boolean updating;

    /**
     * Name: DepartmentStaffPanel Constructor
     * Purpose: Builds the department staff list screen.
     *
     * @param navigator object used for navigation and saving
     */
    public DepartmentStaffPanel(PageNavigator navigator) {
        super(navigator, "Department Staff");

        CardPanel card = new CardPanel(new BorderLayout());
        JPanel toolbar = new JPanel(new BorderLayout(16, 0));
        toolbar.setOpaque(false);
        toolbar.setBorder(BorderFactory.createEmptyBorder(20, 24, 16, 24));
        JLabel label = UITheme.label("Department", Font.PLAIN, 14, UITheme.TEXT);
        toolbar.add(label, BorderLayout.WEST);
        UITheme.styleComboBox(departmentCombo, "Select a department");
        departmentCombo.setPreferredSize(new Dimension(320, 46));
        departmentCombo.addActionListener(e -> {
            if (!updating) {
                showStaff();
            }
        });
        toolbar.add(departmentCombo, BorderLayout.CENTER);
        toolbar.add(countLabel, BorderLayout.EAST);
        card.add(toolbar, BorderLayout.NORTH);

        staffArea.setEditable(false);
        staffArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));
        staffArea.setForeground(UITheme.TEXT);
        staffArea.setBackground(UITheme.SURFACE_MUTED);
        staffArea.setMargin(new java.awt.Insets(16, 20, 16, 20));
        staffArea.setSelectionColor(UITheme.PRIMARY_SOFT);
        JScrollPane scroll = new JScrollPane(staffArea);
        UITheme.styleScrollPane(scroll, UITheme.SURFACE_MUTED);
        scroll.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, UITheme.BORDER));
        card.add(scroll, BorderLayout.CENTER);

        getContent().add(card, BorderLayout.CENTER);
    }

    /**
     * Name: selectDepartment
     * Purpose: Selects a department in the drop-down.
     *
     * @param department the department to select, or null
     */
    public void selectDepartment(Department department) {
        refresh();
        if (department != null) {
            departmentCombo.setSelectedItem(department);
        }
    }

    /**
     * Name: refresh
     * Purpose: Refills the department drop-down and the staff list.
     */
    @Override
    public void refresh() {
        Object selected = departmentCombo.getSelectedItem();
        updating = true;
        departmentCombo.removeAllItems();
        departmentCombo.addItem(null);
        for (Department department : getSystem().getDepartmentsInScope()) {
            departmentCombo.addItem(department);
        }
        if (getSystem().getDepartmentsInScope().contains(selected)) {
            departmentCombo.setSelectedItem(selected);
        } else if (!getSystem().getDepartmentsInScope().isEmpty()) {
            departmentCombo.setSelectedIndex(1);
        }
        updating = false;
        showStaff();
    }

    /**
     * Name: showStaff
     * Purpose: Writes the selected department's employees into the
     * text area.
     */
    private void showStaff() {
        Department department = (Department) departmentCombo.getSelectedItem();
        if (department == null) {
            staffArea.setText(getSystem().getDepartmentsInScope().isEmpty()
                    ? "There are no departments yet. Add one on the Departments screen."
                    : "Select a department to see its employees.");
            countLabel.setText(" ");
            return;
        }
        StringBuilder text = new StringBuilder();
        String rule = "--------------------------------------------------------------------";
        text.append(department.getName().toUpperCase()).append("  (")
                .append(department.getFormattedId()).append(")\n");
        text.append("Location: ").append(department.getLocation()).append('\n');
        Employee head = department.getHead();
        text.append("Head:     ").append(head == null ? "Not assigned"
                : head.getFullName()).append("\n\n");
        text.append(String.format("%-4s %-34s %-11s %16s%n", "No.", "Employee Name",
                "ID", "Annual Pay"));
        text.append(rule).append('\n');
        int number = 1;
        for (Employee employee : department.getEmployees()) {
            String name = employee.getFullName() + (department.isHead(employee)
                    ? "  [HEAD]" : "");
            text.append(String.format("%-4d %-34s %-11s %16s%n", number++,
                    name.length() > 34 ? name.substring(0, 31) + "..." : name,
                    employee.getFormattedId(),
                    PageAccess.maySeePay(getSystem(), employee)
                    ? PayScale.formatAmount(employee.getAnnualPay()) : "Restricted"));
        }
        if (department.getEmployeeCount() == 0) {
            text.append("No employees are currently assigned to this department.\n");
        }
        text.append(rule).append('\n');
        text.append(String.format("%-51s %16s%n", "Total annual pay ("
                + department.getEmployeeCount() + " employees)",
                can(UserAccount.Permission.VIEW_SALARY) ? PayScale.formatAmount(department.getAnnualTotal())
                : "Restricted"));
        staffArea.setText(text.toString());
        staffArea.setCaretPosition(0);
        countLabel.setText(department.getEmployeeCount() + " employees");
    }
}
