package hrsystem;

import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;
import java.time.LocalDate;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;

/**
 * Name: EmployeeFormDialog
 * Purpose: Application-domain dialog used to add a new employee or
 * edit an existing one (Req-3, Req-4, Req-6). It shows the generated
 * employee ID (read-only), first and last name, gender radio buttons,
 * address, department drop-down and pay level drop-down. Every field
 * is validated and problems are shown in red under the field. The
 * department drop-down also assigns / moves the employee to a
 * department.
 *
 * @author Hussain Alaskari
 * @version 2.0
 */
public class EmployeeFormDialog extends ModalDialog {

    private static final long serialVersionUID = 1L;

    /** The HR system being changed. */
    private final HrSystem system;
    /** Employee being edited, or null when adding. */
    private final Employee employee;
    /** The employee that was added or saved. */
    private Employee result;

    private final JTextField firstNameField = new JTextField();
    private final JTextField lastNameField = new JTextField();
    private final JRadioButton maleRadio = new JRadioButton("Male");
    private final JRadioButton femaleRadio = new JRadioButton("Female");
    private final JTextArea addressArea = new JTextArea(3, 20);
    private final JComboBox<Department> departmentCombo = new JComboBox<>();
    private final JComboBox<Integer> payLevelCombo = new JComboBox<>();

    private final JLabel firstNameError = UITheme.errorLabel();
    private final JLabel lastNameError = UITheme.errorLabel();
    private final JLabel genderError = UITheme.errorLabel();
    private final JLabel addressError = UITheme.errorLabel();
    private final JLabel departmentError = UITheme.errorLabel();
    private final JLabel payLevelError = UITheme.errorLabel();
    private final JComboBox<String> nationalityCombo = new JComboBox<>();
    private final DatePicker birthPicker = new DatePicker(null);
    private final DatePicker joinPicker = new DatePicker(null);
    private final JLabel nationalityError = UITheme.errorLabel();
    private final JLabel birthError = UITheme.errorLabel();
    private final JLabel joinError = UITheme.errorLabel();

    /** Minimum age to be employed (company policy; the Labour Law minimum is 15). */
    public static final int MINIMUM_AGE = 18;

    /**
     * Name: EmployeeFormDialog Constructor
     * Purpose: Builds the dialog in "add" mode (employee is null) or
     * "edit" mode.
     *
     * @param owner the window that opened the dialog
     * @param system the HR system
     * @param employee employee to edit, or null to add a new one
     * @param preselected department to pre-select when adding, or null
     * @throws NullPointerException if system is null
     */
    public EmployeeFormDialog(Window owner, HrSystem system, Employee employee,
            Department preselected) {
        super(owner, employee == null ? "Add Employee" : "Edit Employee", 640);
        if (system == null) {
            throw new NullPointerException("HR system cannot be null.");
        }
        this.system = system;
        this.employee = employee;
        buildForm();
        if (employee != null) {
            fillFrom(employee);
        } else if (preselected != null) {
            departmentCombo.setSelectedItem(preselected);
        }
    }

