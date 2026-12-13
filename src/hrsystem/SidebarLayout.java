package hrsystem;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.LayoutManager2;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.AbstractButton;
import javax.swing.BorderFactory;

/**
 * Name: SidebarLayout
 * Purpose: GUI layout manager for the dashboard sidebar. It places the
 * group headings and page buttons at the top and the status line and
 * system buttons (Clean Start, Log out, Save &amp; Exit) at the bottom,
 * and shrinks the button height and font so that every item always fits
 * the window height - no scrollbar and no overlapping text, also when
 * the window is resized.
 *
 * @author Hussain Alaskari
 * @version 3.1
 */
public class SidebarLayout implements LayoutManager2 {

    /** Constraint for a group heading. */
    public static final String HEADING = "heading";
    /** Constraint for the line above the footer. */
    public static final String DIVIDER = "divider";
    /** Constraint for the save-status line. */
    public static final String STATUS = "status";
    /** Constraint for a footer button. */
    public static final String FOOTER = "footer";

    private static final int MAX_BUTTON = 42;
    private static final int MIN_BUTTON = 18;
    private static final int GAP = 2;
    private static final int STATUS_HEIGHT = 18;

    private final Map<Component, String> kinds = new HashMap<>();

    @Override
    public void addLayoutComponent(Component comp, Object constraints) {
        if (constraints instanceof String) {
            kinds.put(comp, (String) constraints);
        }
    }

    @Override
    public void addLayoutComponent(String name, Component comp) {
        if (name != null && !name.isEmpty()) {
            kinds.put(comp, name);
        }
    }

    @Override
    public void removeLayoutComponent(Component comp) {
        kinds.remove(comp);
    }

    @Override
    public Dimension preferredLayoutSize(Container parent) {
        return new Dimension(260, 640);
    }

    @Override
    public Dimension minimumLayoutSize(Container parent) {
        return new Dimension(260, 420);
    }

    @Override
    public Dimension maximumLayoutSize(Container target) {
        return new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE);
    }

    @Override
    public float getLayoutAlignmentX(Container target) {
        return 0f;
    }

    @Override
    public float getLayoutAlignmentY(Container target) {
        return 0f;
    }

    @Override
    public void invalidateLayout(Container target) {
        // nothing cached
    }

    @Override
    public void layoutContainer(Container parent) {
        int width = parent.getWidth();
        int height = parent.getHeight();
        List<Component> top = new ArrayList<>();
        List<Component> footer = new ArrayList<>();
        Component status = null;
        Component divider = null;
        int headings = 0;
        int buttons = 0;
        for (Component c : parent.getComponents()) {
            if (!c.isVisible()) {
                continue;
            }
            String kind = kinds.get(c);
            if (FOOTER.equals(kind)) {
                footer.add(c);
            } else if (STATUS.equals(kind)) {
                status = c;
            } else if (DIVIDER.equals(kind)) {
                divider = c;
            } else {
                top.add(c);
                if (HEADING.equals(kind)) {
                    headings++;
                } else {
                    buttons++;
                }
            }
        }
        int fixed = 10 + 10 + 14 + STATUS_HEIGHT;
        int headingHeight = 24;
        int count = Math.max(1, buttons + footer.size());
        int button = (height - fixed - headings * headingHeight) / count - GAP;
        if (button < 32) {
            headingHeight = button < 24 ? 15 : 18;
            button = (height - fixed - headings * headingHeight) / count - GAP;
        }
        button = Math.max(MIN_BUTTON, Math.min(MAX_BUTTON, button));
        int fontSize = button >= 38 ? 15 : button >= 32 ? 14 : button >= 22 ? 13 : 12;

        int y = 10;
        for (Component c : top) {
            if (HEADING.equals(kinds.get(c))) {
                c.setBounds(12, y, width - 24, headingHeight);
                y += headingHeight;
            } else {
                size(c, button, fontSize);
                c.setBounds(12, y, width - 24, button);
                y += button + GAP;
            }
        }
        int bottom = height - 10;
        for (int i = footer.size() - 1; i >= 0; i--) {
            Component c = footer.get(i);
            size(c, button, fontSize);
            bottom -= button;
            c.setBounds(12, bottom, width - 24, button);
            bottom -= GAP;
        }
        if (status != null) {
            bottom -= STATUS_HEIGHT + 2;
            status.setBounds(26, bottom, width - 40, STATUS_HEIGHT);
        }
        if (divider != null) {
            bottom -= 6;
            divider.setBounds(12, bottom, width - 24, 1);
        }
    }

    /**
     * Name: size
     * Purpose: Adjusts a button's font and padding to its height so the
     * text is never clipped.
     */
    private static void size(Component c, int height, int fontSize) {
        if (!(c instanceof AbstractButton)) {
            return;
        }
        AbstractButton b = (AbstractButton) c;
        if (b.getFont() == null || b.getFont().getSize() != fontSize) {
            b.setFont(UITheme.font(Font.PLAIN, fontSize));
        }
        int pad = Math.max(1, (height - fontSize - 8) / 2);
        b.setBorder(BorderFactory.createEmptyBorder(pad, 16, pad, 12));
    }
}
