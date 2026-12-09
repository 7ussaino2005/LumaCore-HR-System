package hrsystem;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;

/**
 * Name: DataTable
 * Purpose: GUI class - a reusable, styled record list used by the module
 * pages. It provides a search box, filter drop-downs, sortable columns,
 * row click handling, optional multi-selection for bulk operations, a
 * result summary and export of the visible rows.
 *
 * @param <T> type of the records shown
 * @author Hussain Alaskari
 * @version 3.0
 */
public class DataTable<T> extends CardPanel {

    private static final long serialVersionUID = 1L;

    /**
     * Name: Cell
     * Purpose: Creates the component that shows one cell.
     *
     * @param <T> record type
     */
    public interface Cell<T> {
        /**
         * Name: render
         * Purpose: Returns the cell component.
         *
         * @param table the table (for row colours)
         * @param row row index
         * @param item the record
         * @return the component
         */
        Component render(StyledTable table, int row, T item);
    }

    private final List<String> titles = new ArrayList<>();
    private final List<Integer> widths = new ArrayList<>();
    private final List<Cell<T>> cells = new ArrayList<>();
    private final List<Comparator<T>> sorters = new ArrayList<>();
    private final List<Function<T, String>> exporters = new ArrayList<>();
    private final List<Predicate<T>> filters = new ArrayList<>();
    private final Model model = new Model();
    private final StyledTable table;
    private final JTextField search = new JTextField();
    private final JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
    private final JLabel summary = UITheme.label(" ", Font.PLAIN, 14, UITheme.TEXT_MUTED);
    private final JPanel footerActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
    private Function<T, String> haystack;
    private List<T> source = new ArrayList<>();
    private List<T> visible = new ArrayList<>();
    private int sortColumn = -1;
    private boolean ascending = true;
    private String noun = "records";

