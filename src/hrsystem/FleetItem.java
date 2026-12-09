package hrsystem;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Name: FleetItem
 * Purpose: Architecture-domain class for one company vehicle (car or
 * motorbike) or fuel card. Who held it and when is kept in
 * {@link Assignment} records, so the full hand-over history is available
 * even after the item is retired. Card numbers are stored in full only so
 * HR can match statements; screens show the last four digits.
 *
 * @author Hussain Alaskari
 * @version 4.0
 */
public class FleetItem implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Kind of item. */
    public enum Kind {
        CAR("Car", true), MOTORBIKE("Motorbike", true), FUEL_CARD("Fuel card", false);

        private final String label;
        private final boolean vehicle;

        Kind(String label, boolean vehicle) {
            this.label = label;
            this.vehicle = vehicle;
        }

        /** @return true for cars and motorbikes */
        public boolean isVehicle() {
            return vehicle;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** Current state. */
    public enum Status {
        AVAILABLE("Available"), ASSIGNED("Assigned"), MAINTENANCE("In maintenance"), RETIRED("Retired");

        private final String label;

        Status(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** One period during which an employee held the item. */
    public static class Assignment implements Serializable {

        private static final long serialVersionUID = 1L;

        private final int itemId;
        private final int employeeId;
        private final LocalDate from;
        private final LocalDate expectedReturn;
        private final int odometerOut;
        private final String conditionOut;
        private final String issuedBy;
        private final LocalDateTime recordedAt;
        private LocalDate returned;
        private int odometerIn;
        private String conditionIn;
        private String receivedBy;

        Assignment(int itemId, int employeeId, LocalDate from, LocalDate expectedReturn, int odometerOut,
                String conditionOut, String issuedBy) {
            this.itemId = itemId;
            this.employeeId = employeeId;
            this.from = from;
            this.expectedReturn = expectedReturn;
            this.odometerOut = odometerOut;
            this.conditionOut = conditionOut;
            this.issuedBy = issuedBy;
            this.recordedAt = HrDates.now();
        }

        void close(LocalDate returned, int odometerIn, String conditionIn, String receivedBy) {
            this.returned = returned;
            this.odometerIn = odometerIn;
            this.conditionIn = conditionIn;
            this.receivedBy = receivedBy;
        }

        public int getItemId() {
            return itemId;
        }

        public int getEmployeeId() {
            return employeeId;
        }

        public LocalDate getFrom() {
            return from;
        }

        public LocalDate getExpectedReturn() {
            return expectedReturn;
        }

        public int getOdometerOut() {
            return odometerOut;
        }

        public String getConditionOut() {
            return conditionOut == null ? "" : conditionOut;
        }

        public String getIssuedBy() {
            return issuedBy;
        }

        public LocalDateTime getRecordedAt() {
            return recordedAt;
        }

        public LocalDate getReturned() {
            return returned;
        }

        public boolean isOpen() {
            return returned == null;
        }

        public int getOdometerIn() {
            return odometerIn;
        }

        public String getConditionIn() {
            return conditionIn == null ? "" : conditionIn;
        }

        public String getReceivedBy() {
            return receivedBy;
        }

        /** @return true if the expected return date has passed */
        public boolean isOverdue() {
            return returned == null && expectedReturn != null && expectedReturn.isBefore(HrDates.today());
        }
    }

    private final int id;
    private final Kind kind;
    private String identifier;
    private String description;
    private int year;
    private String provider;
    private LocalDate registrationExpiry;
    private LocalDate insuranceExpiry;
    private double monthlyLimit;
    private Status status = Status.AVAILABLE;
    private String notes;
    private final LocalDateTime createdAt;

    FleetItem(int id, Kind kind, String identifier) {
        this.id = id;
        this.kind = kind;
        this.identifier = identifier;
        this.createdAt = HrDates.now();
    }

    void setDetails(String identifier, String description, int year, String provider, LocalDate registrationExpiry,
            LocalDate insuranceExpiry, double monthlyLimit, String notes) {
        this.identifier = identifier;
        this.description = description;
        this.year = year;
        this.provider = provider;
        this.registrationExpiry = registrationExpiry;
        this.insuranceExpiry = insuranceExpiry;
        this.monthlyLimit = monthlyLimit;
        this.notes = notes;
    }

    void setStatus(Status status) {
        this.status = status;
    }

    public int getId() {
        return id;
    }

    public Kind getKind() {
        return kind;
    }

    /** @return plate number or full card number (normalised) */
    public String getIdentifier() {
        return identifier;
    }

    /**
     * Name: getDisplayId
     * Purpose: Plate number, or the card number masked to its last four
     * digits.
     *
     * @return text for screens and lists
     */
    public String getDisplayId() {
        if (kind == Kind.FUEL_CARD && identifier != null && identifier.length() > 4) {
            return "**** " + identifier.substring(identifier.length() - 4);
        }
        return identifier;
    }

    public String getDescription() {
        return description == null ? "" : description;
    }

    public int getYear() {
        return year;
    }

    /** @return fuel card provider or vehicle insurer */
    public String getProvider() {
        return provider == null ? "" : provider;
    }

    /** @return registration expiry (vehicles) or card expiry (fuel cards) */
    public LocalDate getRegistrationExpiry() {
        return registrationExpiry;
    }

    public LocalDate getInsuranceExpiry() {
        return insuranceExpiry;
    }

    /** @return monthly fuel limit in BHD (fuel cards) */
    public double getMonthlyLimit() {
        return monthlyLimit;
    }

    public Status getStatus() {
        return status;
    }

    public String getNotes() {
        return notes == null ? "" : notes;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /**
     * Name: getNextExpiry
     * Purpose: The earliest of the registration / card and insurance
     * expiry dates.
     *
     * @return date or null
     */
    public LocalDate getNextExpiry() {
        if (registrationExpiry == null) {
            return insuranceExpiry;
        }
        if (insuranceExpiry == null) {
            return registrationExpiry;
        }
        return registrationExpiry.isBefore(insuranceExpiry) ? registrationExpiry : insuranceExpiry;
    }

    /** @return true if a required expiry date has passed */
    public boolean isExpired() {
        LocalDate next = getNextExpiry();
        return next != null && next.isBefore(HrDates.today());
    }

    @Override
    public String toString() {
        return kind + " " + getDisplayId() + (getDescription().isEmpty() ? "" : " - " + getDescription());
    }
}
