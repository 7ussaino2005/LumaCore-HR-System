package hrsystem;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Name: FleetManager
 * Purpose: Service class with the rules for company cars, motorbikes and
 * fuel cards.
 * <ul>
 *   <li>Plate numbers are stored in capitals without spaces or dashes;
 *   card numbers as digits only. Both must be unique.</li>
 *   <li>An item can be given only to an employed person, only when it is
 *   available, and not while its registration, card or insurance has
 *   expired. One employee holds at most one vehicle and one fuel card at
 *   a time.</li>
 *   <li>A hand-over closes the current holder's period and opens the next
 *   holder's in one step. Returns cannot be dated before the item was
 *   given, and the odometer can only go up.</li>
 *   <li>An item with history is never deleted, only retired, so the
 *   record of who held it stays available.</li>
 *   <li>Alerts: expiry within the warning period (60 days by default),
 *   expected return passed, and items still held by people whose
 *   employment has ended.</li>
 * </ul>
 *
 * @author Hussain Alaskari
 * @version 4.0
 */
public class FleetManager {

    /** Days before an expiry date when an alert is raised. */
    public static final int EXPIRY_WARNING_DAYS = 60;

    private final HrSystem system;

    /**
     * Name: FleetManager Constructor
     *
     * @param system the HR system
     */
    public FleetManager(HrSystem system) {
        this.system = system;
    }

    private void require() {
        system.require(UserAccount.Permission.MANAGE_FLEET);
    }

    /**
     * Name: normalise
     * Purpose: Cleans a plate or card number.
     *
     * @param kind item kind
     * @param raw what the user typed
     * @return the normalised identifier
     */
    public static String normalise(FleetItem.Kind kind, String raw) {
        String s = raw == null ? "" : raw.trim().toUpperCase(Locale.ROOT);
        if (kind == FleetItem.Kind.FUEL_CARD) {
            return s.replaceAll("[\\s-]", "");
        }
        return s.replaceAll("[\\s-]", "");
    }

    private void validate(FleetItem.Kind kind, String id, int year, LocalDate reg, double limit, FleetItem self) {
        if (kind == FleetItem.Kind.FUEL_CARD) {
            if (!id.matches("\\d{8,19}")) {
                throw new IllegalArgumentException("Enter the fuel card number (8 to 19 digits).");
            }
            if (limit < 0 || limit > 10000) {
                throw new IllegalArgumentException("The monthly limit must be between 0 and 10,000 BHD.");
            }
        } else {
            if (!id.matches("[A-Z0-9]{1,10}")) {
                throw new IllegalArgumentException("Enter the plate number (letters and digits only, up to 10).");
            }
            int next = HrDates.today().getYear() + 1;
            if (year != 0 && (year < 1980 || year > next)) {
                throw new IllegalArgumentException("Enter a model year between 1980 and " + next + ".");
            }
        }
        if (reg == null) {
            throw new IllegalArgumentException(kind == FleetItem.Kind.FUEL_CARD ? "Enter the card expiry date."
                    : "Enter the registration expiry date.");
        }
        for (FleetItem other : system.getFleetItems()) {
            if (other != self && other.getKind().isVehicle() == kind.isVehicle()
                    && other.getIdentifier().equals(id)) {
                throw new IllegalArgumentException("Another " + (kind.isVehicle() ? "vehicle has plate " : "card has number ")
                        + other.getDisplayId() + ".");
            }
        }
    }

    /**
     * Name: add
     * Purpose: Adds a vehicle or fuel card.
     */
    public FleetItem add(FleetItem.Kind kind, String identifier, String description, int year, String provider,
            LocalDate registrationExpiry, LocalDate insuranceExpiry, double monthlyLimit, String notes) {
        require();
        if (kind == null) {
            throw new IllegalArgumentException("Choose the type of item.");
        }
        String id = normalise(kind, identifier);
        validate(kind, id, year, registrationExpiry, monthlyLimit, null);
        FleetItem item = new FleetItem(system.takeFleetId(), kind, id);
        item.setDetails(id, HrRecords.optional(description), year, HrRecords.optional(provider), registrationExpiry,
                insuranceExpiry, AmountInWords.round(monthlyLimit).doubleValue(), HrRecords.optional(notes));
        system.fleetList().add(item);
        system.audit("FLEET_ADD", item.toString(), "");
        return item;
    }

    /**
     * Name: update
     * Purpose: Changes an item's details.
     */
    public void update(FleetItem item, String identifier, String description, int year, String provider,
            LocalDate registrationExpiry, LocalDate insuranceExpiry, double monthlyLimit, String notes) {
        require();
        String id = normalise(item.getKind(), identifier);
        validate(item.getKind(), id, year, registrationExpiry, monthlyLimit, item);
        item.setDetails(id, HrRecords.optional(description), year, HrRecords.optional(provider), registrationExpiry,
                insuranceExpiry, AmountInWords.round(monthlyLimit).doubleValue(), HrRecords.optional(notes));
        system.audit("FLEET_EDIT", item.toString(), "");
    }

