package hrsystem;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Name: BackupManager
 * Purpose: Creates, checks and restores backups of all program data: the
 * saved system (hrsystem.ser), startup.txt, payroll.txt and the folders of
 * issued documents, complaint attachments and company images.
 *
 * <p>Each backup is a single ZIP file in the "backups" folder with a
 * manifest listing the SHA-256 hash of every file, so damage is detected
 * before anything is restored. A restore always makes a safety backup of
 * the current data first, extracts into a separate folder (rejecting any
 * entry that would escape it, the "zip slip" attack), checks that the
 * saved system really loads, and only then replaces the files. Files that
 * are not in the backup are kept, so nothing is lost by restoring.</p>
 *
 * @author Hussain Alaskari
 * @version 4.0
 */
public final class BackupManager {

    /** Name of the manifest inside each backup. */
    public static final String MANIFEST = "MANIFEST.txt";

    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    /** Kind of backup. */
    public enum Kind {
        MANUAL("Manual"), AUTO("Automatic"), SAFETY("Before restore / clean start");

        private final String label;

        Kind(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** Summary of one backup file. */
    public static final class Info {
        private final File file;
        private final Kind kind;
        private final LocalDateTime created;
        private final String note;
        private final String user;
        private final int files;

        Info(File file, Kind kind, LocalDateTime created, String note, String user, int files) {
            this.file = file;
            this.kind = kind;
            this.created = created;
            this.note = note;
            this.user = user;
            this.files = files;
        }

        public File getFile() {
            return file;
        }

        public Kind getKind() {
            return kind;
        }

        public LocalDateTime getCreated() {
            return created;
        }

        public String getNote() {
            return note;
        }

        public String getUser() {
            return user;
        }

        public int getFileCount() {
            return files;
        }

        @Override
        public String toString() {
            return HrDates.format(created) + " - " + kind + (note.isEmpty() ? "" : " - " + note);
        }
    }

    private BackupManager() {
    }

    /** @return the backups folder */
    public static File folder() {
        return AppFiles.folder(AppFiles.BACKUPS);
    }

    /** Files and folders included in every backup. */
    private static List<File> sources() {
        File base = AppFiles.base();
        List<File> list = new ArrayList<>();
        for (String name : new String[] {DataManager.DATA_FILE, DataManager.STARTUP_FILE, "payroll.txt"}) {
            File f = new File(base, name);
            if (f.isFile()) {
                list.add(f);
            }
        }
        for (String dir : new String[] {AppFiles.DOCUMENTS, AppFiles.ATTACHMENTS, AppFiles.ASSETS}) {
            collect(new File(base, dir), list);
        }
        return list;
    }

    private static void collect(File dir, List<File> out) {
        File[] children = dir.listFiles();
        if (children == null) {
            return;
        }
        for (File f : children) {
            if (f.getName().startsWith(".") || ("temp".equals(f.getName()) && f.isDirectory())) {
                continue;
            }
            if (f.isDirectory()) {
                collect(f, out);
            } else {
                out.add(f);
            }
        }
    }

    private static String relative(File f) {
        Path base = AppFiles.base().toPath().toAbsolutePath().normalize();
        return base.relativize(f.toPath().toAbsolutePath().normalize()).toString().replace(File.separatorChar, '/');
    }

    /**
     * Name: create
     * Purpose: Writes a new backup of the current files. The caller saves
     * the system first so the backup is up to date.
     *
     * @param kind manual, automatic or safety
     * @param note short note shown in the list
     * @param user who made it
     * @return the backup file
     * @throws IOException if the backup cannot be written
     */
    public static File create(Kind kind, String note, String user) throws IOException {
        if (PreviewMode.isActive()) {
            throw new IOException(PreviewMode.MESSAGE);
        }
        LocalDateTime now = HrDates.now();
        File target = AppFiles.unique(folder(), "LumaCore-backup-" + STAMP.format(now) + "-"
                + kind.name().toLowerCase() + ".zip");
        File tmp = new File(folder(), "." + target.getName() + ".tmp");
        StringBuilder manifest = new StringBuilder();
        manifest.append("LumaCore HR backup\ncreated=").append(now).append("\nkind=").append(kind.name())
                .append("\nuser=").append(clean(user)).append("\nnote=").append(clean(note)).append("\n\n");
        int count = 0;
        try (ZipOutputStream zip = new ZipOutputStream(new FileOutputStream(tmp))) {
            byte[] buffer = new byte[16384];
            for (File f : sources()) {
                String name = relative(f);
                zip.putNextEntry(new ZipEntry(name));
                try (InputStream in = new FileInputStream(f)) {
                    int n;
                    while ((n = in.read(buffer)) > 0) {
                        zip.write(buffer, 0, n);
                    }
                }
                zip.closeEntry();
                manifest.append(AppFiles.sha256(f)).append("  ").append(f.length()).append("  ").append(name).append('\n');
                count++;
            }
            zip.putNextEntry(new ZipEntry(MANIFEST));
            zip.write(manifest.toString().getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        } catch (IOException e) {
            Files.deleteIfExists(tmp.toPath());
            throw e;
        }
        if (count == 0) {
            Files.deleteIfExists(tmp.toPath());
            throw new IOException("There is nothing to back up yet.");
        }
        try {
            Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
        AppFiles.restrict(target);
        return target;
    }

    private static String clean(String s) {
        return s == null ? "" : s.replace('\n', ' ').replace('\r', ' ').trim();
    }

    /**
     * Name: list
     * Purpose: Lists the backups in the backups folder, newest first.
     *
     * @return backups that have a readable manifest
     */
    public static List<Info> list() {
        List<Info> out = new ArrayList<>();
        File[] files = folder().listFiles((dir, name) -> name.toLowerCase().endsWith(".zip") && !name.startsWith("."));
        if (files == null) {
            return out;
        }
        for (File f : files) {
            Info info = read(f);
            if (info != null) {
                out.add(info);
            }
        }
        out.sort((a, b) -> b.getCreated().compareTo(a.getCreated()));
        return out;
    }

    /**
     * Name: read
     * Purpose: Reads the summary of a backup file.
     *
     * @param f the ZIP file
     * @return the summary, or null if it is not a LumaCore backup
     */
    public static Info read(File f) {
        try (ZipFile zip = new ZipFile(f)) {
            Map<String, String> head = new LinkedHashMap<>();
            List<String[]> entries = new ArrayList<>();
            if (!manifest(zip, head, entries)) {
                return null;
            }
            Kind kind;
            try {
                kind = Kind.valueOf(head.get("kind"));
            } catch (RuntimeException e) {
                kind = Kind.MANUAL;
            }
            LocalDateTime created;
            try {
                created = LocalDateTime.parse(head.get("created"));
            } catch (RuntimeException e) {
                created = LocalDateTime.ofEpochSecond(f.lastModified() / 1000, 0, java.time.ZoneOffset.UTC);
            }
            return new Info(f, kind, created, head.getOrDefault("note", ""), head.getOrDefault("user", ""),
                    entries.size());
        } catch (IOException e) {
            return null;
        }
    }

    private static boolean manifest(ZipFile zip, Map<String, String> head, List<String[]> entries) throws IOException {
        ZipEntry m = zip.getEntry(MANIFEST);
        if (m == null) {
            return false;
        }
        try (BufferedReader r = new BufferedReader(new InputStreamReader(zip.getInputStream(m), StandardCharsets.UTF_8))) {
            String line = r.readLine();
            if (line == null || !line.startsWith("LumaCore HR backup")) {
                return false;
            }
            boolean body = false;
            while ((line = r.readLine()) != null) {
                if (line.isEmpty()) {
                    body = true;
                } else if (!body) {
                    int eq = line.indexOf('=');
                    if (eq > 0) {
                        head.put(line.substring(0, eq), line.substring(eq + 1));
                    }
                } else {
                    String[] parts = line.split("  ", 3);
                    if (parts.length == 3) {
                        entries.add(parts);
                    }
                }
            }
        }
        return true;
    }

    /**
     * Name: verify
     * Purpose: Checks every file in a backup against its recorded hash and
     * checks that the saved system inside can be loaded safely.
     *
     * @param f the backup
     * @return list of problems (empty when the backup is good)
     */
    public static List<String> verify(File f) {
        List<String> problems = new ArrayList<>();
        try (ZipFile zip = new ZipFile(f)) {
            Map<String, String> head = new LinkedHashMap<>();
            List<String[]> entries = new ArrayList<>();
            if (!manifest(zip, head, entries)) {
                problems.add("This is not a LumaCore HR backup (no manifest).");
                return problems;
            }
            boolean hasData = false;
            for (String[] e : entries) {
                ZipEntry z = zip.getEntry(e[2]);
                if (z == null) {
                    problems.add("Missing: " + e[2]);
                    continue;
                }
                try (InputStream in = zip.getInputStream(z)) {
                    if (!AppFiles.sha256(in).equals(e[0])) {
                        problems.add("Damaged (hash does not match): " + e[2]);
                    }
                }
                if (DataManager.DATA_FILE.equals(e[2])) {
                    hasData = true;
                    try (InputStream in = zip.getInputStream(z)) {
                        DataManager.readSafely(in);
                    } catch (IOException | ClassNotFoundException | RuntimeException ex) {
                        problems.add("The saved system in the backup cannot be loaded: " + ex.getMessage());
                    }
                }
            }
            if (!hasData) {
                problems.add("The backup does not contain " + DataManager.DATA_FILE + ".");
            }
        } catch (IOException e) {
            problems.add("The file cannot be read as a ZIP archive: " + e.getMessage());
        }
        return problems;
    }

    /**
     * Name: restore
     * Purpose: Restores a verified backup. A safety backup of the current
     * data is made first. Files are extracted to a staging folder and then
     * copied into place; files not in the backup are kept.
     *
     * @param f the backup
     * @param user who restores
     * @return the safety backup that was made (null if there was nothing
     * to back up)
     * @throws IOException if the backup is damaged or cannot be restored
     */
    public static File restore(File f, String user) throws IOException {
        if (PreviewMode.isActive()) {
            throw new IOException(PreviewMode.MESSAGE);
        }
        List<String> problems = verify(f);
        if (!problems.isEmpty()) {
            throw new IOException("The backup failed its check, so nothing was restored:\n- "
                    + String.join("\n- ", problems));
        }
        File safety = null;
        try {
            safety = create(Kind.SAFETY, "Before restoring " + f.getName(), user);
        } catch (IOException nothingToSave) {
            if (new File(AppFiles.base(), DataManager.DATA_FILE).exists()) {
                throw new IOException("A safety backup could not be made, so nothing was restored: "
                        + nothingToSave.getMessage());
            }
        }
        File staging = new File(folder(), ".restore-" + System.currentTimeMillis());
        Path stagingPath = staging.toPath().toAbsolutePath().normalize();
        List<String> names = new ArrayList<>();
        try (ZipFile zip = new ZipFile(f)) {
            for (ZipEntry z : Collections.list(zip.entries())) {
                if (z.isDirectory() || MANIFEST.equals(z.getName())) {
                    continue;
                }
                Path out = stagingPath.resolve(z.getName()).normalize();
                if (!out.startsWith(stagingPath) || z.getName().contains("..")) {
                    throw new IOException("Unsafe path in backup: " + z.getName());
                }
                Files.createDirectories(out.getParent());
                try (InputStream in = zip.getInputStream(z)) {
                    Files.copy(in, out, StandardCopyOption.REPLACE_EXISTING);
                }
                names.add(z.getName());
            }
            Path base = AppFiles.base().toPath().toAbsolutePath().normalize();
            // data file last, so the program never sees a half-restored state
            names.remove(DataManager.DATA_FILE);
            names.add(DataManager.DATA_FILE);
            for (String name : names) {
                Path from = stagingPath.resolve(name);
                Path to = base.resolve(name).normalize();
                if (!to.startsWith(base)) {
                    throw new IOException("Unsafe path in backup: " + name);
                }
                Files.createDirectories(to.getParent());
                to.toFile().setWritable(true, true);
                Path tmp = to.resolveSibling("." + to.getFileName() + ".restore");
                Files.copy(from, tmp, StandardCopyOption.REPLACE_EXISTING);
                try {
                    Files.move(tmp, to, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                } catch (IOException e) {
                    Files.move(tmp, to, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        } finally {
            deleteTree(staging);
        }
        return safety;
    }

    private static void deleteTree(File f) {
        File[] children = f.listFiles();
        if (children != null) {
            for (File c : children) {
                deleteTree(c);
            }
        }
        if (f.exists() && !f.delete()) {
            f.deleteOnExit();
        }
    }

    /**
     * Name: importFile
     * Purpose: Copies a backup from elsewhere (e.g. a USB stick) into the
     * backups folder after checking it.
     *
     * @param f the backup
     * @return the copy
     * @throws IOException if it is not a valid backup
     */
    public static File importFile(File f) throws IOException {
        if (PreviewMode.isActive()) {
            throw new IOException(PreviewMode.MESSAGE);
        }
        List<String> problems = verify(f);
        if (!problems.isEmpty()) {
            throw new IOException("This backup failed its check:\n- " + String.join("\n- ", problems));
        }
        File target = AppFiles.unique(folder(), AppFiles.safeName(f.getName().replaceAll("(?i)\\.zip$", "")) + ".zip");
        Files.copy(f.toPath(), target.toPath());
        return target;
    }

    // ---- Actions of a signed-in user -------------------------------------
    // The methods above are also used by start-up code, where nobody is
    // signed in. Every screen uses the methods below, which check the
    // permission and write the audit entry.

    /**
     * Name: createFor
     * Purpose: Makes a manual backup for the signed-in user.
     *
     * @param system the HR system
     * @param note short note
     * @return the backup
     * @throws IOException if it cannot be written
     */
    static File createFor(HrSystem system, String note) throws IOException {
        system.require(UserAccount.Permission.MANAGE_BACKUPS);
        File f = create(Kind.MANUAL, note, system.getCurrentUserName());
        system.audit("BACKUP", f.getName(), "Manual backup created");
        return f;
    }

    /**
     * Name: importFor
     * Purpose: Checks and imports a backup for the signed-in user.
     *
     * @param system the HR system
     * @param f the backup
     * @return the copy
     * @throws IOException if it is not a valid backup
     */
    static File importFor(HrSystem system, File f) throws IOException {
        system.require(UserAccount.Permission.MANAGE_BACKUPS);
        File copy = importFile(f);
        system.audit("BACKUP", copy.getName(), "Backup imported");
        return copy;
    }

    /**
     * Name: exportFor
     * Purpose: Copies a backup to another place for the signed-in user.
     *
     * @param system the HR system
     * @param f the backup
     * @param target the new file
     * @throws IOException if it cannot be copied
     */
    static void exportFor(HrSystem system, File f, File target) throws IOException {
        PreviewMode.requireWritable();
        system.require(UserAccount.Permission.MANAGE_BACKUPS);
        Files.copy(f.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
        system.audit("BACKUP", f.getName(), "Backup exported");
    }

    /**
     * Name: restoreFor
     * Purpose: Restores a backup for the signed-in user and then adds the
     * current audit log to the restored data, so a restore cannot be used
     * to remove traces.
     *
     * @param system the HR system that is replaced
     * @param f the backup
     * @param data manager of the data file
     * @return the safety backup
     * @throws IOException if the restore fails
     */
    static File restoreFor(HrSystem system, File f, DataManager data) throws IOException {
        system.require(UserAccount.Permission.MANAGE_BACKUPS);
        system.audit("RESTORE", f.getName(), "Restore started");
        data.saveSystem(system);
        File safety = restore(f, system.getCurrentUserName());
        HrSystem restored = data.loadSystem();
        if (restored == null) {
            throw new IOException("The restored data could not be loaded. The previous data is in "
                    + (safety == null ? "the backups folder." : safety.getName() + "."));
        }
        int kept = restored.keepAuditOf(system);
        restored.audit("RESTORE", f.getName(), "Data restored by " + system.getCurrentUserName() + ", " + kept
                + " newer audit entries kept");
        if (!data.saveSystem(restored)) {
            throw new IOException(data.getLastMessage());
        }
        return safety;
    }

    /**
     * Name: prune
     * Purpose: Deletes the oldest automatic backups beyond the number to
     * keep. Manual and safety backups are never deleted automatically.
     *
     * @param keep automatic backups to keep
     * @return number deleted
     */
    public static int prune(int keep) {
        int seen = 0;
        int deleted = 0;
        for (Info i : list()) {
            if (i.getKind() == Kind.AUTO && ++seen > Math.max(1, keep) && i.getFile().delete()) {
                deleted++;
            }
        }
        return deleted;
    }

    /**
     * Name: latest
     * Purpose: Returns the newest backup.
     *
     * @return backup or null
     */
    public static Info latest() {
        List<Info> all = list();
        return all.isEmpty() ? null : all.get(0);
    }

    /**
     * Name: autoBackupIfDue
     * Purpose: Makes an automatic backup when the configured number of
     * days has passed since the last one, then removes old ones.
     *
     * @param system the system (for the settings)
     * @return the backup made, or null
     */
    public static File autoBackupIfDue(HrSystem system) {
        CompanySettings co = system.getCompany();
        if (co.getAutoBackupDays() <= 0) {
            return null;
        }
        LocalDateTime last = null;
        for (Info i : list()) {
            if (i.getKind() == Kind.AUTO) {
                last = i.getCreated();
                break;
            }
        }
        if (last != null && last.plusDays(co.getAutoBackupDays()).isAfter(HrDates.now())) {
            return null;
        }
        try {
            File f = create(Kind.AUTO, "Scheduled automatic backup", "system");
            prune(co.getKeepAutoBackups());
            return f;
        } catch (IOException e) {
            return null;
        }
    }

    /**
     * Name: readAll
     * Purpose: Reads a whole stream (helper).
     */
    static byte[] readAll(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] b = new byte[8192];
        int n;
        while ((n = in.read(b)) > 0) {
            out.write(b, 0, n);
        }
        return out.toByteArray();
    }
}
