package hrsystem;

import hrsystem.Workspace.Announcement;
import hrsystem.Workspace.NewsType;
import hrsystem.Workspace.Priority;
import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.swing.JButton;

/**
 * Name: NewsPage
 * Purpose: GUI class - company news, policy updates, notices, events,
 * meetings and training sessions. Authorised people publish; everyone
 * reads. The program remembers what each user has read.
 *
 * @author Hussain Alaskari
 * @version 6.0
 */
public class NewsPage extends PagePanel {

    private static final long serialVersionUID = 1L;

    private final DataTable<Announcement> table = new DataTable<>(60, "Search news and events...");

    /**
     * Name: NewsPage Constructor
     * Purpose: Builds the page.
     *
     * @param navigator page navigator
     */
    public NewsPage(PageNavigator navigator) {
        super(navigator, "News & Events");
        JButton add = actionButton("Publish", SidebarIcon.PLUS, UITheme.ButtonStyle.PRIMARY);
        add.addActionListener(e -> publish());
        addAction(gate(add, UserAccount.Permission.PUBLISH_NEWS));
        table.setNoun("items").setSearch(a -> a.title + " " + a.text + " " + a.type);
        table.column("", 90, (t, r, a) -> manager().isRead(a) ? StyledTable.textCell(t, r, null, "Read", null,
                UITheme.TEXT_MUTED) : StyledTable.badgeCell(t, r, Badges.of("New", Badges.BLUE)), null, null);
        table.textColumn("Title", 420, a -> a.title, a -> a.text.length() > 90 ? a.text.substring(0, 87) + "..." : a.text,
                null);
        table.textColumn("Type", 150, a -> a.type.toString(), this::audience, null);
        table.column("Priority", 120, (t, r, a) -> StyledTable.badgeCell(t, r, badge(a.priority)), null, null);
        table.textColumn("Date of event", 150, a -> a.eventDate == null ? "-" : HrDates.format(a.eventDate),
                a -> a.eventTime == null ? null : String.valueOf(a.eventTime), null);
        table.textColumn("Published", 160, a -> HrDates.format(a.published.toLocalDate()), a -> a.author, null);
        table.addFilter("All Types", Arrays.asList(NewsType.values()), (a, t) -> a.type == t);
        table.onClick(this::open);
        getContent().add(table, BorderLayout.CENTER);
    }

    private WorkspaceManager manager() {
        return new WorkspaceManager(getSystem());
    }

    private String audience(Announcement a) {
        Department d = a.departmentId == 0 ? null : getSystem().findDepartment(a.departmentId);
        return a.departmentId == 0 ? "Whole company" : d == null ? "Deleted department" : d.getName();
    }

    static StyledTable.Badge badge(Priority p) {
        return Badges.of(p.toString(), p == Priority.URGENT ? Badges.RED : p == Priority.IMPORTANT ? Badges.AMBER
                : Badges.GREY);
    }

    private void open(Announcement a) {
        manager().markRead(a);
        String text = a.type + "  -  " + audience(a) + "\nFrom " + a.author + ", " + HrDates.format(a.published)
                + (a.eventDate == null ? "" : "\nDate: " + HrDates.format(a.eventDate) + (a.eventTime == null ? ""
                : " at " + a.eventTime)) + "\n\n" + a.text;
        if (can(UserAccount.Permission.PUBLISH_NEWS) && !PreviewMode.isActive()) {
            String choice = AppDialog.choose(this, a.title, text + "\n\nRead by " + a.readBy.size() + " of "
                    + getSystem().getUsers().size() + " users.", Arrays.asList("Close", "Remove this item"),
                    "Choose an action...", "Continue");
            if ("Remove this item".equals(choice) && AppDialog.confirm(this, "Remove", "Remove \"" + a.title
                    + "\" for everyone?", "Remove", true, null, null)) {
                run("Remove", () -> manager().removeAnnouncement(a));
                return;
            }
        } else {
            AppDialog.showMessage(this, a.title, text, AppDialog.Kind.INFO);
        }
        getNavigator().dataChanged();
    }

    private void publish() {
        List<String> who = new ArrayList<>();
        who.add("Whole company");
        for (Department d : getSystem().getDepartments()) {
            who.add(d.getName());
        }
        FormDialog f = new FormDialog(this, "Publish News or an Event", 600);
        f.combo("type", "Type", Arrays.asList(NewsType.values()), NewsType.NEWS)
                .combo("prio", "Priority", Arrays.asList(Priority.values()), Priority.NORMAL)
                .combo("who", "For", who, who.get(0))
                .date("date", "Date (events, meetings, training)", null)
                .time("time", "Start time (optional)", null)
                .wideText("title", "Title", "", "Short and clear")
                .area("text", "Text", "", "What should people know?")
                .onSave("Publish", null, form -> {
                    int department = 0;
                    for (Department d : getSystem().getDepartments()) {
                        department = d.getName().equals(form.getChoice("who")) ? d.getDepartmentId() : department;
                    }
                    manager().publish(form.getChoice("type"), form.getChoice("prio"), form.getText("title"),
                            form.getText("text"), department, form.getOptionalDate("date"), form.getTime("time"));
                });
        if (f.open()) {
            getNavigator().dataChanged();
        }
    }

    @Override
    public void refresh() {
        table.setRows(manager().getAnnouncements());
    }
}
