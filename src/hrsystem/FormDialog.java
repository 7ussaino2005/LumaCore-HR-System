package hrsystem;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Window;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

/**
 * Name: FormDialog
 * Purpose: GUI class - a reusable data-entry dialog in the style of the
 * application. Fields are added with a fluent API and laid out in two
 * columns; the save action runs the business method and, if it throws,
 * the message is shown inside the dialog so the user can correct the
 * input without losing it.
 *
 * @author Hussain Alaskari
 * @version 3.0
 */
public class FormDialog extends ModalDialog {

    private static final long serialVersionUID = 1L;

    private final Map<String, JComponent> fields = new LinkedHashMap<>();
    private final Map<String, String> labels = new LinkedHashMap<>();
    private final Map<String, javax.swing.JLabel> shownLabels = new LinkedHashMap<>();
    private final Map<String, DatePicker> pickers = new LinkedHashMap<>();
    private final JLabel errorLabel = UITheme.errorLabel();
    private int row;
    private int column;
    private Consumer<FormDialog> saveAction;
    private String successMessage;

    /**
     * Name: FormDialog Constructor
     * Purpose: Creates an empty form.
     *
     * @param parent a component inside the owner window
     * @param title dialog title
     * @param width dialog width in pixels
     */
    public FormDialog(Component parent, String title, int width) {
        super(parent instanceof Window ? (Window) parent : SwingUtilities.getWindowAncestor(parent),
                title, width);
    }

    /**
     * Name: setLabel
     * Purpose: Changes the text above a field while the form is open.
     *
     * @param key field key
     * @param text the new text
     * @param color the colour
     */
    void setLabel(String key, String text, java.awt.Color color) {
        shownLabels.get(key).setText(text);
        shownLabels.get(key).setForeground(color);
    }

    private void place(String key, String label, JComponent field, boolean wide) {
        fields.put(key, field);
        labels.put(key, label);
        if (wide && column == 1) {
            row += 2;
            column = 0;
        }
        int span = wide ? 2 : 1;
        javax.swing.JLabel text = fieldLabel(label);
        shownLabels.put(key, text);
        text.setLabelFor(field);
        addCell(text, column, row, span, row == 0 ? 0 : 14);
        addCell(field, column, row + 1, span, 6);
        if (wide || column == 1) {
            column = 0;
            row += 2;
        } else {
            column = 1;
        }
    }

