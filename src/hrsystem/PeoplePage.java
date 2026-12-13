package hrsystem;

import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/**
 * Name: PeoplePage
 * Purpose: GUI class - a staff directory with profile cards, and the
 * organisation of every department. It shows only names, job titles and
 * departments; everything else is decided by the owner of the profile.
 *
 * @author Hussain Alaskari
 * @version 6.0
 */
public class PeoplePage extends PagePanel {

    private static final long serialVersionUID = 1L;

    private static final int PAGE_SIZE = 24;

    private final JTextField search = new JTextField();
    private final JComboBox<Object> department = new JComboBox<>();
    private final JPanel cards = new JPanel(new GridLayout(0, 4, 14, 14));
    private final JPanel chart = HomeDashboardPanel.vlist();
    private final JButton more = UITheme.button("Show more", UITheme.ButtonStyle.SECONDARY);
    private final JLabel count = UITheme.label("", Font.PLAIN, 13, UITheme.TEXT_MUTED);
    private int shown = PAGE_SIZE;
    private boolean filling;

    /**
     * Name: PeoplePage Constructor
     * Purpose: Builds the page.
     *
     * @param navigator page navigator
     */
    public PeoplePage(PageNavigator navigator) {
        super(navigator, "People & Teams");
        UITheme.styleTextField(search, "Search by name or job title...",
                SidebarIcon.of(SidebarIcon.SEARCH, UITheme.TEXT_MUTED, 18));
        search.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                restart();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                restart();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                restart();
            }
        });
        UITheme.styleComboBox(department, "All Departments");
        department.setPreferredSize(new Dimension(230, 44));
        department.addActionListener(e -> {
            if (!filling) {
                restart();
            }
        });
        JPanel bar = new JPanel(new BorderLayout(12, 0));
        bar.setOpaque(false);
        bar.setBorder(BorderFactory.createEmptyBorder(8, 0, 12, 0));
        bar.add(search, BorderLayout.CENTER);
        bar.add(department, BorderLayout.EAST);
        cards.setOpaque(false);
        JPanel holder = new JPanel(new BorderLayout(0, 12));
        holder.setOpaque(false);
        holder.add(cards, BorderLayout.NORTH);
        JPanel foot = new JPanel();
        foot.setOpaque(false);
        foot.add(count);
        foot.add(more);
        more.addActionListener(e -> {
            shown += PAGE_SIZE;
            fillCards();
        });
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(foot, BorderLayout.NORTH);
        holder.add(top, BorderLayout.CENTER);
        JPanel directory = new JPanel(new BorderLayout());
        directory.setOpaque(false);
        directory.add(bar, BorderLayout.NORTH);
        directory.add(scrollable(holder), BorderLayout.CENTER);
        FlatTabs tabs = new FlatTabs();
        tabs.addTab("Directory", directory);
        tabs.addTab("Organisation Chart", scrollable(chart));
        getContent().add(tabs, BorderLayout.CENTER);
    }

    @Override
    boolean focusSearch() {
        return search.requestFocusInWindow();
    }

    private void restart() {
        shown = PAGE_SIZE;
        fillCards();
    }

    @Override
    public void refresh() {
        filling = true;
        Object old = department.getSelectedItem();
        department.removeAllItems();
        department.addItem("All Departments");
        for (Department d : getSystem().getDepartments()) {
            department.addItem(d);
        }
        department.setSelectedItem(old == null ? "All Departments" : old);
        filling = false;
        fillCards();
        fillChart();
    }

    private void fillCards() {
        String text = search.getText().toLowerCase(Locale.ROOT).trim();
        Object d = department.getSelectedItem();
        List<Employee> list = new ArrayList<>();
        for (Employee e : getSystem().getEmployees()) {
            if (e.getStatus().isEmployed() && (!(d instanceof Department) || ((Department) d).hasEmployee(e))
                    && (e.getFullName() + " " + e.getProfile().getJobTitle()).toLowerCase(Locale.ROOT).contains(text)) {
                list.add(e);
            }
        }
        list.sort(Comparator.comparing(Employee::getFullName));
        cards.removeAll();
        for (int i = 0; i < Math.min(shown, list.size()); i++) {
            cards.add(person(list.get(i)));
        }
        for (int i = list.size(); i < 4; i++) {
            cards.add(Box.createGlue()); // a short list keeps the card width
        }
        count.setText(list.isEmpty() ? "Nobody was found. Try another name." : "Showing " + Math.min(shown, list.size())
                + " of " + list.size());
        more.setVisible(shown < list.size());
        cards.revalidate();
        cards.repaint();
    }

    private JPanel person(Employee e) {
        CardPanel c = new CardPanel(new BorderLayout(12, 0));
        c.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 10));
        c.add(new JLabel(AvatarPainter.of(getSystem().findAccountOf(e.getEmployeeId()), e.getFullName(), 46)),
                BorderLayout.WEST);
        Department d = getSystem().getDepartmentOf(e);
        JPanel text = new JPanel(new GridLayout(3, 1));
        text.setOpaque(false);
        text.add(UITheme.label(e.getFullName(), Font.BOLD, 13, UITheme.TEXT));
        text.add(UITheme.label(title(e), Font.PLAIN, 12, UITheme.TEXT_MUTED));
        text.add(UITheme.label(d == null ? "No department" : d.getName(), Font.PLAIN, 12, UITheme.TEXT_MUTED));
        c.add(text, BorderLayout.CENTER);
        c.setToolTipText("Open the profile of " + e.getFullName());
        c.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        EasyClick.highlight(c);
        EasyClick.on(c, event -> {
            getNavigator().openProfile(e);
        });
        return c;
    }

    static String title(Employee e) {
        return e.getProfile().getJobTitle().isEmpty() ? "Employee" : e.getProfile().getJobTitle();
    }

    private void fillChart() {
        chart.removeAll();
        for (Department d : getSystem().getDepartments()) {
            JPanel team = HomeDashboardPanel.vlist();
            Employee head = d.getHead();
            team.add(HomeDashboardPanel.listRow(Badges.of("Head", Badges.AMBER), head == null ? "No department head yet"
                    : head.getFullName(), head == null ? "" : title(head), head == null ? null
                    : () -> getNavigator().openProfile(head)));
            java.util.Map<String, Integer> jobs = new java.util.TreeMap<>();
            for (Employee e : d.getEmployees()) {
                if (e != head && e.getStatus().isEmployed()) {
                    jobs.merge(title(e), 1, Integer::sum);
                }
            }
            StringBuilder s = new StringBuilder("<html><div style='width:640px'>");
            for (java.util.Map.Entry<String, Integer> j : jobs.entrySet()) {
                s.append(ModalDialog.escape(j.getKey())).append(" (").append(j.getValue()).append(")&nbsp;&nbsp;&nbsp; ");
            }
            JLabel l = UITheme.label(s + "</div></html>", Font.PLAIN, 12, UITheme.TEXT_MUTED);
            l.setBorder(BorderFactory.createEmptyBorder(8, 40, 4, 0));
            team.add(l);
            JPanel c = card(d.getName() + "  -  " + d.getEmployeeCount() + " people", team);
            c.setAlignmentX(LEFT_ALIGNMENT);
            chart.add(c);
            chart.add(Box.createVerticalStrut(12));
        }
        chart.revalidate();
    }
}
