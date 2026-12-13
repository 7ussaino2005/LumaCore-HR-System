package hrsystem;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Window;
import java.io.File;
import java.io.IOException;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.swing.JButton;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

/**
 * Name: DocumentViewer
 * Purpose: GUI dialog that shows a record (case file, letter, report) as
 * read-only text with buttons to copy it, open it as PDF or Word, print
 * it, or prepare it for sharing by e-mail. Every action can be reported
 * to an access log through a callback.
 *
 * @author Hussain Alaskari
 * @version 4.0
 */
public class DocumentViewer extends ModalDialog {

    private static final long serialVersionUID = 1L;

    private final transient Supplier<OfficialDocument> document;
    private final transient CompanySettings company;
    private final transient Consumer<String> log;

    /**
     * Name: DocumentViewer Constructor
     *
     * @param parent component the dialog belongs to
     * @param title dialog title
     * @param text text shown in the viewer
     * @param document builds the official document (may be null for text only)
     * @param company company details for the letterhead
     * @param log receives "Copied", "Opened PDF"... for the access log (may be null)
     */
    public DocumentViewer(Component parent, String title, String text, Supplier<OfficialDocument> document,
            CompanySettings company, Consumer<String> log) {
        super(parent instanceof Window ? (Window) parent : SwingUtilities.getWindowAncestor(parent), title, 760);
        this.document = document;
        this.company = company;
        this.log = log;
        JTextArea area = new JTextArea(text, 24, 70) {
            private static final long serialVersionUID = 1L;

            @Override
            public void copy() {
                super.copy();
                if (getSelectedText() != null) {
                    note("Copied text"); // also when copied with the keyboard
                }
            }
        };
        UITheme.styleTextArea(area, "");
        area.setEditable(false);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        area.setCaretPosition(0);
        JScrollPane scroll = new JScrollPane(area);
        UITheme.styleScrollPane(scroll, UITheme.SURFACE);
        scroll.setPreferredSize(new Dimension(700, 460));
        addRow(scroll, 0, 0);
        ClipboardSupport.install(area);

        addFooterButton(button("Copy Text", UITheme.ButtonStyle.SECONDARY, () -> {
            if (document != null) {
                DocumentExport.copyText(document.get());
                note("Copied text");
            } else {
                area.selectAll();
                area.copy();
                area.select(0, 0);
            }
            showSuccess("Copied to the clipboard.");
        }));
        if (document != null) {
            addFooterButton(button("Word", UITheme.ButtonStyle.SECONDARY, () -> {
                DocumentExport.open(document.get(), company, DocumentExport.Format.WORD);
                note("Opened as Word");
            }));
            addFooterButton(button("Print", UITheme.ButtonStyle.SECONDARY, () -> {
                String msg = DocumentExport.print(document.get(), company);
                note("Printed");
                AppDialog.showMessage(this, "Print", msg, AppDialog.Kind.INFO);
            }));
            addFooterButton(button("Share", UITheme.ButtonStyle.SECONDARY, () -> {
                File f = DocumentExport.share(document.get(), company);
                note("Prepared for sharing");
                AppDialog.showMessage(this, "Share", "The PDF is ready to attach:\n" + f.getAbsolutePath()
                        + "\n\nYour e-mail program was opened (if one is set up). Check the recipient before "
                        + "sending - confidential records must only go to authorised people.", AppDialog.Kind.INFO);
            }));
            addFooterButton(button("Open PDF", UITheme.ButtonStyle.PRIMARY, () -> {
                DocumentExport.open(document.get(), company, DocumentExport.Format.PDF);
                note("Opened as PDF");
            }));
        }
    }

    /** Work that may fail with an I/O error. */
    private interface Action {
        void run() throws IOException;
    }

    private JButton button(String text, UITheme.ButtonStyle style, Action action) {
        JButton b = UITheme.button(text, style);
        b.addActionListener(e -> {
            try {
                action.run();
            } catch (IOException | RuntimeException ex) {
                AppDialog.showError(this, text, ex.getMessage() == null ? ex.toString() : ex.getMessage());
            }
        });
        return b;
    }

    private void note(String action) {
        if (log != null) {
            log.accept(action);
        }
    }

    /**
     * Name: show
     * Purpose: Opens the viewer.
     */
    public static void show(Component parent, String title, String text, Supplier<OfficialDocument> document,
            CompanySettings company, Consumer<String> log) {
        new DocumentViewer(parent, title, text, document, company, log).open();
    }
}