    /**
     * Name: buildForm
     * Purpose: Creates and lays out every field of the form.
     */
    @SuppressWarnings("unchecked")
    private void buildForm() {
        int row = 0;

        // Employee ID (read-only)
        addRow(fieldLabel("Employee ID"), row++, 0);
        JTextField idField = new JTextField(employee == null
                ? "EMP-" + system.getNextEmployeeId() : employee.getFormattedId());
        UITheme.styleTextField(idField, null, null);
        idField.setEditable(false);
        idField.setFocusable(false);
        idField.setFont(UITheme.font(Font.PLAIN, 15));
        idField.setPreferredSize(new Dimension(100, 44));
        addRow(idField, row++, 8);
        addRow(UITheme.label("ID is automatically generated and cannot be modified",
                Font.PLAIN, 13, UITheme.TEXT_MUTED), row++, 8);

        // First and last name side by side
        addCell(fieldLabel("First Name"), 0, row, 1, 22);
        addCell(fieldLabel("Last Name"), 1, row++, 1, 22);
        UITheme.styleTextField(firstNameField, "Enter first name", null);
        UITheme.styleTextField(lastNameField, "Enter last name", null);
        firstNameField.setPreferredSize(new Dimension(100, 44));
        lastNameField.setPreferredSize(new Dimension(100, 44));
        addCell(firstNameField, 0, row, 1, 8);
        addCell(lastNameField, 1, row++, 1, 8);
        addCell(firstNameError, 0, row, 1, 6);
        addCell(lastNameError, 1, row++, 1, 6);

        // Gender radio buttons
        addRow(fieldLabel("Gender"), row++, 18);
        ButtonGroup group = new ButtonGroup();
        group.add(maleRadio);
        group.add(femaleRadio);
        UITheme.styleCheck(maleRadio);
        UITheme.styleCheck(femaleRadio);
        JPanel genderPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        genderPanel.setOpaque(false);
        genderPanel.add(maleRadio);
        genderPanel.add(femaleRadio);
        addRow(genderPanel, row++, 8);
        addRow(genderError, row++, 6);

        // Nationality (required) - grouped as Bahraini / GCC / Expatriate
        addRow(fieldLabel("Nationality"), row++, 18);
        nationalityCombo.addItem(null);
        for (String n : Nationalities.all()) {
            nationalityCombo.addItem(n);
        }
        UITheme.styleComboBox(nationalityCombo, "Select nationality");
        nationalityCombo.setMaximumRowCount(14);
        nationalityCombo.setPreferredSize(new Dimension(100, 44));
        nationalityCombo.setToolTipText("Type the first letter to jump to a nationality");
        addRow(nationalityCombo, row++, 8);
        addRow(nationalityError, row++, 6);

        // Date of birth and join date (calendar pickers)
        LocalDate today = HrDates.today();
        birthPicker.setRange(today.minusYears(80), today.minusYears(MINIMUM_AGE));
        joinPicker.setRange(today.minusYears(50), today.plusYears(1));
        if (employee == null) {
            joinPicker.setDate(today);
        }
        addCell(fieldLabel("Date of Birth"), 0, row, 1, 18);
        addCell(fieldLabel("Join Date"), 1, row++, 1, 18);
        addCell(birthPicker, 0, row, 1, 8);
        addCell(joinPicker, 1, row++, 1, 8);
        addCell(birthError, 0, row, 1, 6);
        addCell(joinError, 1, row++, 1, 6);

        // Address
        addRow(fieldLabel("Address"), row++, 18);
        UITheme.styleTextArea(addressArea, "Enter full address");
        JScrollPane addressScroll = new JScrollPane(addressArea);
        UITheme.styleScrollPane(addressScroll, UITheme.SURFACE);
        addressScroll.setOpaque(false);
        addressScroll.getViewport().setOpaque(false);
        addressScroll.setPreferredSize(new Dimension(100, 84));
        addRow(addressScroll, row++, 8);
        addRow(addressError, row++, 6);

        // Department
        addRow(fieldLabel("Department"), row++, 18);
        departmentCombo.addItem(null);
        for (Department department : system.getDepartments()) {
            departmentCombo.addItem(department);
        }
        UITheme.styleComboBox(departmentCombo, "Select department");
        departmentCombo.setPreferredSize(new Dimension(100, 44));
        addRow(departmentCombo, row++, 8);
        addRow(departmentError, row++, 6);

        // Pay level (the annual pay comes from the pay scale)
        addRow(fieldLabel("Annual Pay (pay scale level)"), row++, 18);
        payLevelCombo.addItem(null);
        for (int level = PayScale.MIN_LEVEL; level <= PayScale.MAX_LEVEL; level++) {
            payLevelCombo.addItem(level);
        }
        UITheme.styleComboBox(payLevelCombo, "Select pay level");
        payLevelCombo.setRenderer(new PayLevelRenderer());
        payLevelCombo.setPreferredSize(new Dimension(100, 44));
        addRow(payLevelCombo, row++, 8);
        addRow(payLevelError, row++, 6);

        JButton cancel = UITheme.button("Cancel", UITheme.ButtonStyle.SECONDARY);
        cancel.addActionListener(e -> dispose());
        JButton save = UITheme.button(employee == null ? "Add Employee" : "Save Changes",
                UITheme.ButtonStyle.PRIMARY);
        save.addActionListener(e -> save());
        addFooterButton(cancel);
        addFooterButton(save);
        saveWithKeyboard(save);
        getBody().setBorder(BorderFactory.createEmptyBorder(22, 28, 8, 28));
    }

    /**
     * Name: fillFrom
     * Purpose: Shows an existing employee's details in the form.
     *
     * @param source the employee being edited
     */
    private void fillFrom(Employee source) {
        firstNameField.setText(source.getFirstName());
        lastNameField.setText(source.getLastName());
        maleRadio.setSelected(source.getGender() == 'M');
        femaleRadio.setSelected(source.getGender() == 'F');
        addressArea.setText(source.getAddress());
        departmentCombo.setSelectedItem(system.getDepartmentOf(source));
        payLevelCombo.setSelectedItem(source.getPayLevel());
        if (!PageAccess.maySeePay(system, source)) {
            // the level is kept, but neither shown nor changeable
            payLevelCombo.setRenderer(new RestrictedRenderer());
        }
        payLevelCombo.setEnabled(system.can(UserAccount.Permission.VIEW_SALARY));
        EmployeeProfile p = source.getProfile();
        String nat = Nationalities.normalise(p.getCountryOfNationality());
        if (nat.isEmpty() && p.getNationality() == HrTypes.Nationality.BAHRAINI) {
            nat = Nationalities.BAHRAINI;
        }
        nationalityCombo.setSelectedItem(nat.isEmpty() ? null : nat);
        birthPicker.setDate(p.getDateOfBirth());
        joinPicker.setDate(p.getHireDate());
    }

