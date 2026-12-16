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
 * @version 6.0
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

    /** Administrator window behind a "View as User" preview, or null. */
    private DashboardFrame previewOwner;

    /** Preview opened from this window, or null. */
    private DashboardFrame previewChild;

    /** Permissions used for the sidebar, to notice a change. */
    private java.util.Set<UserAccount.Permission> shownPermissions;

    /** Headings of the sidebar groups and the page keys below them. */
    private final Map<JLabel, List<String>> groups = new LinkedHashMap<>();
    private List<String> groupKeys;

    private static final int WIDE_SIDEBAR = 260;
    private static final int SMALL_SIDEBAR = 72;

    /** Menu items and the buttons below them. */
    private final NavPanel menu = new NavPanel(false);
    private final NavPanel footMenu = new NavPanel(true);
    private final JLabel userCardText = new JLabel();
    private ProfilePage profilePage;

    /** Role and department under the user name. */
    private final JLabel roleLabel = new JLabel();

    private EmployeesPanel employeesPage;
    private EmployeeDetailsPanel employeeDetailsPage;
    private DepartmentsPanel departmentsPage;
    private DepartmentDetailsPanel departmentDetailsPage;
    private DepartmentStaffPanel staffPage;
    private PayrollPanel payrollPage;

    /** Page currently shown. */
    private PagePanel currentPage;

    /** Navigation key of the page currently shown. */
    private String currentKey = "dashboard";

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
        this(dataManager, system, userName, null);
    }

    private DashboardFrame(DataManager dataManager, HrSystem system, String userName, DashboardFrame previewOwner) {
        if (dataManager == null || system == null || userName == null) {
            throw new NullPointerException("Dashboard arguments cannot be null.");
        }
        this.dataManager = dataManager;
        this.system = system;
        this.userName = userName;
        this.previewOwner = previewOwner;
        applyTheme();
        initComponents();
        applyStyle();
        createPages();
        sizeWindow();
        navigate("dashboard");
        if (previewOwner == null) {
            setStatus(dataManager.getLastMessage(), false);
            installExtras();
        } else {
            setStatus("Read-only preview", false);
            installPreviewBanner();
        }
        installShortcuts();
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
        payrollButton.setToolTipText("Produce the monthly payroll report (payroll.txt)");
        cleanStartButton.setToolTipText("Replace all data with the contents of startup.txt");
        logoutButton.setToolTipText("Save and return to the login screen");
        exitButton.setToolTipText("Save all data and close the program");
        UITheme.styleLabel(statusLabel, Font.PLAIN, 12, UITheme.SIDEBAR_HEADING);
        // the GUI Builder code has fixed colours; the role theme replaces them
        sidebarPanel.setBackground(UITheme.SIDEBAR);
        contentPanel.setBackground(UITheme.PAGE);
        mainPanel.setBackground(UITheme.PAGE);
        headerPanel.setBackground(UITheme.SURFACE);
        logoLabel.setIcon(UITheme.logo());

        headerPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.BORDER),
                BorderFactory.createEmptyBorder(0, 24, 0, 30)));
        UITheme.styleLabel(userLabel, Font.BOLD, 15, UITheme.TEXT);
        userLabel.setText(userName);
        userLabel.setIcon(SidebarIcon.of(SidebarIcon.USER_CIRCLE, UITheme.PRIMARY, 38));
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
        Color bright = ColorMath.mix(UITheme.SIDEBAR_TEXT, ColorMath.isDark(UITheme.SIDEBAR) ? Color.WHITE
                : Color.BLACK, 0.5);
        button.setSelectedIcon(SidebarIcon.of(iconType, UITheme.ON_SELECTED, 21));
        button.setRolloverIcon(SidebarIcon.of(iconType, bright, 21));
        button.setRolloverSelectedIcon(SidebarIcon.of(iconType, UITheme.ON_SELECTED, 21));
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
        addPage("notifications", new NotificationPage(this));
        addPage("news", new NewsPage(this));
        addPage("calendar", new CalendarPage(this));
        addPage("people", new PeoplePage(this));
        addPage("recognition", new RecognitionPage(this));
        addPage("feedback", new FeedbackPage(this));
        profilePage = new ProfilePage(this);
        addPage("profile", profilePage);
        addPage("settings", new SettingsPage(this));
        addPage("myAttendance", new MyAttendancePage(this));
        addPage("approvals", new ApprovalsPage(this));
        addPage("joining", new JoiningPage(this));
        addPage("findings", new FindingsPage(this));
        addPage("legal", new LegalPage(this));
        addPage("leave", new LeavePanel(this));
        addPage("attendance", new AttendancePanel(this));
        addPage("payroll", new PayrollRunPanel(this));
        addPage("documents", new DocumentsPanel(this));
        addPage("discipline", new DisciplinePanel(this));
        addPage("offboarding", new OffboardingPanel(this));
        addPage("policies", new PoliciesPanel(this));
        addPage("users", new AccessPanel(this, this::openPreview));
        addPage("audit", new AdminPanels.AuditPanel(this));
        addPage("complaints", new ComplaintsPanel(this));
        addPage("letters", new LettersPanel(this));
        addPage("fleet", new FleetPanel(this));
        addPage("company", new SettingsPanels.CompanySettingsPanel(this));
        addPage("backup", new SettingsPanels.BackupPanel(this, dataManager, this::reloadAfterRestore));
        buildSidebar();
    }

    private void addPage(String key, PagePanel page) {
        pages.put(key, page);
        contentPanel.add(page, key);
    }

    private boolean isEmployeeRole() {
        UserAccount u = system.getCurrentUser();
        return u != null && u.getRole() == HrTypes.Role.EMPLOYEE;
    }

    /**
     * Name: buildSidebar
     * Purpose: Replaces the fixed navigation panel with a grouped list
     * showing only the pages the user may open (see PageAccess).
     */
    private void buildSidebar() {
        boolean self = isEmployeeRole();
        employeesButton.setText("Employee Records");
        payrollButton.setText("Payroll Report");
        navButtons.put("employees", employeesButton);
        navButtons.put("departments", departmentsButton);
        navButtons.put("staff", staffButton);
        navButtons.put("payrollReport", payrollButton);

        group("OVERVIEW");
        item("dashboard", self ? "My Dashboard" : "Dashboard", SidebarIcon.DASHBOARD);
        item("notifications", "Notifications", SidebarIcon.BELL);
        item("approvals", "Approvals", SidebarIcon.CHECK);
        item("calendar", "Calendar", SidebarIcon.CALENDAR);
        item("news", "News & Events", SidebarIcon.NEWS);
        group("MY SPACE");
        item("profile", "My Profile", SidebarIcon.USER_CIRCLE);
        item("myAttendance", "My Attendance", SidebarIcon.CLOCK);
        item("feedback", "Feedback & Ideas", SidebarIcon.IDEA);
        group("PEOPLE");
        item("people", "People & Teams", SidebarIcon.USERS);
        item("recognition", "Recognition", SidebarIcon.AWARD);
        item("employees", null, SidebarIcon.EMPLOYEES);
        item("departments", null, SidebarIcon.DEPARTMENTS);
        item("staff", null, SidebarIcon.LIST);
        item("joining", "New Employees", SidebarIcon.PLUS);
        item("documents", "Documents & Contracts", SidebarIcon.FILE);
        item("letters", null, SidebarIcon.ENVELOPE);
        item("fleet", "Fleet & Fuel Cards", SidebarIcon.CAR);
        group("TIME AND PAY");
        item("leave", null, SidebarIcon.CALENDAR);
        item("attendance", "Attendance", SidebarIcon.CLOCK);
        item("payroll", null, SidebarIcon.PAYROLL);
        item("payrollReport", null, SidebarIcon.FILE);
        group("RELATIONS");
        item("discipline", "Discipline & Grievances", SidebarIcon.ALERT);
        item("complaints", null, SidebarIcon.CHAT);
        item("offboarding", "Offboarding", SidebarIcon.LOGOUT);
        item("policies", "Policies", SidebarIcon.BOOK);
        item("legal", "Legal Records", SidebarIcon.SHIELD);
        group("ADMINISTRATION");
        item("users", "Users & Access", SidebarIcon.USERS);
        item("audit", "Audit Log", SidebarIcon.SHIELD);
        item("findings", "Audit Findings", SidebarIcon.SEARCH);
        item("company", "Company Settings", SidebarIcon.GEAR);
        item("backup", "Backup & Recovery", SidebarIcon.DATABASE);
        menu.add(cleanStartButton); // not beside Settings, where it could be hit by accident

        sidebarFooter.removeAll();
        sidebarPanel.removeAll();
        sidebarPanel.add(buildUserCard(), java.awt.BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(menu, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        UITheme.styleScrollPane(scroll, UITheme.SIDEBAR);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setPreferredSize(new Dimension(14, 10));
        sidebarPanel.add(scroll, java.awt.BorderLayout.CENTER);
        JPanel foot = new JPanel(new java.awt.BorderLayout());
        foot.setOpaque(false);
        foot.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, UITheme.SIDEBAR_ACTIVE));
        UITheme.styleLabel(statusLabel, Font.PLAIN, 11, UITheme.SIDEBAR_HEADING);
        statusLabel.setBorder(BorderFactory.createEmptyBorder(6, 26, 0, 8));
        foot.add(statusLabel, java.awt.BorderLayout.NORTH);
        groupKeys = new ArrayList<>(); // the footer has no heading
        JButton settings = new JButton("Settings");
        settings.addActionListener(e -> navigate("settings"));
        styleNav(settings, SidebarIcon.GEAR);
        navButtons.put("settings", settings);
        for (AbstractButton b : new AbstractButton[] {settings, logoutButton, exitButton}) {
            footMenu.add(b);
        }
        foot.add(footMenu, java.awt.BorderLayout.CENTER);
        sidebarPanel.add(foot, java.awt.BorderLayout.SOUTH);

        UITheme.styleButton(bellButton, UITheme.ButtonStyle.SECONDARY);
        bellButton.setIcon(SidebarIcon.of(SidebarIcon.BELL, UITheme.TEXT_MUTED, 20));
        bellButton.addActionListener(e -> navigate("notifications"));
        JButton search = UITheme.button("Search", UITheme.ButtonStyle.SECONDARY);
        search.setIcon(SidebarIcon.of(SidebarIcon.SEARCH, UITheme.TEXT_MUTED, 18));
        search.setToolTipText("Search people, pages, news and requests (" + (KeyboardShortcuts.isMac() ? "Cmd" : "Ctrl")
                + " + K)");
        search.addActionListener(e -> openFinder());
        headerPanel.remove(userLabel);
        userLabel.setIcon(null);
        UserAccount me = system.getCurrentUser();
        JLabel avatar = new JLabel(AvatarPainter.of(me, userName, 42));
        JPanel names = new JPanel();
        names.setOpaque(false);
        names.setLayout(new BoxLayout(names, BoxLayout.Y_AXIS));
        UITheme.styleLabel(roleLabel, Font.PLAIN, 12, UITheme.TEXT_MUTED);
        userLabel.setAlignmentX(RIGHT_ALIGNMENT);
        roleLabel.setAlignmentX(RIGHT_ALIGNMENT);
        names.add(userLabel);
        names.add(Box.createVerticalStrut(2));
        names.add(roleLabel);
        JPanel east = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 14, 18));
        east.setOpaque(false);
        JButton language = UITheme.button(Lang.isArabic() ? Lang.ENGLISH_NAME : Lang.ARABIC_NAME,
                UITheme.ButtonStyle.SECONDARY);
        language.setToolTipText("Change the language");
        language.setVisible(previewOwner == null && system.getCurrentUser() != null);
        language.addActionListener(e -> changeLanguage());
        east.add(language);
        east.add(search);
        east.add(bellButton);
        JPanel account = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 12, 2));
        account.setOpaque(false);
        account.setToolTipText("Account menu");
        account.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        account.add(names);
        account.add(avatar);
        EasyClick.highlight(account);
        EasyClick.on(account, e -> showAccountMenu());
        east.add(account);
        headerPanel.add(east, java.awt.BorderLayout.EAST);
        JButton toggle = UITheme.button("", UITheme.ButtonStyle.LINK);
        toggle.setIcon(SidebarIcon.of(SidebarIcon.MENU, UITheme.TEXT, 22));
        toggle.setToolTipText("Make the menu smaller or larger");
        toggle.getAccessibleContext().setAccessibleName("Make the menu smaller or larger");
        toggle.addActionListener(e -> toggleSidebar());
        headerPanel.remove(logoLabel);
        JPanel west = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 12, 14));
        west.setOpaque(false);
        west.add(toggle);
        west.add(logoLabel);
        headerPanel.add(west, java.awt.BorderLayout.WEST);
        setSidebarWidth(me != null && me.getPreferences().isSidebarCollapsed() ? SMALL_SIDEBAR : WIDE_SIDEBAR);
        updateAccess();
    }

    /**
     * Name: updateAccess
     * Purpose: Shows or hides the menu items for the permissions the user
     * has right now. It runs after every change and every 30 seconds, so a
     * removed or expired permission disappears without a restart.
     */
    private void updateAccess() {
        UserAccount me = system.getCurrentUser();
        shownPermissions = me == null ? null : me.getEffectivePermissions();
        for (Map.Entry<String, AbstractButton> b : navButtons.entrySet()) {
            b.getValue().setVisible(PageAccess.mayOpen(system, b.getKey()));
        }
        boolean adminOpen = true;
        for (Map.Entry<JLabel, List<String>> g : groups.entrySet()) {
            boolean any = false;
            for (String key : g.getValue()) {
                any |= PageAccess.mayOpen(system, key);
            }
            g.getKey().setVisible(any);
            String title = String.valueOf(g.getKey().getClientProperty("title"));
            boolean folded = me != null && me.getPreferences().isFolded(title);
            g.getKey().setText(title + (folded ? "   +" : "   \u2013"));
            g.getKey().setToolTipText(folded ? "Show this group" : "Hide this group");
            for (String key : g.getValue()) {
                // the open page always stays visible in the menu
                AbstractButton b = navButtons.get(key);
                b.setVisible(b.isVisible() && (!folded || key.equals(currentKey)));
            }
            adminOpen &= !(folded && "ADMINISTRATION".equals(title));
        }
        navButtons.get("leave").setText(PageAccess.isPersonal(system, "leave") ? "My Leave" : "Leave");
        navButtons.get("letters").setText(PageAccess.isPersonal(system, "letters") ? "My Letters"
                : "Letters & Certificates");
        navButtons.get("payroll").setText(PageAccess.isPersonal(system, "payroll") ? "My Payslips" : "Payroll");
        navButtons.get("complaints").setText(PageAccess.isPersonal(system, "complaints") ? "My Complaints"
                : "Complaints");
        navButtons.get("legal").setText(new LegalManager(system).mayOpenAny() ? "Legal Records" : "My Data Requests");
        boolean admin = me == null || me.getRole() == HrTypes.Role.ADMIN;
        cleanStartButton.setVisible(admin && previewOwner == null && adminOpen);
        logoutButton.setVisible(previewOwner == null);
        exitButton.setVisible(previewOwner == null);
        bellButton.setVisible(PageAccess.mayOpen(system, "notifications"));
        roleLabel.setText(describeUser(system, me));
        updateBell();
    }

    /**
     * Name: describeUser
     * Purpose: Returns the role and department shown under the name.
     *
     * @param system the HR system
     * @param user the user, or null
     * @return for example "HR Officer  |  Human Resources"
     */
    static String describeUser(HrSystem system, UserAccount user) {
        if (user == null) {
            return " ";
        }
        Employee e = system.findEmployee(user.getEmployeeId());
        Department d = e == null ? null : system.getDepartmentOf(e);
        return user.getRole().getLabel() + (d == null ? "" : "  |  " + d.getName());
    }

    private void group(String title) {
        JLabel l = new JLabel(title);
        UITheme.styleLabel(l, Font.BOLD, 11, UITheme.SIDEBAR_HEADING);
        l.setBorder(BorderFactory.createEmptyBorder(6, 14, 0, 0));
        menu.add(l);
        groupKeys = new ArrayList<>();
        groups.put(l, groupKeys);
        l.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        EasyClick.onEvery(l, e -> {
            UserAccount me = system.getCurrentUser();
            if (me != null) {
                me.getPreferences().toggleGroup(title);
                updateAccess();
                menu.revalidate();
                menu.repaint();
            }
        });
        l.putClientProperty("title", title);
    }

    private void item(String key, String text, int icon) {
        AbstractButton b = navButtons.get(key);
        if (b == null) {
            b = new JButton(text);
            b.addActionListener(e -> navigate(key));
            navButtons.put(key, b);
        }
        styleNav(b, icon);
        groupKeys.add(key);
        menu.add(b);
    }

    /** Picture, name and role at the top of the menu; opens the profile. */
    private JPanel buildUserCard() {
        UserAccount me = system.getCurrentUser();
        JPanel card = new JPanel(new java.awt.BorderLayout(12, 0));
        card.setOpaque(false);
        card.setBorder(BorderFactory.createEmptyBorder(18, 18, 12, 10));
        card.add(new JLabel(AvatarPainter.of(me, userName, 40)), java.awt.BorderLayout.WEST);
        userCardText.setText("<html><b>" + ModalDialog.escape(userName) + "</b><br><span style='color:"
                + UITheme.html(UITheme.SIDEBAR_HEADING) + "'>" + (me == null ? "" : me.getRole().getLabel())
                + "</span></html>");
        UITheme.styleLabel(userCardText, Font.PLAIN, 12, UITheme.SIDEBAR_TEXT);
        card.add(userCardText, java.awt.BorderLayout.CENTER);
        card.setToolTipText("Open my profile");
        card.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        EasyClick.on(card, e -> {
            navigate("profile");
        });
        return card;
    }

    /** Changes between the wide menu and icons only, and remembers it. */
    private void toggleSidebar() {
        UserAccount me = system.getCurrentUser();
        boolean small = sidebarPanel.getPreferredSize().width > SMALL_SIDEBAR;
        boolean still = me != null && me.getPreferences().isReducedMotion();
        if (me != null && previewOwner == null) {
            me.getPreferences().setSidebarCollapsed(small);
            dataManager.saveSystem(system);
        }
        int goal = small ? SMALL_SIDEBAR : WIDE_SIDEBAR;
        if (still) {
            setSidebarWidth(goal);
            return;
        }
        javax.swing.Timer move = new javax.swing.Timer(15, null);
        move.addActionListener(e -> {
            int width = sidebarPanel.getPreferredSize().width;
            int step = Math.max(8, Math.abs(goal - width) / 3);
            int next = goal > width ? Math.min(goal, width + step) : Math.max(goal, width - step);
            setSidebarWidth(next);
            if (next == goal) {
                move.stop();
            }
        });
        move.start();
    }

    private void setSidebarWidth(int width) {
        boolean small = width < 150;
        sidebarPanel.setPreferredSize(new Dimension(width, 700));
        menu.setCollapsed(small);
        footMenu.setCollapsed(small);
        userCardText.setVisible(!small);
        statusLabel.setVisible(!small);
        for (AbstractButton b : navButtons.values()) {
            b.setToolTipText(small ? b.getText() : null);
        }
        logoutButton.setToolTipText(small ? "Log out" : "Save and return to the login screen");
        exitButton.setToolTipText(small ? "Save & Exit" : "Save all data and close the program");
        sidebarPanel.revalidate();
        sidebarPanel.repaint();
    }

    private void changeLanguage() {
        String chosen = Lang.isArabic() ? "en" : "ar";
        system.getCurrentUser().getPreferences().setLanguage(chosen);
        system.workspace().language = chosen;
        restyle();
    }

    private void applyTheme() {
        UserAccount me = system.getCurrentUser();
        if (me != null && me.getPreferences().getLanguage() != null) {
            Lang.use(me.getPreferences().getLanguage());
        }
        UITheme.apply(RoleTheme.of(me == null ? null : me.getRole()), me == null ? null : me.getPreferences());
    }

    @Override
    public void restyle() {
        if (previewOwner != null) {
            return;
        }
        dataManager.saveSystem(system);
        UserAccount me = system.getCurrentUser();
        DashboardFrame fresh = new DashboardFrame(dataManager, system, me == null ? userName : me.getDisplayName());
        fresh.setBounds(getBounds());
        fresh.setExtendedState(getExtendedState());
        fresh.navigate(currentKey);
        fresh.setVisible(true);
        dispose();
    }

    @Override
    public void openProfile(Employee employee) {
        profilePage.setEmployee(employee);
        showPage(profilePage, "profile", navButtons.get("profile"));
    }

    private void updateBell() {
        int unread = new Notifications(system).getUnread();
        bellButton.setText(String.valueOf(unread));
        bellButton.setForeground(unread > 0 ? UITheme.DANGER : UITheme.TEXT);
        bellButton.setToolTipText(unread + " unread notification(s)");
        navButtons.get("notifications").putClientProperty("badge", unread);
        int news = 0;
        WorkspaceManager w = new WorkspaceManager(system);
        for (Workspace.Announcement a : w.getAnnouncements()) {
            news += w.isRead(a) ? 0 : 1;
        }
        navButtons.get("news").putClientProperty("badge", news);
        navButtons.get("approvals").putClientProperty("badge", PageAccess.mayOpen(system, "approvals")
                ? ApprovalsPage.count(system) : 0);
        sidebarPanel.repaint();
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
        idleTimer = new javax.swing.Timer(30000, e -> {
            checkAccess();
            checkIdle();
        });
        idleTimer.start();
        if (system.getCurrentUser() == null || system.getCurrentUser().getRole() != HrTypes.Role.EMPLOYEE) {
            java.io.File auto = BackupManager.autoBackupIfDue(system);
            if (auto != null) {
                setStatus("Automatic backup saved: " + auto.getName(), false);
            }
        }
    }

    /**
     * Name: installShortcuts
     * Purpose: Adds the keyboard shortcuts of the main window (see
     * KeyboardShortcuts for the list shown to the user).
     */
    private void installShortcuts() {
        javax.swing.JRootPane root = getRootPane();
        KeyboardShortcuts.bind(root, KeyboardShortcuts.key(java.awt.event.KeyEvent.VK_F),
                () -> currentPage.focusSearch());
        KeyboardShortcuts.bind(root, KeyboardShortcuts.key(java.awt.event.KeyEvent.VK_N),
                () -> currentPage.startNewRecord());
        KeyboardShortcuts.bind(root, KeyboardShortcuts.key(java.awt.event.KeyEvent.VK_R),
                () -> currentPage.refresh());
        KeyboardShortcuts.bind(root, javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_F5, 0),
                () -> currentPage.refresh());
        KeyboardShortcuts.bind(root, KeyboardShortcuts.key(java.awt.event.KeyEvent.VK_S), this::saveNow);
        KeyboardShortcuts.bind(root, javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_F1, 0),
                () -> KeyboardShortcuts.showHelp(this));
        if (KeyboardShortcuts.isMac()) {
            KeyboardShortcuts.bind(root, KeyboardShortcuts.key(java.awt.event.KeyEvent.VK_M),
                    () -> setExtendedState(getExtendedState() | ICONIFIED));
        }
        for (int i = 0; i < 9; i++) {
            int position = i;
            KeyboardShortcuts.bind(root, KeyboardShortcuts.key(java.awt.event.KeyEvent.VK_1 + i),
                    () -> openMenuItem(position));
        }
    }

    /** Saves at once and shows the result; a preview never saves. */
    private void saveNow() {
        if (previewOwner != null) {
            return;
        }
        boolean saved = dataManager.saveSystem(system);
        setStatus(saved ? "All changes saved at " + new SimpleDateFormat("HH:mm:ss").format(new Date())
                : dataManager.getLastMessage(), !saved);
    }

    /**
     * Name: openMenuItem
     * Purpose: Opens a page by its place in the side menu, counting only
     * the items this user can see.
     *
     * @param position 0 for the first item
     */
    private void openMenuItem(int position) {
        java.util.List<AbstractButton> shown = new java.util.ArrayList<>();
        for (AbstractButton b : navButtons.values()) {
            if (b.isVisible() && b.getParent() == menu) {
                shown.add(b);
            }
        }
        shown.sort(java.util.Comparator.comparingInt(Component::getY));
        if (position < shown.size()) {
            shown.get(position).doClick(0);
        }
    }

    private void showAccountMenu() {
        javax.swing.JPopupMenu m = new javax.swing.JPopupMenu();
        UserAccount me = system.getCurrentUser();
        if (me != null) {
            for (String[] entry : new String[][] {{"My profile", "profile"}, {"Settings", "settings"}}) {
                javax.swing.JMenuItem open = new javax.swing.JMenuItem(entry[0]);
                open.addActionListener(e -> navigate(entry[1]));
                m.add(open);
            }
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
        javax.swing.JMenuItem keys = new javax.swing.JMenuItem("Keyboard shortcuts...   (F1)");
        keys.addActionListener(e -> KeyboardShortcuts.showHelp(this));
        m.add(keys);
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
        for (String[] k : FeatureFinder.PAGES) {
            AbstractButton b = navButtons.get(k[0]);
            if (b != null && PageAccess.mayOpen(system, k[0])) {
                features.put(b.getText() + " | " + k[1] + " " + k[2] + " " + Lang.tr(b.getText()), () -> navigate(k[0]));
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
        FeatureFinder.records(this, features);
        FeatureFinder.find(this, features);
    }

    /** Updates the menu when a permission has changed or expired. */
    private void checkAccess() {
        UserAccount me = system.getCurrentUser();
        if (me == null || me.getEffectivePermissions().equals(shownPermissions)) {
            return;
        }
        updateAccess();
        if (currentPage != null) {
            if (PageAccess.mayOpen(system, currentKey)) {
                currentPage.updateGates();
                currentPage.refresh();
            } else {
                navigate("dashboard");
            }
        }
    }

    // ---- View as User ------------------------------------------------------

    /**
     * Name: openPreview
     * Purpose: Opens a read-only window that shows the program as another
     * user sees it. It works on a copy of the data and is recorded in the
     * audit log under the administrator's own name.
     *
     * @param target the account to view
     */
    private void openPreview(UserAccount target) {
        if (target == system.getCurrentUser()) {
            AppDialog.showError(this, "View as User", "This is your own account.");
            return;
        }
        if (target.getStatus() != UserAccount.Status.ACTIVE) {
            AppDialog.showError(this, "View as User", "The account is " + target.getStatus().getLabel()
                    .toLowerCase(java.util.Locale.ROOT) + ", so this user cannot see anything at the moment.");
            return;
        }
        HrSystem copy;
        try {
            copy = system.previewCopy(target);
        } catch (java.io.IOException | RuntimeException exception) {
            AppDialog.showError(this, "View as User", exception.getMessage());
            return;
        }
        system.audit("PREVIEW_START", "USER " + target.getUsername(), "Read-only preview as "
                + target.getRole().getLabel());
        dataManager.saveSystem(system);
        PreviewMode.begin();
        try {
            previewChild = new DashboardFrame(dataManager, copy, target.getDisplayName(), this);
            previewChild.setBounds(getBounds());
            previewChild.setVisible(true);
            setVisible(false);
        } catch (RuntimeException exception) {
            endPreview();
            AppDialog.showError(this, "View as User", "The preview could not be opened: " + exception.getMessage());
        }
    }

    /**
     * Name: endPreview
     * Purpose: Closes the preview and returns to the administrator, who
     * stayed signed in the whole time. Called on the administrator window.
     */
    private void endPreview() {
        DashboardFrame child = previewChild;
        previewChild = null;
        PreviewMode.end();
        applyTheme();
        if (child != null) {
            for (java.awt.Window w : child.getOwnedWindows()) {
                w.dispose();
            }
            child.dispose();
            system.audit("PREVIEW_END", "USER " + child.system.getCurrentUser().getUsername(), "Preview closed");
        }
        setVisible(true);
        dataChanged();
    }

    private void installPreviewBanner() {
        setTitle("LumaCore HR - Preview");
        JPanel banner = new JPanel(new java.awt.BorderLayout(16, 0));
        banner.setBackground(new Color(0xFEF3C7));
        banner.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0xF59E0B)),
                BorderFactory.createEmptyBorder(8, 24, 8, 24)));
        UserAccount user = system.getCurrentUser();
        JLabel text = UITheme.label("ADMINISTRATOR PREVIEW (read-only)   Viewing as " + user.getDisplayName() + "  -  "
                + describeUser(system, user), Font.BOLD, 14, new Color(0x78350F));
        text.setIcon(SidebarIcon.of(SidebarIcon.EYE, new Color(0x78350F), 20));
        text.setIconTextGap(10);
        banner.add(text, java.awt.BorderLayout.CENTER);
        JButton exit = UITheme.button("Exit Preview", UITheme.ButtonStyle.DARK);
        exit.addActionListener(e -> previewOwner.endPreview());
        banner.add(exit, java.awt.BorderLayout.EAST);
        getContentPane().add(banner, java.awt.BorderLayout.NORTH);
    }

    private void checkIdle() {
        int minutes = system.getCompany().getSessionTimeoutMinutes();
        if (minutes <= 0 || system.getCurrentUser() == null || (!isDisplayable() && previewChild == null)) {
            return;
        }
        if (System.currentTimeMillis() - lastActivity >= minutes * 60000L) {
            idleTimer.stop();
            if (previewChild != null) {
                endPreview();
            }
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
        if (page == profilePage) {
            profilePage.setEmployee(null); // the user's own profile
        }
        if (page == null || !PageAccess.mayOpen(system, pageKey)) {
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
        currentKey = nav == null ? name : keyOf(nav);
        page.updateGates();
        page.refresh();
        ((CardLayout) contentPanel.getLayout()).show(contentPanel, name);
    }

    private String keyOf(AbstractButton nav) {
        for (Map.Entry<String, AbstractButton> e : navButtons.entrySet()) {
            if (e.getValue() == nav) {
                return e.getKey();
            }
        }
        return "dashboard";
    }

    // ---- PageNavigator ----------------------------------------------------

    @Override
    public HrSystem getSystem() {
        return system;
    }

    @Override
    public void showEmployeeList() {
        if (refuse("employees")) {
            return;
        }
        showPage(employeesPage, EMPLOYEES, employeesButton);
    }

    @Override
    public void showEmployeeDetails(Employee employee) {
        UserAccount me = system.getCurrentUser();
        boolean own = me != null && employee != null && me.getEmployeeId() == employee.getEmployeeId();
        if (!own && (refuse("employees") || employee == null || !system.isInScope(employee.getEmployeeId()))) {
            return;
        }
        employeeDetailsPage.setEmployee(employee);
        showPage(employeeDetailsPage, EMPLOYEE_DETAILS, employeesButton);
    }

    @Override
    public void showDepartmentList() {
        if (refuse("departments")) {
            return;
        }
        showPage(departmentsPage, DEPARTMENTS, departmentsButton);
    }

    @Override
    public void showDepartmentDetails(Department department) {
        if (refuse("departments")) {
            return;
        }
        departmentDetailsPage.setDepartment(department);
        showPage(departmentDetailsPage, DEPARTMENT_DETAILS, departmentsButton);
    }

    @Override
    public void showDepartmentStaff(Department department) {
        if (refuse("staff")) {
            return;
        }
        showPage(staffPage, STAFF, staffButton);
        staffPage.selectDepartment(department);
    }

    /** Returns to the dashboard when a page is not allowed. */
    private boolean refuse(String key) {
        if (PageAccess.mayOpen(system, key)) {
            return false;
        }
        navigate("dashboard");
        return true;
    }

    @Override
    public void dataChanged() {
        if (previewOwner != null) {
            currentPage.refresh();
            return; // a preview never saves
        }
        boolean saved = dataManager.saveSystem(system);
        setStatus(saved ? "All changes saved at "
                + new SimpleDateFormat("HH:mm:ss").format(new Date())
                : dataManager.getLastMessage(), !saved);
        if (!PageAccess.mayOpen(system, currentKey)) {
            navigate("dashboard");
        } else if (currentPage != null) {
            currentPage.updateGates();
            currentPage.refresh();
        }
        updateAccess();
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
                : UITheme.SIDEBAR_HEADING);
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
        boolean confirmed = AccountDialogs.confirmPassword(this, system, "Clean Start",
                "Clean Start deletes ALL departments, employees and user accounts and reloads the original data from "
                + DataManager.STARTUP_FILE + ". Only the audit log is kept. A safety backup is made first, so it can be "
                + "undone from Backup & Recovery.", "Clean Start");
        if (confirmed) {
            UserAccount me = system.getCurrentUser();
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
            try {
                system = dataManager.cleanStartFor(system);
            } catch (SecurityException exception) {
                AppDialog.showError(this, "Clean Start", exception.getMessage());
                return;
            }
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
        if (previewOwner != null) {
            previewOwner.endPreview();
            return;
        }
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
