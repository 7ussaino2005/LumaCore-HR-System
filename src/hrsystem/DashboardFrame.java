package hrsystem;

import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Rectangle;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.awt.Color;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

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
 * Version 3.0 adds the HRMS pages (dashboard, leave, attendance,
 * payroll, discipline, documents, offboarding, policies, users, audit,
 * notifications) to a scrollable, role-based sidebar built at runtime,
 * so the GUI Builder code is left unchanged.
 *
 * @version 3.0
 */
public class DashboardFrame extends javax.swing.JFrame implements PageNavigator {

    private static final long serialVersionUID = 1L;

    private static final String EMPLOYEES = "employees";
    private static final String EMPLOYEE_DETAILS = "employeeDetails";
    private static final String DEPARTMENTS = "departments";
    private static final String DEPARTMENT_DETAILS = "departmentDetails";
    private static final String STAFF = "staff";
    private static final String PAYROLL = "payrollReport";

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

    /** All pages by navigation key. */
    private final Map<String, PagePanel> pages = new LinkedHashMap<>();

    /** Sidebar button for each navigation key. */
    private final Map<String, AbstractButton> navButtons = new LinkedHashMap<>();

    /** Notification bell in the header. */
    private final JButton bellButton = new JButton();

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
        navigate("dashboard");
        setStatus(dataManager.getLastMessage(), false);
        installExtras();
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
        button.setIcon(SidebarIcon.of(iconType, UITheme.SIDEBAR_TEXT, 21));
        button.setSelectedIcon(SidebarIcon.of(iconType, java.awt.Color.WHITE, 21));
        button.setRolloverIcon(SidebarIcon.of(iconType, java.awt.Color.WHITE, 21));
        button.setRolloverSelectedIcon(SidebarIcon.of(iconType, java.awt.Color.WHITE, 21));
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
        pages.put("employees", employeesPage);
        pages.put("departments", departmentsPage);
        pages.put("staff", staffPage);
        pages.put("payrollReport", payrollPage);
        addPage("dashboard", new HomeDashboardPanel(this));
        addPage("notifications", new AdminPanels.NotificationsPanel(this));
        addPage("leave", new LeavePanel(this));
        addPage("attendance", new AttendancePanel(this));
        addPage("payroll", new PayrollRunPanel(this));
        addPage("documents", new DocumentsPanel(this));
        addPage("discipline", new DisciplinePanel(this));
        addPage("offboarding", new OffboardingPanel(this));
        addPage("policies", new PoliciesPanel(this));
        addPage("users", new AdminPanels.UsersPanel(this));
        addPage("audit", new AdminPanels.AuditPanel(this));
        addPage("complaints", new ComplaintsPanel(this));
        addPage("letters", new LettersPanel(this));
        addPage("fleet", new FleetPanel(this));
        addPage("company", new SettingsPanels.CompanySettingsPanel(this));
        addPage("backup", new SettingsPanels.BackupPanel(this, this::reloadAfterRestore));
        buildSidebar();
    }

    private void addPage(String key, PagePanel page) {
        pages.put(key, page);
        contentPanel.add(page, key);
    }

    private boolean can(UserAccount.Permission p) {
        return system.can(p);
    }

    private boolean isEmployeeRole() {
        UserAccount u = system.getCurrentUser();
        return u != null && u.getRole() == HrTypes.Role.EMPLOYEE;
    }

    /**
     * Name: buildSidebar
     * Purpose: Replaces the fixed navigation panel with a scrollable,
     * grouped list showing only the pages the user's role may open.
     */
    private void buildSidebar() {
        boolean self = isEmployeeRole();
        boolean staff = !self;
        employeesButton.setText("Employee Directory");
        payrollButton.setText("Fortnightly Report");
        navButtons.put("employees", employeesButton);
        navButtons.put("departments", departmentsButton);
        navButtons.put("staff", staffButton);
        navButtons.put("payrollReport", payrollButton);

        JPanel box = new JPanel(new SidebarLayout());
        box.setOpaque(false);
        group(box, "OVERVIEW");
        item(box, "dashboard", "Dashboard", SidebarIcon.DASHBOARD, true);
        item(box, "notifications", "Notifications", SidebarIcon.ALERT, staff);
        group(box, "PEOPLE");
        item(box, "employees", null, SidebarIcon.EMPLOYEES, staff);
        item(box, "departments", null, SidebarIcon.DEPARTMENTS, staff);
        item(box, "staff", null, SidebarIcon.LIST, staff);
        item(box, "documents", "Documents & Contracts", SidebarIcon.FILE, staff);
        item(box, "letters", self ? "My Letters" : "Letters & Certificates", SidebarIcon.FILE,
                self || can(UserAccount.Permission.ISSUE_LETTERS));
        item(box, "fleet", "Fleet & Fuel Cards", SidebarIcon.PIN, staff && can(UserAccount.Permission.MANAGE_FLEET));
        group(box, "TIME");
        item(box, "leave", self ? "My Leave" : "Leave", SidebarIcon.STAR, true);
        item(box, "attendance", "Attendance", SidebarIcon.CHECK, staff);
        group(box, "PAY");
        item(box, "payroll", self ? "My Payslips" : "Payroll", SidebarIcon.PAYROLL,
                self || can(UserAccount.Permission.VIEW_SALARY));
        item(box, "payrollReport", null, SidebarIcon.FILE, staff && can(UserAccount.Permission.VIEW_SALARY));
        group(box, "RELATIONS");
        item(box, "discipline", "Discipline & Grievances", SidebarIcon.ALERT,
                can(UserAccount.Permission.MANAGE_DISCIPLINE) || can(UserAccount.Permission.DECIDE_DISCIPLINE));
        item(box, "complaints", self ? "My Complaints" : "Complaints", SidebarIcon.USER_CIRCLE, self
                || can(UserAccount.Permission.MANAGE_COMPLAINTS) || can(UserAccount.Permission.INVESTIGATE)
                || (system.getCurrentUser() != null && system.getCurrentUser().getEmployeeId() > 0));
        item(box, "offboarding", "Offboarding", SidebarIcon.LOGOUT, staff && can(UserAccount.Permission.MANAGE_RECORDS));
        item(box, "policies", "Policies", SidebarIcon.LOCK, true);
        group(box, "ADMINISTRATION");
        item(box, "users", "Users & Roles", SidebarIcon.USERS, can(UserAccount.Permission.MANAGE_USERS));
        item(box, "audit", "Audit Log", SidebarIcon.LIST, can(UserAccount.Permission.VIEW_AUDIT));
        item(box, "company", "Company Settings", SidebarIcon.EDIT, staff && can(UserAccount.Permission.MANAGE_SETTINGS));
        item(box, "backup", "Backup & Recovery", SidebarIcon.REFRESH, staff && can(UserAccount.Permission.MANAGE_BACKUPS));
        // remove empty group headings
        Component[] parts = box.getComponents();
        for (int i = 0; i < parts.length; i++) {
            if (parts[i] instanceof JLabel) {
                boolean empty = true;
                for (int j = i + 1; j < parts.length && !(parts[j] instanceof JLabel); j++) {
                    if (parts[j] instanceof AbstractButton) {
                        empty &= !parts[j].isVisible();
                    }
                }
                parts[i].setVisible(!empty);
            }
        }
        // footer: status line and the three system buttons, in the same
        // panel so everything is sized together and nothing overlaps
        sidebarFooter.removeAll();
        sidebarPanel.remove(sidebarFooter);
        sidebarPanel.remove(navPanel);
        JPanel divider = new JPanel();
        divider.setBackground(new Color(51, 65, 85));
        box.add(divider, SidebarLayout.DIVIDER);
        UITheme.styleLabel(statusLabel, Font.PLAIN, 11, new java.awt.Color(148, 163, 184));
        box.add(statusLabel, SidebarLayout.STATUS);
        for (AbstractButton b : new AbstractButton[] {cleanStartButton, logoutButton, exitButton}) {
            box.add(b, SidebarLayout.FOOTER);
        }
        sidebarPanel.add(box, java.awt.BorderLayout.CENTER);
        cleanStartButton.setVisible(system.getCurrentUser() == null
                || system.getCurrentUser().getRole() == HrTypes.Role.ADMIN);

        bellButton.setVisible(staff);
        UITheme.styleButton(bellButton, UITheme.ButtonStyle.SECONDARY);
        bellButton.setIcon(SidebarIcon.of(SidebarIcon.ALERT, UITheme.TEXT_MUTED, 20));
        bellButton.setToolTipText("Open notifications");
        bellButton.addActionListener(e -> navigate("notifications"));
        headerPanel.remove(userLabel);
        JPanel east = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 18, 22));
        east.setOpaque(false);
        east.add(bellButton);
        east.add(userLabel);
        headerPanel.add(east, java.awt.BorderLayout.EAST);
        updateBell();
    }

    private void group(JPanel box, String title) {
        JLabel l = new JLabel(title);
        UITheme.styleLabel(l, Font.BOLD, 11, new Color(100, 116, 139));
        l.setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 0));
        box.add(l, SidebarLayout.HEADING);
    }

    private void item(JPanel box, String key, String text, int icon, boolean visible) {
        AbstractButton b = navButtons.get(key);
        if (b == null) {
            b = new JButton(text);
            b.addActionListener(e -> navigate(key));
            navButtons.put(key, b);
        } else if (text != null) {
            b.setText(text);
        }
        styleNav(b, icon);
        b.setVisible(visible);
        box.add(b);
    }

    private void updateBell() {
        if (!bellButton.isVisible()) {
            return;
        }
        List<AlertCenter.Alert> alerts = new AlertCenter(system).getAlerts();
        int critical = 0;
        for (AlertCenter.Alert a : alerts) {
            if (a.getSeverity() == AlertCenter.Severity.CRITICAL) {
                critical++;
            }
        }
        bellButton.setText(String.valueOf(alerts.size()));
        bellButton.setForeground(critical > 0 ? new Color(185, 28, 28) : UITheme.TEXT);
        bellButton.setToolTipText(alerts.size() + " notifications (" + critical + " critical) - click to open");
    }

    // ---- version 4 extras (no change to the existing layout) ---------------

    /** Last keyboard or mouse activity, for the inactivity sign-out. */
    private long lastActivity = System.currentTimeMillis();
    private transient java.awt.event.AWTEventListener activityListener;
    private javax.swing.Timer idleTimer;

    /**
     * Name: installExtras
     * Purpose: Adds the account menu on the user name, the Ctrl/Cmd+K
     * feature finder, sign-out after inactivity and the automatic backup.
     */
    private void installExtras() {
        userLabel.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        userLabel.setToolTipText("Account: change password, sign-in history, sign out");
        userLabel.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                showAccountMenu();
            }
        });
        int menu = java.awt.Toolkit.getDefaultToolkit().getMenuShortcutKeyMask();
        getRootPane().getInputMap(javax.swing.JComponent.WHEN_IN_FOCUSED_WINDOW).put(
                javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_K, menu), "lumacore-find");
        getRootPane().getActionMap().put("lumacore-find", new javax.swing.AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                openFinder();
            }
        });
        activityListener = event -> lastActivity = System.currentTimeMillis();
        java.awt.Toolkit.getDefaultToolkit().addAWTEventListener(activityListener,
                java.awt.AWTEvent.KEY_EVENT_MASK | java.awt.AWTEvent.MOUSE_EVENT_MASK);
        idleTimer = new javax.swing.Timer(30000, e -> checkIdle());
        idleTimer.start();
        if (system.getCurrentUser() == null || system.getCurrentUser().getRole() != HrTypes.Role.EMPLOYEE) {
            java.io.File auto = BackupManager.autoBackupIfDue(system);
            if (auto != null) {
                setStatus("Automatic backup saved: " + auto.getName(), false);
            }
        }
        UserAccount me = system.getCurrentUser();
        if (me != null && me.getRole() == HrTypes.Role.ADMIN && me.matches("3300")) {
            setStatus("Tip: the default administrator password is still in use - change it from the account menu.",
                    false);
        }
    }

    private void showAccountMenu() {
        javax.swing.JPopupMenu m = new javax.swing.JPopupMenu();
        UserAccount me = system.getCurrentUser();
        if (me != null) {
            javax.swing.JMenuItem change = new javax.swing.JMenuItem("Change password...");
            change.addActionListener(e -> {
                if (AccountDialogs.changePassword(this, system, me)) {
                    dataChanged();
                    AppDialog.showMessage(this, "Change Password", "Your password was changed.", AppDialog.Kind.SUCCESS);
                }
            });
            m.add(change);
            javax.swing.JMenuItem history = new javax.swing.JMenuItem("Sign-in history");
            history.addActionListener(e -> AccountDialogs.loginHistory(this, system, me));
            m.add(history);
        }
        javax.swing.JMenuItem find = new javax.swing.JMenuItem("Find a feature...   ("
                + (System.getProperty("os.name", "").toLowerCase().contains("mac") ? "Cmd" : "Ctrl") + "+K)");
        find.addActionListener(e -> openFinder());
        m.add(find);
        m.addSeparator();
        javax.swing.JMenuItem out = new javax.swing.JMenuItem("Log out");
        out.addActionListener(e -> logoutButton.doClick());
        m.add(out);
        for (Component c : m.getComponents()) {
            c.setFont(UITheme.font(Font.PLAIN, 14));
        }
        m.show(userLabel, 0, userLabel.getHeight());
    }

    private void openFinder() {
        Map<String, Runnable> features = new LinkedHashMap<>();
        String[][] keywords = {
            {"dashboard", "home overview charts"}, {"notifications", "alerts expiry reminders"},
            {"employees", "staff people directory profile"}, {"departments", "units teams"},
            {"staff", "department list"}, {"documents", "contracts cpr passport visa expiry"},
            {"letters", "salary certificate employment experience noc no objection bank transfer letter"},
            {"fleet", "car vehicle motorbike fuel card plate"}, {"leave", "vacation annual sick holiday"},
            {"attendance", "absence late check in"}, {"payroll", "salary payslip wps gosi sio"},
            {"payrollReport", "fortnightly report"}, {"discipline", "warning penalty grievance"},
            {"complaints", "complaint harassment bullying investigation grievance"},
            {"offboarding", "resignation termination end of service gratuity"},
            {"policies", "labour law rules handbook"}, {"users", "accounts roles permissions password reset"},
            {"audit", "log history who changed"}, {"company", "settings letterhead stamp signature logo"},
            {"backup", "restore recovery zip"}};
        for (String[] k : keywords) {
            AbstractButton b = navButtons.get(k[0]);
            if (b != null && b.isVisible()) {
                String key = k[0];
                features.put(b.getText() + " | " + k[1], () -> navigate(key));
            }
        }
        UserAccount me = system.getCurrentUser();
        if (me != null) {
            features.put("Change my password | account security", () -> {
                if (AccountDialogs.changePassword(this, system, me)) {
                    dataChanged();
                }
            });
            features.put("My sign-in history | login account security", () -> AccountDialogs.loginHistory(this, system, me));
        }
        FeatureFinder.find(this, features);
    }

    private void checkIdle() {
        int minutes = system.getCompany().getSessionTimeoutMinutes();
        if (minutes <= 0 || system.getCurrentUser() == null || !isDisplayable()) {
            return;
        }
        if (System.currentTimeMillis() - lastActivity >= minutes * 60000L) {
            idleTimer.stop();
            system.audit("LOGOUT", "USER " + system.getCurrentUser().getUsername(),
                    "Signed out after " + minutes + " minutes without activity");
            system.setCurrentUser(null);
            for (java.awt.Window w : getOwnedWindows()) {
                w.dispose();
            }
            if (saveAndClose()) {
                LoginFrame login = new LoginFrame(dataManager, system);
                login.setVisible(true);
                AppDialog.showMessage(login, "Signed Out", "You were signed out after " + minutes
                        + " minutes without activity, to protect confidential data. All changes were saved.",
                        AppDialog.Kind.INFO);
            }
        }
    }

    /**
     * Name: reloadAfterRestore
     * Purpose: After a backup is restored, closes this window without
     * saving the old data and opens the login screen on the restored data.
     */
    private void reloadAfterRestore() {
        HrSystem restored = dataManager.loadSystem();
        if (restored == null) {
            AppDialog.showError(this, "Restore", "The restored data could not be loaded: "
                    + dataManager.getLastMessage());
            return;
        }
        restored.setCurrentUser(null);
        restored.audit("RESTORE", "SYSTEM", "Data restored from a backup");
        dataManager.saveSystem(restored);
        dispose();
        new LoginFrame(dataManager, restored).setVisible(true);
    }

    @Override
    public void dispose() {
        if (idleTimer != null) {
            idleTimer.stop();
        }
        if (activityListener != null) {
            java.awt.Toolkit.getDefaultToolkit().removeAWTEventListener(activityListener);
            activityListener = null;
        }
        super.dispose();
    }

    @Override
    public void navigate(String pageKey) {
        PagePanel page = pages.get(pageKey);
        AbstractButton nav = navButtons.get(pageKey);
        if (page == null || (nav != null && !nav.isVisible())) {
            page = pages.get("dashboard");
            pageKey = "dashboard";
            nav = navButtons.get(pageKey);
        }
        showPage(page, pageKey, nav);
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
        for (AbstractButton b : navButtons.values()) {
            b.setSelected(b == nav);
        }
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
        updateBell();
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
        statusLabel.setText(message);
        statusLabel.setToolTipText(message);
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
                + ".\n\nA safety backup is made first, so it can be undone from Backup & Recovery. Continue?",
                "Clean Start", true, null, null);
        if (confirmed) {
            UserAccount me = system.getCurrentUser();
            system.audit("DELETE", "SYSTEM", "Clean Start requested");
            dataManager.saveSystem(system);
            try {
                BackupManager.create(BackupManager.Kind.SAFETY, "Before Clean Start", system.getCurrentUserName());
            } catch (java.io.IOException exception) {
                if (!AppDialog.confirm(this, "Backup Failed", "A safety backup could not be made ("
                        + exception.getMessage() + ").\n\nContinue with Clean Start anyway?",
                        "Continue", true, null, null)) {
                    return;
                }
            }
            system = dataManager.cleanStart();
            UserAccount again = me == null ? null : system.findUser(me.getUsername());
            if (me != null && again == null) {
                AppDialog.showMessage(this, "Clean Start", dataManager.getLastMessage()
                        + "\n\nYour account is not in the new data, so you will be signed out.",
                        AppDialog.Kind.SUCCESS);
                dispose();
                new LoginFrame(dataManager, system).setVisible(true);
                return;
            }
            system.setCurrentUser(again);
            dataManager.saveSystem(system);
            setStatus(dataManager.getLastMessage(), false);
            navigate("dashboard");
            AppDialog.showMessage(this, "Clean Start", dataManager.getLastMessage(),
                    AppDialog.Kind.SUCCESS);
        }
    }//GEN-LAST:event_cleanStartButtonActionPerformed

    private void logoutButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_logoutButtonActionPerformed
        system.audit("LOGOUT", "USER", "Signed out");
        system.setCurrentUser(null);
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
