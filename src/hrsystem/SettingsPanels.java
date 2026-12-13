package hrsystem;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JPanel;
import javax.swing.filechooser.FileNameExtensionFilter;

/**
 * Name: SettingsPanels
 * Purpose: GUI pages for the new administration features: Company
 * Settings (letterhead details, Arabic names, signatory, stamp and
 * signature images, numbering, session timeout and backup schedule) and
 * Backup &amp; Recovery (create, verify, restore, import and export
 * backups). Both follow the existing page design.
 *
 * @author Hussain Alaskari
 * @version 4.0
 */
public final class SettingsPanels {

    private SettingsPanels() {
    }

    /** Company details, letterhead and security options. */
    public static class CompanySettingsPanel extends PagePanel {

        private static final long serialVersionUID = 1L;

        private final JPanel body = new JPanel();

        /**
         * Name: CompanySettingsPanel Constructor
         *
         * @param navigator page navigator
         */
        public CompanySettingsPanel(PageNavigator navigator) {
            super(navigator, "Company Settings");
            JButton edit = actionButton("Edit Details", SidebarIcon.EDIT, UITheme.ButtonStyle.PRIMARY);
            edit.addActionListener(e -> editDetails());
            addAction(edit);
            JButton images = actionButton("Stamp & Signature", SidebarIcon.FILE, UITheme.ButtonStyle.SECONDARY);
            images.addActionListener(e -> images());
            addAction(images);
            JButton preview = actionButton("Preview Letterhead", SidebarIcon.SEARCH, UITheme.ButtonStyle.SECONDARY);
            preview.addActionListener(e -> preview());
            addAction(preview);
            body.setOpaque(false);
            body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
            getContent().add(scrollable(body), BorderLayout.CENTER);
        }

        private CompanySettings co() {
            return getSystem().getCompany();
        }

        private static String v(String s) {
            return s == null || s.isEmpty() ? "-" : s;
        }

        @Override
        public void refresh() {
            CompanySettings c = co();
            body.removeAll();
            body.add(card("Letterhead", detailGrid("Company name", v(c.getName()), "Arabic name", v(c.getNameAr()),
                    "Commercial Registration (C.R.)", v(c.getCrNumber()), "Phone", v(c.getPhone()),
                    "Address", v(c.getAddress()), "Arabic address", v(c.getAddressAr()),
                    "E-mail", v(c.getEmail()), "Website", v(c.getWebsite()), "Footer text", v(c.getFooter()), "", "")));
            body.add(javax.swing.Box.createVerticalStrut(18));
            body.add(card("Authorised Signatory", detailGrid("Name", v(c.getSignatoryName()), "Title",
                    v(c.getSignatoryTitle()), "Arabic name", v(c.getSignatoryNameAr()), "Arabic title",
                    v(c.getSignatoryTitleAr()), "Signature image", CompanySettings.imageFile(c.getSignatureImage())
                    == null ? "Not set" : "Set", "Company stamp", CompanySettings.imageFile(c.getStampImage()) == null
                    ? "Not set" : "Set")));
            body.add(javax.swing.Box.createVerticalStrut(18));
            body.add(card("Numbering, Session and Backups", detailGrid("Letter reference prefix", c.getLetterPrefix()
                    + "/YYYY/NNN", "Complaint reference prefix", c.getComplaintPrefix() + "/YYYY/NNN",
                    "Sign out after inactivity", c.getSessionTimeoutMinutes() == 0 ? "Off"
                    : c.getSessionTimeoutMinutes() + " minutes", "Automatic backup", c.getAutoBackupDays() == 0
                    ? "Off" : "Every " + c.getAutoBackupDays() + " day(s), keep " + c.getKeepAutoBackups(),
                    "Shortest password", c.getMinPassword() + " characters", "Account lock", "After " + c.getMaxAttempts()
                    + " wrong passwords, for " + c.getLockMinutes() + " minutes")));
            body.revalidate();
            body.repaint();
        }

