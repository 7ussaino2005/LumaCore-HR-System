package hrsystem;

import java.awt.Color;

/**
 * Name: RoleTheme
 * Purpose: The three corporate colour themes of the program. Three roles
 * share each theme. The colours live only in this class; UITheme applies
 * them and every screen asks UITheme for its colours.
 *
 * <p>White text on the brand colours was too hard to read for buttons
 * (contrast below 4.5 to 1), so buttons use the darker sidebar colour and
 * the selected blue is slightly darker than the original design value.</p>
 *
 * @author Hussain Alaskari
 * @version 5.0
 */
public enum RoleTheme {

    /** Administration and governance. */
    CHARCOAL("Charcoal Grey", 0x343940, 0x515A65, 0xE5E7EB, 0x7B8795, 0xA9B1BC),
    /** Human resources and finance. */
    OLIVE("Dark Olive", 0x343F32, 0x52634A, 0xE4EBE0, 0x77896B, 0xAEBBA6),
    /** Operations and employees. */
    BLUE("Dusty Blue", 0x465E73, 0x526C82, 0xE5EDF4, 0x8299AD, 0xC9D6E2);

    private final String label;
    private final Color sidebar;
    private final Color selected;
    private final Color sidebarText;
    private final Color accent;
    private final Color heading;

    RoleTheme(String label, int sidebar, int selected, int sidebarText, int accent, int heading) {
        this.label = label;
        this.sidebar = new Color(sidebar);
        this.selected = new Color(selected);
        this.sidebarText = new Color(sidebarText);
        this.accent = new Color(accent);
        this.heading = new Color(heading);
    }

    /**
     * Name: of
     * Purpose: Returns the theme of a role.
     *
     * @param role the role, or null before sign-in
     * @return the theme
     */
    public static RoleTheme of(HrTypes.Role role) {
        if (role == null) {
            return CHARCOAL;
        }
        switch (role) {
            case HR_MANAGER:
            case HR_OFFICER:
            case PAYROLL_OFFICER:
                return OLIVE;
            case DEPARTMENT_MANAGER:
            case INVESTIGATION_OFFICER:
            case EMPLOYEE:
                return BLUE;
            case ADMIN:
            case COMPLIANCE_OFFICER:
            case AUDITOR:
            default:
                return CHARCOAL;
        }
    }

    /** @return theme name */
    public String getLabel() {
        return label;
    }

    /** @return sidebar background, also used for primary buttons */
    public Color getSidebar() {
        return sidebar;
    }

    /** @return background of the selected menu item and of a hovered button */
    public Color getSelected() {
        return selected;
    }

    /** @return text of the menu items */
    public Color getSidebarText() {
        return sidebarText;
    }

    /** @return accent for markers, icons and focus */
    public Color getAccent() {
        return accent;
    }

    /** @return text of the group headings in the sidebar */
    public Color getHeading() {
        return heading;
    }
}
