package hrsystem;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Name: OfficialDocument
 * Purpose: Architecture-domain class describing one official company
 * document (letter, certificate, complaint form, report) independently of
 * the file format. {@link DocumentPdf} and {@link DocumentWord} turn it
 * into a PDF or an editable Word file with the same content, letterhead,
 * reference number, page numbers and signature section.
 *
 * <p>Text may be English or Arabic. Paragraphs containing Arabic are laid
 * out right-to-left automatically.</p>
 *
 * @author Hussain Alaskari
 * @version 4.0
 */
public class OfficialDocument {

    /** A signature block at the end of the document. */
    public static final class Signature {
        private final String label;
        private final String name;
        private final String title;
        private final String typedSignature;
        private final LocalDateTime signedAt;
        private final boolean company;

        /**
         * Name: Signature Constructor
         *
         * @param label caption, e.g. "Employee"
         * @param name printed name
         * @param title job title or role
         * @param typedSignature typed electronic signature, or null
         * @param signedAt when it was signed electronically, or null
         * @param company true for the company's authorised signatory: the
         * configured signature image and stamp are printed here
         */
        public Signature(String label, String name, String title, String typedSignature,
                LocalDateTime signedAt, boolean company) {
            this.label = label == null ? "" : label;
            this.name = name == null ? "" : name;
            this.title = title == null ? "" : title;
            this.typedSignature = typedSignature;
            this.signedAt = signedAt;
            this.company = company;
        }

        public String getLabel() {
            return label;
        }

        public String getName() {
            return name;
        }

        public String getTitle() {
            return title;
        }

        public String getTypedSignature() {
            return typedSignature;
        }

        public LocalDateTime getSignedAt() {
            return signedAt;
        }

        public boolean isCompany() {
            return company;
        }
    }

    /** Kind of content block. */
    public enum Kind {
        HEADING, PARAGRAPH, FIELD, SIGNATURES
    }

    /** One block of content. */
    public static final class Block {
        private final Kind kind;
        private final String text;
        private final String value;
        private final List<Signature> signatures;

        Block(Kind kind, String text, String value, List<Signature> signatures) {
            this.kind = kind;
            this.text = text == null ? "" : text;
            this.value = value == null ? "" : value;
            this.signatures = signatures;
        }

        public Kind getKind() {
            return kind;
        }

        public String getText() {
            return text;
        }

        public String getValue() {
            return value;
        }

        public List<Signature> getSignatures() {
            return signatures;
        }
    }

    private final String title;
    private String titleAr = "";
    private final String reference;
    private LocalDate date = HrDates.today();
    private boolean draft;
    private String confidential;
    private final List<Block> blocks = new ArrayList<>();

    /**
     * Name: OfficialDocument Constructor
     *
     * @param title document title, e.g. "Salary Certificate"
     * @param reference unique reference number
     */
    public OfficialDocument(String title, String reference) {
        this.title = title;
        this.reference = reference == null ? "" : reference;
    }

    /**
     * Name: heading
     * Purpose: Adds a section heading.
     *
     * @param text heading
     * @return this document
     */
    public OfficialDocument heading(String text) {
        blocks.add(new Block(Kind.HEADING, text, null, null));
        return this;
    }

    /**
     * Name: paragraph
     * Purpose: Adds a paragraph (line breaks are kept).
     *
     * @param text the text
     * @return this document
     */
    public OfficialDocument paragraph(String text) {
        blocks.add(new Block(Kind.PARAGRAPH, text, null, null));
        return this;
    }

    /**
     * Name: field
     * Purpose: Adds a label / value row. Consecutive rows form a table.
     *
     * @param label label
     * @param value value
     * @return this document
     */
    public OfficialDocument field(String label, String value) {
        blocks.add(new Block(Kind.FIELD, label, value == null || value.trim().isEmpty() ? "-" : value, null));
        return this;
    }

    /**
     * Name: signatures
     * Purpose: Adds a row of signature blocks.
     *
     * @param signatures the signatures (1 to 3)
     * @return this document
     */
    public OfficialDocument signatures(Signature... signatures) {
        List<Signature> list = new ArrayList<>();
        Collections.addAll(list, signatures);
        blocks.add(new Block(Kind.SIGNATURES, null, null, list));
        return this;
    }

    /**
     * Name: isRtl
     * Purpose: Tells whether text contains Arabic letters.
     *
     * @param text the text
     * @return true if it should be laid out right-to-left
     */
    public static boolean isRtl(String text) {
        if (text == null) {
            return false;
        }
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (ch == '\u200F' || (ch >= 0x0600 && ch <= 0x06FF) || (ch >= 0x0750 && ch <= 0x077F)
                    || (ch >= 0xFB50 && ch <= 0xFDFF) || (ch >= 0xFE70 && ch <= 0xFEFF)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Name: toPlainText
     * Purpose: The document as plain text (for "Copy text").
     *
     * @return the text
     */
    public String toPlainText() {
        StringBuilder sb = new StringBuilder();
        sb.append(title.toUpperCase());
        if (!titleAr.isEmpty()) {
            sb.append("  /  ").append(titleAr);
        }
        sb.append("\nRef: ").append(reference).append("    Date: ").append(HrDates.format(date)).append('\n');
        if (draft) {
            sb.append("DRAFT - NOT SUBMITTED\n");
        }
        if (confidential != null) {
            sb.append(confidential).append('\n');
        }
        for (Block b : blocks) {
            switch (b.getKind()) {
                case HEADING:
                    sb.append('\n').append(b.getText()).append('\n');
                    break;
                case FIELD:
                    sb.append(b.getText()).append(": ").append(b.getValue()).append('\n');
                    break;
                case SIGNATURES:
                    sb.append('\n');
                    for (Signature s : b.getSignatures()) {
                        sb.append(s.getLabel()).append(": ").append(s.getName())
                                .append(s.getTypedSignature() == null ? "" : "  (signed: " + s.getTypedSignature()
                                + ", " + HrDates.format(s.getSignedAt()) + ")").append('\n');
                    }
                    break;
                default:
                    sb.append(b.getText()).append('\n');
                    break;
            }
        }
        return sb.toString();
    }

    public String getTitle() {
        return title;
    }

    public String getTitleAr() {
        return titleAr;
    }

    public void setTitleAr(String titleAr) {
        this.titleAr = titleAr == null ? "" : titleAr;
    }

    public String getReference() {
        return reference;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date == null ? HrDates.today() : date;
    }

    public boolean isDraft() {
        return draft;
    }

    public void setDraft(boolean draft) {
        this.draft = draft;
    }

    public String getConfidential() {
        return confidential;
    }

    public void setConfidential(String confidential) {
        this.confidential = confidential;
    }

    public List<Block> getBlocks() {
        return Collections.unmodifiableList(blocks);
    }
}
