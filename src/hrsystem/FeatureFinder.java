package hrsystem;

import java.awt.Dimension;
import java.awt.Window;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import javax.swing.DefaultListModel;
import javax.swing.JList;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/**
 * Name: FeatureFinder
 * Purpose: Search window (Ctrl+K / Cmd+K) for pages, actions, people,
 * departments, documents, news and requests. Only things the signed-in
 * user is allowed to open are listed.
 *
 * @author Hussain Alaskari
 * @version 6.0
 */
public class FeatureFinder extends ModalDialog {

    private static final long serialVersionUID = 1L;

    /** Every page: key, name and search words. */
    static final String[][] PAGES = {
        {"dashboard", "Dashboard", "home overview charts"}, {"profile", "My Profile", "biography picture avatar cover"},
        {"notifications", "Notifications", "alerts expiry reminders"},
        {"calendar", "Calendar", "events meetings holidays birthdays"},
        {"news", "News & Events", "announcements policy notice"}, {"people", "People", "directory colleagues teams chart"},
        {"recognition", "Recognition", "employee of the month award badge thank"},
        {"feedback", "Feedback", "suggestion idea improvement"},
        {"myAttendance", "My Attendance", "late absent check in"},
        {"settings", "Settings", "theme colour dark light password privacy text size"},
        {"approvals", "Approvals", "decide requests waiting"}, {"joining", "New Employees", "checklist onboarding"},
        {"employees", "Employees", "staff directory record"}, {"departments", "Departments", "units teams"},
        {"staff", "Staff List", "department list"}, {"documents", "Documents", "contracts cpr passport visa expiry"},
        {"letters", "Letters", "salary certificate employment experience noc no objection bank transfer letter"},
        {"fleet", "Fleet", "car vehicle motorbike fuel card plate"}, {"leave", "Leave", "vacation annual sick holiday"},
        {"attendance", "Attendance", "absence late check in"}, {"payroll", "Payroll", "salary payslip wps gosi sio"},
        {"payrollReport", "Payroll Report", "pay monthly fortnightly two weeks payroll.txt"}, {"discipline", "Discipline", "warning penalty grievance"},
        {"complaints", "Complaints", "complaint harassment bullying investigation grievance"},
        {"offboarding", "Offboarding", "resignation termination end of service gratuity"},
        {"policies", "Policies", "labour law rules handbook"},
        {"legal", "Legal Records", "injury accident contract privacy breach medical safety equal pay non-compete breastfeeding"},
        {"users", "Users & Access", "accounts roles permissions password reset"},
        {"audit", "Audit Log", "history who changed"}, {"findings", "Audit Findings", "auditor report"},
        {"company", "Company Settings", "letterhead stamp signature logo security"},
        {"backup", "Backup", "restore recovery zip"}};

    /** Results shown at once. */
    private static final int MAX_RESULTS = 60;

    private final transient Map<String, Runnable> features;
    private final DefaultListModel<String> model = new DefaultListModel<>();
    private final JList<String> list = new JList<>(model);
    private transient Runnable chosen;