    /**
     * Name: validateForm
     * Purpose: Checks every field and shows a message under each
     * invalid one.
     *
     * @return true if all fields are valid
     */
    private boolean validateForm() {
        boolean ok = check(firstNameField, firstNameError,
                Validator.checkPersonName(firstNameField.getText(), "First name"));
        ok &= check(lastNameField, lastNameError,
                Validator.checkPersonName(lastNameField.getText(), "Last name"));
        String gender = maleRadio.isSelected() || femaleRadio.isSelected()
                ? null : "Gender is required";
        UITheme.showError(genderError, gender);
        ok &= gender == null;
        ok &= check(addressArea, addressError,
                Validator.checkAddress(addressArea.getText()));
        String dept = null;
        if (departmentCombo.getSelectedItem() == null) {
            dept = system.getDepartments().isEmpty()
                    ? "Please create a department first" : "Department is required";
        }
        ok &= check(departmentCombo, departmentError, dept);
        ok &= check(payLevelCombo, payLevelError, payLevelCombo.getSelectedItem() == null
                ? "Valid pay level is required" : null);
        ok &= check(nationalityCombo, nationalityError, nationalityCombo.getSelectedItem() == null
                ? "Nationality is required" : null);
        ok &= check(birthPicker.getField(), birthError, checkBirth());
        ok &= check(joinPicker.getField(), joinError, checkJoin());
        return ok;
    }

    /**
     * Name: checkBirth
     * Purpose: Validates the date of birth: required, not in the future,
     * and the employee must be at least MINIMUM_AGE years old.
     *
     * @return the error message, or null if valid
     */
    private String checkBirth() {
        LocalDate dob;
        try {
            dob = birthPicker.getDate();
        } catch (IllegalArgumentException e) {
            return "Enter the date as dd/mm/yyyy";
        }
        if (dob == null) {
            return "Date of birth is required";
        }
        if (dob.isAfter(HrDates.today())) {
            return "Date of birth cannot be in the future";
        }
        if (HrDates.age(dob, HrDates.today()) < MINIMUM_AGE) {
            return "Employee must be at least " + MINIMUM_AGE + " years old";
        }
        if (HrDates.age(dob, HrDates.today()) > 80) {
            return "Check the date of birth";
        }
        return null;
    }

    /**
     * Name: checkJoin
     * Purpose: Validates the optional join date: not more than a year
     * ahead and not before the employee's 18th birthday.
     *
     * @return the error message, or null if valid
     */
    private String checkJoin() {
        LocalDate join;
        try {
            join = joinPicker.getDate();
        } catch (IllegalArgumentException e) {
            return "Enter the date as dd/mm/yyyy";
        }
        if (join == null) {
            return null;
        }
        if (join.isAfter(HrDates.today().plusYears(1))) {
            return "Join date is too far in the future";
        }
        try {
            LocalDate dob = birthPicker.getDate();
            if (dob != null && join.isBefore(dob.plusYears(MINIMUM_AGE))) {
                return "Join date is before the employee turned " + MINIMUM_AGE;
            }
        } catch (IllegalArgumentException e) {
            return null;
        }
        return null;
    }

    /**
     * Name: saveProfile
     * Purpose: Stores the nationality, date of birth and join date in
     * the employee's HR profile (saved in the data file).
     *
     * @param saved the employee that was added or updated
     */
    private void saveProfile(Employee saved) {
        EmployeeProfile p = saved.getProfile();
        String nat = (String) nationalityCombo.getSelectedItem();
        p.setPersonal(p.getCpr(), birthPicker.getDate(), Nationalities.groupOf(nat), nat,
                p.getMuslimProvisions());
        p.setEmployment(p.getJobTitle(), joinPicker.getDate());
    }

    /**
     * Name: check
     * Purpose: Shows or clears the error for one field.
     *
     * @param field the field
     * @param errorLabel its error label
     * @param error the error message, or null if valid
     * @return true if the field is valid
     */
    private boolean check(javax.swing.JComponent field, JLabel errorLabel, String error) {
        UITheme.setInvalid(field, error != null);
        UITheme.showError(errorLabel, error);
        return error == null;
    }

