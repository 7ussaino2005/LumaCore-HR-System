package hrsystem;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.font.LineBreakMeasurer;
import java.awt.font.TextAttribute;
import java.awt.font.TextLayout;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.text.AttributedString;
import java.text.Bidi;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.zip.DeflaterOutputStream;
import javax.imageio.ImageIO;

/**
 * Name: DocumentPdf
 * Purpose: Writes an {@link OfficialDocument} as an A4 PDF with the
 * company letterhead and logo on every page, the reference number, page
 * numbers ("Page 1 of 2"), an optional DRAFT watermark, a confidentiality
 * banner and a signature section with the optional signature image and
 * company stamp.
 *
 * <p>The PDF is written directly (no extra library is needed, so the
 * project builds offline with the JDK alone). Latin text is real text, so
 * the PDF is searchable. Text in other scripts such as Arabic cannot use
 * the standard PDF fonts, so those lines are drawn by Java's own text
 * engine, which shapes Arabic letters and lays them out right-to-left, and
 * placed in the PDF as sharp high-resolution images. The editable Word
 * version keeps all text as text.</p>
 *
 * @author Hussain Alaskari
 * @version 4.0
 */
final class DocumentPdf {

    private static final float W = 595.28f;
    private static final float H = 841.89f;
    private static final float ML = 56;
    private static final float MR = 56;
    private static final float CONTENT_TOP = H - 132;
    private static final float BOTTOM = 72;
    private static final float CW = W - ML - MR;
    private static final int SCALE = 3;

    private static final float[] NAVY = {0.118f, 0.161f, 0.231f};
    private static final float[] TEXT = {0.067f, 0.094f, 0.153f};
    private static final float[] GREY = {0.42f, 0.45f, 0.50f};
    private static final float[] RED = {0.60f, 0.11f, 0.11f};
    private static final Color AWT_NAVY = new Color(30, 41, 59);
    private static final Color AWT_TEXT = new Color(17, 24, 39);

    /** Helvetica glyph widths (1/1000 em) for characters 32 to 126. */
    private static final int[] HELVETICA = {
        278, 278, 355, 556, 556, 889, 667, 191, 333, 333, 389, 584, 278, 333, 278, 278,
        556, 556, 556, 556, 556, 556, 556, 556, 556, 556, 278, 278, 584, 584, 584, 556,
        1015, 667, 667, 722, 722, 667, 611, 778, 722, 278, 500, 667, 556, 833, 722, 778,
        667, 778, 722, 667, 611, 722, 667, 944, 667, 667, 611, 278, 278, 278, 469, 556,
        333, 556, 556, 500, 556, 556, 278, 556, 556, 222, 222, 500, 222, 833, 556, 556,
        556, 556, 333, 500, 278, 556, 500, 722, 500, 500, 500, 334, 260, 334, 584};

    private final OfficialDocument doc;
    private final CompanySettings co;
    private final List<StringBuilder> pages = new ArrayList<>();
    private final List<BufferedImage> images = new ArrayList<>();
    private StringBuilder page;
    private float y;
    private int logoIndex = -1;

    private DocumentPdf(OfficialDocument doc, CompanySettings co) {
        this.doc = doc;
        this.co = co;
    }

    /**
     * Name: render
     * Purpose: Produces the PDF bytes.
     *
     * @param doc the document
     * @param co company details for the letterhead
     * @return PDF file content
     * @throws IOException if writing fails
     */
    static byte[] render(OfficialDocument doc, CompanySettings co) throws IOException {
        DocumentPdf p = new DocumentPdf(doc, co);
        p.layout();
        return p.toBytes();
    }

    // ------------------------------------------------------------------
    // Text measuring and encoding
    // ------------------------------------------------------------------

    private static int winAnsi(char c) {
        if (c >= 32 && c <= 126) {
            return c;
        }
        if (c >= 0xA0 && c <= 0xFF) {
            return c;
        }
        switch (c) {
            case '–': return 0x96;
            case '—': return 0x97;
            case '‘': return 0x91;
            case '’': return 0x92;
            case '“': return 0x93;
            case '”': return 0x94;
            case '•': return 0x95;
            case '…': return 0x85;
            case '€': return 0x80;
            case '\t': return ' ';
            default: return -1;
        }
    }

