package hrsystem;

import java.awt.Dimension;
import java.awt.Window;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import javax.swing.DefaultListModel;
import javax.swing.JList;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/**
 * Name: FeatureFinder
 * Purpose: Small search dialog (Ctrl+K / Cmd+K) that finds any page or
 * action the signed-in user may use by typing part of its name or a
 * keyword, e.g. "salary", "car" or "password". Only features the user is
 * allowed to open are listed.
 *
 * @author Hussain Alaskari
 * @version 4.0
 */
public class FeatureFinder extends ModalDialog {

    private static final long serialVersionUID = 1L;

    private final transient Map<String, Runnable> features;
    private final DefaultListModel<String> model = new DefaultListModel<>();
    private final JList<String> list = new JList<>(model);
    private transient Runnable chosen;

    /**
     * Name: FeatureFinder Constructor
     *
     * @param owner the window
     * @param features label (with hidden keywords after " | ") to action
     */
    public FeatureFinder(Window owner, Map<String, Runnable> features) {
        super(owner, "Find a Feature", 560);
        this.features = new LinkedHashMap<>(features);
        JTextField search = new JTextField();
        UITheme.styleTextField(search, "Type what you are looking for, e.g. salary letter, car, password...",
                SidebarIcon.of(SidebarIcon.SEARCH, UITheme.TEXT_MUTED, 18));
        search.setPreferredSize(new Dimension(500, 46));
        addRow(search, 0, 0);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setFont(UITheme.font(java.awt.Font.PLAIN, 14));
        list.setFixedCellHeight(34);
        list.setSelectionBackground(UITheme.PRIMARY_SOFT);
        list.setSelectionForeground(UITheme.TEXT);
        JScrollPane scroll = new JScrollPane(list);
        UITheme.styleScrollPane(scroll, UITheme.SURFACE);
        scroll.setPreferredSize(new Dimension(500, 300));
        addRow(scroll, 1, 12);
        filter("");
        search.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                filter(search.getText());
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                filter(search.getText());
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                filter(search.getText());
            }
        });
        search.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                int i = list.getSelectedIndex();
                if (e.getKeyCode() == KeyEvent.VK_DOWN && i < model.size() - 1) {
                    list.setSelectedIndex(i + 1);
                    list.ensureIndexIsVisible(i + 1);
                } else if (e.getKeyCode() == KeyEvent.VK_UP && i > 0) {
                    list.setSelectedIndex(i - 1);
                    list.ensureIndexIsVisible(i - 1);
                } else if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    pick();
                }
            }
        });
        list.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    pick();
                }
            }
        });
    }

    private void filter(String text) {
        String[] words = text.toLowerCase(Locale.ROOT).trim().split("\\s+");
        model.clear();
        for (String key : features.keySet()) {
            String hay = key.toLowerCase(Locale.ROOT);
            boolean all = true;
            for (String w : words) {
                all &= hay.contains(w);
            }
            if (all) {
                model.addElement(label(key));
            }
        }
        if (!model.isEmpty()) {
            list.setSelectedIndex(0);
        }
    }

    private static String label(String key) {
        int bar = key.indexOf(" | ");
        return bar < 0 ? key : key.substring(0, bar);
    }

    private void pick() {
        String value = list.getSelectedValue();
        if (value == null) {
            return;
        }
        for (Map.Entry<String, Runnable> e : features.entrySet()) {
            if (label(e.getKey()).equals(value)) {
                chosen = e.getValue();
                break;
            }
        }
        setConfirmed(true);
        dispose();
    }

    /**
     * Name: find
     * Purpose: Opens the finder and runs the chosen feature.
     *
     * @param owner the window
     * @param features the features
     */
    public static void find(Window owner, Map<String, Runnable> features) {
        FeatureFinder f = new FeatureFinder(owner, features);
        if (f.open() && f.chosen != null) {
            f.chosen.run();
        }
    }
}