    /**
     * Name: FeatureFinder Constructor
     *
     * @param owner the window
     * @param features label (with hidden keywords after " | ") to action
     */
    public FeatureFinder(Window owner, Map<String, Runnable> features) {
        super(owner, "Search", 600);
        this.features = new LinkedHashMap<>(features);
        JTextField search = new JTextField();
        UITheme.styleTextField(search, "Search people, pages, documents, news and requests...",
                SidebarIcon.of(SidebarIcon.SEARCH, UITheme.TEXT_MUTED, 18));
        search.setPreferredSize(new Dimension(500, 46));
        addRow(search, 0, 0);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setFont(UITheme.font(java.awt.Font.PLAIN, 14));
        list.setFixedCellHeight(34);
        list.setSelectionBackground(UITheme.PRIMARY_SOFT);
        list.setSelectionForeground(UITheme.TEXT);
        JScrollPane scroll = new JScrollPane(list);
        UITheme.styleScrollPane(scroll, UITheme.SURFACE);
        scroll.setPreferredSize(new Dimension(500, 300));
        addRow(scroll, 1, 12);
        filter("");
        search.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                filter(search.getText());
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                filter(search.getText());
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                filter(search.getText());
            }
        });
        search.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                int i = list.getSelectedIndex();
                if (e.getKeyCode() == KeyEvent.VK_DOWN && i < model.size() - 1) {
                    list.setSelectedIndex(i + 1);
                    list.ensureIndexIsVisible(i + 1);
                } else if (e.getKeyCode() == KeyEvent.VK_UP && i > 0) {
                    list.setSelectedIndex(i - 1);
                    list.ensureIndexIsVisible(i - 1);
                } else if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    pick();
                }
            }
        });
        EasyClick.on(list, e -> {
            int i = list.locationToIndex(e.getPoint());
            if (i >= 0 && list.getCellBounds(i, i).contains(e.getPoint())) {
                list.setSelectedIndex(i);
                pick();
            }
        });
    }

    private void filter(String text) {
        String[] words = text.toLowerCase(Locale.ROOT).trim().split("\\s+");
        model.clear();
        for (String key : features.keySet()) {
            String hay = key.toLowerCase(Locale.ROOT);
            boolean all = true;
            for (String w : words) {
                all &= hay.contains(w);
            }
            if (all && model.size() < MAX_RESULTS) {
                model.addElement(label(key));
            }
        }
        if (!model.isEmpty()) {
            list.setSelectedIndex(0);
        }
    }

    /**
     * Name: records
     * Purpose: Adds the people, departments, news, documents and requests
     * the signed-in user may see to the things that can be found.
     *
     * @param navigator page navigator
     * @param found list that is extended
     */
    static void records(PageNavigator navigator, Map<String, Runnable> found) {
        HrSystem s = navigator.getSystem();
        for (Workspace.Announcement a : new WorkspaceManager(s).getAnnouncements()) {
            found.put("News: " + a.title + " | " + a.type, () -> navigator.navigate("news"));
        }
        for (Department d : s.getDepartments()) {
            found.put("Department: " + d.getName() + " | team", () -> {
                if (PageAccess.mayOpen(s, "departments")) {
                    navigator.showDepartmentDetails(d);
                } else {
                    navigator.navigate("people");
                }
            });
        }
        UserAccount me = s.getCurrentUser();
        for (LeaveRequest r : s.getLeaveRequests()) {
            if (me != null && r.getEmployeeId() == me.getEmployeeId() || PageAccess.mayOpen(s, "leave")
                    && !PageAccess.isPersonal(s, "leave") && s.isInScope(r.getEmployeeId())) {
                Employee e = s.findEmployee(r.getEmployeeId());
                found.put("Request " + r.getFormattedId() + ": " + r.getType().getLabel() + ", "
                        + (e == null ? "" : e.getFullName()) + " | leave", () -> navigator.navigate("leave"));
            }
        }
        boolean records = s.can(UserAccount.Permission.MANAGE_RECORDS);
        for (Employee e : s.getEmployees()) {
            if (!e.getStatus().isEmployed()) {
                continue;
            }
            found.put("Person: " + e.getFullName() + " (" + e.getFormattedId() + ") | " + e.getProfile().getJobTitle(),
                    () -> navigator.openProfile(e));
            if (records && s.isInScope(e.getEmployeeId())) {
                for (HrRecords.EmployeeDocument d : e.getProfile().getDocuments()) {
                    found.put("Document: " + d.getType().getLabel() + ", " + e.getFullName() + " ("
                            + e.getFormattedId() + ") | " + d.getNumber(), () -> navigator.navigate("documents"));
                }
            }
        }
    }

    private static String label(String key) {
        int bar = key.indexOf(" | ");
        return bar < 0 ? key : key.substring(0, bar);
    }

    private void pick() {
        String value = list.getSelectedValue();
        if (value == null) {
            return;
        }
        for (Map.Entry<String, Runnable> e : features.entrySet()) {
            if (label(e.getKey()).equals(value)) {
                chosen = e.getValue();
                break;
            }
        }
        setConfirmed(true);
        dispose();
    }

    /**
     * Name: find
     * Purpose: Opens the finder and runs the chosen feature.
     *
     * @param owner the window
     * @param features the features
     */
    public static void find(Window owner, Map<String, Runnable> features) {
        FeatureFinder f = new FeatureFinder(owner, features);
        if (f.open() && f.chosen != null) {
            f.chosen.run();
        }
    }
}
