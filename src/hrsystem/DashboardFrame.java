package hrsystem;

import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Rectangle;
import java.text.SimpleDateFormat;
import java.util.Date;
import javax.swing.AbstractButton;
import javax.swing.BorderFactory;

/**
 * Name: DashboardFrame
 * Purpose: Application-domain main window (designed with the NetBeans
 * GUI Builder) matching the dashboard design: a dark sidebar with the
 * navigation buttons, a white header with the company logo and the
 * signed-in user, and a content area that shows one screen (page) at
 * a time using a CardLayout. It implements PageNavigator so screens
 * can move between each other, and it saves the data to file after
 * every change and when the program exits (Req-12, Req-14).
 *
 * @author Hussain Alaskari
 * @version 2.0
 */
public class DashboardFrame extends javax.swing.JFrame implements PageNavigator {

    private static final long serialVersionUID = 1L;

    private static final String EMPLOYEES = "employees";
    private static final String EMPLOYEE_DETAILS = "employeeDetails";
    private static final String DEPARTMENTS = "departments";
    private static final String DEPARTMENT_DETAILS = "departmentDetails";
    private static final String STAFF = "staff";
    private static final String PAYROLL = "payroll";

    /** Saves and loads the data files. */
    private final DataManager dataManager;

    /** The HR system being managed. */
    private HrSystem system;

    /** Name of the signed-in user. */
    private final String userName;

    private EmployeesPanel employeesPage;
    private EmployeeDetailsPanel employeeDetailsPage;
    private DepartmentsPanel departmentsPage;
    private DepartmentDetailsPanel departmentDetailsPage;
    private DepartmentStaffPanel staffPage;
    private PayrollPanel payrollPage;

    /** Page currently shown. */
    private PagePanel currentPage;

    /**
     * Name: DashboardFrame Constructor
     * Purpose: Creates the main window. Used by the GUI Builder preview.
     */
    public DashboardFrame() {
        this(new DataManager(), new HrSystem(), "HR Administrator");
    }

    /**
     * Name: DashboardFrame Constructor
     * Purpose: Creates the main window for a loaded HR system.
     *
     * @param dataManager object that saves the data
     * @param system the HR system to manage
     * @param userName name of the signed-in user
     * @throws NullPointerException if any argument is null
     */
    public DashboardFrame(DataManager dataManager, HrSystem system, String userName) {
        if (dataManager == null || system == null || userName == null) {
            throw new NullPointerException("Dashboard arguments cannot be null.");
        }
        this.dataManager = dataManager;
        this.system = system;
        this.userName = userName;
        initComponents();
        applyStyle();
        createPages();
        sizeWindow();
        showEmployeeList();
        setStatus(dataManager.getLastMessage(), false);
    }

