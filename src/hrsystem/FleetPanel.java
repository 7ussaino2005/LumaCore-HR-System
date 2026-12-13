package hrsystem;

import java.awt.BorderLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import javax.swing.JButton;

/**
 * Name: FleetPanel
 * Purpose: GUI class for company cars, motorbikes and fuel cards: the
 * list with who holds each item and when its registration, card or
 * insurance expires, plus assign, hand over, return, maintenance, retire
 * and the full hand-over history. The rules are in {@link FleetManager}.
 *
 * @author Hussain Alaskari
 * @version 4.0
 */
public class FleetPanel extends PagePanel {

    private static final long serialVersionUID = 1L;

    private final DataTable<FleetItem> table = new DataTable<>(62, "Search plate, card or holder...");

    /**
     * Name: FleetPanel Constructor
     *
     * @param navigator page navigator
     */
    public FleetPanel(PageNavigator navigator) {
        super(navigator, "Fleet & Fuel Cards");
        JButton add = actionButton("Add Item", SidebarIcon.PLUS, UITheme.ButtonStyle.PRIMARY);
        add.addActionListener(e -> edit(null));
        addAction(add);
        JButton alerts = actionButton("Alerts", SidebarIcon.ALERT, UITheme.ButtonStyle.SECONDARY);
        alerts.addActionListener(e -> showAlerts());
        addAction(alerts);

        table.setNoun("items").setSearch(i -> i.getIdentifier() + " " + i.getDescription() + " " + holder(i));
        table.textColumn("Item", 220, FleetItem::getDisplayId, i -> i.getKind() + (i.getDescription().isEmpty() ? ""
                : " - " + i.getDescription()), Comparator.comparing(FleetItem::getIdentifier));
        table.column("Status", 130, (t, r, i) -> StyledTable.badgeCell(t, r, badge(i)),
                Comparator.comparing(FleetItem::getStatus), i -> i.getStatus().toString());
        table.textColumn("Held by", 220, this::holder, i -> {
            FleetItem.Assignment a = manager().current(i);
            return a == null ? "" : "Since " + HrDates.format(a.getFrom()) + (a.isOverdue() ? "  •  OVERDUE" : "");
        }, Comparator.comparing(this::holder));
        table.column("Next expiry", 150, (t, r, i) -> i.getNextExpiry() == null ? StyledTable.textCell(t, r, null, "-", null, UITheme.TEXT)
                : StyledTable.badgeCell(t, r, Badges.expiry(HrDates.daysUntil(i.getNextExpiry()))),
                Comparator.comparing(i -> i.getNextExpiry() == null ? LocalDate.MAX : i.getNextExpiry()),
                i -> HrDates.format(i.getNextExpiry()));
        table.textColumn("Details", 230, i -> i.getProvider().isEmpty() ? "-" : i.getProvider(),
                i -> i.getKind() == FleetItem.Kind.FUEL_CARD ? "Limit " + AmountInWords.format(i.getMonthlyLimit())
                        + " / month" : (i.getYear() > 0 ? "Model " + i.getYear() : ""), null);
        table.addFilter("All Types", Arrays.asList(FleetItem.Kind.values()), (i, k) -> i.getKind() == k);
        table.addFilter("All Statuses", Arrays.asList(FleetItem.Status.values()), (i, s) -> i.getStatus() == s);
        table.onClick(this::openItem);
        gate(table.addFooterButton("Export CSV", SidebarIcon.FILE, () -> Exporter.exportCsv(this, getSystem(),
                "Fleet", table.exportRows())), UserAccount.Permission.EXPORT);
        getContent().add(table, BorderLayout.CENTER);
    }

    private FleetManager manager() {
        return new FleetManager(getSystem());
    }

    private String holder(FleetItem i) {
        FleetItem.Assignment a = manager().current(i);
        if (a == null) {
            return "-";
        }
        Employee e = getSystem().findEmployee(a.getEmployeeId());
        return e == null ? "(deleted employee)" : e.getFullName();
    }

    private static StyledTable.Badge badge(FleetItem i) {
        switch (i.getStatus()) {
            case AVAILABLE:
                return Badges.of(i.isExpired() ? "Expired" : "Available", i.isExpired() ? Badges.RED : Badges.GREEN);
            case ASSIGNED:
                return Badges.of("Assigned", Badges.BLUE);
            case MAINTENANCE:
                return Badges.of("Maintenance", Badges.AMBER);
            default:
                return Badges.of("Retired", Badges.GREY);
        }
    }

