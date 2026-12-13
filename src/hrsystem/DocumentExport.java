package hrsystem;

import java.awt.Desktop;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

/**
 * Name: DocumentExport
 * Purpose: Saves, opens, prints and shares {@link OfficialDocument}s as
 * PDF or Word files. Files are written to a temporary name first and then
 * moved into place, so a crash never leaves half a document behind.
 *
 * <p>Sharing opens the user's own e-mail program with a short message
 * and shows the file in Finder / Explorer so it can be attached. No
 * confidential content is put in the e-mail link itself, and nothing is
 * sent automatically; the program works fully offline.</p>
 *
 * @author Hussain Alaskari
 * @version 4.0
 */
public final class DocumentExport {

    /** File format. */
    public enum Format {
        PDF("pdf"), WORD("docx");

        private final String extension;

        Format(String extension) {
            this.extension = extension;
        }

        /** @return file extension without the dot */
        public String getExtension() {
            return extension;
        }
    }

    private DocumentExport() {
    }

    /**
     * Name: render
     * Purpose: Produces the file content in the given format.
     *
     * @param doc the document
     * @param co company details
     * @param format PDF or Word
     * @return file content
     * @throws IOException if the document cannot be produced
     */
    public static byte[] render(OfficialDocument doc, CompanySettings co, Format format) throws IOException {
        return format == Format.PDF ? DocumentPdf.render(doc, co) : DocumentWord.render(doc, co);
    }

    /**
     * Name: writeAtomic
     * Purpose: Writes bytes to a file through a temporary file and an
     * atomic move.
     *
     * @param target the file
     * @param data the content
     * @throws IOException if writing fails
     */
    public static void writeAtomic(File target, byte[] data) throws IOException {
        PreviewMode.requireWritable();
        File dir = target.getAbsoluteFile().getParentFile();
        if (dir != null && !dir.isDirectory() && !dir.mkdirs()) {
            throw new IOException("The folder " + dir + " cannot be created.");
        }
        File tmp = new File(dir, "." + target.getName() + ".tmp");
        Files.write(tmp.toPath(), data);
        try {
            Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException atomicNotSupported) {
            Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /**
     * Name: save
     * Purpose: Writes the document to a file.
     *
     * @param doc the document
     * @param co company details
     * @param format PDF or Word
     * @param target the file
     * @throws IOException if writing fails
     */
    public static void save(OfficialDocument doc, CompanySettings co, Format format, File target) throws IOException {
        writeAtomic(target, render(doc, co, format));
    }

    /**
     * Name: saveTemp
     * Purpose: Writes the document to the program's temporary documents
     * folder (for opening, previewing and printing).
     *
     * @param doc the document
     * @param co company details
     * @param format PDF or Word
     * @return the file
     * @throws IOException if writing fails
     */
    public static File saveTemp(OfficialDocument doc, CompanySettings co, Format format) throws IOException {
        File folder = AppFiles.folder(AppFiles.DOCUMENTS, "temp");
        String name = AppFiles.safeName(doc.getTitle() + " " + doc.getReference()) + "." + format.getExtension();
        File f = new File(folder, name);
        if (f.exists() && !f.canWrite()) {
            f = AppFiles.unique(folder, name);
        }
        save(doc, co, format, f);
        return f;
    }

    /**
     * Name: open
     * Purpose: Opens the document with the computer's PDF viewer or Word.
     *
     * @param doc the document
     * @param co company details
     * @param format PDF or Word
     * @return the file that was opened
     * @throws IOException if it cannot be written or opened
     */
    public static File open(OfficialDocument doc, CompanySettings co, Format format) throws IOException {
        File f = saveTemp(doc, co, format);
        AppFiles.open(f);
        return f;
    }

    /**
     * Name: print
     * Purpose: Sends the PDF to the default printer through the operating
     * system, or opens it for printing if direct printing is not
     * available.
     *
     * @param doc the document
     * @param co company details
     * @return a message for the user
     * @throws IOException if the file cannot be produced
     */
    public static String print(OfficialDocument doc, CompanySettings co) throws IOException {
        File f = saveTemp(doc, co, Format.PDF);
        if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.PRINT)) {
            try {
                Desktop.getDesktop().print(f);
                return "The document was sent to the default printer.";
            } catch (IOException | UnsupportedOperationException ignored) {
                // fall through and open it instead
            }
        }
        AppFiles.open(f);
        return "The PDF was opened - use the viewer's Print command (Ctrl+P / Cmd+P).";
    }

    /**
     * Name: copyText
     * Purpose: Copies the document's text to the clipboard.
     *
     * @param doc the document
     */
    public static void copyText(OfficialDocument doc) {
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(doc.toPlainText()), null);
    }

    /**
     * Name: share
     * Purpose: Prepares the PDF, shows it in the file manager and opens a
     * new e-mail with a neutral subject so the user can attach it. The
     * e-mail link carries no confidential content.
     *
     * @param doc the document
     * @param co company details
     * @return the prepared file
     * @throws IOException if the file cannot be written
     */
    public static File share(OfficialDocument doc, CompanySettings co) throws IOException {
        File f = saveTemp(doc, co, Format.PDF);
        reveal(f);
        if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.MAIL)) {
            String subject = enc(doc.getTitle() + " - " + doc.getReference());
            String body = enc("Please find the attached document (" + f.getName() + ").\n\n" + co.getName());
            Desktop.getDesktop().mail(URI.create("mailto:?subject=" + subject + "&body=" + body));
        }
        return f;
    }

    /**
     * Name: reveal
     * Purpose: Shows a file's folder in Finder / Explorer.
     *
     * @param f the file
     */
    public static void reveal(File f) {
        try {
            AppFiles.open(f.getAbsoluteFile().getParentFile());
        } catch (IOException ignored) {
            // the path is shown to the user by the caller
        }
    }

    private static String enc(String s) {
        try {
            return URLEncoder.encode(s, "UTF-8").replace("+", "%20");
        } catch (java.io.UnsupportedEncodingException e) {
            return "";
        }
    }
}
