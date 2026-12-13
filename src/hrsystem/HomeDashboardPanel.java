package hrsystem;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * Name: HomeDashboardPanel
 * Purpose: GUI class - the smart dashboard. It shows clickable key
 * figures (headcount, leave, approvals, expiries, payroll, attendance,
 * Bahrainisation, cases), charts (headcount by department in department
 * colours, nationality mix, payroll trend), the most urgent alerts,
 * upcoming holidays and work anniversaries, and recent activity. Every
 * card and chart opens the matching records. Self-service users see a
 * personal dashboard instead.
 *
 * @author Hussain Alaskari
 * @version 6.0
 */
public class HomeDashboardPanel extends PagePanel {

    private static final long serialVersionUID = 1L;

    /** Sections a user can move or hide: key and name. */
    static final String[][] SECTIONS = {{"banner", "Welcome banner"}, {"shortcuts", "My shortcuts"},
        {"news", "News, events and recognition"}, {"myday", "My leave, attendance and reminders"},
        {"work", "Work dashboard of my role"}};

    private final JPanel body = new JPanel();

    private int bannerPhoto;
    private javax.swing.Timer clockTimer;

    /**
     * Name: HomeDashboardPanel Constructor
     * Purpose: Creates the dashboard.
     *
     * @param navigator page navigator
     */
    public HomeDashboardPanel(PageNavigator navigator) {
        super(navigator, "Dashboard");
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        getContent().add(scrollable(body), BorderLayout.CENTER);
    }

    @Override
    public void refresh() {
        body.removeAll();
        clearActions();
        UserAccount user = getSystem().getCurrentUser();
        JButton own = actionButton("Customise", SidebarIcon.GEAR, UITheme.ButtonStyle.SECONDARY);
        own.setToolTipText("Choose and order the sections of this page");
        own.addActionListener(e -> customise(this, getNavigator()));
        for (String key : order(user)) {
            if (user != null && user.getPreferences().getHiddenWidgets().contains(key)) {
                if (key.equals("work")) {
                    setTitle("Dashboard");
                }
                continue;
            }
            switch (key) {
                case "banner":
                    banner(user);
                    break;
                case "shortcuts":
                    shortcuts(user);
                    break;
                case "news":
                    news();
                    break;
                case "myday":
                    myDay(user);
                    break;
                case "work":
                default:
                    roleSections(user);
                    break;
            }
        }
        addAction(own);
        body.revalidate();
        body.repaint();
    }

    /** The saved order, completed with sections that are new. */
    private static List<String> order(UserAccount user) {
        List<String> keys = new ArrayList<>();
        for (String k : user == null ? new ArrayList<String>() : user.getPreferences().getWidgetOrder()) {
            for (String[] s : SECTIONS) {
                if (s[0].equals(k) && !keys.contains(k)) {
                    keys.add(k);
                }
            }
        }
        for (String[] s : SECTIONS) {
            if (!keys.contains(s[0])) {
                keys.add(s[0]);
            }
        }
        return keys;
    }

