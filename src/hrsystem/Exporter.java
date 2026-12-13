package hrsystem;

import java.awt.Component;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JFileChooser;
import javax.swing.filechooser.FileNameExtensionFilter;

/**
 * Name: Exporter
 * Purpose: Utility class that exports reports without external
 * libraries: CSV files that open directly in Excel (UTF-8 with BOM), and
 * simple multi-page PDF documents (text and tables). Exports are written
 * to the audit log because they may contain personal data (PDPL).
 *
 * @author Hussain Alaskari
 * @version 3.0
 */
public final class Exporter {

    private Exporter() {
    }

    /**
     * Name: toCsv
     * Purpose: Converts rows to CSV text (RFC 4180 quoting).
     *
     * @param rows rows including a header row
     * @return CSV text
     */
    public static String toCsv(List<String[]> rows) {
        StringBuilder sb = new StringBuilder();
        for (String[] row : rows) {
            for (int i = 0; i < row.length; i++) {
                if (i > 0) {
                    sb.append(',');
                }
                String v = row[i] == null ? "" : row[i];
                if (v.startsWith("=") || v.startsWith("+") || v.startsWith("-") || v.startsWith("@")) {
                    if (!v.matches("-?\\d+(\\.\\d+)?")) {
                        v = "'" + v; // prevent spreadsheet formula injection
                    }
                }
                if (v.contains(",") || v.contains("\"") || v.contains("\n")) {
                    v = "\"" + v.replace("\"", "\"\"") + "\"";
                }
                sb.append(v);
            }
            sb.append("\r\n");
        }
        return sb.toString();
    }

