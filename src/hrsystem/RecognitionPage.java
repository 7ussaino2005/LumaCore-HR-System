package hrsystem;

import hrsystem.Workspace.Award;
import hrsystem.Workspace.Recognition;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * Name: RecognitionPage
 * Purpose: GUI class - Employee of the Month, badges, thank-you messages,
 * work anniversaries and birthdays of people who agreed to share them.
 *
 * @author Hussain Alaskari
 * @version 6.0
 */
public class RecognitionPage extends PagePanel {

    private static final long serialVersionUID = 1L;

    private final DataTable<Recognition> table = new DataTable<>(56, "Search recognition...");
    private final JPanel top = new JPanel(new GridLayout(1, 3, 16, 0));

    /**
     * Name: RecognitionPage Constructor
     * Purpose: Builds the page.
     *
     * @param navigator page navigator
     */
    public RecognitionPage(PageNavigator navigator) {
        super(navigator, "Recognition");
        JButton thank = actionButton("Thank a Colleague", SidebarIcon.AWARD, UITheme.ButtonStyle.PRIMARY);
        thank.addActionListener(e -> give(Arrays.asList(Award.THANKS)));
        addAction(thank);
        JButton award = actionButton("Give an Award", SidebarIcon.STAR, UITheme.ButtonStyle.SECONDARY);
        award.addActionListener(e -> give(Arrays.asList(Award.MONTH, Award.TEAMWORK, Award.QUALITY, Award.INNOVATION,
                Award.SAFETY)));
        addAction(gate(award, UserAccount.Permission.PUBLISH_NEWS));
        top.setOpaque(false);
        top.setBorder(BorderFactory.createEmptyBorder(0, 0, 16, 0));
        getContent().add(top, BorderLayout.NORTH);
        table.setNoun("entries").setSearch(r -> name(r.employeeId) + " " + r.award + " " + r.message);
        table.textColumn("Employee", 240, r -> name(r.employeeId), r -> department(r.employeeId), null);
        table.column("Award", 210, (t, i, r) -> StyledTable.badgeCell(t, i, badge(r.award)), null, r -> r.award.toString());
        table.textColumn("Message", 460, r -> r.message, r -> "From " + r.from, null);
        table.textColumn("Date", 130, r -> HrDates.format(r.date), null, Comparator.comparing(r -> r.date));
        table.addFilter("All Awards", Arrays.asList(Award.values()), (r, a) -> r.award == a);
        table.onClick(r -> {
            Employee e = getSystem().findEmployee(r.employeeId);
            if (e != null) {
                getNavigator().openProfile(e);
            }
        });
        getContent().add(table, BorderLayout.CENTER);
    }

    static StyledTable.Badge badge(Award a) {
        return Badges.of(a.toString(), a == Award.MONTH ? Badges.AMBER : a == Award.THANKS ? Badges.TEAL : Badges.PURPLE);
    }

    private String name(int id) {
        Employee e = getSystem().findEmployee(id);
        return e == null ? "EMP-" + id : e.getFullName();
    }

    private String department(int id) {
        Employee e = getSystem().findEmployee(id);
        Department d = e == null ? null : getSystem().getDepartmentOf(e);
        return d == null ? "" : d.getName();
    }

    private void give(List<Award> awards) {
        UserAccount me = getSystem().getCurrentUser();
        List<Employee> people = new ArrayList<>();
        for (Employee e : getSystem().getEmployees()) {
            if (e.getStatus().isEmployed() && (me == null || e.getEmployeeId() != me.getEmployeeId())) {
                people.add(e);
            }
        }
        people.sort(Comparator.comparing(Employee::getFullName));
        FormDialog f = new FormDialog(this, awards.size() == 1 ? "Thank a Colleague" : "Give an Award", 560);
        f.combo("who", "Colleague", people, null).combo("award", "Award", awards, awards.get(0))
                .area("msg", "Message", "", "What did this person do well? Everyone can read it.")
                .onSave("Send", "Thank you - it was published", form -> {
                    Employee e = form.getChoice("who");
                    if (e == null) {
                        throw new IllegalArgumentException("Choose a colleague.");
                    }
                    new WorkspaceManager(getSystem()).recognise(e.getEmployeeId(), form.getChoice("award"),
                            form.getText("msg"));
                });
        if (f.open()) {
            getNavigator().dataChanged();
        }
    }

    @Override
    public void refresh() {
        WorkspaceManager w = new WorkspaceManager(getSystem());
        top.removeAll();
        Recognition month = w.getEmployeeOfMonth();
        Employee star = month == null ? null : getSystem().findEmployee(month.employeeId);
        JPanel best = new JPanel(new BorderLayout(14, 0));
        best.setOpaque(false);
        if (star == null) {
            best.add(UITheme.label("Not chosen yet this month.", Font.PLAIN, 13, UITheme.TEXT_MUTED), BorderLayout.NORTH);
        } else {
            best.add(new JLabel(AvatarPainter.of(getSystem().findAccountOf(star.getEmployeeId()), star.getFullName(), 64)),
                    BorderLayout.WEST);
            best.add(UITheme.label("<html><b>" + ModalDialog.escape(star.getFullName()) + "</b><br>"
                    + ModalDialog.escape(department(star.getEmployeeId())) + "<br><i>" + ModalDialog.escape(month.message)
                    + "</i></html>", Font.PLAIN, 13, UITheme.TEXT), BorderLayout.CENTER);
        }
        top.add(card("Employee of the Month", best));
        JPanel years = HomeDashboardPanel.vlist();
        for (Object[] a : new DashboardStats(getSystem()).getAnniversaries(30)) {
            if (years.getComponentCount() < 3) {
                Employee e = (Employee) a[0];
                years.add(HomeDashboardPanel.listRow(Badges.of(a[1] + " years", Badges.TEAL), e.getFullName(),
                        HrDates.format((java.time.LocalDate) a[2]), () -> getNavigator().openProfile(e)));
            }
        }
        none(years, "No work anniversary in the next 30 days.");
        top.add(card("Work Anniversaries", years));
        JPanel birthdays = HomeDashboardPanel.vlist();
        for (CalendarEvents.Entry b : new CalendarEvents(getSystem()).birthdays(HrDates.today(), HrDates.today().plusDays(30))) {
            if (birthdays.getComponentCount() < 3) {
                birthdays.add(HomeDashboardPanel.listRow(Badges.of("Birthday", Badges.PURPLE), b.title,
                        b.date.getDayOfMonth() + " " + b.date.getMonth().toString().toLowerCase(), null));
            }
        }
        none(birthdays, "Only people who share their birthday appear here.");
        top.add(card("Birthdays", birthdays));
        top.revalidate();
        table.setRows(w.getRecognitions(0));
    }

    private static void none(JPanel list, String text) {
        if (list.getComponentCount() == 0) {
            list.add(UITheme.label("<html>" + text + "</html>", Font.PLAIN, 13, UITheme.TEXT_MUTED));
        }
    }
}
