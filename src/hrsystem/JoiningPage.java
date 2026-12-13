package hrsystem;

import hrsystem.Workspace.Joining;
import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import javax.swing.JButton;

/**
 * Name: JoiningPage
 * Purpose: GUI class - a checklist for every new employee, from the signed
 * contract to the accepted policies. It is the opposite of offboarding.
 *
 * @author Hussain Alaskari
 * @version 6.0
 */
public class JoiningPage extends PagePanel {

    private static final long serialVersionUID = 1L;

    private final DataTable<Joining> table = new DataTable<>(56, "Search new employees...");

    /**
     * Name: JoiningPage Constructor
     * Purpose: Builds the page.
     *
     * @param navigator page navigator
     */
    public JoiningPage(PageNavigator navigator) {
        super(navigator, "New Employees");
        JButton start = actionButton("Start Checklist", SidebarIcon.PLUS, UITheme.ButtonStyle.PRIMARY);
        start.addActionListener(e -> start());
        addAction(start);
        table.setNoun("checklists").setSearch(j -> name(j));
        table.textColumn("Employee", 260, this::name, j -> "EMP-" + j.employeeId, null);
        table.textColumn("Started", 140, j -> HrDates.format(j.started), null, null);
        table.column("Progress", 150, (t, i, j) -> StyledTable.badgeCell(t, i, Badges.of(j.done.size() + " of "
                + Joining.STEPS.length, j.isComplete() ? Badges.GREEN : Badges.AMBER)), null, j -> j.done.size() + "");
        table.textColumn("Next step", 420, JoiningPage::next, null, null);
        table.addFilter("All", Arrays.asList("In progress", "Complete"),
                (j, f) -> j.isComplete() == "Complete".equals(f));
        table.onClick(this::open);
        getContent().add(table, BorderLayout.CENTER);
    }

    private WorkspaceManager manager() {
        return new WorkspaceManager(getSystem());
    }

    private String name(Joining j) {
        Employee e = getSystem().findEmployee(j.employeeId);
        return e == null ? "EMP-" + j.employeeId : e.getFullName();
    }

    private static String next(Joining j) {
        for (String s : Joining.STEPS) {
            if (!j.done.containsKey(s)) {
                return s;
            }
        }
        return "Everything is done";
    }

    private void start() {
        List<Employee> people = new ArrayList<>();
        for (Employee e : getSystem().getEmployeesInScope()) {
            boolean has = false;
            for (Joining j : manager().getJoinings()) {
                has |= j.employeeId == e.getEmployeeId();
            }
            if (!has && e.getStatus().isEmployed()) {
                people.add(e);
            }
        }
        people.sort(Comparator.comparing(Employee::getEmployeeId).reversed());
        Employee e = AppDialog.choose(this, "Start Checklist", "Choose the new employee. The newest are first.", people,
                "Choose an employee...", "Start");
        if (e != null && run("Start Checklist", () -> manager().startJoining(e.getEmployeeId()))) {
            for (Joining j : manager().getJoinings()) {
                if (j.employeeId == e.getEmployeeId()) {
                    open(j);
                }
            }
        }
    }

    private void open(Joining j) {
        FormDialog f = new FormDialog(this, "Joining Checklist - " + name(j), 560);
        for (String s : Joining.STEPS) {
            f.check(s, s + (j.done.containsKey(s) ? "   (" + j.done.get(s) + ")" : ""), j.done.containsKey(s));
        }
        f.onSave("Save", null, form -> {
            List<String> done = new ArrayList<>();
            for (String s : Joining.STEPS) {
                if (form.isChecked(s)) {
                    done.add(s);
                }
            }
            manager().setJoiningSteps(j, done);
        });
        if (f.open()) {
            getNavigator().dataChanged();
        }
    }

    @Override
    public void refresh() {
        table.setRows(can(UserAccount.Permission.MANAGE_RECORDS) ? manager().getJoinings() : new ArrayList<>());
    }
}