    /**
     * Name: current
     * Purpose: Returns the open assignment of an item.
     *
     * @param item the item
     * @return assignment or null
     */
    public FleetItem.Assignment current(FleetItem item) {
        for (FleetItem.Assignment a : system.getFleetAssignments()) {
            if (a.getItemId() == item.getId() && a.isOpen()) {
                return a;
            }
        }
        return null;
    }

    /**
     * Name: history
     * Purpose: All assignments of an item, oldest first.
     */
    public List<FleetItem.Assignment> history(FleetItem item) {
        List<FleetItem.Assignment> out = new ArrayList<>();
        for (FleetItem.Assignment a : system.getFleetAssignments()) {
            if (a.getItemId() == item.getId()) {
                out.add(a);
            }
        }
        return out;
    }

    /**
     * Name: heldBy
     * Purpose: Items an employee currently holds.
     */
    public List<FleetItem> heldBy(int employeeId) {
        List<FleetItem> out = new ArrayList<>();
        for (FleetItem.Assignment a : system.getFleetAssignments()) {
            if (a.getEmployeeId() == employeeId && a.isOpen()) {
                FleetItem i = find(a.getItemId());
                if (i != null) {
                    out.add(i);
                }
            }
        }
        return out;
    }

    /**
     * Name: find
     * Purpose: Finds an item by id.
     */
    public FleetItem find(int id) {
        for (FleetItem i : system.getFleetItems()) {
            if (i.getId() == id) {
                return i;
            }
        }
        return null;
    }

    private void checkAssignable(FleetItem item, int employeeId, LocalDate from, LocalDate expectedReturn) {
        Employee e = system.findEmployeeOrThrow(employeeId);
        system.requireScope(employeeId);
        if (e.getStatus() != null && !e.getStatus().isEmployed()) {
            throw new IllegalArgumentException(e.getFullName() + " is no longer employed.");
        }
        if (from == null || from.isAfter(HrDates.today().plusDays(30))) {
            throw new IllegalArgumentException("Enter the hand-over date (at most 30 days ahead).");
        }
        if (expectedReturn != null && expectedReturn.isBefore(from)) {
            throw new IllegalArgumentException("The expected return date cannot be before the hand-over date.");
        }
        LocalDate next = item.getNextExpiry();
        if (next != null && next.isBefore(from)) {
            throw new IllegalArgumentException("The " + (item.getKind().isVehicle() ? "registration or insurance"
                    : "card") + " expired on " + HrDates.format(next) + ". Renew it before handing it over.");
        }
        for (FleetItem held : heldBy(employeeId)) {
            if (held != item && held.getKind().isVehicle() == item.getKind().isVehicle()) {
                throw new IllegalArgumentException(e.getFullName() + " already holds " + held + ". Return it first.");
            }
        }
    }

    /**
     * Name: assign
     * Purpose: Gives an available item to an employee.
     */
    public FleetItem.Assignment assign(FleetItem item, int employeeId, LocalDate from, LocalDate expectedReturn,
            int odometer, String condition) {
        require();
        if (item.getStatus() != FleetItem.Status.AVAILABLE) {
            throw new IllegalStateException(item.getDisplayId() + " is " + item.getStatus().toString().toLowerCase(Locale.ROOT)
                    + (item.getStatus() == FleetItem.Status.ASSIGNED ? "; use Hand Over to pass it to someone else." : "."));
        }
        checkAssignable(item, employeeId, from, expectedReturn);
        checkOdometer(item, odometer);
        FleetItem.Assignment a = new FleetItem.Assignment(item.getId(), employeeId, from, expectedReturn,
                item.getKind().isVehicle() ? odometer : 0, HrRecords.optional(condition), system.getCurrentUserName());
        system.fleetAssignmentList().add(a);
        item.setStatus(FleetItem.Status.ASSIGNED);
        system.audit("FLEET_ASSIGN", item.toString(), "To employee " + employeeId);
        return a;
    }

    private void checkOdometer(FleetItem item, int odometer) {
        if (!item.getKind().isVehicle()) {
            return;
        }
        if (odometer < 0 || odometer > 2000000) {
            throw new IllegalArgumentException("Enter the odometer reading in km.");
        }
        int last = 0;
        for (FleetItem.Assignment a : history(item)) {
            last = Math.max(last, Math.max(a.getOdometerOut(), a.getOdometerIn()));
        }
        if (odometer < last) {
            throw new IllegalArgumentException("The odometer cannot be lower than the last reading (" + last + " km).");
        }
    }