    /**
     * Name: applyStyle
     * Purpose: Applies the theme and icons to the components created by
     * the GUI Builder.
     */
    private void applyStyle() {
        styleNav(employeesButton, SidebarIcon.EMPLOYEES);
        styleNav(departmentsButton, SidebarIcon.DEPARTMENTS);
        styleNav(staffButton, SidebarIcon.LIST);
        styleNav(payrollButton, SidebarIcon.PAYROLL);
        styleNav(cleanStartButton, SidebarIcon.REFRESH);
        styleNav(logoutButton, SidebarIcon.LOGOUT);
        styleNav(exitButton, SidebarIcon.EXIT);
        employeesButton.setToolTipText("View, search, add, edit and delete employees");
        departmentsButton.setToolTipText("View, add, edit and delete departments");
        staffButton.setToolTipText("List the employees of a department");
        payrollButton.setToolTipText("Produce the fortnightly payroll report (payroll.txt)");
        cleanStartButton.setToolTipText("Replace all data with the contents of startup.txt");
        logoutButton.setToolTipText("Save and return to the login screen");
        exitButton.setToolTipText("Save all data and close the program");
        UITheme.styleLabel(statusLabel, Font.PLAIN, 12, new java.awt.Color(148, 163, 184));

        headerPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.BORDER),
                BorderFactory.createEmptyBorder(0, 24, 0, 30)));
        UITheme.styleLabel(userLabel, Font.PLAIN, 15, new java.awt.Color(55, 65, 81));
        userLabel.setText(userName);
        userLabel.setIcon(SidebarIcon.of(SidebarIcon.USER_CIRCLE, UITheme.TEXT_MUTED, 38));
        userLabel.setIconTextGap(18);
        setIconImage(new javax.swing.ImageIcon(getClass()
                .getResource("/hrsystem/logo.png")).getImage());
    }

    /**
     * Name: styleNav
     * Purpose: Styles one sidebar button.
     *
     * @param button the button
     * @param iconType SidebarIcon type constant
     */
    private void styleNav(AbstractButton button, int iconType) {
        UITheme.styleButton(button, UITheme.ButtonStyle.NAV);
        button.setIcon(SidebarIcon.of(iconType, UITheme.SIDEBAR_TEXT, 24));
        button.setSelectedIcon(SidebarIcon.of(iconType, java.awt.Color.WHITE, 24));
        button.setRolloverIcon(SidebarIcon.of(iconType, java.awt.Color.WHITE, 24));
        button.setRolloverSelectedIcon(SidebarIcon.of(iconType, java.awt.Color.WHITE, 24));
    }

    /**
     * Name: createPages
     * Purpose: Creates every screen and adds it to the content area.
     */
    private void createPages() {
        employeesPage = new EmployeesPanel(this);
        employeeDetailsPage = new EmployeeDetailsPanel(this);
        departmentsPage = new DepartmentsPanel(this);
        departmentDetailsPage = new DepartmentDetailsPanel(this);
        staffPage = new DepartmentStaffPanel(this);
        payrollPage = new PayrollPanel(this);
        contentPanel.add(employeesPage, EMPLOYEES);
        contentPanel.add(employeeDetailsPage, EMPLOYEE_DETAILS);
        contentPanel.add(departmentsPage, DEPARTMENTS);
        contentPanel.add(departmentDetailsPage, DEPARTMENT_DETAILS);
        contentPanel.add(staffPage, STAFF);
        contentPanel.add(payrollPage, PAYROLL);
    }

    /**
     * Name: sizeWindow
     * Purpose: Gives the window a comfortable size that fits the screen
     * and centres it.
     */
    private void sizeWindow() {
        Rectangle screen = getGraphicsConfiguration().getBounds();
        int width = Math.min(1440, screen.width - 40);
        int height = Math.min(900, screen.height - 60);
        setSize(new Dimension(Math.max(width, 1000), Math.max(height, 640)));
        setLocationRelativeTo(null);
    }

    /**
     * Name: showPage
     * Purpose: Shows a page, highlights its sidebar button and refreshes
     * its contents.
     *
     * @param page the page panel
     * @param name the page's card name
     * @param nav the sidebar button to highlight
     */
    private void showPage(PagePanel page, String name, AbstractButton nav) {
        employeesButton.setSelected(nav == employeesButton);
        departmentsButton.setSelected(nav == departmentsButton);
        staffButton.setSelected(nav == staffButton);
        payrollButton.setSelected(nav == payrollButton);
        currentPage = page;
        page.refresh();
        ((CardLayout) contentPanel.getLayout()).show(contentPanel, name);
    }

    // ---- PageNavigator ----------------------------------------------------

    @Override
    public HrSystem getSystem() {
        return system;
    }

    @Override
    public void showEmployeeList() {
        showPage(employeesPage, EMPLOYEES, employeesButton);
    }

    @Override
    public void showEmployeeDetails(Employee employee) {
        employeeDetailsPage.setEmployee(employee);
        showPage(employeeDetailsPage, EMPLOYEE_DETAILS, employeesButton);
    }

    @Override
    public void showDepartmentList() {
        showPage(departmentsPage, DEPARTMENTS, departmentsButton);
    }

    @Override
    public void showDepartmentDetails(Department department) {
        departmentDetailsPage.setDepartment(department);
        showPage(departmentDetailsPage, DEPARTMENT_DETAILS, departmentsButton);
    }

    @Override
    public void showDepartmentStaff(Department department) {
        showPage(staffPage, STAFF, staffButton);
        staffPage.selectDepartment(department);
    }

    @Override
    public void dataChanged() {
        boolean saved = dataManager.saveSystem(system);
        setStatus(saved ? "All changes saved at "
                + new SimpleDateFormat("HH:mm:ss").format(new Date())
                : dataManager.getLastMessage(), !saved);
        if (currentPage != null) {
            currentPage.refresh();
        }
    }

    /**
     * Name: setStatus
     * Purpose: Shows a short status message at the bottom of the sidebar.
     *
     * @param message the message
     * @param error true to show it in red
     */
    private void setStatus(String message, boolean error) {
        statusLabel.setForeground(error ? new java.awt.Color(252, 165, 165)
                : new java.awt.Color(148, 163, 184));
        statusLabel.setText("<html>" + ModalDialog.escape(message) + "</html>");
    }

    /**
     * Name: saveAndClose
     * Purpose: Saves all data and closes this window.
     *
     * @return true if the data was saved
     */
    private boolean saveAndClose() {
        boolean saved = dataManager.saveSystem(system);
        if (!saved && !AppDialog.confirm(this, "Save Failed", dataManager.getLastMessage()
                + "\n\nClose anyway? Recent changes will be lost.", "Close Anyway",
                true, null, null)) {
            return false;
        }
        dispose();
        return true;
    }

    /**
     * Name: exitProgram
     * Purpose: Asks for confirmation, saves all data and exits (Req-14).
     */
    private void exitProgram() {
        if (AppDialog.confirm(this, "Exit HR System",
                "Do you want to save all data and exit the program?",
                "Save & Exit", false, null, null) && saveAndClose()) {
            System.exit(0);
        }
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        sidebarPanel = new javax.swing.JPanel();
        navPanel = new javax.swing.JPanel();
        employeesButton = new javax.swing.JButton();
        departmentsButton = new javax.swing.JButton();
        staffButton = new javax.swing.JButton();
        payrollButton = new javax.swing.JButton();
        sidebarFooter = new javax.swing.JPanel();
        statusLabel = new javax.swing.JLabel();
        cleanStartButton = new javax.swing.JButton();
        logoutButton = new javax.swing.JButton();
        exitButton = new javax.swing.JButton();
        mainPanel = new javax.swing.JPanel();
        headerPanel = new javax.swing.JPanel();
        logoLabel = new javax.swing.JLabel();
        userLabel = new javax.swing.JLabel();
        contentPanel = new javax.swing.JPanel();

        setDefaultCloseOperation(javax.swing.WindowConstants.DO_NOTHING_ON_CLOSE);
        setTitle("LumaCore HR - Dashboard");
        setMinimumSize(new java.awt.Dimension(1180, 760));
        addWindowListener(new java.awt.event.WindowAdapter() {
            public void windowClosing(java.awt.event.WindowEvent evt) {
                formWindowClosing(evt);
            }
        });

        sidebarPanel.setBackground(new java.awt.Color(30, 41, 59));
        sidebarPanel.setPreferredSize(new java.awt.Dimension(260, 700));
        sidebarPanel.setLayout(new java.awt.BorderLayout());

        navPanel.setOpaque(false);
        navPanel.setPreferredSize(new java.awt.Dimension(260, 270));
        navPanel.setLayout(null);

        employeesButton.setText("Employees");
        employeesButton.addActionListener(this::employeesButtonActionPerformed);
        navPanel.add(employeesButton);
        employeesButton.setBounds(12, 24, 236, 50);

        departmentsButton.setText("Departments");
        departmentsButton.addActionListener(this::departmentsButtonActionPerformed);
        navPanel.add(departmentsButton);
        departmentsButton.setBounds(12, 80, 236, 50);

        staffButton.setText("Department Staff");
        staffButton.addActionListener(this::staffButtonActionPerformed);
        navPanel.add(staffButton);
        staffButton.setBounds(12, 136, 236, 50);

        payrollButton.setText("Payroll Report");
        payrollButton.addActionListener(this::payrollButtonActionPerformed);
        navPanel.add(payrollButton);
        payrollButton.setBounds(12, 192, 236, 50);

        sidebarPanel.add(navPanel, java.awt.BorderLayout.NORTH);

        sidebarFooter.setOpaque(false);
        sidebarFooter.setPreferredSize(new java.awt.Dimension(260, 230));
        sidebarFooter.setLayout(null);

        statusLabel.setText("All changes saved");
        statusLabel.setVerticalAlignment(javax.swing.SwingConstants.TOP);
        sidebarFooter.add(statusLabel);
        statusLabel.setBounds(26, 0, 222, 48);

        cleanStartButton.setText("Clean Start");
        cleanStartButton.addActionListener(this::cleanStartButtonActionPerformed);
        sidebarFooter.add(cleanStartButton);
        cleanStartButton.setBounds(12, 56, 236, 46);

        logoutButton.setText("Log out");
        logoutButton.addActionListener(this::logoutButtonActionPerformed);
        sidebarFooter.add(logoutButton);
        logoutButton.setBounds(12, 108, 236, 46);

        exitButton.setText("Save & Exit");
        exitButton.addActionListener(this::exitButtonActionPerformed);
        sidebarFooter.add(exitButton);
        exitButton.setBounds(12, 160, 236, 46);

        sidebarPanel.add(sidebarFooter, java.awt.BorderLayout.SOUTH);

        getContentPane().add(sidebarPanel, java.awt.BorderLayout.WEST);

        mainPanel.setLayout(new java.awt.BorderLayout());

        headerPanel.setBackground(new java.awt.Color(255, 255, 255));
        headerPanel.setPreferredSize(new java.awt.Dimension(920, 90));
        headerPanel.setLayout(new java.awt.BorderLayout());

        logoLabel.setIcon(new javax.swing.ImageIcon(getClass().getResource("/hrsystem/logo.png"))); // NOI18N
        headerPanel.add(logoLabel, java.awt.BorderLayout.WEST);

        userLabel.setText("HR Administrator");
        userLabel.setHorizontalTextPosition(javax.swing.SwingConstants.LEFT);
        headerPanel.add(userLabel, java.awt.BorderLayout.EAST);

        mainPanel.add(headerPanel, java.awt.BorderLayout.NORTH);

        contentPanel.setBackground(new java.awt.Color(248, 249, 251));
        contentPanel.setLayout(new java.awt.CardLayout());
        mainPanel.add(contentPanel, java.awt.BorderLayout.CENTER);

        getContentPane().add(mainPanel, java.awt.BorderLayout.CENTER);

        pack();
        setLocationRelativeTo(null);
    }// </editor-fold>//GEN-END:initComponents

    private void employeesButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_employeesButtonActionPerformed
        showEmployeeList();
    }//GEN-LAST:event_employeesButtonActionPerformed

    private void departmentsButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_departmentsButtonActionPerformed
        showDepartmentList();
    }//GEN-LAST:event_departmentsButtonActionPerformed

    private void staffButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_staffButtonActionPerformed
        showDepartmentStaff(null);
    }//GEN-LAST:event_staffButtonActionPerformed

    private void payrollButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_payrollButtonActionPerformed
        showPage(payrollPage, PAYROLL, payrollButton);
    }//GEN-LAST:event_payrollButtonActionPerformed

    private void cleanStartButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cleanStartButtonActionPerformed
        boolean confirmed = AppDialog.confirm(this, "Clean Start",
                "Clean Start deletes ALL current departments and employees and reloads "
                + "the original data from " + DataManager.STARTUP_FILE
                + ".\n\nThis action cannot be undone. Continue?",
                "Clean Start", true, null, null);
        if (confirmed) {
            system = dataManager.cleanStart();
            setStatus(dataManager.getLastMessage(), false);
            showEmployeeList();
            AppDialog.showMessage(this, "Clean Start", dataManager.getLastMessage(),
                    AppDialog.Kind.SUCCESS);
        }
    }//GEN-LAST:event_cleanStartButtonActionPerformed

    private void logoutButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_logoutButtonActionPerformed
        if (saveAndClose()) {
            new LoginFrame(dataManager, system).setVisible(true);
        }
    }//GEN-LAST:event_logoutButtonActionPerformed

    private void exitButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_exitButtonActionPerformed
        exitProgram();
    }//GEN-LAST:event_exitButtonActionPerformed

    private void formWindowClosing(java.awt.event.WindowEvent evt) {//GEN-FIRST:event_formWindowClosing
        exitProgram();
    }//GEN-LAST:event_formWindowClosing

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton cleanStartButton;
    private javax.swing.JPanel contentPanel;
    private javax.swing.JButton departmentsButton;
    private javax.swing.JButton employeesButton;
    private javax.swing.JButton exitButton;
    private javax.swing.JPanel headerPanel;
    private javax.swing.JLabel logoLabel;
    private javax.swing.JButton logoutButton;
    private javax.swing.JPanel mainPanel;
    private javax.swing.JPanel navPanel;
    private javax.swing.JButton payrollButton;
    private javax.swing.JPanel sidebarFooter;
    private javax.swing.JPanel sidebarPanel;
    private javax.swing.JButton staffButton;
    private javax.swing.JLabel statusLabel;
    private javax.swing.JLabel userLabel;
    // End of variables declaration//GEN-END:variables
}
