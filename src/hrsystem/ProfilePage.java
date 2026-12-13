package hrsystem;

import hrsystem.UserAccount.Permission;
import hrsystem.UserProfile.Part;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.GridLayout;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * Name: ProfilePage
 * Purpose: GUI class - the profile of a person with cover, picture,
 * biography, links, skills and, for the owner and authorised staff, the
 * official records. The owner decides who sees the personal parts; the
 * official data can only be changed by HR.
 *
 * @author Hussain Alaskari
 * @version 6.0
 */
public class ProfilePage extends PagePanel {

    private static final long serialVersionUID = 1L;

    private static final int COVER = 170;
    private static final int PICTURE = 116;

    private final JPanel top = new JPanel(new BorderLayout());
    private final FlatTabs tabs = new FlatTabs();
    private int employeeId = -1;

    /**
     * Name: ProfilePage Constructor
     * Purpose: Builds the page.
     *
     * @param navigator page navigator
     */
    public ProfilePage(PageNavigator navigator) {
        super(navigator, "My Profile");
        top.setOpaque(false);
        top.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));
        getContent().add(top, BorderLayout.NORTH);
        getContent().add(tabs, BorderLayout.CENTER);
    }

    /**
     * Name: setEmployee
     * Purpose: Chooses whose profile is shown.
     *
     * @param employee the employee, or null for the signed-in user
     */
    void setEmployee(Employee employee) {
        int id = employee == null ? -1 : employee.getEmployeeId();
        UserAccount me = getSystem().getCurrentUser();
        id = me != null && id == me.getEmployeeId() ? -1 : id;
        if (id != employeeId) {
            employeeId = id;
            tabs.removeAll();
        }
    }

    private boolean isOwn() {
        return employeeId < 0;
    }

    private Employee employee() {
        UserAccount me = getSystem().getCurrentUser();
        return getSystem().findEmployee(isOwn() ? me == null ? 0 : me.getEmployeeId() : employeeId);
    }

    private UserAccount account() {
        return isOwn() ? getSystem().getCurrentUser() : getSystem().findAccountOf(employeeId);
    }

    private WorkspaceManager manager() {
        return new WorkspaceManager(getSystem());
    }

    /** Own records, or records of staff in the scope of an authorised user. */
    private boolean maySee(Permission... permissions) {
        if (isOwn()) {
            return true;
        }
        for (Permission p : permissions) {
            if (can(p) && getSystem().isInScope(employeeId)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void refresh() {
        Employee e = employee();
        UserAccount u = account();
        if (!isOwn() && e == null) {
            setEmployee(null);
            refresh();
            return;
        }
        int tab = tabs.getSelectedIndex();
        String name = e != null ? e.getFullName() : u == null ? getSystem().getCurrentUserName() : u.getDisplayName();
        setTitle(isOwn() ? "My Profile" : name);
        clearActions();
        buildActions(e, u);
        top.removeAll();
        top.add(new Header(name, e, u), BorderLayout.CENTER);
        tabs.removeAll();
        tabs.addTab("Overview", overview(e, u));
        tabs.addTab("About Me", about(u));
        if (e != null) {
            tabs.addTab("Employment Information", employment(e));
        }
        tabs.addTab("Skills & Achievements", skills(e, u));
        if (e != null && maySee(Permission.MANAGE_RECORDS)) {
            tabs.addTab("Documents", documents(e));
        }
        if (e != null && maySee(Permission.MANAGE_ATTENDANCE)) {
            DataTable<AttendanceRecord> t = MyAttendancePage.table();
            List<AttendanceRecord> rows = new ArrayList<>();
            AttendanceManager a = new AttendanceManager(getSystem());
            YearMonth m = YearMonth.from(HrDates.today());
            for (int i = 0; i < 3; i++) {
                rows.addAll(a.recordsFor(e.getEmployeeId(), m.minusMonths(i)));
            }
            rows.sort(java.util.Comparator.comparing(AttendanceRecord::getDate).reversed());
            t.setRows(rows);
            tabs.addTab("Attendance", t);
        }
        if (e != null && maySee(Permission.MANAGE_LEAVE, Permission.APPROVE_LEAVE)) {
            tabs.addTab("Leave History", leave(e));
        }
        if (isOwn() && u != null) {
            tabs.addTab("Activity History", activity(u));
        }
        if (tab >= 0 && tab < tabs.getTabCount()) {
            tabs.setSelectedIndex(tab);
        }
        top.revalidate();
        top.repaint();
    }

    private void buildActions(Employee e, UserAccount u) {
        if (isOwn() && u != null) {
            button("Edit Profile", SidebarIcon.EDIT, UITheme.ButtonStyle.PRIMARY, this::edit);
            button("Picture", SidebarIcon.CAMERA, UITheme.ButtonStyle.SECONDARY, this::changePicture);
            button("Cover", SidebarIcon.CAMERA, UITheme.ButtonStyle.SECONDARY, this::changeCover);
            if (e != null) {
                button("Contact & Bank", SidebarIcon.LOCK, UITheme.ButtonStyle.SECONDARY, () -> changeContact(e));
            }
        } else if (e != null) {
            button("Say Thank You", SidebarIcon.AWARD, UITheme.ButtonStyle.PRIMARY, () -> thank(e));
            if (manager().maySee(u, Part.CONTACT) && !e.getProfile().getEmail().isEmpty()) {
                button("E-mail", SidebarIcon.ENVELOPE, UITheme.ButtonStyle.SECONDARY, () -> browse("mailto:"
                        + e.getProfile().getEmail()));
            }
            if (maySee(Permission.MANAGE_RECORDS, Permission.EDIT_EMPLOYEES)) {
                button("Employee Record", SidebarIcon.FILE, UITheme.ButtonStyle.SECONDARY,
                        () -> getNavigator().showEmployeeDetails(e));
            }
        }
    }

    private void button(String text, int icon, UITheme.ButtonStyle style, Runnable action) {
        JButton b = actionButton(text, icon, style);
        b.addActionListener(event -> action.run());
        addAction(b);
    }

    // ---- Header -----------------------------------------------------------

    static BufferedImage cover(UserAccount u) {
        if (u == null) {
            return Wallpapers.load("governance", 1);
        }
        BufferedImage own = AvatarPainter.read(u.getProfile().getCover());
        String group = Wallpapers.groupOf(u.getRole());
        int style = u.getProfile().getCoverStyle();
        return own != null ? own : Wallpapers.load(group, style > 0 ? style : 1 + Math.abs(u.getUsername().hashCode()
                % Math.max(1, Wallpapers.count(group))));
    }

    /** Cover photo with the picture over its lower edge. */
    private final class Header extends CardPanel {

        private static final long serialVersionUID = 1L;

        private final PhotoPanel photo = new PhotoPanel(new BorderLayout(), 12);
        private final JLabel picture;
        private final JPanel words = new JPanel(new GridLayout(3, 1));
        private final JPanel side = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));

        Header(String name, Employee e, UserAccount u) {
            super(null);
            photo.setPhoto(cover(u));
            picture = new JLabel(AvatarPainter.of(u, name, PICTURE));
            Department d = e == null ? null : getSystem().getDepartmentOf(e);
            words.setOpaque(false);
            words.add(UITheme.label(name, Font.BOLD, 22, UITheme.TEXT));
            words.add(UITheme.label(e == null ? u == null ? "" : u.getRole().getLabel() : PeoplePage.title(e)
                    + (d == null ? "" : "  |  " + d.getName()), Font.PLAIN, 14, UITheme.TEXT_MUTED));
            words.add(UITheme.label((e == null ? "Not linked to an employee record" : e.getFormattedId())
                    + (u == null || !isOwn() ? "" : "  |  " + u.getUsername()), Font.PLAIN, 12, UITheme.TEXT_MUTED));
            side.setOpaque(false);
            if (e != null) {
                side.add(Badges.status(new LeaveManager(getSystem()).effectiveStatus(e)));
            }
            add(picture);
            add(words);
            add(side);
            add(photo);
            setPreferredSize(new Dimension(800, COVER + 92));
        }

        @Override
        public void doLayout() {
            int w = getWidth();
            photo.setBounds(1, 1, w - 2, COVER);
            picture.setBounds(26, COVER - PICTURE / 2, PICTURE, PICTURE);
            words.setBounds(26 + PICTURE + 18, COVER + 8, Math.max(100, w - PICTURE - 240), 74);
            side.setBounds(w - 190, COVER + 14, 176, 30);
        }

        @Override
        public boolean isOptimizedDrawingEnabled() {
            return false; // the picture overlaps the cover
        }

        @Override
        protected void paintChildren(Graphics g) {
            super.paintChildren(g);
        }
    }

    // ---- Tabs -------------------------------------------------------------

    private static JPanel column() {
        JPanel p = HomeDashboardPanel.vlist();
        p.setBorder(BorderFactory.createEmptyBorder(12, 0, 12, 0));
        return p;
    }

    private static void add(JPanel column, JComponent c) {
        c.setAlignmentX(LEFT_ALIGNMENT);
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, c.getPreferredSize().height));
        column.add(c);
        column.add(Box.createVerticalStrut(14));
    }

    private static JComponent words(String text) {
        return UITheme.label("<html><div style='width:560px'>" + ModalDialog.escape(text).replace("\n", "<br>")
                + "</div></html>", Font.PLAIN, 14, UITheme.TEXT);
    }

    private static JComponent quiet(String text) {
        return UITheme.label(text, Font.PLAIN, 13, UITheme.TEXT_MUTED);
    }

    private String hidden(String what) {
        return isOwn() ? "You have not added " + what + " yet. Choose \"Edit Profile\"." : "Nothing is shared here.";
    }

    private boolean sees(UserAccount u, Part part) {
        return u != null && manager().maySee(u, part);
    }

    private JComponent overview(Employee e, UserAccount u) {
        JPanel p = column();
        String bio = sees(u, Part.BIOGRAPHY) ? u.getProfile().getBiography() : "";
        add(p, card("Biography", bio.isEmpty() ? quiet(hidden("a short biography")) : words(bio)));
        JPanel row = new JPanel(new GridLayout(1, 3, 14, 0));
        row.setOpaque(false);
        JPanel contact = HomeDashboardPanel.vlist();
        if (e != null && sees(u, Part.CONTACT) || e != null && maySee(Permission.MANAGE_RECORDS)) {
            contact.add(HomeDashboardPanel.listRow(Badges.of("Phone", Badges.BLUE), e.getProfile().getPhone().isEmpty()
                    ? "Not recorded" : e.getProfile().getPhone(), "Official number", null));
            contact.add(HomeDashboardPanel.listRow(Badges.of("E-mail", Badges.BLUE), e.getProfile().getEmail().isEmpty()
                    ? "Not recorded" : e.getProfile().getEmail(), "Official address", null));
        } else {
            contact.add(quiet("Contact details are private."));
        }
        row.add(card("Contact", contact));
        row.add(card("Links", links(u)));
        JPanel awards = HomeDashboardPanel.vlist();
        for (Workspace.Recognition r : e == null ? new ArrayList<Workspace.Recognition>()
                : manager().getRecognitions(e.getEmployeeId())) {
            if (awards.getComponentCount() < 3) {
                awards.add(HomeDashboardPanel.listRow(RecognitionPage.badge(r.award), r.message, "From " + r.from, null));
            }
        }
        if (awards.getComponentCount() == 0) {
            awards.add(quiet("No awards yet."));
        }
        row.add(card("Recognition", awards));
        add(p, row);
        return scrollable(p);
    }

    private JComponent links(UserAccount u) {
        JPanel list = HomeDashboardPanel.vlist();
        if (sees(u, Part.LINKS)) {
            for (Map.Entry<UserProfile.Link, String> l : u.getProfile().getLinks().entrySet()) {
                list.add(HomeDashboardPanel.listRow(Badges.of(l.getKey().toString(), Badges.PURPLE),
                        l.getValue().replaceFirst("^https://(www\\.)?", ""), "Click to open in the browser",
                        () -> browse(l.getValue())));
            }
        }
        if (list.getComponentCount() == 0) {
            list.add(quiet(isOwn() ? "No links added yet." : "No links are shared."));
        }
        return list;
    }

    private void browse(String address) {
        if (!address.startsWith("mailto:") && !AppDialog.confirm(this, "Open Link", "This opens a page outside the HR "
                + "system:\n" + address, "Open", false, null, null)) {
            return;
        }
        try {
            java.awt.Desktop.getDesktop().browse(new URI(address));
        } catch (IOException | URISyntaxException | UnsupportedOperationException ex) {
            AppDialog.showError(this, "Open Link", "The link could not be opened on this computer.");
        }
    }

    private JComponent about(UserAccount u) {
        JPanel p = column();
        String bio = sees(u, Part.BIOGRAPHY) ? u.getProfile().getBiography() : "";
        add(p, card("About Me", bio.isEmpty() ? quiet(hidden("a short biography")) : words(bio)));
        add(p, card("Interests and Hobbies", chips(sees(u, Part.INTERESTS) ? u.getProfile().getInterests()
                : new ArrayList<>(), hidden("interests"))));
        add(p, card("Links", links(u)));
        if (isOwn() && u != null) {
            JPanel privacy = HomeDashboardPanel.vlist();
            for (Part part : Part.values()) {
                privacy.add(HomeDashboardPanel.listRow(Badges.of(u.getProfile().getVisibility(part) == UserProfile
                        .Visibility.EVERYONE ? "Shared" : u.getProfile().getVisibility(part) == UserProfile.Visibility.HR
                        ? "HR only" : "Private", Badges.TEAL), part.toString(), "Visible to: "
                        + u.getProfile().getVisibility(part), () -> SettingsPage.privacy(this, getNavigator())));
            }
            add(p, card("Who Can See It (only you see this)", privacy));
        }
        return scrollable(p);
    }

    private static JComponent chips(List<String> words, String none) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        p.setOpaque(false);
        Color2 tones = new Color2();
        for (String w : words) {
            p.add(Badges.of(w, tones.next()));
        }
        return words.isEmpty() ? quiet(none) : p;
    }

    /** Gives the labels of a list different colours. */
    private static final class Color2 {
        private int i;

        java.awt.Color[] next() {
            java.awt.Color[][] all = {Badges.BLUE, Badges.TEAL, Badges.PURPLE, Badges.AMBER, Badges.GREEN};
            return all[i++ % all.length];
        }
    }

    private JComponent skills(Employee e, UserAccount u) {
        JPanel p = column();
        boolean open = sees(u, Part.SKILLS);
        add(p, card("Skills", chips(open ? u.getProfile().getSkills() : new ArrayList<>(), hidden("skills"))));
        JPanel done = HomeDashboardPanel.vlist();
        for (String a : open ? u.getProfile().getAchievements() : new ArrayList<String>()) {
            done.add(HomeDashboardPanel.listRow(Badges.of("Own entry", Badges.GREY), a, "Added by the employee", null));
        }
        if (e != null && maySee(Permission.MANAGE_RECORDS)) {
            for (HrRecords.TrainingRecord t : e.getProfile().getTrainings()) {
                done.add(HomeDashboardPanel.listRow(Badges.of("Training", Badges.GREEN), t.getCourse(), t.getProvider()
                        + ", " + HrDates.format(t.getCompleted()) + " - recorded by HR", null));
            }
        }
        if (done.getComponentCount() == 0) {
            done.add(quiet(hidden("achievements")));
        }
        add(p, card("Achievements and Training", done));
        return scrollable(p);
    }

    private JComponent employment(Employee e) {
        EmployeeProfile p = e.getProfile();
        Department d = getSystem().getDepartmentOf(e);
        JPanel c = column();
        boolean full = maySee(Permission.MANAGE_RECORDS);
        Contract k = p.getContract();
        List<String> facts = new ArrayList<>(Arrays.asList("Job title", PeoplePage.title(e), "Department", d == null
                ? "Not assigned" : d.getName(), "Employee number", e.getFormattedId(), "Work location", d == null ? "-"
                : d.getLocation()));
        if (full) {
            facts.addAll(Arrays.asList("Start date", HrDates.format(p.getHireDate()), "Service", p.getHireDate() == null
                    ? "-" : HrDates.describeService(p.getHireDate(), HrDates.today()), "Contract", k == null
                    ? "Not recorded" : k.getType().getLabel(), "Contract end", k == null || k.getEndDate() == null
                    ? "No end date" : HrDates.format(k.getEndDate())));
            if (PageAccess.maySeePay(getSystem(), e)) {
                facts.addAll(Arrays.asList("Monthly gross pay", "BD " + PayrollManager.money(e.getMonthlyGross()),
                        "Bank account (IBAN)", mask(p.getIban())));
            }
        }
        add(c, card("Employment Information", detailGrid(facts.toArray(new String[0]))));
        add(c, quiet("This is official information. Only HR can change it."));
        return scrollable(c);
    }

    private static String mask(String iban) {
        return iban.length() < 8 ? "Not recorded" : iban.substring(0, 4) + " **** **** " + iban.substring(iban.length() - 4);
    }

    private JComponent documents(Employee e) {
        JPanel list = HomeDashboardPanel.vlist();
        for (HrRecords.EmployeeDocument d : e.getProfile().getDocuments()) {
            list.add(HomeDashboardPanel.listRow(d.getExpiryDate() == null ? Badges.of("No expiry", Badges.GREY)
                    : Badges.expiry(d.daysToExpiry()), d.getType().getLabel(), d.getExpiryDate() == null ? "" : "Expires "
                    + HrDates.format(d.getExpiryDate()), null));
        }
        if (list.getComponentCount() == 0) {
            list.add(quiet("No documents are recorded."));
        }
        JPanel p = column();
        add(p, card("Documents", list));
        return scrollable(p);
    }

    private JComponent leave(Employee e) {
        DataTable<LeaveRequest> t = new DataTable<>(50, null);
        t.setNoun("requests");
        t.textColumn("Type", 220, r -> r.getType().getLabel(), null, null);
        t.textColumn("Dates", 280, r -> HrDates.format(r.getStartDate()) + " - " + HrDates.format(r.getEndDate()), null, null);
        t.textColumn("Days", 90, r -> LegalRule.format(r.getDays()), null, null);
        t.column("Status", 150, (s, i, r) -> StyledTable.badgeCell(s, i, Badges.approval(r.getStatus())), null, null);
        t.setRows(new LeaveManager(getSystem()).requestsOf(e.getEmployeeId()));
        return t;
    }

    private JComponent activity(UserAccount u) {
        JPanel list = HomeDashboardPanel.vlist();
        for (AuditEntry a : getSystem().getAuditLog()) {
            if (list.getComponentCount() < 30 && (u.getUsername().equalsIgnoreCase(a.getUser())
                    || u.getDisplayName().equalsIgnoreCase(a.getUser()))) {
                list.add(HomeDashboardPanel.listRow(Badges.of(a.getAction(), HomeDashboardPanel.actionTone(a.getAction())),
                        a.getRecord() + " - " + a.getDetails(), HrDates.format(a.getTime()), null));
            }
        }
        if (list.getComponentCount() == 0) {
            list.add(quiet("No activity yet."));
        }
        JPanel p = column();
        add(p, card("My Last 30 Actions", list));
        return scrollable(p);
    }

    // ---- Changes ----------------------------------------------------------

    private void edit() {
        UserProfile p = getSystem().getCurrentUser().getProfile();
        FormDialog f = new FormDialog(this, "Edit Profile", 640);
        f.note("These details are optional and you choose who sees them. Do not add medical or other private information.")
                .area("bio", "Short biography (up to " + UserProfile.MAX_BIO + " characters)", p.getBiography(),
                        "Who are you and what do you do?")
                .wideText("skills", "Skills (with commas)", String.join(", ", p.getSkills()), "e.g. AutoCAD, Excel, teamwork")
                .wideText("interests", "Interests and hobbies (with commas)", String.join(", ", p.getInterests()),
                        "e.g. football, reading")
                .area("done", "Achievements (one on each line)", String.join("\n", p.getAchievements()), "")
                .section("Links");
        for (UserProfile.Link l : UserProfile.Link.values()) {
            f.text(l.name(), l.toString(), p.getLinks().getOrDefault(l, ""), "https://...");
        }
        f.onSave("Save Profile", "Profile saved", form -> {
            Map<UserProfile.Link, String> links = new EnumMap<>(UserProfile.Link.class);
            for (UserProfile.Link l : UserProfile.Link.values()) {
                links.put(l, form.getText(l.name()));
            }
            UserProfile mine = manager().editProfile();
            mine.setLinks(links);
            mine.setTexts(form.getText("bio"), form.getText("skills"), form.getText("interests"), form.getText("done"));
            manager().profileSaved("Profile text changed");
        });
        if (f.open()) {
            getNavigator().dataChanged();
        }
    }

    private void thank(Employee e) {
        FormDialog f = new FormDialog(this, "Say Thank You to " + e.getFullName(), 540);
        f.area("m", "Message", "", "Everyone can read it").onSave("Send", "Thank you - it was published",
                form -> manager().recognise(e.getEmployeeId(), Workspace.Award.THANKS, form.getText("m")));
        if (f.open()) {
            getNavigator().dataChanged();
        }
    }

    private void changePicture() {
        List<ImageIcon> icons = new ArrayList<>();
        String name = getSystem().getCurrentUserName();
        List<Integer> numbers = new ArrayList<>();
        for (int i = 0; i <= AvatarPainter.STYLES; i++) {
            numbers.add(i);
        }
        for (int i = 1; i <= 32; i++) {
            numbers.add(AvatarPainter.FACE + i);
        }
        for (int i = 1; i <= AvatarPainter.PHOTOS; i++) {
            numbers.add(AvatarPainter.PHOTO + i);
        }
        for (int i : numbers) {
            BufferedImage b = new BufferedImage(128, 128, BufferedImage.TYPE_INT_ARGB);
            java.awt.Graphics2D g = b.createGraphics();
            g.scale(2, 2);
            AvatarPainter.style(i, name, 64).paintIcon(this, g, 0, 0);
            g.dispose();
            icons.add(new ImageIcon(b.getScaledInstance(64, 64, java.awt.Image.SCALE_SMOOTH)));
        }
        PictureChooser c = new PictureChooser(this, "Profile Picture", icons, 8,
                "Choose a ready-made picture, or upload your own photo. The first one shows your initials.");
        if (!c.open()) {
            return;
        }
        byte[] jpeg = c.isUpload() ? PictureDialog.choose(this, "Profile Picture", true, 1, 320) : null;
        if (c.isUpload() && jpeg == null) {
            return;
        }
        run("Profile Picture", () -> {
            UserProfile p = manager().editProfile();
            if (jpeg == null) {
                p.setAvatarStyle(numbers.get(c.getChosen()));
            } else {
                p.setAvatar(jpeg);
            }
            manager().profileSaved("Profile picture changed");
        });
        getNavigator().restyle();
    }

    private void changeCover() {
        UserAccount me = getSystem().getCurrentUser();
        String group = Wallpapers.groupOf(me.getRole());
        List<ImageIcon> icons = new ArrayList<>();
        for (int i = 1; i <= Wallpapers.count(group); i++) {
            BufferedImage small = new BufferedImage(190, 76, BufferedImage.TYPE_INT_RGB);
            java.awt.Graphics2D g = small.createGraphics();
            Wallpapers.paintCover(g, Wallpapers.load(group, i), 190, 76);
            g.dispose();
            icons.add(new ImageIcon(small));
        }
        PictureChooser c = new PictureChooser(this, "Cover Photo", icons, 3,
                "Choose a photo, or upload your own in a wide format.");
        if (!c.open()) {
            return;
        }
        byte[] jpeg = c.isUpload() ? PictureDialog.choose(this, "Cover Photo", false, 4.5, 1200) : null;
        if (c.isUpload() && jpeg == null) {
            return;
        }
        run("Cover Photo", () -> {
            UserProfile p = manager().editProfile();
            if (jpeg == null) {
                p.setCoverStyle(c.getChosen() + 1);
            } else {
                p.setCover(jpeg);
            }
            manager().profileSaved("Cover photo changed");
        });
    }

    private void changeContact(Employee e) {
        EmployeeProfile p = e.getProfile();
        FormDialog f = new FormDialog(this, "Change Contact or Bank Details", 560);
        f.note("Your request goes to HR. The details change only after HR approves them.")
                .text("phone", "Phone", p.getPhone(), "+973 ...")
                .text("email", "E-mail", p.getEmail(), "")
                .text("bank", "Bank", p.getBankName(), "")
                .text("iban", "IBAN", p.getIban(), "BH..")
                .onSave("Send Request", "Your request was sent to HR", form -> manager().requestContactChange(
                        form.getText("phone"), form.getText("email"), form.getText("bank"), form.getText("iban")));
        if (f.open()) {
            getNavigator().dataChanged();
        }
    }
}