        private void editDetails() {
            if (!can(UserAccount.Permission.MANAGE_SETTINGS)) {
                AppDialog.showError(this, "Company Settings", "You do not have permission to change company settings.");
                return;
            }
            CompanySettings c = co();
            FormDialog f = new FormDialog(this, "Edit Company Settings", 660);
            f.section("Letterhead")
                    .text("name", "Company name", c.getName(), "")
                    .text("nameAr", "Arabic name", c.getNameAr(), "")
                    .text("cr", "C.R. number", c.getCrNumber(), "")
                    .text("phone", "Phone", c.getPhone(), "")
                    .text("addr", "Address", c.getAddress(), "")
                    .text("addrAr", "Arabic address", c.getAddressAr(), "")
                    .text("email", "E-mail", c.getEmail(), "")
                    .text("web", "Website", c.getWebsite(), "")
                    .wideText("footer", "Footer text", c.getFooter(), "")
                    .section("Authorised signatory")
                    .text("sn", "Name", c.getSignatoryName(), "")
                    .text("st", "Title", c.getSignatoryTitle(), "")
                    .text("snAr", "Arabic name", c.getSignatoryNameAr(), "")
                    .text("stAr", "Arabic title", c.getSignatoryTitleAr(), "")
                    .section("Numbering, session and backups")
                    .text("lp", "Letter prefix", c.getLetterPrefix(), "e.g. LC/HR")
                    .text("cp", "Complaint prefix", c.getComplaintPrefix(), "e.g. CMP")
                    .section("Security")
                    .number("min", "Shortest password (8 to 32)", c.getMinPassword())
                    .number("att", "Wrong passwords before a lock (3 to 10)", c.getMaxAttempts())
                    .number("lock", "Length of the lock (minutes)", c.getLockMinutes())
                    .number("timeout", "Sign out after (minutes, 0 = off)", c.getSessionTimeoutMinutes())
                    .number("bdays", "Automatic backup every (days, 0 = off)", c.getAutoBackupDays())
                    .number("keep", "Automatic backups to keep", c.getKeepAutoBackups())
                    .onSave("Save", null, form -> {
                        getSystem().require(UserAccount.Permission.MANAGE_SETTINGS);
                        c.setSecurity(form.getInt("min"), form.getInt("att"), form.getInt("lock"));
                        c.setName(form.getText("name"));
                        c.setNameAr(form.getText("nameAr"));
                        c.setCrNumber(form.getText("cr"));
                        c.setPhone(form.getText("phone"));
                        c.setAddress(form.getText("addr"));
                        c.setAddressAr(form.getText("addrAr"));
                        c.setEmail(form.getText("email"));
                        c.setWebsite(form.getText("web"));
                        c.setFooter(form.getText("footer"));
                        c.setSignatoryName(form.getText("sn"));
                        c.setSignatoryTitle(form.getText("st"));
                        c.setSignatoryNameAr(form.getText("snAr"));
                        c.setSignatoryTitleAr(form.getText("stAr"));
                        c.setLetterPrefix(form.getText("lp"));
                        c.setComplaintPrefix(form.getText("cp"));
                        c.setSessionTimeoutMinutes(form.getInt("timeout"));
                        c.setAutoBackupDays(form.getInt("bdays"));
                        c.setKeepAutoBackups(form.getInt("keep"));
                        getSystem().audit("SETTINGS", "COMPANY", "Company settings changed");
                    });
            if (f.open()) {
                getNavigator().dataChanged();
            }
        }

        private void images() {
            if (!can(UserAccount.Permission.MANAGE_SETTINGS)) {
                AppDialog.showError(this, "Stamp & Signature", "You do not have permission to change company settings.");
                return;
            }
            String choice = AppDialog.choose(this, "Stamp & Signature", "The signature and stamp are printed only in "
                    + "the company signature block of issued letters. Use a PNG with a transparent background for the "
                    + "best result (max 2 MB).", Arrays.asList("Upload signature image", "Upload company stamp",
                    "Remove signature image", "Remove company stamp"), "Choose...", "Continue");
            if (choice == null) {
                return;
            }
            boolean stamp = choice.contains("stamp");
            if (choice.startsWith("Remove")) {
                run(choice, () -> {
                    getSystem().require(UserAccount.Permission.MANAGE_SETTINGS);
                    if (stamp) {
                        co().setStampImage("");
                    } else {
                        co().setSignatureImage("");
                    }
                    getSystem().audit("SETTINGS", "COMPANY", choice);
                });
                return;
            }
            JFileChooser chooser = new JFileChooser();
            chooser.setFileFilter(new FileNameExtensionFilter("PNG or JPG images", "png", "jpg", "jpeg"));
            if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
                return;
            }
            File file = chooser.getSelectedFile();
            run(choice, () -> {
                try {
                    getSystem().require(UserAccount.Permission.MANAGE_SETTINGS);
                    String ext = ComplaintManager.checkAttachment(file);
                    if (!ext.equals("png") && !ext.equals("jpg") && !ext.equals("jpeg")) {
                        throw new IllegalArgumentException("Choose a PNG or JPG image.");
                    }
                    if (file.length() > 2L * 1024 * 1024) {
                        throw new IllegalArgumentException("The image is larger than 2 MB.");
                    }
                    BufferedImage img = ImageIO.read(file);
                    if (img == null || img.getWidth() < 20 || img.getHeight() < 20) {
                        throw new IllegalArgumentException("The image cannot be read.");
                    }
                    File folder = AppFiles.folder(AppFiles.ASSETS);
                    File target = AppFiles.unique(folder, (stamp ? "stamp" : "signature") + "." + ext);
                    AppFiles.copyReadOnly(file, target);
                    String rel = AppFiles.ASSETS + "/" + target.getName();
                    if (stamp) {
                        co().setStampImage(rel);
                    } else {
                        co().setSignatureImage(rel);
                    }
                    getSystem().audit("SETTINGS", "COMPANY", choice + " (" + AppFiles.sha256(target).substring(0, 12) + ")");
                } catch (IOException ex) {
                    throw new IllegalStateException(ex.getMessage());
                }
            });
        }