    @Override
    public void refresh() {
        List<FleetItem> list = new ArrayList<>(getSystem().getFleetItems());
        list.sort(Comparator.comparing(FleetItem::getId).reversed());
        table.setRows(list);
    }

    private List<Employee> employed() {
        List<Employee> list = new ArrayList<>();
        for (Employee e : getSystem().getEmployees()) {
            if ((e.getStatus() == null || e.getStatus().isEmployed()) && getSystem().isInScope(e.getEmployeeId())) {
                list.add(e);
            }
        }
        list.sort(Comparator.comparing(Employee::getFullName));
        return list;
    }

    private void edit(FleetItem item) {
        FleetItem.Kind kind = item == null ? AppDialog.choose(this, "Add Item", "What are you adding?",
                Arrays.asList(FleetItem.Kind.values()), "Choose the type...", "Continue") : item.getKind();
        if (kind == null) {
            return;
        }
        boolean card = kind == FleetItem.Kind.FUEL_CARD;
        FormDialog f = new FormDialog(this, (item == null ? "Add " : "Edit ") + kind, 580);
        f.text("id", card ? "Card number" : "Plate number", item == null ? "" : item.getIdentifier(),
                card ? "Digits only" : "e.g. 123456")
                .text("desc", card ? "Card name" : "Make and model", item == null ? "" : item.getDescription(),
                        card ? "e.g. Bapco fleet card" : "e.g. Toyota Corolla");
        if (!card) {
            f.number("year", "Model year", item == null || item.getYear() == 0 ? HrDates.today().getYear() : item.getYear());
        } else {
            f.number("limit", "Monthly limit (BHD)", item == null ? 50 : item.getMonthlyLimit());
        }
        f.text("prov", card ? "Provider" : "Insurer", item == null ? "" : item.getProvider(), "")
                .date("reg", card ? "Card expiry" : "Registration expiry",
                        item == null ? HrDates.today().plusYears(1) : item.getRegistrationExpiry());
        if (!card) {
            f.date("ins", "Insurance expiry", item == null ? HrDates.today().plusYears(1) : item.getInsuranceExpiry());
        }
        f.area("notes", "Notes", item == null ? "" : item.getNotes(), "")
                .onSave(item == null ? "Add" : "Save", null, form -> {
                    int year = card ? 0 : form.getInt("year");
                    double limit = card ? form.getNumber("limit") : 0;
                    LocalDate ins = card ? null : form.getDate("ins");
                    if (item == null) {
                        manager().add(kind, form.getText("id"), form.getText("desc"), year, form.getText("prov"),
                                form.getDate("reg"), ins, limit, form.getText("notes"));
                    } else {
                        manager().update(item, form.getText("id"), form.getText("desc"), year, form.getText("prov"),
                                form.getDate("reg"), ins, limit, form.getText("notes"));
                    }
                });
        if (f.open()) {
            getNavigator().dataChanged();
        }
    }