    /**
     * Name: writeCsv
     * Purpose: Writes rows to a CSV file.
     *
     * @param file the file
     * @param rows rows including a header row
     * @throws IOException if the file cannot be written
     */
    public static void writeCsv(File file, List<String[]> rows) throws IOException {
        try (Writer w = new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8)) {
            w.write('﻿');
            w.write(toCsv(rows));
        }
    }

    /**
     * Name: chooseFile
     * Purpose: Asks the user where to save a file.
     *
     * @param parent parent component
     * @param name suggested file name
     * @param extension extension without dot ("csv" or "pdf")
     * @return the chosen file, or null if cancelled
     */
    public static File chooseFile(Component parent, String name, String extension) {
        if (PreviewMode.isActive()) {
            AppDialog.showError(parent, "Export", PreviewMode.MESSAGE);
            return null;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Save " + extension.toUpperCase() + " file");
        chooser.setSelectedFile(new File(name.replaceAll("[\\\\/:*?\"<>|]", "-") + "." + extension));
        chooser.setFileFilter(new FileNameExtensionFilter(extension.toUpperCase() + " files", extension));
        if (chooser.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) {
            return null;
        }
        File f = chooser.getSelectedFile();
        if (!f.getName().toLowerCase().endsWith("." + extension)) {
            f = new File(f.getParentFile(), f.getName() + "." + extension);
        }
        if (f.exists() && !AppDialog.confirm(parent, "Replace File", f.getName()
                + " already exists. Replace it?", "Replace", true, null, null)) {
            return null;
        }
        return f;
    }

    /**
     * Name: exportCsv
     * Purpose: Asks for a file, writes CSV, audits and reports the result.
     *
     * @param parent parent component
     * @param system the system (for the audit log)
     * @param name suggested name
     * @param rows rows including a header
     */
    public static void exportCsv(Component parent, HrSystem system, String name, List<String[]> rows) {
        if (!system.can(UserAccount.Permission.EXPORT)) {
            AppDialog.showError(parent, "Export", "You do not have permission to export data.");
            return;
        }
        File f = chooseFile(parent, name, "csv");
        if (f == null) {
            return;
        }
        try {
            writeCsv(f, rows);
            system.audit("EXPORT", name, (rows.size() - 1) + " rows to " + f.getName());
            AppDialog.showMessage(parent, "Export", "Saved " + (rows.size() - 1) + " rows to\n"
                    + f.getAbsolutePath(), AppDialog.Kind.SUCCESS);
        } catch (IOException e) {
            AppDialog.showError(parent, "Export", "The file could not be saved: " + e.getMessage());
        }
    }

    /**
     * Name: exportPdf
     * Purpose: Asks for a file and writes a PDF report.
     *
     * @param parent parent component
     * @param system the system (for the audit log)
     * @param name suggested name
     * @param pdf the document
     */
    public static void exportPdf(Component parent, HrSystem system, String name, Pdf pdf) {
        if (!system.can(UserAccount.Permission.EXPORT)) {
            AppDialog.showError(parent, "Export", "You do not have permission to export data.");
            return;
        }
        exportOwnPdf(parent, system, name, pdf);
    }

    /**
     * Name: exportOwnPdf
     * Purpose: Saves a PDF about the signed-in user, such as their own
     * payslip. The export permission is not needed for your own document.
     *
     * @param parent parent component
     * @param system the system (for the audit log)
     * @param name suggested name
     * @param pdf the document
     */
    static void exportOwnPdf(Component parent, HrSystem system, String name, Pdf pdf) {
        File f = chooseFile(parent, name, "pdf");
        if (f == null) {
            return;
        }
        try (FileOutputStream out = new FileOutputStream(f)) {
            out.write(pdf.toBytes());
            system.audit("EXPORT", name, "PDF " + f.getName());
            AppDialog.showMessage(parent, "Export", "Saved PDF to\n" + f.getAbsolutePath(),
                    AppDialog.Kind.SUCCESS);
        } catch (IOException e) {
            AppDialog.showError(parent, "Export", "The file could not be saved: " + e.getMessage());
        }
    }

    /**
     * Name: Pdf
     * Purpose: Minimal PDF 1.4 writer for A4 reports: headings, text
     * paragraphs and fixed-width tables, with automatic page breaks.
     */
    public static final class Pdf {
        private static final int MARGIN = 40;
        private final boolean landscape;
        private final List<StringBuilder> pages = new ArrayList<>();
        private StringBuilder page;
        private float y;
        private final String title;

        /**
         * Name: Pdf Constructor
         * Purpose: Starts a document.
         *
         * @param title document title (printed on each page)
         * @param landscape true for landscape A4
         */
        public Pdf(String title, boolean landscape) {
            this.title = title;
            this.landscape = landscape;
            newPage();
        }

        private float width() {
            return landscape ? 842 : 595;
        }

        private float height() {
            return landscape ? 595 : 842;
        }

        private void newPage() {
            page = new StringBuilder();
            pages.add(page);
            y = height() - MARGIN;
            text("F2", 9, MARGIN, height() - 22, "LumaCore Engineering - " + title
                    + "    (generated " + HrDates.format(HrDates.now()) + ", page " + pages.size() + ")");
        }

        private void ensure(float needed) {
            if (y - needed < MARGIN) {
                newPage();
            }
        }

        private void text(String font, float size, float x, float yy, String s) {
            page.append("BT /").append(font).append(' ').append(size).append(" Tf ")
                    .append(x).append(' ').append(yy).append(" Td (").append(escape(s)).append(") Tj ET\n");
        }

        /**
         * Name: heading
         * Purpose: Adds a heading.
         *
         * @param s the text
         * @return this document
         */
        public Pdf heading(String s) {
            ensure(30);
            y -= 22;
            text("F2", 15, MARGIN, y, s);
            y -= 8;
            return this;
        }

        /**
         * Name: paragraph
         * Purpose: Adds wrapped text.
         *
         * @param s the text (\n starts a new line)
         * @return this document
         */
        public Pdf paragraph(String s) {
            int maxChars = (int) ((width() - 2 * MARGIN) / 5.2);
            for (String line : s.split("\n", -1)) {
                List<String> wrapped = wrap(line, maxChars);
                for (String w : wrapped) {
                    ensure(14);
                    y -= 14;
                    text("F1", 10, MARGIN, y, w);
                }
            }
            y -= 4;
            return this;
        }

        /**
         * Name: table
         * Purpose: Adds a table in a monospaced font; columns are sized to
         * their content and long values are shortened.
         *
         * @param rows rows including a header row
         * @return this document
         */
        public Pdf table(List<String[]> rows) {
            if (rows.isEmpty()) {
                return this;
            }
            int cols = rows.get(0).length;
            int[] w = new int[cols];
            for (String[] r : rows) {
                for (int i = 0; i < cols && i < r.length; i++) {
                    w[i] = Math.max(w[i], r[i] == null ? 0 : r[i].length());
                }
            }
            float fontSize = 8;
            int maxTotal = (int) ((width() - 2 * MARGIN) / (fontSize * 0.6));
            int total = 0;
            for (int i = 0; i < cols; i++) {
                w[i] = Math.min(w[i], 40);
                total += w[i] + 2;
            }
            while (total > maxTotal) {
                int widest = 0;
                for (int i = 1; i < cols; i++) {
                    if (w[i] > w[widest]) {
                        widest = i;
                    }
                }
                w[widest]--;
                total--;
            }
            boolean header = true;
            for (String[] r : rows) {
                ensure(12);
                y -= 12;
                StringBuilder line = new StringBuilder();
                for (int i = 0; i < cols; i++) {
                    String v = i < r.length && r[i] != null ? r[i] : "";
                    if (v.length() > w[i]) {
                        v = v.substring(0, Math.max(0, w[i] - 1)) + "~";
                    }
                    line.append(v);
                    for (int k = v.length(); k < w[i] + 2; k++) {
                        line.append(' ');
                    }
                }
                text(header ? "F4" : "F3", fontSize, MARGIN, y, line.toString());
                if (header) {
                    page.append("0.8 G ").append(MARGIN).append(' ').append(y - 3).append(" m ")
                            .append(width() - MARGIN).append(' ').append(y - 3).append(" l S 0 G\n");
                    header = false;
                }
            }
            y -= 8;
            return this;
        }

        private static List<String> wrap(String line, int max) {
            List<String> out = new ArrayList<>();
            String rest = line;
            while (rest.length() > max) {
                int cut = rest.lastIndexOf(' ', max);
                if (cut <= 0) {
                    cut = max;
                }
                out.add(rest.substring(0, cut));
                rest = rest.substring(cut).trim();
            }
            out.add(rest);
            return out;
        }

        private static String escape(String s) {
            StringBuilder sb = new StringBuilder();
            for (char c : s.toCharArray()) {
                if (c == '(' || c == ')' || c == '\\') {
                    sb.append('\\').append(c);
                } else if (c < 32 || c > 126) {
                    sb.append(c == '–' || c == '—' ? '-' : '?');
                } else {
                    sb.append(c);
                }
            }
            return sb.toString();
        }

        /**
         * Name: toBytes
         * Purpose: Produces the PDF file content.
         *
         * @return the bytes
         * @throws IOException never in practice
         */
        public byte[] toBytes() throws IOException {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            List<Integer> offsets = new ArrayList<>();
            write(out, "%PDF-1.4\n");
            int fonts = 3;
            int pagesObj = 2;
            int firstPage = fonts + 4;
            // 1 catalog, 2 pages, 3-6 fonts, then page/content pairs
            String[] fontNames = {"Helvetica", "Helvetica-Bold", "Courier", "Courier-Bold"};
            offsets.add(out.size());
            write(out, "1 0 obj << /Type /Catalog /Pages 2 0 R >> endobj\n");
            StringBuilder kids = new StringBuilder();
            for (int i = 0; i < pages.size(); i++) {
                kids.append(firstPage + i * 2).append(" 0 R ");
            }
            offsets.add(out.size());
            write(out, pagesObj + " 0 obj << /Type /Pages /Kids [" + kids + "] /Count " + pages.size()
                    + " >> endobj\n");
            for (int i = 0; i < 4; i++) {
                offsets.add(out.size());
                write(out, (fonts + i) + " 0 obj << /Type /Font /Subtype /Type1 /BaseFont /"
                        + fontNames[i] + " /Encoding /WinAnsiEncoding >> endobj\n");
            }
            for (int i = 0; i < pages.size(); i++) {
                int pageObj = firstPage + i * 2;
                byte[] content = pages.get(i).toString().getBytes(StandardCharsets.ISO_8859_1);
                offsets.add(out.size());
                write(out, pageObj + " 0 obj << /Type /Page /Parent 2 0 R /MediaBox [0 0 "
                        + (int) width() + " " + (int) height() + "] /Resources << /Font << /F1 3 0 R "
                        + "/F2 4 0 R /F3 5 0 R /F4 6 0 R >> >> /Contents " + (pageObj + 1) + " 0 R >> endobj\n");
                offsets.add(out.size());
                write(out, (pageObj + 1) + " 0 obj << /Length " + content.length + " >> stream\n");
                out.write(content);
                write(out, "\nendstream endobj\n");
            }
            int xref = out.size();
            write(out, "xref\n0 " + (offsets.size() + 1) + "\n0000000000 65535 f \n");
            for (int off : offsets) {
                write(out, String.format("%010d 00000 n \n", off));
            }
            write(out, "trailer << /Size " + (offsets.size() + 1) + " /Root 1 0 R /Info << /Title ("
                    + escape(title) + ") /Producer (LumaCore HR) >> >>\nstartxref\n" + xref + "\n%%EOF\n");
            return out.toByteArray();
        }

        private static void write(ByteArrayOutputStream out, String s) throws IOException {
            out.write(s.getBytes(StandardCharsets.ISO_8859_1));
        }
    }
}
