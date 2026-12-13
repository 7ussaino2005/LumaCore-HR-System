package hrsystem;

import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.swing.JButton;

/**
 * Name: NotificationPage
 * Purpose: GUI class - the notification centre. New items come first, a
 * click opens the related page, and items can be marked as read or unread.
 *
 * @author Hussain Alaskari
 * @version 6.0
 */
public class NotificationPage extends PagePanel {

    private static final long serialVersionUID = 1L;

    private final DataTable<Notifications.Item> table = new DataTable<>(56, "Search notifications...");
    private transient Notifications data;

    /**
     * Name: NotificationPage Constructor
     * Purpose: Builds the page.
     *
     * @param navigator page navigator
     */
    public NotificationPage(PageNavigator navigator) {
        super(navigator, "Notifications");
        JButton all = actionButton("Mark All as Read", SidebarIcon.CHECK, UITheme.ButtonStyle.PRIMARY);
        all.addActionListener(e -> {
            for (Notifications.Item i : data.getItems()) {
                data.setRead(i, true);
            }
            getNavigator().dataChanged();
        });
        addAction(all);
        JButton choose = actionButton("Preferences", SidebarIcon.GEAR, UITheme.ButtonStyle.SECONDARY);
        choose.setToolTipText("Choose which notifications you want");
        choose.addActionListener(e -> SettingsPage.chooseNotifications(this, getNavigator()));
        addAction(choose);
        table.setNoun("notifications").setSearch(i -> i.title + " " + i.detail + " " + i.category);
        table.column("", 90, (t, r, i) -> data.isRead(i) ? StyledTable.textCell(t, r, null, "Read", null,
                UITheme.TEXT_MUTED) : StyledTable.badgeCell(t, r, Badges.of("New", Badges.BLUE)), null,
                i -> data.isRead(i) ? "Read" : "New");
        table.textColumn("Notification", 520, i -> i.title, i -> i.detail, null);
        table.textColumn("Category", 130, i -> i.category, null, null);
        table.column("Importance", 130, (t, r, i) -> StyledTable.badgeCell(t, r, Badges.severity(i.severity)), null,
                i -> i.severity.getLabel());
        table.textColumn("Time", 150, i -> i.time == null ? "-" : HrDates.format(i.time), null, null);
        List<String> categories = new ArrayList<>(Notifications.CATEGORIES);
        categories.add(Notifications.SECURITY);
        table.addFilter("All Categories", categories, (i, c) -> i.category.equals(c));
        table.addFilter("New and Read", Arrays.asList("New", "Read"), (i, c) -> data.isRead(i) == "Read".equals(c));
        table.onClick(this::open);
        getContent().add(table, BorderLayout.CENTER);
    }

    private void open(Notifications.Item i) {
        boolean wasRead = data.isRead(i);
        data.setRead(i, true);
        String choice = wasRead ? AppDialog.choose(this, i.category, i.title + "\n" + i.detail,
                Arrays.asList("Open the page", "Mark as unread"), "Choose an action...", "Continue") : "Open the page";
        if ("Mark as unread".equals(choice)) {
            data.setRead(i, false);
            getNavigator().dataChanged();
        } else if (choice != null) {
            getNavigator().dataChanged();
            Employee e = i.employeeId > 0 ? getSystem().findEmployee(i.employeeId) : null;
            if (e != null && AlertCenter.PAGE_EMPLOYEES.equals(i.page)) {
                getNavigator().showEmployeeProfile(e, null);
            } else {
                getNavigator().navigate(i.page);
            }
        }
    }

    @Override
    public void refresh() {
        data = new Notifications(getSystem());
        table.setRows(data.getItems());
        setTitle("Notifications  •  " + data.getUnread() + " new");
    }
}