    private void openItem(FleetItem item) {
        FleetManager m = manager();
        FleetItem.Assignment current = m.current(item);
        List<String> options = new ArrayList<>();
        if (item.getStatus() == FleetItem.Status.AVAILABLE) {
            options.add("Assign to employee");
            options.add("Send to maintenance");
        }
        if (current != null) {
            options.add("Hand over to another employee");
            options.add("Record return");
        }
        if (item.getStatus() == FleetItem.Status.MAINTENANCE) {
            options.add("Back from maintenance");
        }
        options.add("Edit details");
        options.add("Hand-over history");
        if (item.getStatus() != FleetItem.Status.RETIRED && current == null) {
            options.add("Retire");
        }
        if (m.history(item).isEmpty()) {
            options.add("Delete");
        }
        String info = item + "\nStatus: " + item.getStatus() + "\nHeld by: " + holder(item)
                + (item.getRegistrationExpiry() == null ? "" : "\n" + (item.getKind().isVehicle() ? "Registration"
                : "Card") + " expires " + HrDates.format(item.getRegistrationExpiry()))
                + (item.getInsuranceExpiry() == null ? "" : "\nInsurance expires " + HrDates.format(item.getInsuranceExpiry()));
        String choice = AppDialog.choose(this, item.getDisplayId(), info, options, "Choose an action...", "Continue");
        if (choice == null) {
            return;
        }
        boolean vehicle = item.getKind().isVehicle();
        FormDialog f = new FormDialog(this, choice + " - " + item.getDisplayId(), 560);
        switch (choice) {
            case "Assign to employee":
            case "Hand over to another employee":
                boolean handOver = choice.startsWith("Hand");
                f.combo("emp", "Employee", employed(), null)
                        .date("from", handOver ? "Hand-over date" : "Date given", HrDates.today())
                        .date("ret", "Expected return (optional)", null);
                if (vehicle) {
                    f.number("odo", "Odometer (km)", lastOdometer(item));
                }
                f.area("cond", "Condition / notes", "", "e.g. small scratch on the rear bumper")
                        .onSave(handOver ? "Hand Over" : "Assign", null, form -> {
                            Employee e = form.getChoice("emp");
                            if (e == null) {
                                throw new IllegalArgumentException("Choose the employee.");
                            }
                            int odo = vehicle ? form.getInt("odo") : 0;
                            if (handOver) {
                                m.handOver(item, e.getEmployeeId(), form.getDate("from"), form.getOptionalDate("ret"),
                                        odo, form.getText("cond"));
                            } else {
                                m.assign(item, e.getEmployeeId(), form.getDate("from"), form.getOptionalDate("ret"),
                                        odo, form.getText("cond"));
                            }
                        });
                break;
            case "Record return":
                f.date("d", "Return date", HrDates.today());
                if (vehicle) {
                    f.number("odo", "Odometer (km)", lastOdometer(item));
                }
                f.area("cond", "Condition on return", "", "")
                        .check("maint", "Send to maintenance after return", false)
                        .onSave("Record Return", null, form -> m.returnItem(item, form.getDate("d"),
                                vehicle ? form.getInt("odo") : 0, form.getText("cond"), form.isChecked("maint")));
                break;
            case "Send to maintenance":
                run(choice, () -> m.setStatus(item, FleetItem.Status.MAINTENANCE));
                return;
            case "Back from maintenance":
                run(choice, () -> m.setStatus(item, FleetItem.Status.AVAILABLE));
                return;
            case "Retire":
                AppDialog.confirm(this, "Retire", "Retire " + item + "? It stays in the records with its history.",
                        "Retire", true, () -> m.setStatus(item, FleetItem.Status.RETIRED), "Item retired");
                getNavigator().dataChanged();
                return;
            case "Delete":
                AppDialog.confirm(this, "Delete", "Delete " + item + "? It was never assigned.", "Delete", true,
                        () -> m.delete(item), "Item deleted");
                getNavigator().dataChanged();
                return;
            case "Edit details":
                edit(item);
                return;
            default:
                StringBuilder sb = new StringBuilder();
                for (FleetItem.Assignment a : m.history(item)) {
                    Employee e = getSystem().findEmployee(a.getEmployeeId());
                    sb.append(HrDates.format(a.getFrom())).append(" -> ")
                            .append(a.getReturned() == null ? "now" : HrDates.format(a.getReturned())).append("  ")
                            .append(e == null ? "Employee " + a.getEmployeeId() : e.getFullName());
                    if (vehicle) {
                        sb.append("  (").append(a.getOdometerOut()).append(a.getReturned() == null ? "" : " - "
                                + a.getOdometerIn()).append(" km)");
                    }
                    if (!a.getConditionOut().isEmpty()) {
                        sb.append("\n    out: ").append(a.getConditionOut());
                    }
                    if (!a.getConditionIn().isEmpty()) {
                        sb.append("\n    in: ").append(a.getConditionIn());
                    }
                    sb.append('\n');
                }
                DocumentViewer.show(this, "History - " + item.getDisplayId(), sb.length() == 0
                        ? "This item has never been assigned." : sb.toString(), null, getSystem().getCompany(), null);
                return;
        }
        if (f.open()) {
            getNavigator().dataChanged();
        }
    }

    private int lastOdometer(FleetItem item) {
        int last = 0;
        for (FleetItem.Assignment a : manager().history(item)) {
            last = Math.max(last, Math.max(a.getOdometerOut(), a.getOdometerIn()));
        }
        return last;
    }

    private void showAlerts() {
        List<String> alerts = manager().getAlerts();
        if (alerts.isEmpty()) {
            AppDialog.showMessage(this, "Fleet Alerts", "No expiries in the next " + FleetManager.EXPIRY_WARNING_DAYS
                    + " days and nothing overdue.", AppDialog.Kind.SUCCESS);
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (String a : alerts) {
            String[] p = a.split("\\|");
            sb.append("HIGH".equals(p[0]) ? "! " : "- ").append(p[1]).append('\n');
        }
        AppDialog.showMessage(this, "Fleet Alerts (" + alerts.size() + ")", sb.toString(), AppDialog.Kind.WARNING);
    }
}