    /**
     * Name: DataTable Constructor
     * Purpose: Creates an empty table.
     *
     * @param rowHeight row height in pixels
     * @param searchHint hint of the search box, or null for no search box
     */
    public DataTable(int rowHeight, String searchHint) {
        super(new BorderLayout());
        table = new StyledTable(model, rowHeight);
        if (searchHint != null) {
            JPanel toolbar = new JPanel(new BorderLayout(14, 0));
            toolbar.setOpaque(false);
            toolbar.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
            UITheme.styleTextField(search, searchHint,
                    SidebarIcon.of(SidebarIcon.SEARCH, UITheme.PLACEHOLDER, 18));
            search.setPreferredSize(new Dimension(260, 44));
            search.getDocument().addDocumentListener(new DocumentListener() {
                @Override
                public void insertUpdate(DocumentEvent e) {
                    apply();
                }

                @Override
                public void removeUpdate(DocumentEvent e) {
                    apply();
                }

                @Override
                public void changedUpdate(DocumentEvent e) {
                    apply();
                }
            });
            toolbar.add(search, BorderLayout.CENTER);
            filterBar.setOpaque(false);
            toolbar.add(filterBar, BorderLayout.EAST);
            add(toolbar, BorderLayout.NORTH);
        }
        table.getTableHeader().addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int column = table.columnAtPoint(e.getPoint());
                if (column >= 0 && sorters.get(column) != null) {
                    ascending = column == sortColumn ? !ascending : true;
                    sortColumn = column;
                    apply();
                }
            }
        });
        JScrollPane scroll = new JScrollPane(table);
        UITheme.styleScrollPane(scroll, UITheme.SURFACE);
        scroll.setBorder(BorderFactory.createMatteBorder(1, 0, 1, 0, UITheme.BORDER));
        add(scroll, BorderLayout.CENTER);
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createEmptyBorder(12, 24, 12, 16));
        footer.add(summary, BorderLayout.WEST);
        footerActions.setOpaque(false);
        footer.add(footerActions, BorderLayout.EAST);
        add(footer, BorderLayout.SOUTH);
    }

    /**
     * Name: column
     * Purpose: Adds a column.
     *
     * @param title column title
     * @param width preferred width
     * @param cell renderer
     * @param sorter comparator for sorting, or null
     * @param export text used when exporting, or null
     * @return this table
     */
    public DataTable<T> column(String title, int width, Cell<T> cell, Comparator<T> sorter,
            Function<T, String> export) {
        titles.add(title);
        widths.add(width);
        cells.add(cell);
        sorters.add(sorter);
        exporters.add(export);
        model.fireTableStructureChanged();
        for (int i = 0; i < titles.size(); i++) {
            final int index = i;
            table.getColumnModel().getColumn(i).setCellRenderer((t, v, s, f, r, c) ->
                    cells.get(index).render(table, r, visible.get(r)));
            table.getColumnModel().getColumn(i).setPreferredWidth(widths.get(i));
        }
        return this;
    }

    /**
     * Name: textColumn
     * Purpose: Adds a simple two-line text column.
     *
     * @param title column title
     * @param width width
     * @param main main text
     * @param secondary secondary text (may return null)
     * @param sorter comparator, or null
     * @return this table
     */
    public DataTable<T> textColumn(String title, int width, Function<T, String> main,
            Function<T, String> secondary, Comparator<T> sorter) {
        return column(title, width, (t, r, item) -> StyledTable.textCell(t, r, null, main.apply(item),
                secondary == null ? null : secondary.apply(item), UITheme.TEXT), sorter, main);
    }

    /**
     * Name: setSearch
     * Purpose: Sets the text searched for each record.
     *
     * @param text function returning the searchable text
     * @return this table
     */
    public DataTable<T> setSearch(Function<T, String> text) {
        this.haystack = text;
        return this;
    }

    /**
     * Name: setNoun
     * Purpose: Sets the word used in the summary, e.g. "requests".
     *
     * @param noun the word
     * @return this table
     */
    public DataTable<T> setNoun(String noun) {
        this.noun = noun;
        return this;
    }

    /**
     * Name: addFilter
     * Purpose: Adds a drop-down filter.
     *
     * @param placeholder text for "all"
     * @param options the options (first entry should be the "all" option
     * represented by null)
     * @param test returns true if a record matches the selected option
     * @param <F> option type
     * @return the combo box
     */
    public <F> JComboBox<F> addFilter(String placeholder, List<F> options,
            java.util.function.BiPredicate<T, F> test) {
        JComboBox<F> combo = new JComboBox<>();
        combo.addItem(null);
        for (F option : options) {
            combo.addItem(option);
        }
        UITheme.styleComboBox(combo, placeholder);
        combo.setPreferredSize(new Dimension(Math.max(170, placeholder.length() * 9 + 40), 44));
        combo.addActionListener(e -> apply());
        filters.add(item -> {
            @SuppressWarnings("unchecked")
            F selected = (F) combo.getSelectedItem();
            return selected == null || test.test(item, selected);
        });
        filterBar.add(combo);
        return combo;
    }

    /**
     * Name: addToolbarComponent
     * Purpose: Adds a component next to the filters.
     *
     * @param component the component
     */
    public void addToolbarComponent(JComponent component) {
        filterBar.add(component);
    }

    /**
     * Name: addFooterButton
     * Purpose: Adds a small button in the footer (e.g. Export).
     *
     * @param text button text
     * @param icon icon type
     * @param action the action
     * @return the button
     */
    public JButton addFooterButton(String text, int icon, Runnable action) {
        JButton b = UITheme.button(text, UITheme.ButtonStyle.OUTLINE);
        b.setIcon(SidebarIcon.of(icon, UITheme.TEXT, 16));
        b.setPreferredSize(new Dimension(b.getPreferredSize().width + 10, 38));
        b.addActionListener(e -> action.run());
        footerActions.add(b);
        return b;
    }

    /**
     * Name: onClick
     * Purpose: Sets the action for a click on a row.
     *
     * @param action the action
     */
    public void onClick(Consumer<T> action) {
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int row = table.rowAtPoint(e.getPoint());
                if (row >= 0 && SwingUtilities.isLeftMouseButton(e)
                        && table.getSelectedRowCount() <= 1) {
                    action.accept(visible.get(row));
                }
            }
        });
    }

    /**
     * Name: setMultiSelect
     * Purpose: Allows selecting several rows (for bulk operations).
     *
     * @param multi true to allow
     */
    public void setMultiSelect(boolean multi) {
        table.setSelectionMode(multi ? ListSelectionModel.MULTIPLE_INTERVAL_SELECTION
                : ListSelectionModel.SINGLE_SELECTION);
        table.setFocusable(multi);
    }

    /**
     * Name: getSelected
     * Purpose: Returns the selected records.
     *
     * @return selected records
     */
    public List<T> getSelected() {
        List<T> list = new ArrayList<>();
        for (int r : table.getSelectedRows()) {
            list.add(visible.get(r));
        }
        return list;
    }

    /**
     * Name: setRows
     * Purpose: Replaces the records and re-applies search, filters and
     * sorting.
     *
     * @param rows the records
     */
    public void setRows(List<T> rows) {
        source = new ArrayList<>(rows);
        apply();
    }

    /**
     * Name: getVisibleRows
     * Purpose: Returns the records currently shown.
     *
     * @return the records
     */
    public List<T> getVisibleRows() {
        return new ArrayList<>(visible);
    }

    /** @return the inner table */
    public StyledTable getTable() {
        return table;
    }

    /**
     * Name: apply
     * Purpose: Filters and sorts the records.
     */
    public void apply() {
        String q = search.getText().trim().toLowerCase(Locale.ROOT);
        List<T> list = new ArrayList<>();
        for (T item : source) {
            if (!q.isEmpty() && haystack != null
                    && !haystack.apply(item).toLowerCase(Locale.ROOT).contains(q)) {
                continue;
            }
            boolean ok = true;
            for (Predicate<T> f : filters) {
                if (!f.test(item)) {
                    ok = false;
                    break;
                }
            }
            if (ok) {
                list.add(item);
            }
        }
        if (sortColumn >= 0 && sorters.get(sortColumn) != null) {
            list.sort(ascending ? sorters.get(sortColumn) : sorters.get(sortColumn).reversed());
            table.setSortIndicator(sortColumn, ascending);
        }
        visible = list;
        model.fireTableDataChanged();
        summary.setText(visible.size() == source.size() ? visible.size() + " " + noun
                : "Showing " + visible.size() + " of " + source.size() + " " + noun);
    }

    /**
     * Name: exportRows
     * Purpose: Returns the visible rows as text for CSV/PDF export.
     *
     * @return rows with a header row
     */
    public List<String[]> exportRows() {
        List<String[]> rows = new ArrayList<>();
        List<Integer> cols = new ArrayList<>();
        for (int i = 0; i < titles.size(); i++) {
            if (exporters.get(i) != null) {
                cols.add(i);
            }
        }
        String[] header = new String[cols.size()];
        for (int i = 0; i < cols.size(); i++) {
            header[i] = titles.get(cols.get(i));
        }
        rows.add(header);
        for (T item : visible) {
            String[] r = new String[cols.size()];
            for (int i = 0; i < cols.size(); i++) {
                String v = exporters.get(cols.get(i)).apply(item);
                r[i] = v == null ? "" : v;
            }
            rows.add(r);
        }
        return rows;
    }

    private final class Model extends AbstractTableModel {
        private static final long serialVersionUID = 1L;

        @Override
        public int getRowCount() {
            return visible.size();
        }

        @Override
        public int getColumnCount() {
            return titles.size();
        }

        @Override
        public String getColumnName(int column) {
            return titles.get(column);
        }

        @Override
        public Object getValueAt(int row, int column) {
            return visible.get(row);
        }
    }
}
