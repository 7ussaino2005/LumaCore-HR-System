package hrsystem;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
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
 * @version 3.0
 */
public class HomeDashboardPanel extends PagePanel {

    private static final long serialVersionUID = 1L;

    private final JPanel body = new JPanel();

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
        if (isSelfService()) {
            buildSelfService();
        } else {
            buildHr();
        }
        body.revalidate();
        body.repaint();
    }

    private void buildHr() {
        HrSystem system = getSystem();
        DashboardStats st = new DashboardStats(system);
        setTitle("Dashboard  •  " + HrDates.format(HrDates.today()));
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

        // Row 1 and 2: key figures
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
                pending == 0 ? UITheme.SUCCESS : new Color(180, 83, 9));
        kpis.add(approvals);
        StatCard expiring = new StatCard("Expiry Alerts", SidebarIcon.FILE, UITheme.DANGER,
                () -> getNavigator().navigate(AlertCenter.PAGE_DOCUMENTS));
        int docs = st.countExpiring("Documents");
        int contracts = st.countExpiring("Contracts");
        int probation = st.countExpiring("Probation");
        expiring.setValue(String.valueOf(docs + contracts), docs + " documents  •  " + contracts
                + " contracts  •  " + probation + " probation", null);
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
        attendance.setValue(att[0] + " present", att[1] + " absent  •  " + att[2] + " late  •  "
                + att[3] + " not recorded  •  month " + st.getMonthAttendanceRate() + "%", null);
        kpis.add(attendance);
        StatCard bh = new StatCard("Bahrainisation", SidebarIcon.PIN, new Color(206, 17, 38),
                () -> getNavigator().navigate("reports"));
        double rate = st.getBahrainisationRate();
        double target = st.getBahrainisationTarget();
        bh.setValue(rate + "%", "Target " + LegalRule.format(target) + "% (configurable - verify with LMRA)",
                rate >= target ? UITheme.SUCCESS : UITheme.DANGER);
        kpis.add(bh);
        StatCard cases = new StatCard("Open Cases", SidebarIcon.ALERT, new Color(71, 85, 105),
                () -> getNavigator().navigate(AlertCenter.PAGE_DISCIPLINE));
        cases.setValue(String.valueOf(st.getOpenDisciplinaryCount()), st.getOpenOffboardingCount()
                + " separation(s) in progress", null);
        kpis.add(cases);
        add(kpis);

        // Row 3: charts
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
        nat.setCentre(rate + "%", "Bahraini");
        nat.onClick(i -> getNavigator().navigate("reports"));
        charts.add(card("Workforce Nationality", nat));
        if (can(UserAccount.Permission.VIEW_SALARY)) {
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
            charts.add(card("Net Payroll - Last 6 Months", trendBody));
        } else {
            Charts.DonutChart status = new Charts.DonutChart();
            List<Charts.Item> items = new ArrayList<>();
            for (Map.Entry<HrTypes.EmploymentStatus, Integer> e : st.getStatusCounts().entrySet()) {
                items.add(new Charts.Item(e.getKey().getLabel(), e.getValue(), Badges.tone(e.getKey())[1],
                        e.getKey().getLabel() + ": " + e.getValue()));
            }
            status.setItems(items);
            status.setCentre(String.valueOf(head), "employed");
            charts.add(card("Employment Status", status));
        }
        add(charts);

        // Row 4: alerts, upcoming, activity
        JPanel lists = new JPanel(new GridLayout(1, 3, 16, 0));
        lists.setOpaque(false);
        JPanel alerts = vlist();
        List<AlertCenter.Alert> all = new AlertCenter(system).getAlerts();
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
        lists.add(card("Needs Attention", alerts));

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
        lists.add(card("Upcoming", upcoming));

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
        lists.add(card("Recent Activity", activity));
        add(lists);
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
        JPanel kpis = new JPanel(new GridLayout(1, 4, 16, 16));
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
        pay.setValue(String.valueOf(new PayrollManager(system).getRuns().size()), "Monthly payslips", null);
        kpis.add(pay);
        add(kpis);
        JPanel docs = vlist();
        for (HrRecords.EmployeeDocument d : me.getProfile().getDocuments()) {
            docs.add(listRow(Badges.expiry(d.daysToExpiry()), d.getType().getLabel(),
                    "Expires " + HrDates.format(d.getExpiryDate()), () -> getNavigator().showEmployeeDetails(me)));
        }
        JPanel hol = vlist();
        for (PublicHoliday h : new DashboardStats(system).getUpcomingHolidays(5)) {
            hol.add(listRow(Badges.of("Holiday", Badges.RED), h.getName(), HrDates.format(h.getDate()), null));
        }
        JPanel row = new JPanel(new GridLayout(1, 2, 16, 0));
        row.setOpaque(false);
        row.add(card("My Documents", docs));
        row.add(card("Upcoming Public Holidays", hol));
        add(row);
    }

    private void add(JComponent c) {
        c.setAlignmentX(LEFT_ALIGNMENT);
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, c.getPreferredSize().height + 400));
        body.add(c);
        body.add(Box.createVerticalStrut(16));
    }

    private void openAlert(AlertCenter.Alert a) {
        if (a.getEmployeeId() > 0 && (a.getPage().equals(AlertCenter.PAGE_EMPLOYEES))) {
            Employee e = getSystem().findEmployee(a.getEmployeeId());
            if (e != null) {
                getNavigator().showEmployeeDetails(e);
                return;
            }
        }
        getNavigator().navigate(a.getPage());
    }

    private static Color[] actionTone(String action) {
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
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(243, 244, 246)),
                BorderFactory.createEmptyBorder(7, 0, 7, 0)));
        JPanel b = new JPanel(new BorderLayout());
        b.setOpaque(false);
        b.add(badge, BorderLayout.NORTH);
        b.setPreferredSize(new Dimension(Math.min(badge.getPreferredSize().width, 110), 26));
        row.add(b, BorderLayout.WEST);
        JLabel text = new JLabel("<html><b>" + ModalDialog.escape(title) + "</b><br><span style='color:#6B7280'>"
                + ModalDialog.escape(detail) + "</span></html>");
        text.setFont(UITheme.font(Font.PLAIN, 12));
        text.setForeground(UITheme.TEXT);
        row.add(text, BorderLayout.CENTER);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        if (action != null) {
            row.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            row.setToolTipText(title + " - " + detail);
            row.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    action.run();
                }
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
