package hrsystem;

import hrsystem.UserPreferences.Mode;
import hrsystem.UserPreferences.Preset;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JColorChooser;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

/**
 * Name: SettingsPage
 * Purpose: GUI class - the personal settings of the signed-in user:
 * appearance with a live preview, dashboard, notifications, privacy and
 * account security. Every user has their own settings.
 *
 * @author Hussain Alaskari
 * @version 6.0
 */
public class SettingsPage extends PagePanel {

    private static final long serialVersionUID = 1L;

    private final JPanel body = HomeDashboardPanel.vlist();
    private final FlatTabs tabs = new FlatTabs();
    private transient UserPreferences draft;
    private Preview preview;

    /**
     * Name: SettingsPage Constructor
     * Purpose: Builds the page.
     *
     * @param navigator page navigator
     */
    public SettingsPage(PageNavigator navigator) {
        super(navigator, "Settings");
        body.setBorder(BorderFactory.createEmptyBorder(12, 0, 12, 0));
        tabs.addTab("Appearance", scrollable(body));
        JPanel more = HomeDashboardPanel.vlist();
        more.setBorder(BorderFactory.createEmptyBorder(12, 0, 12, 0));
        tabs.addTab("Dashboard, Privacy & Security", scrollable(more));
        link(more, "Dashboard", SidebarIcon.DASHBOARD, "Choose and order the sections of your dashboard and your shortcuts",
                () -> HomeDashboardPanel.customise(this, getNavigator()));
        link(more, "Notifications", SidebarIcon.BELL, "Choose which notifications you want to see",
                () -> chooseNotifications(this, getNavigator()));
        link(more, "Profile privacy", SidebarIcon.LOCK, "Choose who can see your biography, links, contact and birthday",
                () -> privacy(this, getNavigator()));
        link(more, "Change password", SidebarIcon.SHIELD, "Use a long password that you do not use anywhere else", () -> {
            if (signedIn() && AccountDialogs.changePassword(this, getSystem(), getSystem().getCurrentUser())) {
                getNavigator().dataChanged();
            }
        });
        link(more, "Sign-in history", SidebarIcon.LIST, "See when your account was used", () -> {
            if (signedIn()) {
                AccountDialogs.loginHistory(this, getSystem(), getSystem().getCurrentUser());
            }
        });
        link(more, "Photo credits", SidebarIcon.CAMERA, "Sources and licences of the photos in this program",
                () -> new DocumentTextDialog(this, "Photo Credits", Wallpapers.credits()).open());
        getContent().add(tabs, BorderLayout.CENTER);
    }

