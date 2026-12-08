package hrsystem;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableCellRenderer;

/**
 * Name: DepartmentsPanel
 * Purpose: Application-domain screen listing all departments, matching
 * the "Departments" design: an "Add Department" button (Req-2), a
 * search box and a table showing each department, its head and its
 * number of employees. Clicking a row opens the department details.
 *
 * @author Hussain Alaskari
 * @version 2.0
 */
public class DepartmentsPanel extends PagePanel {

    private static final long serialVersionUID = 1L;

    /** Column captions. */
    private static final String[] COLUMNS = {"Department", "Department Head", "Employees"};

    private final JTextField searchField = new JTextField();
    private final DepartmentTableModel model = new DepartmentTableModel();
    private final StyledTable table = new StyledTable(model, 76);
    private final JLabel summaryLabel = UITheme.label(" ", Font.PLAIN, 14,
            UITheme.TEXT_MUTED);

    /**
     * Name: DepartmentsPanel Constructor
     * Purpose: Builds the department list screen.
     *
     * @param navigator object used for navigation and saving
     */
    public DepartmentsPanel(PageNavigator navigator) {
        super(navigator, "Departments");
        JButton add = actionButton("Add Department", SidebarIcon.PLUS,
                UITheme.ButtonStyle.PRIMARY);
        add.addActionListener(e -> addDepartment());
        addAction(add);

        CardPanel card = new CardPanel(new BorderLayout());
        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.setOpaque(false);
        toolbar.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        UITheme.styleTextField(searchField, "Search departments...",
                SidebarIcon.of(SidebarIcon.SEARCH, UITheme.PLACEHOLDER, 18));
        searchField.setPreferredSize(new Dimension(300, 46));
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                refresh();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                refresh();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                refresh();
            }
        });
        toolbar.add(searchField, BorderLayout.CENTER);
        card.add(toolbar, BorderLayout.NORTH);

        TableCellRenderer renderer = this::renderCell;
        for (int i = 0; i < COLUMNS.length; i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(renderer);
        }
        table.getColumnModel().getColumn(0).setPreferredWidth(420);
        table.getColumnModel().getColumn(1).setPreferredWidth(320);
        table.getColumnModel().getColumn(2).setPreferredWidth(180);
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int row = table.rowAtPoint(e.getPoint());
                if (row >= 0 && SwingUtilities.isLeftMouseButton(e)) {
                    getNavigator().showDepartmentDetails(model.getDepartment(row));
                }
            }
        });
        JScrollPane scroll = new JScrollPane(table);
        UITheme.styleScrollPane(scroll, UITheme.SURFACE);
        scroll.setBorder(BorderFactory.createMatteBorder(1, 0, 1, 0, UITheme.BORDER));
        card.add(scroll, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createEmptyBorder(16, 30, 18, 20));
        footer.add(summaryLabel, BorderLayout.WEST);
        card.add(footer, BorderLayout.SOUTH);

        getContent().add(card, BorderLayout.CENTER);
    }

    /**
     * Name: refresh
     * Purpose: Reloads the department list using the search text.
     */
    @Override
    public void refresh() {
        List<Department> found = getSystem().searchDepartments(searchField.getText());
        model.setDepartments(found);
        int total = getSystem().getDepartments().size();
        summaryLabel.setText(found.isEmpty() ? "No departments found"
                : "Showing " + found.size() + " of " + total + " departments  -  "
                + getSystem().getEmployees().size() + " employees in total");
    }

    /**
     * Name: addDepartment
     * Purpose: Opens the Add Department dialog and saves the result.
     */
    private void addDepartment() {
        DepartmentFormDialog dialog = new DepartmentFormDialog(
                SwingUtilities.getWindowAncestor(this), getSystem(), null);
        if (dialog.open()) {
            getNavigator().dataChanged();
        }
    }

    /**
     * Name: renderCell
     * Purpose: Draws one cell of the department table.
     *
     * @param t the table
     * @param value the cell value (unused)
     * @param selected whether the row is selected
     * @param focus whether the cell has focus
     * @param row the row
     * @param column the column
     * @return the component that draws the cell
     */
    private Component renderCell(JTable t, Object value, boolean selected,
            boolean focus, int row, int column) {
        Department department = model.getDepartment(row);
        switch (column) {
            case 0:
                return StyledTable.textCell(table, row,
                        new AvatarIcon(SidebarIcon.of(SidebarIcon.USERS,
                                UITheme.PRIMARY, 24), 48, UITheme.PRIMARY_SOFT),
                        department.getName(), department.getFormattedId() + "  -  "
                        + department.getLocation(), UITheme.TEXT);
            case 1:
                Employee head = department.getHead();
                return head == null
                        ? StyledTable.textCell(table, row, null, "No head assigned",
                                "Department Head", UITheme.PLACEHOLDER)
                        : StyledTable.textCell(table, row, null, head.getFullName(),
                                "Department Head", UITheme.TEXT);
            default:
                return StyledTable.textCell(table, row, null,
                        String.valueOf(department.getEmployeeCount()),
                        department.getEmployeeCount() == 1 ? "Employee" : "Employees",
                        UITheme.TEXT);
        }
    }

    /**
     * Name: DepartmentTableModel
     * Purpose: Table model holding the departments shown.
     */
    private static final class DepartmentTableModel extends AbstractTableModel {
        private static final long serialVersionUID = 1L;
        private List<Department> rows = new ArrayList<>();

        void setDepartments(List<Department> departments) {
            rows = new ArrayList<>(departments);
            fireTableDataChanged();
        }

        Department getDepartment(int row) {
            return rows.get(row);
        }

        @Override
        public int getRowCount() {
            return rows.size();
        }

        @Override
        public int getColumnCount() {
            return COLUMNS.length;
        }

        @Override
        public String getColumnName(int column) {
            return COLUMNS[column];
        }

        @Override
        public Object getValueAt(int row, int column) {
            return rows.get(row);
        }
    }
}
