package hrsystem;

import java.awt.Desktop;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Name: AppFiles
 * Purpose: Utility class for the local folders the program uses next to
 * hrsystem.ser, plus file hashing and safe file names. All paths are
 * relative to the folder the program runs from, so the system can be
 * moved to another computer without changing any path.
 *
 * <pre>
 *   hrsystem.ser          saved data (unchanged location)
 *   backups/              backup archives (.zip with a SHA-256 manifest)
 *   documents/letters/    issued letters and certificates (PDF / Word)
 *   documents/complaints/ complaint forms and receipts
 *   attachments/          evidence uploaded to complaints (read-only copies)
 *   assets/               company stamp and signature images
 * </pre>
 *
 * Folders are created on first use and, where the operating system
 * allows it, made readable only by the current user.
 *
 * @author Hussain Alaskari
 * @version 4.0
 */
public final class AppFiles {

    /** Folder for backup archives. */
    public static final String BACKUPS = "backups";

    /** Folder for generated documents. */
    public static final String DOCUMENTS = "documents";

    /** Folder for uploaded evidence. */
    public static final String ATTACHMENTS = "attachments";

    /** Folder for the stamp and signature images. */
    public static final String ASSETS = "assets";

    private static final char[] HEX = "0123456789abcdef".toCharArray();

    private AppFiles() {
    }

    /**
     * Name: base
     * Purpose: Returns the folder the program runs from.
     *
     * @return the base folder
     */
    public static File base() {
        return new File(System.getProperty("user.dir"));
    }

    /**
     * Name: folder
     * Purpose: Returns (and creates) a sub-folder of the base folder.
     *
     * @param parts folder names, e.g. "documents", "letters"
     * @return the folder
     */
    public static File folder(String... parts) {
        File f = base();
        for (String p : parts) {
            f = new File(f, p);
        }
        if (!f.isDirectory() && !f.mkdirs()) {
            throw new IllegalStateException("The folder " + f.getAbsolutePath() + " could not be created.");
        }
        restrict(f);
        return f;
    }

    /**
     * Name: restrict
     * Purpose: Makes a file or folder readable and writable by the owner
     * only (best effort; some systems ignore it).
     *
     * @param f the file
     */
    public static void restrict(File f) {
        f.setReadable(false, false);
        f.setReadable(true, true);
        f.setWritable(false, false);
        f.setWritable(true, true);
        if (f.isDirectory()) {
            f.setExecutable(false, false);
            f.setExecutable(true, true);
        }
    }

    /**
     * Name: sha256
     * Purpose: Returns the SHA-256 hash of a file as hexadecimal text.
     *
     * @param file the file
     * @return the hash
     * @throws IOException if the file cannot be read
     */
    public static String sha256(File file) throws IOException {
        try (InputStream in = new FileInputStream(file)) {
            return sha256(in);
        }
    }

    /**
     * Name: sha256
     * Purpose: Hashes a stream (the stream is read to the end).
     *
     * @param in the stream
     * @return the hash as hexadecimal text
     * @throws IOException if reading fails
     */
    public static String sha256(InputStream in) throws IOException {
        MessageDigest d = digest();
        byte[] buffer = new byte[8192];
        int n;
        while ((n = in.read(buffer)) > 0) {
            d.update(buffer, 0, n);
        }
        return hex(d.digest());
    }

    /**
     * Name: sha256
     * Purpose: Hashes bytes.
     *
     * @param data the bytes
     * @return the hash as hexadecimal text
     */
    public static String sha256(byte[] data) {
        return hex(digest().digest(data));
    }

    private static MessageDigest digest() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available.", e);
        }
    }

    private static String hex(byte[] bytes) {
        char[] out = new char[bytes.length * 2];
        for (int i = 0; i < bytes.length; i++) {
            out[i * 2] = HEX[(bytes[i] >> 4) & 0xF];
            out[i * 2 + 1] = HEX[bytes[i] & 0xF];
        }
        return new String(out);
    }

    /**
     * Name: safeName
     * Purpose: Turns any text into a safe file name (letters, digits,
     * dash, dot and underscore only).
     *
     * @param text the text
     * @return a safe file name, never empty
     */
    public static String safeName(String text) {
        String s = text == null ? "" : text.replaceAll("[^A-Za-z0-9._-]+", "_").replaceAll("_+", "_");
        s = s.replaceAll("^[._]+", "");
        if (s.length() > 80) {
            s = s.substring(0, 80);
        }
        return s.isEmpty() ? "file" : s;
    }

    /**
     * Name: copyReadOnly
     * Purpose: Copies a file and marks the copy read-only, so the original
     * of an issued document or evidence file is not changed by accident.
     *
     * @param source the file to copy
     * @param target the new file (must not exist)
     * @throws IOException if copying fails
     */
    public static void copyReadOnly(File source, File target) throws IOException {
        PreviewMode.requireWritable();
        Files.copy(source.toPath(), target.toPath(), StandardCopyOption.COPY_ATTRIBUTES);
        restrict(target);
        target.setWritable(false, false);
    }

    /**
     * Name: unique
     * Purpose: Returns a file in a folder whose name is not taken yet.
     *
     * @param folder the folder
     * @param name the wanted name
     * @return a file that does not exist
     */
    public static File unique(File folder, String name) {
        File f = new File(folder, name);
        int dot = name.lastIndexOf('.');
        String stem = dot > 0 ? name.substring(0, dot) : name;
        String ext = dot > 0 ? name.substring(dot) : "";
        for (int i = 2; f.exists(); i++) {
            f = new File(folder, stem + "-" + i + ext);
        }
        return f;
    }

    /**
     * Name: open
     * Purpose: Opens a file or folder with the operating system's default
     * program (PDF viewer, Word, Finder / Explorer).
     *
     * @param f the file or folder
     * @throws IOException if it cannot be opened
     */
    public static void open(File f) throws IOException {
        if (!Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
            throw new IOException("This computer cannot open files from Java. The file is at "
                    + f.getAbsolutePath());
        }
        Desktop.getDesktop().open(f);
    }

    /**
     * Name: sizeText
     * Purpose: Formats a file size for people.
     *
     * @param bytes the size
     * @return e.g. "2.4 MB"
     */
    public static String sizeText(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        }
        if (bytes < 1024 * 1024) {
            return String.format("%.1f KB", bytes / 1024.0);
        }
        return String.format("%.1f MB", bytes / (1024.0 * 1024));
    }
}
