package hrsystem;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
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
 * Name: EmployeesPanel
 * Purpose: Application-domain screen listing all employees, matching
 * the "Employees" design. It has an "Add Employee" button, a search
 * box, a department filter drop-down, a sortable table (employee,
 * ID, department and annual pay) and page-by-page navigation.
 * Clicking a row opens that employee's details.
 *
 * @author Hussain Alaskari
 * @version 2.0
 */
public class EmployeesPanel extends PagePanel {

    private static final long serialVersionUID = 1L;

    /** Number of employees shown on one page of the table. */
    private static final int PAGE_SIZE = 8;

    /** Column captions. */
    private static final String[] COLUMNS = {"Employee", "ID", "Department", "Nationality", "Annual Pay"};

    private final JTextField searchField = new JTextField();
    private final JComboBox<Department> departmentFilter = new JComboBox<>();
    private final EmployeeTableModel model = new EmployeeTableModel();
    private final StyledTable table = new StyledTable(model, 72);
    private final JLabel summaryLabel = UITheme.label(" ", Font.PLAIN, 14,
            UITheme.TEXT_MUTED);
    private final JPanel pager = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));

    /** Employees matching the search and filter, in display order. */
    private List<Employee> matches = new ArrayList<>();

    /** Current page, starting at 0. */
    private int page;

    /** Column the list is sorted by. */
    private int sortColumn = 1;

    /** True for ascending sort order. */
    private boolean ascending = true;

    /** True while the filter drop-down is being refilled. */
    private boolean updatingFilter;

    /**
     * Name: EmployeesPanel Constructor
     * Purpose: Builds the employee list screen.
     *
     * @param navigator object used for navigation and saving
     */
    public EmployeesPanel(PageNavigator navigator) {
        super(navigator, "Employees");
        JButton add = actionButton("Add Employee", SidebarIcon.PLUS,
                UITheme.ButtonStyle.PRIMARY);
        add.addActionListener(e -> addEmployee());
        addAction(gate(add, UserAccount.Permission.ADD_EMPLOYEES));

        CardPanel card = new CardPanel(new BorderLayout());

        // Toolbar: search and department filter
        JPanel toolbar = new JPanel(new BorderLayout(16, 0));
        toolbar.setOpaque(false);
        toolbar.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        UITheme.styleTextField(searchField, "Search employees by name, ID or address...",
                SidebarIcon.of(SidebarIcon.SEARCH, UITheme.PLACEHOLDER, 18));
        searchField.setPreferredSize(new Dimension(300, 46));
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                applyFilter(true);
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                applyFilter(true);
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                applyFilter(true);
            }
        });
        toolbar.add(searchField, BorderLayout.CENTER);
        UITheme.styleComboBox(departmentFilter, "All Departments");
        departmentFilter.setPreferredSize(new Dimension(230, 46));
        departmentFilter.addActionListener(e -> {
            if (!updatingFilter) {
                applyFilter(true);
            }
        });
        toolbar.add(departmentFilter, BorderLayout.EAST);
        card.add(toolbar, BorderLayout.NORTH);

        // Table
        TableCellRenderer renderer = this::renderCell;
        for (int i = 0; i < COLUMNS.length; i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(renderer);
        }
        table.getColumnModel().getColumn(0).setPreferredWidth(340);
        table.getColumnModel().getColumn(1).setPreferredWidth(120);
        table.getColumnModel().getColumn(2).setPreferredWidth(230);
        table.getColumnModel().getColumn(3).setPreferredWidth(170);
        table.getColumnModel().getColumn(4).setPreferredWidth(160);
        table.onOpen(row -> getNavigator().showEmployeeDetails(model.getEmployee(row)));
        EasyClick.onEvery(table.getTableHeader(), e -> {
            int column = table.columnAtPoint(e.getPoint());
            if (column >= 0) {
                ascending = column == sortColumn ? !ascending : true;
                sortColumn = column;
                applyFilter(false);
            }
        });
        table.getTableHeader().setToolTipText("Click a column title to sort");
        JScrollPane scroll = new JScrollPane(table);
        UITheme.styleScrollPane(scroll, UITheme.SURFACE);
        scroll.setBorder(BorderFactory.createMatteBorder(1, 0, 1, 0, UITheme.BORDER));
        card.add(scroll, BorderLayout.CENTER);

        // Footer: result summary and page buttons
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createEmptyBorder(16, 30, 18, 20));
        footer.add(summaryLabel, BorderLayout.WEST);
        pager.setOpaque(false);
        footer.add(pager, BorderLayout.EAST);
        card.add(footer, BorderLayout.SOUTH);

        getContent().add(card, BorderLayout.CENTER);
    }

    /**
     * Name: refresh
     * Purpose: Reloads the department filter and the employee list.
     */
    @Override
    public void refresh() {
        Object selected = departmentFilter.getSelectedItem();
        updatingFilter = true;
        departmentFilter.removeAllItems();
        departmentFilter.addItem(null);
        for (Department department : getSystem().getDepartmentsInScope()) {
            departmentFilter.addItem(department);
        }
        departmentFilter.setSelectedItem(
                getSystem().getDepartmentsInScope().contains(selected) ? selected : null);
        updatingFilter = false;
        applyFilter(false);
    }

    /**
     * Name: applyFilter
     * Purpose: Re-runs the search, sorts the results and redraws the
     * current page.
     *
     * @param resetPage true to go back to the first page
     */
    private void applyFilter(boolean resetPage) {
        HrSystem system = getSystem();
        matches = system.searchEmployees(searchField.getText(),
                (Department) departmentFilter.getSelectedItem());
        if (system.isDepartmentScoped()) {
            matches.removeIf(e -> !system.isInScope(e.getEmployeeId()));
        }
        Comparator<Employee> order;
        switch (sortColumn) {
            case 0:
                order = Comparator.comparing((Employee e) -> e.getFullName().toLowerCase());
                break;
            case 2:
                order = Comparator.comparing((Employee e) -> {
                    Department d = system.getDepartmentOf(e);
                    return d == null ? "" : d.getName().toLowerCase();
                });
                break;
            case 3:
                order = Comparator.comparing((Employee e) -> nationalityText(e));
                break;
            case 4:
                order = can(UserAccount.Permission.VIEW_SALARY) ? Comparator.comparingInt(Employee::getPayLevel)
                        : Comparator.comparingInt(Employee::getEmployeeId);
                break;
            case 1:
            default:
                order = Comparator.comparingInt(Employee::getEmployeeId);
                break;
        }
        order = order.thenComparingInt(Employee::getEmployeeId);
        matches.sort(ascending ? order : order.reversed());
        table.setSortIndicator(sortColumn, ascending);
        if (resetPage) {
            page = 0;
        }
        showPage(page);
    }

    /**
     * Name: showPage
     * Purpose: Displays one page of the matching employees and updates
     * the summary text and page buttons.
     *
     * @param requested page number starting at 0
     */
    private void showPage(int requested) {
        int pages = Math.max(1, (matches.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        page = Math.max(0, Math.min(requested, pages - 1));
        int from = page * PAGE_SIZE;
        int to = Math.min(matches.size(), from + PAGE_SIZE);
        model.setEmployees(matches.subList(from, to));

        if (matches.isEmpty()) {
            summaryLabel.setText("No employees found");
        } else {
            summaryLabel.setText("Showing " + (from + 1) + " to " + to + " of "
                    + matches.size() + " results");
        }
        buildPager(pages);
    }

    /**
     * Name: buildPager
     * Purpose: Creates the Previous / page number / Next buttons. At
     * most five page numbers are shown around the current page.
     *
     * @param pages total number of pages
     */
    private void buildPager(int pages) {
        pager.removeAll();
        JButton previous = pagerButton("Previous", page - 1);
        previous.setEnabled(page > 0);
        pager.add(previous);
        int first = Math.max(0, Math.min(page - 2, pages - 5));
        int last = Math.min(pages - 1, first + 4);
        for (int p = first; p <= last; p++) {
            JButton number = pagerButton(String.valueOf(p + 1), p);
            number.setSelected(p == page);
            number.setBorder(BorderFactory.createEmptyBorder(10, 4, 10, 4));
            number.setPreferredSize(new Dimension(42, 42));
            pager.add(number);
        }
        JButton next = pagerButton("Next", page + 1);
        next.setEnabled(page < pages - 1);
        pager.add(next);
        pager.revalidate();
        pager.repaint();
    }

    /**
     * Name: pagerButton
     * Purpose: Creates one pagination button.
     *
     * @param text button text
     * @param target page shown when clicked
     * @return the button
     */
    private JButton pagerButton(String text, int target) {
        JButton button = UITheme.button(text, UITheme.ButtonStyle.OUTLINE);
        button.setPreferredSize(new Dimension(
                Math.max(42, button.getPreferredSize().width), 42));
        button.addActionListener(e -> showPage(target));
        return button;
    }

    /**
     * Name: addEmployee
     * Purpose: Opens the Add Employee dialog and saves the result.
     */
    private void addEmployee() {
        EmployeeFormDialog dialog = new EmployeeFormDialog(
                SwingUtilities.getWindowAncestor(this), getSystem(), null,
                (Department) departmentFilter.getSelectedItem());
        if (dialog.open()) {
            getNavigator().dataChanged();
        }
    }

    /**
     * Name: renderCell
     * Purpose: Draws one table cell (avatar and name, ID, department
     * badge or annual pay).
     *
     * @param t the table
     * @param value the cell value (unused - the row's employee is used)
     * @param selected whether the row is selected
     * @param focus whether the cell has focus
     * @param row the row
     * @param column the column
     * @return the component that draws the cell
     */
    private Component renderCell(JTable t, Object value, boolean selected,
            boolean focus, int row, int column) {
        Employee employee = model.getEmployee(row);
        switch (column) {
            case 0:
                return StyledTable.textCell(table, row,
                        AvatarPainter.of(getSystem().findAccountOf(employee.getEmployeeId()),
                                employee.getFullName(), 46),
                        employee.getFullName(), employee.getAddress(), UITheme.TEXT);
            case 1:
                return StyledTable.textCell(table, row, null,
                        employee.getFormattedId(), null, UITheme.TEXT);
            case 2:
                Department department = getSystem().getDepartmentOf(employee);
                if (department == null) {
                    return StyledTable.badgeCell(table, row, new StyledTable.Badge(
                            "Unassigned", UITheme.NEUTRAL_SOFT, UITheme.TEXT_MUTED));
                }
                StyledTable.Badge name = new StyledTable.Badge(department.getName(),
                        UITheme.SUCCESS_SOFT, UITheme.SUCCESS_TEXT);
                if (department.isHead(employee)) {
                    return StyledTable.badgeCell(table, row, name, new StyledTable.Badge(
                            "Head", UITheme.PRIMARY_SOFT, UITheme.PRIMARY));
                }
                return StyledTable.badgeCell(table, row, name);
            case 3:
                HrTypes.Nationality group = employee.getProfile().getNationality();
                if (group == null) {
                    return StyledTable.badgeCell(table, row, Badges.of("Not set", Badges.AMBER));
                }
                return StyledTable.badgeCell(table, row, Badges.of(nationalityText(employee),
                        group == HrTypes.Nationality.BAHRAINI ? Badges.RED
                        : group == HrTypes.Nationality.GCC ? Badges.TEAL : Badges.GREY));
            default:
                return StyledTable.textCell(table, row, null,
                        PageAccess.maySeePay(getSystem(), employee)
                        ? PayScale.formatAmount(employee.getAnnualPay()) : "Restricted",
                        PageAccess.maySeePay(getSystem(), employee)
                        ? "Level " + employee.getPayLevel() : "Confidential", UITheme.TEXT_MUTED);
        }
    }

    /**
     * Name: nationalityText
     * Purpose: Returns the employee's nationality for the table.
     *
     * @param employee the employee
     * @return the nationality, or an empty string
     */
    private static String nationalityText(Employee employee) {
        String n = Nationalities.normalise(employee.getProfile().getCountryOfNationality());
        if (n.isEmpty() && employee.getProfile().getNationality() != null) {
            n = employee.getProfile().getNationality().getLabel();
        }
        return n;
    }

    /**
     * Name: EmployeeTableModel
     * Purpose: Table model holding the employees of the current page.
     */
    private static final class EmployeeTableModel extends AbstractTableModel {
        private static final long serialVersionUID = 1L;
        private List<Employee> rows = new ArrayList<>();

        void setEmployees(List<Employee> employees) {
            rows = new ArrayList<>(employees);
            fireTableDataChanged();
        }

        Employee getEmployee(int row) {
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