    private static boolean isLatin(String s) {
        for (int i = 0; i < s.length(); i++) {
            if (winAnsi(s.charAt(i)) < 0) {
                return false;
            }
        }
        return true;
    }

    private static float width(String s, float size, boolean bold) {
        float w = 0;
        for (int i = 0; i < s.length(); i++) {
            int c = winAnsi(s.charAt(i));
            w += c >= 32 && c <= 126 ? HELVETICA[c - 32] : 556;
        }
        return w * size / 1000f * (bold ? 1.08f : 1f);
    }

    private static String encode(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            int c = winAnsi(s.charAt(i));
            if (c < 0) {
                c = '?';
            }
            if (c == '(' || c == ')' || c == '\\') {
                sb.append('\\');
            }
            sb.append((char) c);
        }
        return sb.toString();
    }

    private static List<String> wrap(String text, float size, boolean bold, float max) {
        List<String> out = new ArrayList<>();
        for (String para : text.split("\n", -1)) {
            String[] words = para.split(" ");
            StringBuilder line = new StringBuilder();
            for (String word : words) {
                String test = line.length() == 0 ? word : line + " " + word;
                if (width(test, size, bold) <= max || line.length() == 0) {
                    line.setLength(0);
                    line.append(test);
                    // a single word longer than the line is cut
                    while (width(line.toString(), size, bold) > max && line.length() > 1) {
                        int cut = line.length() - 1;
                        while (cut > 1 && width(line.substring(0, cut), size, bold) > max) {
                            cut--;
                        }
                        out.add(line.substring(0, cut));
                        line.delete(0, cut);
                    }
                } else {
                    out.add(line.toString());
                    line.setLength(0);
                    line.append(word);
                }
            }
            out.add(line.toString());
        }
        return out;
    }

    // ------------------------------------------------------------------
    // Drawing primitives
    // ------------------------------------------------------------------

    private static String rgb(float[] c) {
        return fmt(c[0]) + " " + fmt(c[1]) + " " + fmt(c[2]);
    }

    private static String fmt(float f) {
        return String.format(Locale.ROOT, "%.3f", f);
    }

    private void text(String font, float size, float x, float yy, String s, float[] color) {
        page.append("BT /").append(font).append(' ').append(fmt(size)).append(" Tf ").append(rgb(color))
                .append(" rg ").append(fmt(x)).append(' ').append(fmt(yy)).append(" Td (").append(encode(s))
                .append(") Tj ET\n");
    }

    private void line(float x1, float y1, float x2, float y2, float widthPt, float[] color) {
        page.append(rgb(color)).append(" RG ").append(fmt(widthPt)).append(" w ").append(fmt(x1)).append(' ')
                .append(fmt(y1)).append(" m ").append(fmt(x2)).append(' ').append(fmt(y2)).append(" l S\n");
    }

    private void rect(float x, float yy, float w, float h, float[] fill) {
        page.append(rgb(fill)).append(" rg ").append(fmt(x)).append(' ').append(fmt(yy)).append(' ')
                .append(fmt(w)).append(' ').append(fmt(h)).append(" re f\n");
    }

    private void image(int index, float x, float yy, float w, float h) {
        page.append("q ").append(fmt(w)).append(" 0 0 ").append(fmt(h)).append(' ').append(fmt(x)).append(' ')
                .append(fmt(yy)).append(" cm /Im").append(index).append(" Do Q\n");
    }

    private int addImage(BufferedImage img) {
        images.add(img);
        return images.size() - 1;
    }

    /** Alignment of a text line. */
    private enum Align {
        LEFT, RIGHT, CENTER
    }

    /**
     * Renders text that the standard PDF fonts cannot show (Arabic and
     * other scripts) as image lines, wrapped to the given width.
     */
    private List<BufferedImage> unicodeLines(String text, float size, boolean bold, float max, Color color,
            Align align) {
        List<BufferedImage> out = new ArrayList<>();
        Font font = new Font(Font.DIALOG, bold ? Font.BOLD : Font.PLAIN, Math.round(size * SCALE));
        BufferedImage probe = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
        Graphics2D pg = probe.createGraphics();
        pg.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        FontRenderContext frc = pg.getFontRenderContext();
        pg.dispose();
        int widthPx = Math.round(max * SCALE);
        for (String para : text.split("\n", -1)) {
            if (para.isEmpty()) {
                out.add(clear(widthPx, Math.round(size * 1.4f * SCALE)));
                continue;
            }
            boolean ltr = new Bidi(para, Bidi.DIRECTION_DEFAULT_LEFT_TO_RIGHT).baseIsLeftToRight();
            AttributedString as = new AttributedString(para);
            as.addAttribute(TextAttribute.FONT, font);
            as.addAttribute(TextAttribute.RUN_DIRECTION, ltr ? TextAttribute.RUN_DIRECTION_LTR
                    : TextAttribute.RUN_DIRECTION_RTL);
            LineBreakMeasurer m = new LineBreakMeasurer(as.getIterator(), frc);
            while (m.getPosition() < para.length()) {
                TextLayout layout = m.nextLayout(widthPx);
                int h = (int) Math.ceil(layout.getAscent() + layout.getDescent() + layout.getLeading() + SCALE);
                BufferedImage img = clear(widthPx, h);
                Graphics2D g = img.createGraphics();
                g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
                g.setColor(color);
                float adv = layout.getAdvance();
                Align a = align == Align.CENTER ? Align.CENTER : (ltr ? align : Align.RIGHT);
                float x = a == Align.LEFT ? 0 : a == Align.RIGHT ? widthPx - adv : (widthPx - adv) / 2f;
                layout.draw(g, x, layout.getAscent());
                g.dispose();
                out.add(img);
            }
        }
        return out;
    }

    private static BufferedImage clear(int w, int h) {
        return new BufferedImage(Math.max(1, w), Math.max(1, h), BufferedImage.TYPE_INT_ARGB);
    }

    private static BufferedImage blank(int w, int h) {
        BufferedImage img = new BufferedImage(Math.max(1, w), Math.max(1, h), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, img.getWidth(), img.getHeight());
        g.dispose();
        return img;
    }

    /** Draws one line of any text at the given baseline area; returns height used. */
    private float drawLine(String s, String font, float size, float x, float max, float[] color, Align align) {
        boolean bold = "F2".equals(font);
        if (isLatin(s)) {
            float w = width(s, size, bold);
            float xx = align == Align.LEFT ? x : align == Align.RIGHT ? x + max - w : x + (max - w) / 2;
            text(font, size, xx, y - size, s, color);
            return size * 1.38f;
        }
        float used = 0;
        Color c = new Color(color[0], color[1], color[2]);
        for (BufferedImage img : unicodeLines(s, size, bold, max, c, align)) {
            float h = img.getHeight() / (float) SCALE;
            image(addImage(img), x, y - used - h, max, h);
            used += h;
        }
        return used;
    }

    // ------------------------------------------------------------------
    // Page layout
    // ------------------------------------------------------------------

    private void newPage() {
        page = new StringBuilder();
        pages.add(page);
        letterhead();
        if (doc.isDraft()) {
            // light diagonal watermark
            page.append("q 0.88 0.88 0.88 rg BT /F2 120 Tf 0.707 0.707 -0.707 0.707 150 260 Tm (DRAFT) Tj ET Q\n");
        }
        y = CONTENT_TOP;
    }

    private void ensure(float needed) {
        if (y - needed < BOTTOM) {
            newPage();
        }
    }

    private void letterhead() {
        float top = H - 40;
        BufferedImage logo = loadLogo();
        if (logo != null) {
            if (logoIndex < 0) {
                logoIndex = addImage(logo);
            }
            float h = 44;
            float w = h * logo.getWidth() / logo.getHeight();
            if (w > 200) {
                w = 200;
                h = w * logo.getHeight() / logo.getWidth();
            }
            image(logoIndex, ML, top - h - (44 - h) / 2, w, h);
        }
        float right = W - MR;
        float yy = top - 14;
        String name = co.getName();
        text("F2", 15, right - width(name, 15, true), yy, name, NAVY);
        float saveY = y;
        y = yy - 6;
        if (!co.getNameAr().isEmpty()) {
            y -= drawLine(co.getNameAr(), "F2", 10.5f, right - 230, 230, NAVY, Align.RIGHT);
        }
        String address = co.getAddress();
        if (!address.isEmpty()) {
            y -= drawLine(address, "F1", 8.5f, right - 320, 320, GREY, Align.RIGHT);
        }
        StringBuilder contact = new StringBuilder();
        append(contact, co.getCrNumber().isEmpty() ? "" : "C.R. " + co.getCrNumber());
        append(contact, co.getPhone().isEmpty() ? "" : "Tel " + co.getPhone());
        append(contact, co.getEmail());
        append(contact, co.getWebsite());
        if (contact.length() > 0) {
            y -= drawLine(contact.toString(), "F1", 8.5f, right - 400, 400, GREY, Align.RIGHT);
        }
        y = saveY;
        line(ML, H - 108, W - MR, H - 108, 1.4f, NAVY);
        line(ML, H - 111, W - MR, H - 111, 0.6f, new float[] {0.96f, 0.65f, 0.14f});
    }

    private static void append(StringBuilder sb, String part) {
        if (part != null && !part.isEmpty()) {
            if (sb.length() > 0) {
                sb.append("  |  ");
            }
            sb.append(part);
        }
    }

    private static BufferedImage loadLogo() {
        try (InputStream in = DocumentPdf.class.getResourceAsStream("/hrsystem/logo.png")) {
            return in == null ? null : argb(ImageIO.read(in));
        } catch (IOException e) {
            return null;
        }
    }

    private static BufferedImage loadFile(String relative) {
        File f = CompanySettings.imageFile(relative);
        if (f == null) {
            return null;
        }
        try {
            return argb(ImageIO.read(f));
        } catch (IOException e) {
            return null;
        }
    }

    /** Converts an image to ARGB so its transparency is kept. */
    static BufferedImage argb(BufferedImage src) {
        if (src == null) {
            return null;
        }
        BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.drawImage(src, 0, 0, null);
        g.dispose();
        return out;
    }

    /** Puts a (possibly transparent) image on a white background. */
    static BufferedImage flatten(BufferedImage src) {
        if (src == null) {
            return null;
        }
        BufferedImage out = blank(src.getWidth(), src.getHeight());
        Graphics2D g = out.createGraphics();
        g.drawImage(src, 0, 0, null);
        g.dispose();
        return out;
    }

    private void layout() {
        newPage();
        // Title block
        y -= drawLine(doc.getTitle().toUpperCase(Locale.ROOT), "F2", 16, ML, CW, NAVY, Align.CENTER);
        if (!doc.getTitleAr().isEmpty()) {
            y -= drawLine(doc.getTitleAr(), "F2", 12, ML, CW, NAVY, Align.CENTER);
        }
        y -= 6;
        String ref = "Ref: " + doc.getReference();
        String date = "Date: " + HrDates.format(doc.getDate());
        text("F1", 9.5f, ML, y - 9.5f, ref, GREY);
        text("F1", 9.5f, W - MR - width(date, 9.5f, false), y - 9.5f, date, GREY);
        y -= 22;
        if (doc.isDraft()) {
            ensure(24);
            rect(ML, y - 20, CW, 20, new float[] {0.996f, 0.886f, 0.886f});
            text("F2", 9.5f, ML + 8, y - 13.5f, "DRAFT - NOT SUBMITTED. This copy has no official status.", RED);
            y -= 28;
        }
        if (doc.getConfidential() != null) {
            List<String> lines = wrap(doc.getConfidential(), 8.5f, false, CW - 16);
            float h = lines.size() * 11.5f + 10;
            ensure(h + 8);
            rect(ML, y - h, CW, h, new float[] {0.996f, 0.953f, 0.780f});
            float yy = y - 14;
            for (String l : lines) {
                text("F1", 8.5f, ML + 8, yy, l, new float[] {0.57f, 0.25f, 0.05f});
                yy -= 11.5f;
            }
            y -= h + 12;
        }
        boolean inFields = false;
        for (OfficialDocument.Block b : doc.getBlocks()) {
            if (b.getKind() != OfficialDocument.Kind.FIELD && inFields) {
                y -= 8;
                inFields = false;
            }
            switch (b.getKind()) {
                case HEADING:
                    ensure(34);
                    y -= 10;
                    y -= drawLine(b.getText(), "F2", 12, ML, CW, NAVY,
                            OfficialDocument.isRtl(b.getText()) ? Align.RIGHT : Align.LEFT);
                    line(ML, y + 2, W - MR, y + 2, 0.5f, new float[] {0.85f, 0.87f, 0.90f});
                    y -= 6;
                    break;
                case FIELD:
                    if (!inFields) {
                        y -= 2;
                        inFields = true;
                    }
                    field(b.getText(), b.getValue());
                    break;
                case SIGNATURES:
                    signatures(b.getSignatures());
                    break;
                default:
                    paragraph(b.getText());
                    break;
            }
        }
        footers();
    }

    private void paragraph(String text) {
        if (isLatin(text)) {
            for (String l : wrap(text, 10.5f, false, CW)) {
                ensure(15);
                text("F1", 10.5f, ML, y - 10.5f, l, TEXT);
                y -= 15;
            }
        } else {
            Color c = AWT_TEXT;
            for (BufferedImage img : unicodeLines(text, 10.5f, false, CW, c, Align.LEFT)) {
                float h = img.getHeight() / (float) SCALE;
                ensure(h);
                image(addImage(img), ML, y - h, CW, h);
                y -= h;
            }
        }
        y -= 6;
    }

    private void field(String label, String value) {
        float labelW = 168;
        float valueW = CW - labelW - 10;
        List<String> labelLines = wrap(label, 9.5f, true, labelW - 6);
        if (isLatin(value)) {
            List<String> lines = wrap(value, 10, false, valueW);
            float h = Math.max(lines.size(), labelLines.size()) * 13.5f + 7;
            ensure(h);
            float yy = y - 12;
            for (String l : labelLines) {
                text("F2", 9.5f, ML, yy, l, GREY);
                yy -= 13.5f;
            }
            yy = y - 12;
            for (String l : lines) {
                text("F1", 10, ML + labelW + 10, yy, l, TEXT);
                yy -= 13.5f;
            }
            y -= h;
        } else {
            List<BufferedImage> imgs = unicodeLines(value, 10, false, valueW, AWT_TEXT, Align.LEFT);
            float total = 0;
            for (BufferedImage img : imgs) {
                total += img.getHeight() / (float) SCALE;
            }
            float h = Math.max(total, labelLines.size() * 13.5f) + 7;
            ensure(h);
            float yy = y - 12;
            for (String l : labelLines) {
                text("F2", 9.5f, ML, yy, l, GREY);
                yy -= 13.5f;
            }
            float used = 2;
            for (BufferedImage img : imgs) {
                float ih = img.getHeight() / (float) SCALE;
                image(addImage(img), ML + labelW + 10, y - used - ih, valueW, ih);
                used += ih;
            }
            y -= h;
        }
        line(ML, y + 2, W - MR, y + 2, 0.4f, new float[] {0.90f, 0.91f, 0.93f});
    }

    private void signatures(List<OfficialDocument.Signature> list) {
        ensure(132);
        y -= 18;
        int n = Math.max(1, list.size());
        float colW = CW / n;
        float top = y;
        BufferedImage sigImg = loadFile(co.getSignatureImage());
        BufferedImage stampImg = loadFile(co.getStampImage());
        for (int i = 0; i < list.size(); i++) {
            OfficialDocument.Signature s = list.get(i);
            float x = ML + i * colW;
            float w = colW - 18;
            y = top;
            y -= drawLine(s.getLabel(), "F2", 9, x, w, GREY, Align.LEFT);
            float area = y;
            if (s.isCompany() && stampImg != null) {
                float sh = 64;
                float sw = sh * stampImg.getWidth() / stampImg.getHeight();
                image(addImage(stampImg), x + w - sw, area - sh - 4, sw, sh);
            }
            if (s.isCompany() && sigImg != null) {
                float sh = 36;
                float sw = Math.min(w * 0.7f, sh * sigImg.getWidth() / sigImg.getHeight());
                image(addImage(sigImg), x, area - sh - 4, sw, sh);
            } else if (s.getTypedSignature() != null && !s.getTypedSignature().isEmpty()) {
                y = area - 10;
                drawLine(s.getTypedSignature(), "F3", 15, x, w, NAVY, Align.LEFT);
            }
            y = area - 48;
            line(x, y, x + w, y, 0.7f, TEXT);
            y -= 4;
            if (!s.getName().isEmpty()) {
                y -= drawLine(s.getName(), "F2", 10, x, w, TEXT, Align.LEFT);
            }
            if (!s.getTitle().isEmpty()) {
                y -= drawLine(s.getTitle(), "F1", 8.5f, x, w, GREY, Align.LEFT);
            }
            if (s.getSignedAt() != null) {
                y -= drawLine("Signed electronically " + HrDates.format(s.getSignedAt()), "F1", 8, x, w, GREY,
                        Align.LEFT);
            } else if (s.getTypedSignature() == null && !(s.isCompany() && sigImg != null)) {
                y -= drawLine("Date: ____________", "F1", 8.5f, x, w, GREY, Align.LEFT);
            }
        }
        y = top - 120;
    }

    private void footers() {
        int total = pages.size();
        for (int i = 0; i < total; i++) {
            page = pages.get(i);
            line(ML, 54, W - MR, 54, 0.5f, new float[] {0.82f, 0.84f, 0.87f});
            String left = co.getFooter();
            if (doc.getConfidential() != null) {
                left = "CONFIDENTIAL  |  " + left;
            }
            if (isLatin(left)) {
                text("F1", 7.5f, ML, 42, left, GREY);
            }
            String right = "Ref " + doc.getReference() + "   |   Page " + (i + 1) + " of " + total;
            text("F1", 7.5f, W - MR - width(right, 7.5f, false), 42, right, GREY);
        }
    }

    // ------------------------------------------------------------------
    // File assembly
    // ------------------------------------------------------------------

    private byte[] toBytes() throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        List<Integer> offsets = new ArrayList<>();
        write(out, "%PDF-1.4\n%âãÏÓ\n");
        int fontStart = 3;
        int imageStart = fontStart + 3;
        int pageStart = imageStart + images.size() * 2;
        // 1 catalog
        offsets.add(out.size());
        write(out, "1 0 obj << /Type /Catalog /Pages 2 0 R >> endobj\n");
        // 2 pages
        StringBuilder kids = new StringBuilder();
        for (int i = 0; i < pages.size(); i++) {
            kids.append(pageStart + i * 2).append(" 0 R ");
        }
        offsets.add(out.size());
        write(out, "2 0 obj << /Type /Pages /Kids [" + kids + "] /Count " + pages.size() + " >> endobj\n");
        String[] fonts = {"Helvetica", "Helvetica-Bold", "Helvetica-Oblique"};
        for (int i = 0; i < fonts.length; i++) {
            offsets.add(out.size());
            write(out, (fontStart + i) + " 0 obj << /Type /Font /Subtype /Type1 /BaseFont /" + fonts[i]
                    + " /Encoding /WinAnsiEncoding >> endobj\n");
        }
        StringBuilder xobjects = new StringBuilder();
        for (int i = 0; i < images.size(); i++) {
            BufferedImage img = images.get(i);
            int obj = imageStart + i * 2;
            byte[] data = deflate(rgbBytes(img));
            offsets.add(out.size());
            write(out, obj + " 0 obj << /Type /XObject /Subtype /Image /Width " + img.getWidth()
                    + " /Height " + img.getHeight() + " /ColorSpace /DeviceRGB /BitsPerComponent 8"
                    + " /SMask " + (obj + 1) + " 0 R /Filter /FlateDecode /Length " + data.length + " >> stream\n");
            out.write(data);
            write(out, "\nendstream endobj\n");
            byte[] alpha = deflate(alphaBytes(img));
            offsets.add(out.size());
            write(out, (obj + 1) + " 0 obj << /Type /XObject /Subtype /Image /Width " + img.getWidth()
                    + " /Height " + img.getHeight() + " /ColorSpace /DeviceGray /BitsPerComponent 8"
                    + " /Filter /FlateDecode /Length " + alpha.length + " >> stream\n");
            out.write(alpha);
            write(out, "\nendstream endobj\n");
            xobjects.append("/Im").append(i).append(' ').append(obj).append(" 0 R ");
        }
        String resources = "<< /Font << /F1 3 0 R /F2 4 0 R /F3 5 0 R >> /XObject << " + xobjects + ">> >>";
        for (int i = 0; i < pages.size(); i++) {
            int obj = pageStart + i * 2;
            byte[] content = deflate(pages.get(i).toString().getBytes(StandardCharsets.ISO_8859_1));
            offsets.add(out.size());
            write(out, obj + " 0 obj << /Type /Page /Parent 2 0 R /MediaBox [0 0 595.28 841.89] /Resources "
                    + resources + " /Contents " + (obj + 1) + " 0 R >> endobj\n");
            offsets.add(out.size());
            write(out, (obj + 1) + " 0 obj << /Filter /FlateDecode /Length " + content.length + " >> stream\n");
            out.write(content);
            write(out, "\nendstream endobj\n");
        }
        int infoObj = offsets.size() + 1;
        offsets.add(out.size());
        write(out, infoObj + " 0 obj << /Title (" + encode(doc.getTitle() + " " + doc.getReference())
                + ") /Producer (LumaCore HR) /Creator (LumaCore HR Management System) >> endobj\n");
        int xref = out.size();
        write(out, "xref\n0 " + (offsets.size() + 1) + "\n0000000000 65535 f \n");
        for (int off : offsets) {
            write(out, String.format(Locale.ROOT, "%010d 00000 n \n", off));
        }
        write(out, "trailer << /Size " + (offsets.size() + 1) + " /Root 1 0 R /Info " + infoObj
                + " 0 R >>\nstartxref\n" + xref + "\n%%EOF\n");
        return out.toByteArray();
    }

    private static byte[] rgbBytes(BufferedImage img) {
        int w = img.getWidth();
        int h = img.getHeight();
        byte[] data = new byte[w * h * 3];
        int k = 0;
        for (int yy = 0; yy < h; yy++) {
            for (int x = 0; x < w; x++) {
                int p = img.getRGB(x, yy);
                data[k++] = (byte) (p >> 16);
                data[k++] = (byte) (p >> 8);
                data[k++] = (byte) p;
            }
        }
        return data;
    }

    private static byte[] alphaBytes(BufferedImage img) {
        int w = img.getWidth();
        int h = img.getHeight();
        byte[] data = new byte[w * h];
        boolean hasAlpha = img.getColorModel().hasAlpha();
        int k = 0;
        for (int yy = 0; yy < h; yy++) {
            for (int x = 0; x < w; x++) {
                data[k++] = hasAlpha ? (byte) (img.getRGB(x, yy) >>> 24) : (byte) 0xFF;
            }
        }
        return data;
    }

    private static byte[] deflate(byte[] data) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (DeflaterOutputStream d = new DeflaterOutputStream(bos)) {
            d.write(data);
        }
        return bos.toByteArray();
    }

    private static void write(ByteArrayOutputStream out, String s) throws IOException {
        out.write(s.getBytes(StandardCharsets.ISO_8859_1));
    }
}