    private static void link(JPanel list, String title, int icon, String text, Runnable action) {
        JPanel row = new JPanel(new BorderLayout(14, 0));
        row.setOpaque(false);
        row.add(new JLabel(SidebarIcon.of(icon, UITheme.LINK, 24)), BorderLayout.WEST);
        JPanel words = new JPanel(new GridLayout(2, 1));
        words.setOpaque(false);
        words.add(UITheme.label(title, Font.BOLD, 14, UITheme.TEXT));
        words.add(UITheme.label(text, Font.PLAIN, 13, UITheme.TEXT_MUTED));
        row.add(words, BorderLayout.CENTER);
        JButton open = UITheme.button("Open", UITheme.ButtonStyle.SECONDARY);
        open.getAccessibleContext().setAccessibleName("Open " + title);
        open.setPreferredSize(new Dimension(100, 44));
        open.addActionListener(e -> action.run());
        row.add(open, BorderLayout.EAST);
        JPanel c = card(null, row);
        c.setAlignmentX(LEFT_ALIGNMENT);
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, 80));
        list.add(c);
        list.add(Box.createVerticalStrut(10));
    }

    private boolean signedIn() {
        return getSystem().getCurrentUser() != null && !PreviewMode.isActive();
    }

    @Override
    public void refresh() {
        UserAccount me = getSystem().getCurrentUser();
        draft = me == null ? new UserPreferences() : me.getPreferences().copyAppearance();
        build();
    }

    // ---- Appearance -------------------------------------------------------

    private void build() {
        body.removeAll();
        UserAccount me = getSystem().getCurrentUser();
        RoleTheme theme = RoleTheme.of(me == null ? null : me.getRole());

        JPanel modes = flow();
        for (Mode m : Mode.values()) {
            JButton b = UITheme.button(m.toString(), m == draft.getMode() ? UITheme.ButtonStyle.PRIMARY
                    : UITheme.ButtonStyle.SECONDARY);
            b.addActionListener(e -> change(() -> draft.setMode(m)));
            modes.add(b);
        }
        section("Mode", modes);

        JPanel presets = new JPanel(new GridLayout(0, 4, 10, 10));
        presets.setOpaque(false);
        presets.add(swatch("My role: " + theme.getLabel(), theme.getSidebar(), theme.getAccent(),
                draft.getSidebar() == null, () -> {
                    draft.setSidebar(null);
                    draft.setSelected(null);
                    draft.setAccent(null);
                }));
        for (Preset p : Preset.values()) {
            presets.add(swatch(p.toString(), p.getSidebar(), p.getAccent(), p.getSidebar().equals(draft.getSidebar()), () -> {
                draft.setSidebar(p.getSidebar());
                draft.setSelected(null);
                draft.setAccent(p.getAccent());
            }));
        }
        section("Ready-made themes", presets);

        JPanel own = new JPanel(new GridLayout(1, 3, 14, 0));
        own.setOpaque(false);
        own.add(colour("Sidebar", draft.getSidebar() == null ? theme.getSidebar() : draft.getSidebar(), draft::setSidebar));
        own.add(colour("Selected menu item", draft.getSelected() == null ? UITheme.SIDEBAR_ACTIVE : draft.getSelected(),
                draft::setSelected));
        own.add(colour("Accent", draft.getAccent() == null ? theme.getAccent() : draft.getAccent(), draft::setAccent));
        section("Your own colours", own);

        JPanel reading = flow();
        JComboBox<String> size = new JComboBox<>(new String[] {"90%", "100%", "110%", "120%"});
        size.setSelectedItem(draft.getTextPercent() + "%");
        UITheme.styleComboBox(size, "Text size");
        size.setPreferredSize(new Dimension(120, 42));
        size.addActionListener(e -> change(() -> draft.setTextPercent(Integer.parseInt(
                String.valueOf(size.getSelectedItem()).replace("%", "")))));
        reading.add(UITheme.label("Text size", Font.PLAIN, 14, UITheme.TEXT));
        reading.add(size);
        JCheckBox still = new JCheckBox("Reduce movement (no fades or sliding)", draft.isReducedMotion());
        UITheme.styleCheck(still);
        still.addActionListener(e -> draft.setReducedMotion(still.isSelected()));
        reading.add(still);
        section("Reading and movement", reading);

        preview = new Preview(getSystem().getCurrentUser(), draft);
        section("Preview (nothing is saved yet)", preview);

        JPanel buttons = flow();
        JButton save = UITheme.button("Save Appearance", UITheme.ButtonStyle.PRIMARY);
        save.addActionListener(e -> save(draft));
        buttons.add(save);
        JButton reset = UITheme.button("Restore Defaults", UITheme.ButtonStyle.SECONDARY);
        reset.addActionListener(e -> change(() -> draft = new UserPreferences()));
        buttons.add(reset);
        buttons.setAlignmentX(LEFT_ALIGNMENT);
        body.add(buttons);
        body.revalidate();
        body.repaint();
    }

    private void change(Runnable action) {
        action.run();
        // rebuilt after the event, because it removes the pressed button
        javax.swing.SwingUtilities.invokeLater(this::build);
    }

    private void save(UserPreferences wanted) {
        if (!signedIn()) {
            AppDialog.showError(this, "Settings", "Settings cannot be changed in the preview.");
            return;
        }
        getSystem().getCurrentUser().getPreferences().useAppearance(wanted);
        getNavigator().restyle();
    }

    private static JPanel flow() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        p.setOpaque(false);
        return p;
    }

    private void section(String title, JComponent c) {
        JPanel card = card(title, c);
        card.setAlignmentX(LEFT_ALIGNMENT);
        body.add(card);
        body.add(Box.createVerticalStrut(12));
    }

    private JButton swatch(String name, Color side, Color accent, boolean active, Runnable choose) {
        JButton b = UITheme.button(name, UITheme.ButtonStyle.SECONDARY);
        b.setHorizontalAlignment(JButton.LEFT);
        b.setIcon(new javax.swing.Icon() {
            @Override
            public void paintIcon(Component c, Graphics graphics, int x, int y) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(side);
                g.fillRoundRect(x, y, 26, 26, 8, 8);
                g.setColor(accent);
                g.fillOval(x + 15, y + 15, 13, 13);
                g.dispose();
            }

            @Override
            public int getIconWidth() {
                return 30;
            }

            @Override
            public int getIconHeight() {
                return 28;
            }
        });
        if (active) {
            b.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(UITheme.LINK, 2),
                    BorderFactory.createEmptyBorder(8, 12, 8, 12)));
            b.getAccessibleContext().setAccessibleName(name + ", chosen");
        }
        b.addActionListener(e -> change(choose));
        return b;
    }

    private JPanel colour(String name, Color now, Consumer<Color> use) {
        JPanel p = new JPanel(new BorderLayout(8, 6));
        p.setOpaque(false);
        p.add(UITheme.label(name, Font.BOLD, 13, UITheme.TEXT), BorderLayout.NORTH);
        JTextField hex = new JTextField();
        UITheme.styleTextField(hex, "#123456 or 18, 52, 86", null);
        hex.setText(ColorMath.hex(now));
        hex.setPreferredSize(new Dimension(120, 42));
        hex.getAccessibleContext().setAccessibleName(name + " colour as HEX or RGB");
        hex.setToolTipText("Type HEX (#123456) or RGB (18, 52, 86) and press Enter");
        hex.addActionListener(e -> {
            try {
                Color c = ColorMath.parse(hex.getText());
                change(() -> use.accept(c));
            } catch (IllegalArgumentException ex) {
                UITheme.setInvalid(hex, true);
                AppDialog.showError(this, "Colour", ex.getMessage());
            }
        });
        p.add(hex, BorderLayout.CENTER);
        JButton pick = UITheme.button("Pick", UITheme.ButtonStyle.SECONDARY);
        pick.setPreferredSize(new Dimension(80, 44));
        pick.getAccessibleContext().setAccessibleName("Pick the colour: " + name);
        pick.addActionListener(e -> {
            Color c = JColorChooser.showDialog(this, name, now);
            if (c != null) {
                change(() -> use.accept(c));
            }
        });
        p.add(pick, BorderLayout.EAST);
        return p;
    }

    /** Small drawing of the program in the colours that are not saved yet. */
    private static final class Preview extends JPanel {

        private static final long serialVersionUID = 1L;

        private final Color[] c;
        private final Font small;
        private final Font bold;

        Preview(UserAccount me, UserPreferences draft) {
            RoleTheme theme = RoleTheme.of(me == null ? null : me.getRole());
            UserPreferences saved = me == null ? null : me.getPreferences();
            // the colours are read for a moment and then set back
            UITheme.apply(theme, draft);
            c = new Color[] {UITheme.SIDEBAR, UITheme.SIDEBAR_ACTIVE, UITheme.SIDEBAR_TEXT, UITheme.ON_SELECTED,
                UITheme.PAGE, UITheme.SURFACE, UITheme.BORDER, UITheme.TEXT, UITheme.TEXT_MUTED, UITheme.PRIMARY,
                UITheme.ON_PRIMARY, UITheme.ACCENT};
            small = UITheme.font(Font.PLAIN, 12);
            bold = UITheme.font(Font.BOLD, 14);
            UITheme.apply(theme, saved);
            setOpaque(false);
            setPreferredSize(new Dimension(700, 210));
            getAccessibleContext().setAccessibleName("Preview of the chosen colours");
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = Math.min(getWidth(), 820);
            int h = getHeight() - 4;
            g.setColor(c[4]);
            g.fillRect(0, 0, w, h);
            g.setColor(c[0]);
            g.fillRect(0, 0, 190, h);
            String[] menu = {"Dashboard", "My Profile", "Calendar", "Leave"};
            for (int i = 0; i < menu.length; i++) {
                if (i == 0) {
                    g.setColor(c[1]);
                    g.fillRoundRect(10, 12, 170, 34, 8, 8);
                }
                g.setColor(i == 0 ? c[3] : c[2]);
                g.setFont(small);
                g.drawString(menu[i], 26, 34 + i * 38);
            }
            for (int i = 0; i < 2; i++) {
                int x = 210 + i * 200;
                g.setColor(c[5]);
                g.fillRoundRect(x, 16, 184, 90, 12, 12);
                g.setColor(c[6]);
                g.drawRoundRect(x, 16, 184, 90, 12, 12);
                g.setColor(c[7]);
                g.setFont(bold);
                g.drawString(i == 0 ? "Leave balance" : "Attendance", x + 14, 42);
                g.setColor(c[8]);
                g.setFont(small);
                g.drawString("Example text", x + 14, 64);
                g.setColor(c[11]);
                g.fillRoundRect(x + 14, 80, i == 0 ? 120 : 80, 8, 8, 8);
            }
            g.setColor(c[9]);
            g.fillRoundRect(210, 126, 130, 38, 10, 10);
            g.setColor(c[10]);
            g.setFont(small);
            g.drawString("Main button", 238, 150);
            g.setColor(c[6]);
            g.drawRect(0, 0, w - 1, h - 1);
            g.dispose();
        }
    }

    // ---- Other settings ---------------------------------------------------

    /**
     * Name: chooseNotifications
     * Purpose: Lets the user switch categories off. Security messages
     * cannot be switched off.
     *
     * @param parent parent component
     * @param navigator page navigator
     */
    static void chooseNotifications(Component parent, PageNavigator navigator) {
        UserAccount me = navigator.getSystem().getCurrentUser();
        if (me == null) {
            return;
        }
        Set<String> off = me.getPreferences().getMutedCategories();
        FormDialog f = new FormDialog(parent, "Notification Preferences", 480);
        f.note("Security messages about your account are always shown.");
        for (String c : Notifications.CATEGORIES) {
            f.check(c, c, !off.contains(c));
        }
        f.onSave("Save", null, form -> {
            PreviewMode.requireWritable();
            Set<String> muted = new HashSet<>();
            for (String c : Notifications.CATEGORIES) {
                if (!form.isChecked(c)) {
                    muted.add(c);
                }
            }
            me.getPreferences().setMutedCategories(muted);
        });
        if (f.open()) {
            navigator.dataChanged();
        }
    }

    /**
     * Name: privacy
     * Purpose: Lets the user choose who sees each optional part.
     *
     * @param parent parent component
     * @param navigator page navigator
     */
    static void privacy(Component parent, PageNavigator navigator) {
        UserAccount me = navigator.getSystem().getCurrentUser();
        if (me == null) {
            return;
        }
        FormDialog f = new FormDialog(parent, "Profile Privacy", 580);
        f.note("Your name, job title, department and picture are visible to colleagues. You decide about the rest.");
        List<UserProfile.Visibility> all = new ArrayList<>(Arrays.asList(UserProfile.Visibility.values()));
        for (UserProfile.Part p : UserProfile.Part.values()) {
            f.combo(p.name(), p.toString(), all, me.getProfile().getVisibility(p));
        }
        f.onSave("Save", null, form -> {
            WorkspaceManager w = new WorkspaceManager(navigator.getSystem());
            UserProfile mine = w.editProfile();
            for (UserProfile.Part p : UserProfile.Part.values()) {
                mine.setVisibility(p, form.getChoice(p.name()));
            }
            w.profileSaved("Privacy of the profile changed");
        });
        if (f.open()) {
            navigator.dataChanged();
        }
    }
}
