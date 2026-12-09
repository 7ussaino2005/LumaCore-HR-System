package hrsystem;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * Name: PublicHoliday
 * Purpose: Business-domain class for an official holiday or occasion
 * (Art. 64). Islamic holidays depend on moon sighting, so each holiday
 * records whether HR has confirmed it against the Government
 * announcement.
 *
 * @author Hussain Alaskari
 * @version 3.0
 */
public class PublicHoliday implements Serializable, Comparable<PublicHoliday> {

    private static final long serialVersionUID = 1L;

    private final LocalDate date;
    private final String name;
    private boolean confirmed;

    /**
     * Name: PublicHoliday Constructor
     * Purpose: Creates a holiday.
     *
     * @param date the date
     * @param name the holiday name
     * @param confirmed true if confirmed by an official announcement
     * @throws NullPointerException if date or name is null
     * @throws IllegalArgumentException if the name is blank
     */
    public PublicHoliday(LocalDate date, String name, boolean confirmed) {
        if (date == null || name == null) {
            throw new NullPointerException("Holiday date and name are required.");
        }
        if (name.trim().isEmpty()) {
            throw new IllegalArgumentException("Holiday name is required.");
        }
        this.date = date;
        this.name = name.trim();
        this.confirmed = confirmed;
    }

    /**
     * Name: getDate
     * Purpose: Returns the date.
     *
     * @return the date
     */
    public LocalDate getDate() {
        return date;
    }

    /**
     * Name: getName
     * Purpose: Returns the name.
     *
     * @return the name
     */
    public String getName() {
        return name;
    }

    /**
     * Name: isConfirmed
     * Purpose: Tells whether the date was confirmed officially.
     *
     * @return true if confirmed
     */
    public boolean isConfirmed() {
        return confirmed;
    }

    /**
     * Name: setConfirmed
     * Purpose: Records whether the date was confirmed officially.
     *
     * @param confirmed true if confirmed
     */
    public void setConfirmed(boolean confirmed) {
        this.confirmed = confirmed;
    }

    @Override
    public int compareTo(PublicHoliday other) {
        return date.compareTo(other.date);
    }

    @Override
    public String toString() {
        return name + " (" + HrDates.format(date) + ")";
    }
}
