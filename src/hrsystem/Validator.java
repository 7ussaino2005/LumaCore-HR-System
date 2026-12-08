package hrsystem;

/**
 * Name: Validator
 * Purpose: Foundation-domain class containing the validation rules
 * shared by the business classes (which throw exceptions on bad data)
 * and the user interface (which shows friendly inline messages).
 * Every method returns null when the value is valid, or an error
 * message describing the problem.
 *
 * @author Hussain Alaskari
 * @version 2.0
 */
public final class Validator {

    /** Maximum length of a first or last name. */
    public static final int MAX_NAME_LENGTH = 40;

    /** Maximum length of an address. */
    public static final int MAX_ADDRESS_LENGTH = 120;

    /** Maximum length of a department name or location. */
    public static final int MAX_DEPARTMENT_TEXT = 60;

    /**
     * Name: Validator Constructor
     * Purpose: Private constructor - utility class.
     */
    private Validator() {
    }

    /**
     * Name: checkPersonName
     * Purpose: Validates a first name or last name. Names may contain
     * letters, spaces, hyphens, apostrophes and full stops.
     *
     * @param value the name entered
     * @param fieldName the field label used in the message,
     * e.g. "First name"
     * @return null if valid, otherwise an error message
     */
    public static String checkPersonName(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            return fieldName + " is required";
        }
        String name = value.trim();
        if (name.length() > MAX_NAME_LENGTH) {
            return fieldName + " must be " + MAX_NAME_LENGTH
                    + " characters or fewer";
        }
        if (!name.matches("[\\p{L} .'\\-]+") || !name.matches(".*\\p{L}.*")) {
            return fieldName + " may only contain letters";
        }
        return null;
    }

    /**
     * Name: checkGender
     * Purpose: Validates a gender code.
     *
     * @param gender the gender character
     * @return null if the gender is M or F, otherwise an error message
     */
    public static String checkGender(char gender) {
        char upper = Character.toUpperCase(gender);
        if (upper != 'M' && upper != 'F') {
            return "Gender is required";
        }
        return null;
    }

    /**
     * Name: checkAddress
     * Purpose: Validates a living address.
     *
     * @param value the address entered
     * @return null if valid, otherwise an error message
     */
    public static String checkAddress(String value) {
        if (value == null || value.trim().isEmpty()) {
            return "Address is required";
        }
        String address = normaliseSpaces(value);
        if (address.length() < 5) {
            return "Please enter a complete address";
        }
        if (address.length() > MAX_ADDRESS_LENGTH) {
            return "Address must be " + MAX_ADDRESS_LENGTH
                    + " characters or fewer";
        }
        return null;
    }

    /**
     * Name: checkPayLevel
     * Purpose: Validates a pay level.
     *
     * @param level the pay level
     * @return null if valid, otherwise an error message
     */
    public static String checkPayLevel(int level) {
        if (!PayScale.isValidLevel(level)) {
            return "Valid pay level is required";
        }
        return null;
    }

    /**
     * Name: checkDepartmentName
     * Purpose: Validates a department name.
     *
     * @param value the department name entered
     * @return null if valid, otherwise an error message
     */
    public static String checkDepartmentName(String value) {
        return checkDepartmentText(value, "Department name");
    }

    /**
     * Name: checkLocation
     * Purpose: Validates a department location.
     *
     * @param value the location entered
     * @return null if valid, otherwise an error message
     */
    public static String checkLocation(String value) {
        return checkDepartmentText(value, "Location");
    }

    /**
     * Name: checkDepartmentText
     * Purpose: Shared rule for department names and locations:
     * required, 2 to 60 characters, must contain a letter and only
     * use letters, digits, spaces and simple punctuation.
     *
     * @param value the text entered
     * @param fieldName the field label used in the message
     * @return null if valid, otherwise an error message
     */
    private static String checkDepartmentText(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            return fieldName + " is required";
        }
        String text = normaliseSpaces(value);
        if (text.length() < 2) {
            return fieldName + " is too short";
        }
        if (text.length() > MAX_DEPARTMENT_TEXT) {
            return fieldName + " must be " + MAX_DEPARTMENT_TEXT
                    + " characters or fewer";
        }
        if (!text.matches("[\\p{L}0-9 &.,'()/\\-]+") || !text.matches(".*\\p{L}.*")) {
            return fieldName + " contains invalid characters";
        }
        return null;
    }

    /**
     * Name: normaliseSpaces
     * Purpose: Trims text and collapses line breaks and repeated
     * spaces into single spaces (the data files store one item per
     * line, so values must not contain line breaks).
     *
     * @param value the text to clean
     * @return the cleaned text, or an empty string if value is null
     */
    public static String normaliseSpaces(String value) {
        if (value == null) {
            return "";
        }
        return value.replaceAll("\\s*[\\r\\n]+\\s*", ", ")
                .replaceAll("\\s+", " ").trim();
    }
}