    /**
     * Name: section
     * Purpose: Adds a section heading across both columns.
     *
     * @param text heading text
     * @return this form
     */
    public FormDialog section(String text) {
        if (column == 1) {
            row += 2;
            column = 0;
        }
        JLabel heading = UITheme.label(text, Font.BOLD, 15, UITheme.TEXT);
        heading.setBorder(javax.swing.BorderFactory.createCompoundBorder(
                javax.swing.BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.BORDER),
                javax.swing.BorderFactory.createEmptyBorder(0, 0, 6, 0)));
        addRow(heading, row, row == 0 ? 0 : 22);
        row++;
        return this;
    }

    /**
     * Name: note
     * Purpose: Adds an explanatory line (e.g. the legal rule that applies).
     *
     * @param text the note
     * @return this form
     */
    public FormDialog note(String text) {
        if (column == 1) {
            row += 2;
            column = 0;
        }
        JLabel label = new JLabel("<html><div style='width:" + (getMinimumSize().width - 90)
                + "px;color:" + UITheme.html(UITheme.TEXT) + "'>" + escape(text) + "</div></html>");
        label.setFont(UITheme.font(Font.PLAIN, 13));
        label.setIcon(SidebarIcon.of(SidebarIcon.ALERT, UITheme.PRIMARY, 16));
        label.setIconTextGap(10);
        label.setOpaque(true);
        label.setBackground(UITheme.INFO_SOFT);
        label.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 12, 10, 12));
        addRow(label, row, 14);
        row++;
        return this;
    }

    /**
     * Name: text
     * Purpose: Adds a text field.
     *
     * @param key field key
     * @param label label
     * @param value initial value
     * @param placeholder hint
     * @return this form
     */
    public FormDialog text(String key, String label, String value, String placeholder) {
        JTextField f = new JTextField(value == null ? "" : value);
        UITheme.styleTextField(f, placeholder, null);
        f.setPreferredSize(new Dimension(220, 44));
        place(key, label, f, false);
        return this;
    }

    /**
     * Name: password
     * Purpose: Adds a masked password field.
     *
     * @param key field key
     * @param label label
     * @return this form
     */
    public FormDialog password(String key, String label) {
        javax.swing.JPasswordField f = new javax.swing.JPasswordField();
        UITheme.styleTextField(f, "", null);
        f.setPreferredSize(new Dimension(440, 44));
        place(key, label, f, true);
        return this;
    }

    /**
     * Name: getSecret
     * Purpose: Returns the exact text of a password field (not trimmed).
     *
     * @param key field key
     * @return the password
     */
    public String getSecret(String key) {
        JComponent c = fields.get(key);
        return c instanceof javax.swing.JPasswordField ? new String(((javax.swing.JPasswordField) c).getPassword())
                : getText(key);
    }

    /**
     * Name: wideText
     * Purpose: Adds a full-width text field.
     *
     * @param key field key
     * @param label label
     * @param value initial value
     * @param placeholder hint
     * @return this form
     */
    public FormDialog wideText(String key, String label, String value, String placeholder) {
        JTextField f = new JTextField(value == null ? "" : value);
        UITheme.styleTextField(f, placeholder, null);
        f.setPreferredSize(new Dimension(440, 44));
        place(key, label, f, true);
        return this;
    }

    /**
     * Name: date
     * Purpose: Adds a date field (dd/MM/yyyy).
     *
     * @param key field key
     * @param label label
     * @param value initial date or null
     * @return this form
     */
    public FormDialog date(String key, String label, LocalDate value) {
        DatePicker picker = new DatePicker(value);
        pickers.put(key, picker);
        place(key, label, picker, false);
        fields.put(key, picker.getField());
        return this;
    }

    /**
     * Name: dateRange
     * Purpose: Limits the dates the calendar of a date field allows.
     *
     * @param key field key of a date field
     * @param earliest earliest date, or null
     * @param latest latest date, or null
     * @return this form
     */
    public FormDialog dateRange(String key, LocalDate earliest, LocalDate latest) {
        DatePicker picker = pickers.get(key);
        if (picker != null) {
            picker.setRange(earliest, latest);
        }
        return this;
    }

    /**
     * Name: time
     * Purpose: Adds a time field (HH:mm).
     *
     * @param key field key
     * @param label label
     * @param value initial time or null
     * @return this form
     */
    public FormDialog time(String key, String label, LocalTime value) {
        return text(key, label, value == null ? "" : value.toString(), "hh:mm");
    }

    /**
     * Name: number
     * Purpose: Adds a numeric field.
     *
     * @param key field key
     * @param label label
     * @param value initial value
     * @return this form
     */
    public FormDialog number(String key, String label, double value) {
        return text(key, label, LegalRule.format(value), "0");
    }

    /**
     * Name: area
     * Purpose: Adds a multi-line text area across both columns.
     *
     * @param key field key
     * @param label label
     * @param value initial text
     * @param placeholder hint
     * @return this form
     */
    public FormDialog area(String key, String label, String value, String placeholder) {
        JTextArea a = new JTextArea(value == null ? "" : value, 3, 30);
        UITheme.styleTextArea(a, placeholder);
        JScrollPane scroll = new JScrollPane(a);
        scroll.setBorder(null);
        scroll.setPreferredSize(new Dimension(440, 84));
        fields.put(key, a);
        labels.put(key, label);
        if (column == 1) {
            row += 2;
            column = 0;
        }
        addCell(fieldLabel(label), 0, row, 2, row == 0 ? 0 : 14);
        addCell(scroll, 0, row + 1, 2, 6);
        row += 2;
        return this;
    }

    /**
     * Name: bigArea
     * Purpose: Adds a tall multi-line text area for long descriptions
     * (complaints, statements, findings).
     *
     * @param key field key
     * @param label label
     * @param value initial text
     * @param placeholder hint
     * @return this form
     */
    public FormDialog bigArea(String key, String label, String value, String placeholder) {
        area(key, label, value, placeholder);
        JTextArea a = (JTextArea) fields.get(key);
        a.setRows(9);
        java.awt.Container scroll = a.getParent() == null ? null : a.getParent().getParent();
        if (scroll instanceof JScrollPane) {
            scroll.setPreferredSize(new Dimension(440, 190));
        }
        return this;
    }

    /**
     * Name: combo
     * Purpose: Adds a drop-down list.
     *
     * @param key field key
     * @param label label
     * @param items the choices
     * @param selected initially selected item (may be null)
     * @param <T> item type
     * @return this form
     */
    public <T> FormDialog combo(String key, String label, List<T> items, T selected) {
        JComboBox<T> c = new JComboBox<>();
        for (T item : items) {
            c.addItem(item);
        }
        if (selected != null) {
            c.setSelectedItem(selected);
        }
        UITheme.styleComboBox(c, "Select...");
        c.setPreferredSize(new Dimension(220, 44));
        place(key, label, c, false);
        return this;
    }

    /**
     * Name: check
     * Purpose: Adds a check box across both columns.
     *
     * @param key field key
     * @param label text
     * @param value initial value
     * @return this form
     */
    public FormDialog check(String key, String label, boolean value) {
        JCheckBox box = new JCheckBox(label, value);
        UITheme.styleCheck(box);
        box.setOpaque(false);
        fields.put(key, box);
        labels.put(key, label);
        if (column == 1) {
            row += 2;
            column = 0;
        }
        addRow(box, row, 12);
        row++;
        return this;
    }

    /**
     * Name: field
     * Purpose: Returns the component of a field (to add listeners).
     *
     * @param key field key
     * @return the component
     */
    public JComponent field(String key) {
        return fields.get(key);
    }

    /**
     * Name: getText
     * Purpose: Returns the trimmed text of a field.
     *
     * @param key field key
     * @return the text
     */
    public String getText(String key) {
        JComponent c = fields.get(key);
        if (c instanceof JTextArea) {
            return ((JTextArea) c).getText().trim();
        }
        return ((JTextField) c).getText().trim();
    }

    /**
     * Name: getDate
     * Purpose: Reads a required date.
     *
     * @param key field key
     * @return the date
     * @throws IllegalArgumentException if empty or invalid
     */
    public LocalDate getDate(String key) {
        String t = getText(key);
        if (t.isEmpty()) {
            throw new IllegalArgumentException(labels.get(key) + " is required.");
        }
        try {
            return HrDates.parse(t);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(labels.get(key) + ": enter a date as dd/mm/yyyy.");
        }
    }

    /**
     * Name: getOptionalDate
     * Purpose: Reads an optional date.
     *
     * @param key field key
     * @return the date or null
     */
    public LocalDate getOptionalDate(String key) {
        return getText(key).isEmpty() ? null : getDate(key);
    }

    /**
     * Name: getTime
     * Purpose: Reads an optional time.
     *
     * @param key field key
     * @return the time or null
     */
    public LocalTime getTime(String key) {
        String t = getText(key);
        if (t.isEmpty()) {
            return null;
        }
        try {
            return HrDates.parseTime(t);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(labels.get(key) + ": enter a time as hh:mm.");
        }
    }

    /**
     * Name: getNumber
     * Purpose: Reads a number (empty counts as 0).
     *
     * @param key field key
     * @return the number
     */
    public double getNumber(String key) {
        String t = getText(key).replace(",", "");
        if (t.isEmpty()) {
            return 0;
        }
        try {
            double v = Double.parseDouble(t);
            if (Double.isNaN(v) || Double.isInfinite(v)) {
                throw new NumberFormatException();
            }
            return v;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(labels.get(key) + " must be a number.");
        }
    }

    /**
     * Name: getInt
     * Purpose: Reads a whole number.
     *
     * @param key field key
     * @return the number
     */
    public int getInt(String key) {
        double v = getNumber(key);
        if (v != Math.rint(v)) {
            throw new IllegalArgumentException(labels.get(key) + " must be a whole number.");
        }
        return (int) v;
    }

    /**
     * Name: getChoice
     * Purpose: Returns the selected item of a drop-down list.
     *
     * @param key field key
     * @param <T> item type
     * @return the selected item (may be null)
     */
    @SuppressWarnings("unchecked")
    public <T> T getChoice(String key) {
        return (T) ((JComboBox<?>) fields.get(key)).getSelectedItem();
    }

    /**
     * Name: isChecked
     * Purpose: Returns the state of a check box.
     *
     * @param key field key
     * @return true if ticked
     */
    public boolean isChecked(String key) {
        return ((JCheckBox) fields.get(key)).isSelected();
    }

    /**
     * Name: onSave
     * Purpose: Sets the action of the Save button.
     *
     * @param saveText text of the button
     * @param success message shown after saving, or null to just close
     * @param action the work to do; exceptions are shown in the dialog
     * @return this form
     */
    public FormDialog onSave(String saveText, String success, Consumer<FormDialog> action) {
        this.saveAction = action;
        this.successMessage = success;
        if (column == 1) {
            row += 2;
            column = 0;
        }
        addRow(errorLabel, row++, 12);
        JButton cancel = UITheme.button("Cancel", UITheme.ButtonStyle.SECONDARY);
        cancel.addActionListener(e -> dispose());
        JButton save = UITheme.button(saveText, UITheme.ButtonStyle.PRIMARY);
        save.addActionListener(e -> save());
        addFooterButton(cancel);
        addFooterButton(save);
        saveWithKeyboard(save);
        getRootPane().setDefaultButton(save);
        return this;
    }

    private void save() {
        try {
            saveAction.accept(this);
            if (successMessage != null) {
                showSuccess(successMessage);
            } else {
                setConfirmed(true);
                dispose();
            }
        } catch (RuntimeException exception) {
            String message = exception.getMessage() == null ? exception.toString() : exception.getMessage();
            UITheme.showError(errorLabel, message);
            errorLabel.setText("<html><div style='width:" + (getMinimumSize().width - 110) + "px'>"
                    + escape(message) + "</div></html>");
            fitToScreen();
        }
    }
}