    /**
     * Name: save
     * Purpose: Validates the form and adds or updates the employee
     * through the business layer. A department head who is moved to
     * another department must first give up the head role; the user is
     * asked to confirm this and may choose a new head.
     */
    private void save() {
        if (!validateForm()) {
            fitToScreen();
            return;
        }
        String first = firstNameField.getText();
        String last = lastNameField.getText();
        char gender = maleRadio.isSelected() ? 'M' : 'F';
        String address = addressArea.getText();
        int level = (Integer) payLevelCombo.getSelectedItem();
        Department department = (Department) departmentCombo.getSelectedItem();

        try {
            if (employee == null) {
                result = system.addEmployee(first, last, gender, address, level,
                        department.getDepartmentId());
                saveProfile(result);
                showSuccess("Employee added successfully!");
                return;
            }

            Department current = system.getDepartmentOf(employee);
            boolean moving = current != department;
            if (moving && current != null && current.isHead(employee)
                    && !confirmHeadMove(current, department)) {
                return;
            }
            result = system.updateEmployee(employee.getEmployeeId(), first, last,
                    gender, address, level);
            saveProfile(result);
            if (moving) {
                system.assignEmployeeToDepartment(employee.getEmployeeId(),
                        department.getDepartmentId());
                if (current != null && current.getHead() == null
                        && current.getEmployeeCount() > 0) {
                    chooseNewHead(current);
                }
            }
            showSuccess("Employee updated successfully!");
        } catch (RuntimeException exception) {
            AppDialog.showError(this, getTitle(), exception.getMessage());
        }
    }

    /**
     * Name: confirmHeadMove
     * Purpose: Asks whether a department head should give up the head
     * role so they can move department (Req-6).
     *
     * @param current the department the employee is head of
     * @param target the department they are moving to
     * @return true if the user agreed and the head role was removed
     */
    private boolean confirmHeadMove(Department current, Department target) {
        return AppDialog.confirm(this, "Department Head",
                employee.getFullName() + " is the head of " + current.getName()
                + ". A department head cannot change department.\n\n"
                + "Remove them as head of " + current.getName()
                + " and move them to " + target.getName() + "?",
                "Remove Head & Move", true,
                () -> system.removeDepartmentHead(current.getDepartmentId()), null);
    }

    /**
     * Name: chooseNewHead
     * Purpose: Lets the user give the head role to someone else in the
     * department the previous head has left.
     *
     * @param department department that has no head now
     */
    private void chooseNewHead(Department department) {
        List<Employee> members = department.getEmployees();
        Employee chosen = AppDialog.choose(this, "Choose New Head",
                department.getName() + " no longer has a head. Choose a new "
                + "department head now, or skip to do it later.",
                members, "Select new department head", "Set as Head");
        if (chosen != null) {
            system.assignDepartmentHead(chosen.getEmployeeId(),
                    department.getDepartmentId());
        }
    }

    /**
     * Name: getResult
     * Purpose: Returns the employee that was added or saved.
     *
     * @return the employee, or null if the dialog was cancelled
     */
    public Employee getResult() {
        return result;
    }

    /**
     * Name: RestrictedRenderer
     * Purpose: Hides the pay level from users without the salary permission.
     */
    @SuppressWarnings("rawtypes")
    private static final class RestrictedRenderer extends javax.swing.plaf.basic.BasicComboBoxRenderer {

        private static final long serialVersionUID = 1L;

        @Override
        public java.awt.Component getListCellRendererComponent(javax.swing.JList list,
                Object value, int index, boolean isSelected, boolean cellHasFocus) {
            super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
            setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
            setText("Restricted - salary permission needed");
            setForeground(UITheme.TEXT_MUTED);
            setOpaque(false);
            return this;
        }
    }

    /**
     * Name: PayLevelRenderer
     * Purpose: Shows pay levels as "Level 3 - BD 53,537.35 / year".
     */
    @SuppressWarnings("rawtypes")
    private static final class PayLevelRenderer
            extends javax.swing.plaf.basic.BasicComboBoxRenderer {

        private static final long serialVersionUID = 1L;

        @Override
        public java.awt.Component getListCellRendererComponent(javax.swing.JList list,
                Object value, int index, boolean isSelected, boolean cellHasFocus) {
            super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
            setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
            setFont(UITheme.font(Font.PLAIN, 14));
            if (value == null) {
                setText("Select pay level");
                setForeground(UITheme.PLACEHOLDER);
            } else {
                setText(PayScale.describeLevel((Integer) value));
                setForeground(UITheme.TEXT);
            }
            setOpaque(index >= 0);
            setBackground(isSelected ? UITheme.PRIMARY_SOFT : UITheme.SURFACE);
            return this;
        }
    }
}