    /** Photo of the user's group with a greeting that follows the time of day. */
    private void banner(UserAccount user) {
        PhotoPanel photo = new PhotoPanel(new BorderLayout(), 14);
        String group = Wallpapers.groupOf(user == null ? null : user.getRole());
        if (bannerPhoto == 0) {
            bannerPhoto = Wallpapers.next(group); // another photo at every sign-in
        }
        photo.setPhoto(Wallpapers.load(group, bannerPhoto));
        photo.setPreferredSize(new Dimension(800, 132));
        photo.setBorder(BorderFactory.createEmptyBorder(22, 26, 18, 26));
        int hour = java.time.LocalTime.now().getHour();
        String name = user == null ? "" : user.getDisplayName().trim().split("\\s+")[0];
        JPanel words = new JPanel(new GridLayout(3, 1));
        words.setOpaque(false);
        words.add(UITheme.label((hour < 12 ? "Good morning" : hour < 17 ? "Good afternoon" : "Good evening") + ", "
                + name, Font.BOLD, 25, Color.WHITE));
        JLabel clock = UITheme.label("", Font.PLAIN, 14, new Color(0xE5E7EB));
        Runnable tick = () -> clock.setText(java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter
                .ofPattern("EEEE, d MMMM yyyy   HH:mm", java.util.Locale.ENGLISH)));
        tick.run();
        if (clockTimer != null) {
            clockTimer.stop();
        }
        clockTimer = new javax.swing.Timer(20000, e -> tick.run());
        clockTimer.start();
        words.add(clock);
        int unread = new Notifications(getSystem()).getUnread();
        words.add(UITheme.label(unread == 0 ? "You have read all your notifications." : "You have " + unread
                + " new notification" + (unread == 1 ? "" : "s") + ".", Font.PLAIN, 14, new Color(0xE5E7EB)));
        photo.add(words, BorderLayout.CENTER);
        photo.add(new JLabel(AvatarPainter.of(user, user == null ? "" : user.getDisplayName(), 84)), BorderLayout.EAST);
        addCards(photo);
    }

    /** Buttons to the pages the user chose, or to useful ones. */
    private void shortcuts(UserAccount user) {
        List<String> keys = user == null ? new ArrayList<>() : user.getPreferences().getShortcuts();
        if (keys.isEmpty()) {
            keys = java.util.Arrays.asList("profile", "leave", "calendar", "news", "people", "recognition");
        }
        JPanel p = new JPanel(new GridLayout(1, 0, 12, 0));
        p.setOpaque(false);
        for (String[] f : FeatureFinder.PAGES) {
            if (keys.contains(f[0]) && PageAccess.mayOpen(getSystem(), f[0]) && p.getComponentCount() < 6) {
                JButton b = UITheme.button(f[1], UITheme.ButtonStyle.SECONDARY);
                b.setPreferredSize(new Dimension(120, 48));
                b.addActionListener(e -> open(f[0]));
                p.add(b);
            }
        }
        if (p.getComponentCount() > 0) {
            addCards(p);
        }
    }

    private void news() {
        WorkspaceManager w = new WorkspaceManager(getSystem());
        JPanel latest = vlist();
        for (Workspace.Announcement a : w.getAnnouncements()) {
            if (latest.getComponentCount() < 3) {
                latest.add(listRow(w.isRead(a) ? Badges.of(a.type.toString(), Badges.GREY) : Badges.of("New", Badges.BLUE),
                        a.title, a.type + ", " + HrDates.format(a.published.toLocalDate()), () -> open("news")));
            }
        }
        quiet(latest, "There is no news yet.");
        JPanel next = vlist();
        java.time.LocalDate today = HrDates.today();
        for (CalendarEvents.Entry e : new CalendarEvents(getSystem()).between(today, today.plusDays(45))) {
            if (next.getComponentCount() < 3 && (e.category.equals("Public holiday") || e.category.equals("Meeting or event")
                    || e.category.equals("Training"))) {
                next.add(listRow(Badges.of(e.category, CalendarEvents.CATEGORIES.get(e.category)), e.title,
                        HrDates.format(e.date), () -> open("calendar")));
            }
        }
        quiet(next, "Nothing is planned in the next 45 days.");
        JPanel stars = vlist();
        for (Workspace.Recognition r : w.getRecognitions(0)) {
            Employee e = getSystem().findEmployee(r.employeeId);
            if (e != null && stars.getComponentCount() < 3) {
                stars.add(listRow(RecognitionPage.badge(r.award), e.getFullName(), r.message,
                        () -> getNavigator().openProfile(e)));
            }
        }
        quiet(stars, "Be the first to thank a colleague.");
        JPanel row = new JPanel(new GridLayout(1, 3, 16, 0));
        row.setOpaque(false);
        row.add(card("Latest News", latest));
        row.add(card("Events and Holidays", next));
        row.add(card("Recognition", stars));
        addCards(row);
    }

    private static void quiet(JPanel list, String text) {
        if (list.getComponentCount() == 0) {
            list.add(UITheme.label(text, Font.PLAIN, 13, UITheme.TEXT_MUTED));
        }
    }

    /** The user's own leave, attendance and waiting requests. */
    private void myDay(UserAccount user) {
        Employee me = user == null ? null : getSystem().findEmployee(user.getEmployeeId());
        if (me == null || user.getRole() == HrTypes.Role.EMPLOYEE) {
            return; // an employee has these figures in the work dashboard
        }
        LeaveManager lm = new LeaveManager(getSystem());
        LeaveManager.LeaveBalance b = lm.getAnnualBalance(me, HrDates.today());
        int waiting = 0;
        for (LeaveRequest r : lm.requestsOf(me.getEmployeeId())) {
            waiting += r.getStatus() == HrTypes.ApprovalStatus.PENDING ? 1 : 0;
        }
        AttendanceManager.MonthSummary m = new AttendanceManager(getSystem()).summarise(me.getEmployeeId(),
                YearMonth.from(HrDates.today()));
        JPanel p = new JPanel(new GridLayout(1, 3, 16, 0));
        p.setOpaque(false);
        StatCard leave = new StatCard("My Leave Balance", SidebarIcon.STAR, new Color(124, 58, 237), () -> open("profile"));
        leave.setValue(LegalRule.format(b.getRemaining()) + " days", waiting + " request(s) waiting", null);
        p.add(leave);
        StatCard days = new StatCard("My Attendance This Month", SidebarIcon.CLOCK, new Color(15, 118, 110),
                () -> open("myAttendance"));
        days.setValue(m.getPresent() + " days", m.getAbsent() + " absent  •  " + m.getLateDays() + " late", null);
        p.add(days);
        StatCard profile = new StatCard("My Records", SidebarIcon.USER_CIRCLE, UITheme.PRIMARY, () -> open("profile"));
        profile.setValue(me.getProfile().getCompleteness() + "%", "of my HR file is complete", null);
        p.add(profile);
        addCards(p);
    }

    /**
     * Name: customise
     * Purpose: Lets the user hide and order the sections and choose up to
     * six shortcuts.
     *
     * @param parent parent component
     * @param navigator page navigator
     */
    static void customise(java.awt.Component parent, PageNavigator navigator) {
        UserAccount me = navigator.getSystem().getCurrentUser();
        if (me == null) {
            return;
        }
        UserPreferences prefs = me.getPreferences();
        List<String> order = order(me);
        List<Integer> places = new ArrayList<>();
        for (int i = 1; i <= SECTIONS.length; i++) {
            places.add(i);
        }
        FormDialog f = new FormDialog(parent, "Customise My Dashboard", 620);
        f.section("Sections: position and visibility");
        for (String[] s : SECTIONS) {
            f.combo("p" + s[0], s[1], places, order.indexOf(s[0]) + 1);
        }
        for (String[] s : SECTIONS) {
            f.check("s" + s[0], "Show: " + s[1], !prefs.getHiddenWidgets().contains(s[0]));
        }
        f.section("Shortcuts (up to 6)");
        List<String[]> pages = new ArrayList<>();
        for (String[] p : FeatureFinder.PAGES) {
            if (!p[0].equals("dashboard") && PageAccess.mayOpen(navigator.getSystem(), p[0])) {
                pages.add(p);
                f.check("k" + p[0], p[1], prefs.getShortcuts().contains(p[0]));
            }
        }
        f.check("reset", "Restore the standard dashboard", false);
        f.onSave("Save", null, form -> {
            PreviewMode.requireWritable();
            if (form.isChecked("reset")) {
                prefs.setWidgets(new ArrayList<>(), new java.util.HashSet<>());
                prefs.setShortcuts(new ArrayList<>());
                return;
            }
            List<String> keys = new ArrayList<>(order);
            // the same position twice is fine: the old order decides
            keys.sort(java.util.Comparator.comparingInt(k -> form.<Integer>getChoice("p" + k)));
            java.util.Set<String> hidden = new java.util.HashSet<>();
            for (String[] s : SECTIONS) {
                if (!form.isChecked("s" + s[0])) {
                    hidden.add(s[0]);
                }
            }
            if (hidden.size() == SECTIONS.length) {
                throw new IllegalArgumentException("Show at least one section.");
            }
            List<String> chosen = new ArrayList<>();
            for (String[] p : pages) {
                if (form.isChecked("k" + p[0])) {
                    chosen.add(p[0]);
                }
            }
            if (chosen.size() > 6) {
                throw new IllegalArgumentException("Choose at most 6 shortcuts.");
            }
            prefs.setWidgets(keys, hidden);
            prefs.setShortcuts(chosen);
        });
        if (f.open()) {
            navigator.dataChanged();
        }
    }

    private void roleSections(UserAccount user) {
        RoleDashboards roles = new RoleDashboards(this);
        switch (user == null ? HrTypes.Role.HR_MANAGER : user.getRole()) {
            case ADMIN:
                roles.administrator();
                break;
            case HR_OFFICER:
                roles.hrOfficer();
                break;
            case PAYROLL_OFFICER:
                roles.payrollOfficer();
                break;
            case DEPARTMENT_MANAGER:
                roles.departmentManager();
                break;
            case INVESTIGATION_OFFICER:
                roles.investigationOfficer();
                break;
            case COMPLIANCE_OFFICER:
                roles.complianceOfficer();
                break;
            case AUDITOR:
                roles.auditor();
                break;
            case EMPLOYEE:
                buildSelfService();
                break;
            case HR_MANAGER:
            default:
                buildHr();
                break;
        }
    }

    private void buildHr() {
        DashboardStats st = new DashboardStats(getSystem());
        setTitle("HR Management  •  " + HrDates.format(HrDates.today()));
        if (can(UserAccount.Permission.MANAGE_LEAVE)) {
            JButton leave = actionButton("Leave Request", SidebarIcon.PLUS, UITheme.ButtonStyle.SECONDARY);
            leave.addActionListener(e -> getNavigator().navigate(AlertCenter.PAGE_LEAVE));
            addAction(leave);
        }
        if (can(UserAccount.Permission.EDIT_EMPLOYEES)) {
            JButton add = actionButton("Employees", SidebarIcon.EMPLOYEES, UITheme.ButtonStyle.PRIMARY);
            add.addActionListener(e -> getNavigator().showEmployeeList());
            addAction(add);
        }

        add(keyFigures(st));
        add(workforceCharts(st));
        JPanel lists = new JPanel(new GridLayout(1, 3, 16, 0));
        lists.setOpaque(false);
        lists.add(attentionCard());
        lists.add(upcomingCard(st));
        lists.add(activityCard(st));
        add(lists);
    }

    /**
     * Name: keyFigures
     * Purpose: Builds the eight figures about the workforce and its pay,
     * used by the HR and the administrator dashboards.
     *
     * @param st the figures
     * @return two rows of cards
     */
    JPanel keyFigures(DashboardStats st) {
        HrSystem system = getSystem();
        JPanel kpis = new JPanel(new GridLayout(2, 4, 16, 16));
        kpis.setOpaque(false);
        int head = st.getHeadcount();
        StatCard total = new StatCard("Active Employees", SidebarIcon.EMPLOYEES, UITheme.PRIMARY,
                () -> getNavigator().showEmployeeList());
        int[] gender = st.getGenderCounts();
        total.setValue(String.valueOf(head), st.getInactiveCount() + " inactive  •  " + gender[0]
                + " M / " + gender[1] + " F", null);
        kpis.add(total);
        StatCard onLeave = new StatCard("On Leave Today", SidebarIcon.STAR, new Color(124, 58, 237),
                () -> getNavigator().navigate(AlertCenter.PAGE_LEAVE));
        onLeave.setValue(String.valueOf(st.getOnLeaveToday().size()), "Approved leave covering today", null);
        kpis.add(onLeave);
        StatCard approvals = new StatCard("Pending Approvals", SidebarIcon.CHECK, new Color(217, 119, 6),
                () -> getNavigator().navigate(AlertCenter.PAGE_LEAVE));
        int pending = st.getPendingApprovals();
        approvals.setValue(String.valueOf(pending), pending == 0 ? "All caught up" : "Leave requests waiting",
                pending == 0 ? UITheme.SUCCESS : UITheme.WARNING);
        kpis.add(approvals);
        StatCard expiring = new StatCard("Expiry Alerts", SidebarIcon.FILE, UITheme.DANGER,
                () -> getNavigator().navigate(AlertCenter.PAGE_DOCUMENTS));
        int docs = st.countExpiring("Documents");
        int contracts = st.countExpiring("Contracts");
        int probation = st.countExpiring("Probation");
        expiring.setValue(String.valueOf(docs + contracts), docs + " documents  •  " + contracts + " contracts", null);
        expiring.setToolTipText(docs + " documents, " + contracts + " contracts and " + probation
                + " probation periods end soon - click to open");
        kpis.add(expiring);
        StatCard payroll = new StatCard("Monthly Payroll", SidebarIcon.PAYROLL, UITheme.SUCCESS,
                can(UserAccount.Permission.VIEW_SALARY) ? () -> getNavigator().navigate(AlertCenter.PAGE_PAYROLL) : null);
        if (can(UserAccount.Permission.VIEW_SALARY)) {
            double[] pay = st.getMonthlyPayroll();
            payroll.setValue("BD " + String.format("%,.0f", pay[0]), pay[1] > 0
                    ? "Net pay, " + YearMonth.from(HrDates.today()) + " run" : "Estimated gross (not yet run)", null);
        } else {
            payroll.setValue("Restricted", "Salary data is confidential", null);
        }
        kpis.add(payroll);
        StatCard attendance = new StatCard("Attendance Today", SidebarIcon.LIST, new Color(8, 145, 178),
                () -> getNavigator().navigate(AlertCenter.PAGE_ATTENDANCE));
        int[] att = st.getAttendanceToday();
        attendance.setValue(att[0] + " present", att[1] + " absent  •  " + att[3] + " not recorded", null);
        attendance.setToolTipText(att[2] + " late today, " + st.getMonthAttendanceRate()
                + "% attendance this month - click to open");
        kpis.add(attendance);
        StatCard bh = new StatCard("Bahrainisation", SidebarIcon.PIN, new Color(206, 17, 38),
                () -> getNavigator().showEmployeeList());
        double rate = st.getBahrainisationRate();
        double target = st.getBahrainisationTarget();
        bh.setValue(rate + "%", "Target " + LegalRule.format(target) + "% (check with LMRA)",
                rate >= target ? UITheme.SUCCESS : UITheme.DANGER);
        bh.setToolTipText("The target can be changed in Policies - verify it with LMRA");
        kpis.add(bh);
        StatCard cases = new StatCard("Open Cases", SidebarIcon.ALERT, new Color(71, 85, 105),
                () -> getNavigator().navigate(AlertCenter.PAGE_DISCIPLINE));
        int complaints = 0;
        for (Complaint c : new ComplaintManager(system).getVisible()) {
            complaints += c.getStatus().isOpen() ? 1 : 0;
        }
        cases.setValue(String.valueOf(st.getOpenDisciplinaryCount() + complaints), complaints + " complaint(s)  •  "
                + st.getOpenOffboardingCount() + " separation(s)", null);
        kpis.add(cases);
        return kpis;
    }

    /**
     * Name: workforceCharts
     * Purpose: Builds the charts of departments, nationality and net
     * payroll (or employment status without the salary permission).
     *
     * @param st the figures
     * @return a row of three charts
     */
    JPanel workforceCharts(DashboardStats st) {
        JPanel charts = new JPanel(new GridLayout(1, 3, 16, 0));
        charts.setOpaque(false);
        Charts.BarChart depts = new Charts.BarChart(150);
        List<Charts.Item> deptItems = new ArrayList<>();
        final List<Department> deptOrder = new ArrayList<>();
        for (Map.Entry<Department, Integer> e : st.getDepartmentCounts().entrySet()) {
            deptOrder.add(e.getKey());
            deptItems.add(new Charts.Item(e.getKey().getName(), e.getValue(),
                    Badges.color(e.getKey().getColorHex()), e.getKey().getName() + ": " + e.getValue()
                    + " employees (click to open)"));
        }
        depts.setItems(deptItems);
        depts.onClick(i -> getNavigator().showDepartmentDetails(deptOrder.get(i)));
        charts.add(card("Headcount by Department", depts));
        Charts.DonutChart nat = new Charts.DonutChart();
        List<Charts.Item> natItems = new ArrayList<>();
        Color[] natColors = {new Color(206, 17, 38), new Color(13, 148, 136), new Color(100, 116, 139)};
        int k = 0;
        for (Map.Entry<HrTypes.Nationality, Integer> e : st.getNationalityCounts().entrySet()) {
            natItems.add(new Charts.Item(e.getKey().getLabel(), e.getValue(), natColors[k++ % 3],
                    e.getKey().getLabel() + ": " + e.getValue()));
        }
        nat.setItems(natItems);
        nat.setCentre(st.getBahrainisationRate() + "%", "Bahraini");
        nat.onClick(i -> getNavigator().showEmployeeList());
        charts.add(card("Workforce Nationality", nat));
        if (can(UserAccount.Permission.VIEW_SALARY)) {
            charts.add(trendCard(st));
        } else {
            Charts.DonutChart status = new Charts.DonutChart();
            List<Charts.Item> items = new ArrayList<>();
            for (Map.Entry<HrTypes.EmploymentStatus, Integer> e : st.getStatusCounts().entrySet()) {
                items.add(new Charts.Item(e.getKey().getLabel(), e.getValue(), Badges.tone(e.getKey())[1],
                        e.getKey().getLabel() + ": " + e.getValue()));
            }
            status.setItems(items);
            status.setCentre(String.valueOf(st.getHeadcount()), "employed");
            charts.add(card("Employment Status", status));
        }
        return charts;
    }

    /** The most urgent alerts with a link to all of them. */
    CardPanel attentionCard() {
        JPanel alerts = vlist();
        List<AlertCenter.Alert> all = new AlertCenter(getSystem()).getAlerts();
        for (int i = 0; i < Math.min(7, all.size()); i++) {
            AlertCenter.Alert a = all.get(i);
            alerts.add(listRow(Badges.severity(a.getSeverity()), a.getTitle(), a.getDetail(),
                    () -> openAlert(a)));
        }
        if (all.isEmpty()) {
            alerts.add(UITheme.label("No alerts - everything is up to date.", Font.PLAIN, 13, UITheme.TEXT_MUTED));
        }
        JButton more = UITheme.button("View all " + all.size() + " notifications", UITheme.ButtonStyle.LINK);
        more.addActionListener(e -> getNavigator().navigate("notifications"));
        alerts.add(more);
        return card("Needs Attention", alerts);
    }

    /** Public holidays and work anniversaries that are coming. */
    CardPanel upcomingCard(DashboardStats st) {
        JPanel upcoming = vlist();
        for (PublicHoliday h : st.getUpcomingHolidays(4)) {
            upcoming.add(listRow(Badges.of(h.isConfirmed() ? "Holiday" : "Expected", h.isConfirmed()
                    ? Badges.RED : Badges.AMBER), h.getName(), HrDates.format(h.getDate()) + " ("
                    + HrDates.daysUntil(h.getDate()) + " days)" + (h.isConfirmed() ? "" : " - date to be confirmed"),
                    () -> getNavigator().navigate(AlertCenter.PAGE_POLICIES)));
        }
        List<Object[]> anniversaries = st.getAnniversaries(30);
        for (int i = 0; i < Math.min(4, anniversaries.size()); i++) {
            Object[] a = anniversaries.get(i);
            Employee e = (Employee) a[0];
            upcoming.add(listRow(Badges.of(a[1] + " yr", Badges.TEAL), e.getFullName(),
                    "Work anniversary on " + HrDates.format((java.time.LocalDate) a[2]),
                    () -> getNavigator().showEmployeeDetails(e)));
        }
        return card("Upcoming", upcoming);
    }

    /** The latest entries of the audit log. */
    CardPanel activityCard(DashboardStats st) {
        JPanel activity = vlist();
        if (can(UserAccount.Permission.VIEW_AUDIT)) {
            for (AuditEntry entry : st.getRecentActivity(7)) {
                activity.add(listRow(Badges.of(entry.getAction(), actionTone(entry.getAction())),
                        entry.getRecord() + " - " + entry.getDetails(), entry.getUser() + "  •  "
                        + HrDates.format(entry.getTime()), () -> getNavigator().navigate("audit")));
            }
        } else {
            activity.add(UITheme.label("Activity log is available to administrators.", Font.PLAIN, 13,
                    UITheme.TEXT_MUTED));
        }
        return card("Recent Activity", activity);
    }

    /**
     * Name: nationalitiesCard
     * Purpose: Builds the chart of foreign staff by nationality. Bahraini
     * staff are in the nationality donut; their long bar would hide the rest.
     *
     * @param st the figures
     * @return the card
     */
    CardPanel nationalitiesCard(DashboardStats st) {
        Charts.BarChart chart = new Charts.BarChart(150);
        List<Charts.Item> items = new ArrayList<>();
        for (Map.Entry<String, Integer> e : st.getForeignNationalities(10).entrySet()) {
            items.add(new Charts.Item(e.getKey(), e.getValue(), new Color(13, 148, 136),
                    e.getKey() + ": " + e.getValue() + " employees"));
        }
        chart.setItems(items);
        chart.onClick(i -> getNavigator().showEmployeeList());
        return card("Staff From Other Countries", chart);
    }

    /**
     * Name: departmentPayCard
     * Purpose: Builds the chart of monthly gross pay by department.
     *
     * @param st the figures
     * @return the card
     */
    CardPanel departmentPayCard(DashboardStats st) {
        if (!can(UserAccount.Permission.VIEW_SALARY)) {
            return card("Monthly Gross Pay by Department", UITheme.label("Salary data is confidential.",
                    Font.PLAIN, 13, UITheme.TEXT_MUTED));
        }
        Charts.BarChart chart = new Charts.BarChart(150);
        chart.setMoney(true);
        List<Charts.Item> items = new ArrayList<>();
        List<Department> order = new ArrayList<>();
        for (Map.Entry<Department, Double> e : st.getPayrollByDepartment().entrySet()) {
            order.add(e.getKey());
            items.add(new Charts.Item(e.getKey().getName(), e.getValue(), Badges.color(e.getKey().getColorHex()),
                    e.getKey().getName() + ": BD " + String.format("%,.3f", e.getValue())
                    + " a month before deductions (click to open)"));
        }
        chart.setItems(items);
        chart.onClick(i -> getNavigator().showDepartmentDetails(order.get(i)));
        return card("Monthly Gross Pay by Department", chart);
    }

    /**
     * Name: addHeading
     * Purpose: Adds a heading above a group of cards.
     *
     * @param text the heading
     */
    void addHeading(String text) {
        JLabel heading = UITheme.label(text, Font.BOLD, 18, UITheme.TEXT);
        heading.setBorder(BorderFactory.createEmptyBorder(body.getComponentCount() == 0 ? 0 : 10, 2, 0, 0));
        heading.setAlignmentX(LEFT_ALIGNMENT);
        body.add(heading);
        body.add(Box.createVerticalStrut(12));
    }

    /**
     * Name: trendCard
     * Purpose: Builds the chart of net payroll in the last six months.
     *
     * @param st the figures
     * @return the card
     */
    CardPanel trendCard(DashboardStats st) {
        Charts.ColumnChart trend = new Charts.ColumnChart();
        List<Charts.Item> t = new ArrayList<>();
        // real runs where they exist, otherwise an estimate
        List<YearMonth> months = new ArrayList<>();
        List<Double> values = new ArrayList<>();
        List<Boolean> estimated = new ArrayList<>();
        for (Map.Entry<YearMonth, Double> e : st.getPayrollTrend(6).entrySet()) {
            boolean est = e.getValue() <= 0;
            months.add(e.getKey());
            values.add(est ? st.getEstimatedNet(e.getKey()) : e.getValue());
            estimated.add(est);
        }
        for (int i = 0; i < months.size(); i++) {
            double v = values.get(i);
            double prev = i == 0 ? 0 : values.get(i - 1);
            double diff = prev <= 0 ? 0 : (v - prev) / prev * 100;
            Color base = i == 0 ? UITheme.PRIMARY : diff > 0.5 ? new Color(22, 163, 74)
                    : diff < -0.5 ? new Color(220, 38, 38) : new Color(217, 119, 6);
            String change = i == 0 ? "first month shown" : diff > 0.5 ? "up "
                    + String.format("%.1f", diff) + "% on last month" : diff < -0.5 ? "down "
                    + String.format("%.1f", -diff) + "% on last month" : "about the same as last month";
            Color color = estimated.get(i) ? blend(base, 0.45) : base;
            t.add(new Charts.Item(months.get(i).getMonth().toString().substring(0, 3), v, color,
                    months.get(i) + ": " + (estimated.get(i) ? "about BD " + String.format("%,.0f", v)
                    + " net (estimate - no payroll run yet)" : "BD " + String.format("%,.3f", v)
                    + " net (payroll run)") + " - " + change));
        }
        trend.setItems(t);
        trend.setZoom(true);
        trend.onClick(i -> getNavigator().navigate(AlertCenter.PAGE_PAYROLL));
        JPanel trendBody = new JPanel(new BorderLayout(0, 6));
        trendBody.setOpaque(false);
        trendBody.add(trend, BorderLayout.CENTER);
        JLabel legend = new JLabel("<html><span style='color:#16A34A'>\u25A0</span> Up&nbsp;&nbsp;"
                + "<span style='color:#D97706'>\u25A0</span> Same&nbsp;&nbsp;"
                + "<span style='color:#DC2626'>\u25A0</span> Down&nbsp;&nbsp;"
                + "<span style='color:#9CA3AF'>(vs last month; light = estimate)</span></html>");
        legend.setFont(UITheme.font(Font.PLAIN, 11));
        legend.setForeground(UITheme.TEXT_MUTED);
        trendBody.add(legend, BorderLayout.SOUTH);
        return card("Net Payroll - Last 6 Months", trendBody);
    }

    /**
     * Name: open
     * Purpose: Opens another page.
     *
     * @param key page key
     */
    void open(String key) {
        getNavigator().navigate(key);
    }

    private void buildSelfService() {
        HrSystem system = getSystem();
        Employee me = system.findEmployee(system.getCurrentUser().getEmployeeId());
        if (me == null) {
            add(card(null, UITheme.label("Your account is not linked to an employee record.", Font.PLAIN, 14,
                    UITheme.TEXT)));
            return;
        }
        setTitle("Welcome, " + me.getFirstName());
        JButton leave = actionButton("Request Leave", SidebarIcon.PLUS, UITheme.ButtonStyle.PRIMARY);
        leave.addActionListener(e -> getNavigator().navigate(AlertCenter.PAGE_LEAVE));
        addAction(leave);
        LeaveManager lm = new LeaveManager(system);
        JPanel kpis = new JPanel(new GridLayout(2, 4, 16, 16));
        kpis.setOpaque(false);
        LeaveManager.LeaveBalance b = lm.getAnnualBalance(me, HrDates.today());
        StatCard bal = new StatCard("Annual Leave Balance", SidebarIcon.STAR, new Color(124, 58, 237),
                () -> getNavigator().navigate(AlertCenter.PAGE_LEAVE));
        bal.setValue(LegalRule.format(b.getRemaining()) + " days", LegalRule.format(b.getPending()) + " days pending", null);
        kpis.add(bal);
        int myPending = 0;
        for (LeaveRequest r : lm.requestsOf(me.getEmployeeId())) {
            if (r.getStatus() == HrTypes.ApprovalStatus.PENDING) {
                myPending++;
            }
        }
        StatCard req = new StatCard("My Pending Requests", SidebarIcon.CHECK, new Color(217, 119, 6),
                () -> getNavigator().navigate(AlertCenter.PAGE_LEAVE));
        req.setValue(String.valueOf(myPending), "Awaiting approval", null);
        kpis.add(req);
        StatCard profile = new StatCard("My Profile", SidebarIcon.USER_CIRCLE, UITheme.PRIMARY,
                () -> getNavigator().showEmployeeDetails(me));
        profile.setValue(me.getProfile().getCompleteness() + "%", "Profile completeness", null);
        kpis.add(profile);
        StatCard pay = new StatCard("My Payslips", SidebarIcon.PAYROLL, UITheme.SUCCESS,
                () -> getNavigator().navigate(AlertCenter.PAGE_PAYROLL));
        int slips = 0;
        for (PayrollRun r : system.getPayrollRuns()) {
            slips += r.getStatus() != HrTypes.PayrollStatus.DRAFT && r.findPayslip(me.getEmployeeId()) != null ? 1 : 0;
        }
        pay.setValue(String.valueOf(slips), "Approved payslips", null);
        kpis.add(pay);
        AttendanceManager.MonthSummary att = new AttendanceManager(system).summarise(me.getEmployeeId(),
                YearMonth.from(HrDates.today()));
        StatCard present = new StatCard("My Attendance This Month", SidebarIcon.CLOCK, new Color(15, 118, 110), null);
        present.setValue(att.getPresent() + " days", att.getAbsent() + " absent  •  " + att.getLateDays() + " late", null);
        kpis.add(present);
        int waiting = 0;
        int letterCount = 0;
        for (IssuedLetter.Request r : new LetterManager(system).getVisibleRequests()) {
            waiting += r.getStatus() == IssuedLetter.RequestStatus.PENDING ? 1 : 0;
        }
        letterCount = new LetterManager(system).getVisibleLetters().size();
        StatCard letters = new StatCard("My Letters", SidebarIcon.ENVELOPE, new Color(109, 40, 217), () -> open("letters"));
        letters.setValue(String.valueOf(letterCount), waiting + " request(s) waiting", null);
        kpis.add(letters);
        int myCases = 0;
        for (Complaint c : new ComplaintManager(system).getVisible()) {
            myCases += c.getStatus().isOpen() ? 1 : 0;
        }
        StatCard complaints = new StatCard("My Complaints", SidebarIcon.CHAT, new Color(71, 85, 105),
                () -> open("complaints"));
        complaints.setValue(String.valueOf(myCases), "open and confidential", null);
        kpis.add(complaints);
        Department dept = system.getDepartmentOf(me);
        StatCard job = new StatCard("My Department", SidebarIcon.DEPARTMENTS, UITheme.PRIMARY, null);
        job.setValue(dept == null ? "-" : dept.getFormattedId(), dept == null ? "Not assigned yet" : dept.getName(), null);
        kpis.add(job);
        addCards(kpis);
        JPanel mine = vlist();
        for (LeaveRequest r : lm.requestsOf(me.getEmployeeId())) {
            if (mine.getComponentCount() < 6) {
                mine.add(listRow(Badges.approval(r.getStatus()), r.getType().getLabel(), HrDates.format(r.getStartDate())
                        + " - " + HrDates.format(r.getEndDate()), () -> open("leave")));
            }
        }
        if (mine.getComponentCount() == 0) {
            mine.add(UITheme.label("You have not requested leave yet.", Font.PLAIN, 13, UITheme.TEXT_MUTED));
        }
        JPanel docs = vlist();
        for (HrRecords.EmployeeDocument d : me.getProfile().getDocuments()) {
            docs.add(listRow(Badges.expiry(d.daysToExpiry()), d.getType().getLabel(),
                    "Expires " + HrDates.format(d.getExpiryDate()), () -> getNavigator().showEmployeeDetails(me)));
        }
        JPanel hol = vlist();
        for (PublicHoliday h : new DashboardStats(system).getUpcomingHolidays(5)) {
            hol.add(listRow(Badges.of("Holiday", Badges.RED), h.getName(), HrDates.format(h.getDate()), null));
        }
        if (docs.getComponentCount() == 0) {
            docs.add(UITheme.label("No documents are recorded.", Font.PLAIN, 13, UITheme.TEXT_MUTED));
        }
        JPanel row = new JPanel(new GridLayout(1, 3, 16, 0));
        row.setOpaque(false);
        row.add(card("My Leave Requests", mine));
        row.add(card("My Documents", docs));
        row.add(card("Upcoming Public Holidays", hol));
        add(row);
    }

    /** Adds a row of cards that keeps its height when there is spare room. */
    void addCards(JComponent c) {
        add(c);
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, c.getPreferredSize().height));
    }

    void add(JComponent c) {
        c.setAlignmentX(LEFT_ALIGNMENT);
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, c.getPreferredSize().height + 400));
        body.add(c);
        body.add(Box.createVerticalStrut(16));
    }

    void openAlert(AlertCenter.Alert a) {
        if (a.getEmployeeId() > 0 && (a.getPage().equals(AlertCenter.PAGE_EMPLOYEES))) {
            Employee e = getSystem().findEmployee(a.getEmployeeId());
            if (e != null) {
                getNavigator().showEmployeeDetails(e);
                return;
            }
        }
        getNavigator().navigate(a.getPage());
    }

    static Color[] actionTone(String action) {
        switch (action) {
            case "CREATE":
            case "APPROVE":
            case "LOGIN":
                return Badges.GREEN;
            case "DELETE":
            case "REJECT":
            case "DENIED":
            case "LOGIN_FAILED":
                return Badges.RED;
            case "EXPORT":
                return Badges.PURPLE;
            default:
                return Badges.BLUE;
        }
    }

    static JPanel vlist() {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        return p;
    }

    /**
     * Name: listRow
     * Purpose: Creates a clickable row with a badge, title and detail.
     *
     * @param badge the badge
     * @param title title
     * @param detail detail line
     * @param action click action (may be null)
     * @return the row
     */
    static JPanel listRow(StyledTable.Badge badge, String title, String detail, Runnable action) {
        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setOpaque(false);
        row.setAlignmentX(LEFT_ALIGNMENT);
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.BORDER),
                BorderFactory.createEmptyBorder(10, 4, 10, 6)));
        JPanel b = new JPanel(new BorderLayout());
        b.setOpaque(false);
        b.add(badge, BorderLayout.NORTH);
        b.setPreferredSize(new Dimension(Math.min(badge.getPreferredSize().width, 160), 26));
        row.add(b, BorderLayout.WEST);
        // two plain labels: long text ends with "..." and the tooltip has all of it
        JPanel text = new JPanel(new GridLayout(2, 1, 0, 1));
        text.setOpaque(false);
        text.add(UITheme.label(title, Font.BOLD, 12, UITheme.TEXT));
        text.add(UITheme.label(detail, Font.PLAIN, 12, UITheme.TEXT_MUTED));
        row.add(text, BorderLayout.CENTER);
        row.setToolTipText(title + " - " + detail);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));
        if (action != null) {
            row.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            JLabel open = UITheme.label("\u203A", Font.BOLD, 20, UITheme.TEXT_MUTED);
            row.add(open, BorderLayout.EAST);
            EasyClick.highlight(row);
            EasyClick.on(row, e -> {
                action.run();
            });
        }
        return row;
    }

    /**
     * Name: blend
     * Purpose: Mixes a colour with white (used for estimated months).
     *
     * @param c the colour
     * @param amount share of white, 0 to 1
     * @return the lighter colour
     */
    private static Color blend(Color c, double amount) {
        return new Color((int) (c.getRed() + (255 - c.getRed()) * amount),
                (int) (c.getGreen() + (255 - c.getGreen()) * amount),
                (int) (c.getBlue() + (255 - c.getBlue()) * amount));
    }
}