    /**
     * Name: returnItem
     * Purpose: Records the return of an item.
     */
    public void returnItem(FleetItem item, LocalDate date, int odometer, String condition, boolean toMaintenance) {
        require();
        FleetItem.Assignment a = current(item);
        if (a == null) {
            throw new IllegalStateException(item.getDisplayId() + " is not assigned to anyone.");
        }
        if (date == null || date.isBefore(a.getFrom()) || date.isAfter(HrDates.today())) {
            throw new IllegalArgumentException("The return date must be between " + HrDates.format(a.getFrom())
                    + " and today.");
        }
        if (item.getKind().isVehicle() && odometer < a.getOdometerOut()) {
            throw new IllegalArgumentException("The odometer cannot be lower than at hand-over ("
                    + a.getOdometerOut() + " km).");
        }
        a.close(date, item.getKind().isVehicle() ? odometer : 0, HrRecords.optional(condition),
                system.getCurrentUserName());
        item.setStatus(toMaintenance ? FleetItem.Status.MAINTENANCE : FleetItem.Status.AVAILABLE);
        system.audit("FLEET_RETURN", item.toString(), "From employee " + a.getEmployeeId());
    }

    /**
     * Name: handOver
     * Purpose: Passes an assigned item directly to another employee.
     */
    public FleetItem.Assignment handOver(FleetItem item, int newEmployeeId, LocalDate date, LocalDate expectedReturn,
            int odometer, String condition) {
        require();
        FleetItem.Assignment a = current(item);
        if (a == null) {
            throw new IllegalStateException(item.getDisplayId() + " is not assigned; use Assign instead.");
        }
        if (a.getEmployeeId() == newEmployeeId) {
            throw new IllegalArgumentException("The item is already held by this employee.");
        }
        checkAssignable(item, newEmployeeId, date, expectedReturn);
        if (date.isBefore(a.getFrom()) || date.isAfter(HrDates.today())) {
            throw new IllegalArgumentException("The hand-over date must be between " + HrDates.format(a.getFrom())
                    + " and today.");
        }
        checkOdometer(item, odometer);
        a.close(date, item.getKind().isVehicle() ? odometer : 0, HrRecords.optional(condition),
                system.getCurrentUserName());
        FleetItem.Assignment next = new FleetItem.Assignment(item.getId(), newEmployeeId, date, expectedReturn,
                item.getKind().isVehicle() ? odometer : 0, HrRecords.optional(condition), system.getCurrentUserName());
        system.fleetAssignmentList().add(next);
        system.audit("FLEET_HANDOVER", item.toString(), a.getEmployeeId() + " -> " + newEmployeeId);
        return next;
    }

    /**
     * Name: setStatus
     * Purpose: Puts an unassigned item into or out of maintenance, or
     * retires it.
     */
    public void setStatus(FleetItem item, FleetItem.Status status) {
        require();
        if (status == FleetItem.Status.ASSIGNED) {
            throw new IllegalArgumentException("Use Assign to give the item to an employee.");
        }
        if (current(item) != null) {
            throw new IllegalStateException("Record the return of " + item.getDisplayId() + " first.");
        }
        item.setStatus(status);
        system.audit("FLEET_STATUS", item.toString(), status.toString());
    }

    /**
     * Name: delete
     * Purpose: Deletes an item that was never assigned (otherwise retire it).
     */
    public void delete(FleetItem item) {
        require();
        if (!history(item).isEmpty()) {
            throw new IllegalStateException(item.getDisplayId() + " has a hand-over history, so it cannot be deleted. "
                    + "Retire it instead.");
        }
        system.fleetList().remove(item);
        system.audit("FLEET_DELETE", item.toString(), "");
    }

    /**
     * Name: getAlerts
     * Purpose: Lists fleet problems as "SEVERITY|text|itemId|employeeId".
     */
    public List<String> getAlerts() {
        List<String> out = new ArrayList<>();
        LocalDate today = HrDates.today();
        for (FleetItem i : system.getFleetItems()) {
            if (i.getStatus() == FleetItem.Status.RETIRED) {
                continue;
            }
            check(out, i, i.getRegistrationExpiry(), i.getKind().isVehicle() ? "registration" : "card", today);
            check(out, i, i.getInsuranceExpiry(), "insurance", today);
            FleetItem.Assignment a = current(i);
            if (a != null) {
                Employee e = system.findEmployee(a.getEmployeeId());
                if (e != null && e.getStatus() != null && !e.getStatus().isEmployed()) {
                    out.add("HIGH|Not returned: " + i + " is still held by " + e.getFullName()
                            + ", whose employment has ended|" + i.getId() + "|" + e.getEmployeeId());
                } else if (a.isOverdue()) {
                    out.add("MEDIUM|" + i + " was due back on " + HrDates.format(a.getExpectedReturn()) + "|"
                            + i.getId() + "|" + a.getEmployeeId());
                }
            }
        }
        return out;
    }

    private void check(List<String> out, FleetItem i, LocalDate date, String what, LocalDate today) {
        if (date == null) {
            return;
        }
        if (date.isBefore(today)) {
            out.add("HIGH|" + i + ": " + what + " expired on " + HrDates.format(date) + "|" + i.getId() + "|0");
        } else if (!date.isAfter(today.plusDays(EXPIRY_WARNING_DAYS))) {
            out.add("MEDIUM|" + i + ": " + what + " expires on " + HrDates.format(date) + " ("
                    + HrDates.daysUntil(date) + " days)|" + i.getId() + "|0");
        }
    }
}
