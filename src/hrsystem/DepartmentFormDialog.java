package hrsystem;

import java.awt.Dimension;
import java.awt.Font;
import java.awt.Window;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JTextField;

/**
 * Name: DepartmentFormDialog
 * Purpose: Application-domain dialog used to add a new department or
 * edit an existing one (Req-2, Req-5, Req-7). It shows the generated
 * department ID (read-only), name, location and a drop-down to
 * designate the department head. A brand new department has no
 * employees, so its head can only be chosen after staff are assigned.
 *
 * @author Hussain Alaskari
 * @version 2.0
 */
public class DepartmentFormDialog extends ModalDialog {

    private static final long serialVersionUID = 1L;

    /** The HR system being changed. */
    private final HrSystem system;
    /** Department being edited, or null when adding. */
    private final Department department;
    /** The department that was added or saved. */
    private Department result;

    private final JTextField nameField = new JTextField();
    private final JTextField locationField = new JTextField();
    private final JComboBox<Employee> headCombo = new JComboBox<>();
    private final JLabel nameError = UITheme.errorLabel();
    private final JLabel locationError = UITheme.errorLabel();

    /**
     * Name: DepartmentFormDialog Constructor
     * Purpose: Builds the dialog in "add" mode (department is null) or
     * "edit" mode.
     *
     * @param owner the window that opened the dialog
     * @param system the HR system
     * @param department department to edit, or null to add a new one
     * @throws NullPointerException if system is null
     */
    public DepartmentFormDialog(Window owner, HrSystem system, Department department) {
        super(owner, department == null ? "Add Department" : "Edit Department", 640);
        if (system == null) {
            throw new NullPointerException("HR system cannot be null.");
        }
        this.system = system;
        this.department = department;
        buildForm();
    }

    /**
     * Name: buildForm
     * Purpose: Creates and lays out the fields of the form.
     */
    private void buildForm() {
        int row = 0;
        addRow(fieldLabel("Department ID"), row++, 0);
        JTextField idField = new JTextField(department == null
                ? "DEP-" + system.getNextDepartmentId() : department.getFormattedId());
        UITheme.styleTextField(idField, null, null);
        idField.setEditable(false);
        idField.setFocusable(false);
        idField.setPreferredSize(new Dimension(100, 44));
        addRow(idField, row++, 8);
        addRow(UITheme.label("ID is automatically generated and cannot be modified",
                Font.PLAIN, 13, UITheme.TEXT_MUTED), row++, 8);

        addRow(fieldLabel("Department Name"), row++, 22);
        UITheme.styleTextField(nameField, "Enter department name", null);
        nameField.setPreferredSize(new Dimension(100, 44));
        addRow(nameField, row++, 8);
        addRow(nameError, row++, 6);

        addRow(fieldLabel("Location"), row++, 18);
        UITheme.styleTextField(locationField, "Enter location, e.g. Manama",
                SidebarIcon.of(SidebarIcon.PIN, UITheme.PLACEHOLDER, 18));
        locationField.setPreferredSize(new Dimension(100, 44));
        addRow(locationField, row++, 8);
        addRow(locationError, row++, 6);

        addRow(fieldLabel("Department Head"), row++, 18);
        headCombo.addItem(null);
        String placeholder;
        if (department == null) {
            placeholder = "No employees yet - assign staff first";
            headCombo.setEnabled(false);
        } else if (department.getEmployeeCount() == 0) {
            placeholder = "No employees in this department yet";
            headCombo.setEnabled(false);
        } else {
            placeholder = "No department head";
            for (Employee member : department.getEmployees()) {
                headCombo.addItem(member);
            }
        }
        UITheme.styleComboBox(headCombo, placeholder);
        headCombo.setPreferredSize(new Dimension(100, 44));
        addRow(headCombo, row++, 8);
        addRow(UITheme.label("The head must already be an employee of this department",
                Font.PLAIN, 13, UITheme.TEXT_MUTED), row++, 8);

        if (department != null) {
            nameField.setText(department.getName());
            locationField.setText(department.getLocation());
            headCombo.setSelectedItem(department.getHead());
        }

        JButton cancel = UITheme.button("Cancel", UITheme.ButtonStyle.SECONDARY);
        cancel.addActionListener(e -> dispose());
        JButton save = UITheme.button(department == null ? "Add Department"
                : "Save Changes", UITheme.ButtonStyle.PRIMARY);
        save.addActionListener(e -> save());
        addFooterButton(cancel);
        addFooterButton(save);
        saveWithKeyboard(save);
    }

    /**
     * Name: save
     * Purpose: Validates the form and adds or updates the department
     * (and its head) through the business layer.
     */
    private void save() {
        String name = nameField.getText();
        String location = locationField.getText();
        String nameProblem = Validator.checkDepartmentName(name);
        if (nameProblem == null && system.isDepartmentNameTaken(name,
                department == null ? 0 : department.getDepartmentId())) {
            nameProblem = "A department with this name already exists";
        }
        String locationProblem = Validator.checkLocation(location);
        UITheme.setInvalid(nameField, nameProblem != null);
        UITheme.showError(nameError, nameProblem);
        UITheme.setInvalid(locationField, locationProblem != null);
        UITheme.showError(locationError, locationProblem);
        if (nameProblem != null || locationProblem != null) {
            fitToScreen();
            return;
        }

        try {
            if (department == null) {
                result = system.addDepartment(name, location);
                showSuccess("Department added successfully!");
                return;
            }
            result = system.updateDepartment(department.getDepartmentId(), name, location);
            Employee head = (Employee) headCombo.getSelectedItem();
            if (head == null) {
                system.removeDepartmentHead(department.getDepartmentId());
            } else {
                system.assignDepartmentHead(head.getEmployeeId(),
                        department.getDepartmentId());
            }
            showSuccess("Department updated successfully!");
        } catch (RuntimeException exception) {
            AppDialog.showError(this, getTitle(), exception.getMessage());
        }
    }

    /**
     * Name: getResult
     * Purpose: Returns the department that was added or saved.
     *
     * @return the department, or null if the dialog was cancelled
     */
    public Department getResult() {
        return result;
    }
}