        private void preview() {
            OfficialDocument d = new OfficialDocument("Letterhead Preview", "SAMPLE");
            d.setTitleAr("معاينة ترويسة الشركة");
            d.setDraft(true);
            d.paragraph("This sample shows how issued letters and forms look with the current company settings: "
                    + "letterhead, reference, page numbers, signature block, signature image and stamp.");
            d.field("Company", co().getName()).field("Amount example", AmountInWords.format(1250.5))
                    .field("In words", AmountInWords.english(1250.5));
            d.paragraph("‏مثال على نص عربي في الرسائل الرسمية: " + AmountInWords.arabic(1250.5) + ".");
            d.signatures(new OfficialDocument.Signature("For and on behalf of " + co().getName(),
                    co().getSignatoryName(), co().getSignatoryTitle(), null, null, true));
            try {
                DocumentExport.open(d, co(), DocumentExport.Format.PDF);
            } catch (IOException | RuntimeException ex) {
                AppDialog.showError(this, "Preview", ex.getMessage());
            }
        }
    }

    /** Create, check and restore backups. */
    public static class BackupPanel extends PagePanel {

        private static final long serialVersionUID = 1L;

        private final DataTable<BackupManager.Info> table = new DataTable<>(58, "Search backups...");
        private final transient Runnable reload;
        private final transient DataManager data;

        /**
         * Name: BackupPanel Constructor
         *
         * @param navigator page navigator
         * @param data manager of the data file
         * @param reload called after a restore so the program reloads the data
         */
        public BackupPanel(PageNavigator navigator, DataManager data, Runnable reload) {
            super(navigator, "Backup & Recovery");
            this.reload = reload;
            this.data = data;
            JButton now = actionButton("Back Up Now", SidebarIcon.PLUS, UITheme.ButtonStyle.PRIMARY);
            now.addActionListener(e -> backupNow());
            addAction(now);
            JButton imp = actionButton("Import Backup", SidebarIcon.FILE, UITheme.ButtonStyle.SECONDARY);
            imp.addActionListener(e -> importBackup());
            addAction(imp);
            JButton folder = actionButton("Open Folder", SidebarIcon.SEARCH, UITheme.ButtonStyle.SECONDARY);
            folder.addActionListener(e -> {
                try {
                    AppFiles.open(BackupManager.folder());
                } catch (IOException ex) {
                    AppDialog.showError(this, "Open Folder", ex.getMessage());
                }
            });
            addAction(folder);

            table.setNoun("backups").setSearch(i -> i.getFile().getName() + " " + i.getNote() + " " + i.getKind());
            table.textColumn("Created", 190, i -> HrDates.format(i.getCreated()), i -> i.getFile().getName(),
                    (a, b) -> a.getCreated().compareTo(b.getCreated()));
            table.column("Type", 210, (t, r, i) -> StyledTable.badgeCell(t, r, Badges.of(i.getKind().toString(),
                    i.getKind() == BackupManager.Kind.MANUAL ? Badges.BLUE : i.getKind() == BackupManager.Kind.AUTO
                    ? Badges.TEAL : Badges.AMBER)), null, i -> i.getKind().toString());
            table.textColumn("Note", 300, i -> i.getNote().isEmpty() ? "-" : i.getNote(),
                    i -> i.getUser().isEmpty() ? "" : "by " + i.getUser(), null);
            table.textColumn("Contents", 160, i -> i.getFileCount() + " file(s)",
                    i -> AppFiles.sizeText(i.getFile().length()), null);
            table.onClick(this::openBackup);
            JPanel wrap = new JPanel(new BorderLayout(0, 14));
            wrap.setOpaque(false);
            JPanel info = new JPanel(new GridLayout(1, 1));
            info.setOpaque(false);
            info.add(card(null, UITheme.label("<html>Each backup is one ZIP file: saved data, startup.txt, payroll.txt, "
                    + "issued documents, complaint evidence and company images, with SHA-256 fingerprints.<br>Restoring "
                    + "checks the backup first and always makes a safety backup, so a restore can be undone. Keep a copy "
                    + "on a USB drive or another computer.</html>",
                    java.awt.Font.PLAIN, 14, UITheme.TEXT_MUTED)));
            wrap.add(info, BorderLayout.NORTH);
            wrap.add(table, BorderLayout.CENTER);
            getContent().add(wrap, BorderLayout.CENTER);
        }

        @Override
        public void refresh() {
            table.setRows(BackupManager.list());
        }

        private boolean allowed() {
            if (!can(UserAccount.Permission.MANAGE_BACKUPS)) {
                AppDialog.showError(this, "Backup & Recovery", "You do not have permission to manage backups.");
                return false;
            }
            return true;
        }

        private void backupNow() {
            if (!allowed()) {
                return;
            }
            FormDialog f = new FormDialog(this, "Back Up Now", 520);
            File[] made = new File[1];
            f.wideText("note", "Note (optional)", "", "e.g. before month-end payroll")
                    .onSave("Create Backup", null, form -> {
                        getNavigator().dataChanged();
                        try {
                            made[0] = BackupManager.createFor(getSystem(), form.getText("note"));
                        } catch (IOException ex) {
                            throw new IllegalStateException("The backup could not be created: " + ex.getMessage());
                        }
                    });
            if (f.open()) {
                getNavigator().dataChanged();
                AppDialog.showMessage(this, "Backup Created", made[0].getName() + " was saved in the backups folder.",
                        AppDialog.Kind.SUCCESS);
            }
        }

        private void importBackup() {
            if (!allowed()) {
                return;
            }
            JFileChooser chooser = new JFileChooser();
            chooser.setFileFilter(new FileNameExtensionFilter("LumaCore backups (ZIP)", "zip"));
            if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
                return;
            }
            try {
                File f = BackupManager.importFor(getSystem(), chooser.getSelectedFile());
                getNavigator().dataChanged();
                AppDialog.showMessage(this, "Import Backup", "The backup passed its check and was added to the list.",
                        AppDialog.Kind.SUCCESS);
            } catch (IOException ex) {
                AppDialog.showError(this, "Import Backup", ex.getMessage());
            }
        }

        private void openBackup(BackupManager.Info info) {
            if (!allowed()) {
                return;
            }
            List<String> options = new ArrayList<>(Arrays.asList("Verify backup", "Export a copy...",
                    "Restore this backup"));
            String choice = AppDialog.choose(this, info.getFile().getName(), info + "\n" + info.getFileCount()
                    + " file(s), " + AppFiles.sizeText(info.getFile().length()), options, "Choose...", "Continue");
            if (choice == null) {
                return;
            }
            if (choice.startsWith("Verify")) {
                List<String> problems = BackupManager.verify(info.getFile());
                AppDialog.showMessage(this, "Verify Backup", problems.isEmpty()
                        ? "All files match their SHA-256 fingerprints and the saved data loads correctly."
                        : "Problems found:\n- " + String.join("\n- ", problems),
                        problems.isEmpty() ? AppDialog.Kind.SUCCESS : AppDialog.Kind.ERROR);
            } else if (choice.startsWith("Export")) {
                JFileChooser chooser = new JFileChooser();
                chooser.setSelectedFile(new File(info.getFile().getName()));
                if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
                    try {
                        BackupManager.exportFor(getSystem(), info.getFile(), chooser.getSelectedFile());
                        getNavigator().dataChanged();
                        AppDialog.showMessage(this, "Export", "Copied to " + chooser.getSelectedFile(),
                                AppDialog.Kind.SUCCESS);
                    } catch (IOException ex) {
                        AppDialog.showError(this, "Export", ex.getMessage());
                    }
                }
            } else {
                restore(info);
            }
        }

        private void restore(BackupManager.Info info) {
            if (!AccountDialogs.confirmPassword(this, getSystem(), "Restore Backup", "Restore the data from " + info
                    + "? A safety backup of the current data is made first. Everything entered after this backup is "
                    + "replaced, but the audit log is kept. You will be signed out.", "Restore")) {
                getNavigator().dataChanged(); // saves a recorded wrong password
                return;
            }
            try {
                File safety = BackupManager.restoreFor(getSystem(), info.getFile(), data);
                AppDialog.showMessage(this, "Restore Complete", "The backup was restored."
                        + (safety == null ? "" : "\nSafety backup of the previous data: " + safety.getName())
                        + "\n\nPlease sign in again.", AppDialog.Kind.SUCCESS);
                if (reload != null) {
                    reload.run();
                }
            } catch (IOException | SecurityException ex) {
                AppDialog.showError(this, "Restore Failed", ex.getMessage());
            }
        }
    }
}
