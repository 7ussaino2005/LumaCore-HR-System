package hrsystem;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import javax.imageio.ImageIO;

/**
 * Name: DocumentWord
 * Purpose: Writes an {@link OfficialDocument} as an editable Word file
 * (.docx, Office Open XML) with the logo and company name in the page
 * header, "Page X of Y" in the footer, tables for the details and a
 * signature section. Arabic paragraphs are marked right-to-left so Word
 * shapes and aligns them correctly.
 *
 * <p>A .docx file is a ZIP archive of XML parts; it is written here with
 * the JDK only, so no extra library is needed.</p>
 *
 * @author Hussain Alaskari
 * @version 4.0
 */
final class DocumentWord {

    private static final long EMU_PER_PT = 12700L;
    private static final int CONTENT_TWIPS = 9026;

    private final OfficialDocument doc;
    private final CompanySettings co;
    private final List<byte[]> media = new ArrayList<>();
    private final List<String> documentRels = new ArrayList<>();
    private int drawingId = 1;

    private DocumentWord(OfficialDocument doc, CompanySettings co) {
        this.doc = doc;
        this.co = co;
    }

    /**
     * Name: render
     * Purpose: Produces the .docx bytes.
     *
     * @param doc the document
     * @param co company details
     * @return file content
     * @throws IOException if writing fails
     */
    static byte[] render(OfficialDocument doc, CompanySettings co) throws IOException {
        return new DocumentWord(doc, co).build();
    }

    private static String x(String s) {
        if (s == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '<': sb.append("&lt;"); break;
                case '>': sb.append("&gt;"); break;
                case '&': sb.append("&amp;"); break;
                case '"': sb.append("&quot;"); break;
                default:
                    if (c >= 0x20 || c == '\t' || c == '\n') {
                        sb.append(c);
                    }
            }
        }
        return sb.toString();
    }

    /** One run of text; line breaks become w:br. */
    private static String run(String text, String props, boolean rtl) {
        StringBuilder sb = new StringBuilder();
        String rpr = "<w:rPr><w:rFonts w:ascii=\"Calibri\" w:hAnsi=\"Calibri\" w:cs=\"Arial\"/>" + props
                + (rtl ? "<w:rtl/>" : "") + "</w:rPr>";
        String[] lines = (text == null ? "" : text).split("\n", -1);
        for (int i = 0; i < lines.length; i++) {
            sb.append("<w:r>").append(rpr);
            if (i > 0) {
                sb.append("<w:br/>");
            }
            sb.append("<w:t xml:space=\"preserve\">").append(x(lines[i])).append("</w:t></w:r>");
        }
        return sb.toString();
    }

    private static String para(String text, String runProps, String align, int after, boolean keepNext) {
        boolean rtl = OfficialDocument.isRtl(text);
        String jc = align != null ? align : rtl ? "right" : "left";
        if (rtl) {
            // inside a right-to-left paragraph Word reads "left" as the start (right) side
            jc = "right".equals(jc) ? "left" : "left".equals(jc) ? "right" : jc;
        }
        return "<w:p><w:pPr>" + (keepNext ? "<w:keepNext/>" : "") + (rtl ? "<w:bidi/>" : "")
                + "<w:spacing w:after=\"" + after + "\"/><w:jc w:val=\"" + jc + "\"/></w:pPr>"
                + run(text, runProps, rtl) + "</w:p>";
    }

    private String imageRun(byte[] png, String relId, long widthPt, long heightPt) {
        int id = drawingId++;
        long cx = widthPt * EMU_PER_PT;
        long cy = heightPt * EMU_PER_PT;
        return "<w:r><w:drawing><wp:inline distT=\"0\" distB=\"0\" distL=\"0\" distR=\"0\"><wp:extent cx=\"" + cx
                + "\" cy=\"" + cy + "\"/><wp:docPr id=\"" + id + "\" name=\"Picture " + id + "\"/>"
                + "<a:graphic xmlns:a=\"http://schemas.openxmlformats.org/drawingml/2006/main\">"
                + "<a:graphicData uri=\"http://schemas.openxmlformats.org/drawingml/2006/picture\">"
                + "<pic:pic xmlns:pic=\"http://schemas.openxmlformats.org/drawingml/2006/picture\">"
                + "<pic:nvPicPr><pic:cNvPr id=\"" + id + "\" name=\"image" + id + ".png\"/><pic:cNvPicPr/></pic:nvPicPr>"
                + "<pic:blipFill><a:blip r:embed=\"" + relId + "\"/><a:stretch><a:fillRect/></a:stretch></pic:blipFill>"
                + "<pic:spPr><a:xfrm><a:off x=\"0\" y=\"0\"/><a:ext cx=\"" + cx + "\" cy=\"" + cy + "\"/></a:xfrm>"
                + "<a:prstGeom prst=\"rect\"><a:avLst/></a:prstGeom></pic:spPr></pic:pic></a:graphicData></a:graphic>"
                + "</wp:inline></w:drawing></w:r>";
    }

    /** Adds an image to the document part; returns its relationship id. */
    private String addDocumentImage(byte[] png) {
        media.add(png);
        String rel = "rIdImg" + media.size();
        documentRels.add("<Relationship Id=\"" + rel + "\" Type=\"http://schemas.openxmlformats.org/officeDocument/"
                + "2006/relationships/image\" Target=\"media/image" + media.size() + ".png\"/>");
        return rel;
    }

    private static byte[] png(BufferedImage img) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "png", out);
        return out.toByteArray();
    }

    private static BufferedImage readImage(String relative) {
        File f = CompanySettings.imageFile(relative);
        if (f == null) {
            return null;
        }
        try {
            return ImageIO.read(f);
        } catch (IOException e) {
            return null;
        }
    }

    private String fieldTable(List<OfficialDocument.Block> rows) {
        StringBuilder sb = new StringBuilder("<w:tbl><w:tblPr><w:tblW w:w=\"" + CONTENT_TWIPS + "\" w:type=\"dxa\"/>"
                + "<w:tblBorders><w:insideH w:val=\"single\" w:sz=\"4\" w:color=\"E5E7EB\"/>"
                + "<w:bottom w:val=\"single\" w:sz=\"4\" w:color=\"E5E7EB\"/></w:tblBorders>"
                + "<w:tblCellMar><w:top w:w=\"60\" w:type=\"dxa\"/><w:bottom w:w=\"60\" w:type=\"dxa\"/></w:tblCellMar>"
                + "</w:tblPr><w:tblGrid><w:gridCol w:w=\"3000\"/><w:gridCol w:w=\"6026\"/></w:tblGrid>");
        for (OfficialDocument.Block b : rows) {
            sb.append("<w:tr><w:tc><w:tcPr><w:tcW w:w=\"3000\" w:type=\"dxa\"/></w:tcPr>")
                    .append(para(b.getText(), "<w:b/><w:color w:val=\"6B7280\"/><w:sz w:val=\"19\"/>", null, 0, false))
                    .append("</w:tc><w:tc><w:tcPr><w:tcW w:w=\"6026\" w:type=\"dxa\"/></w:tcPr>")
                    .append(para(b.getValue(), "<w:sz w:val=\"20\"/>", null, 0, false))
                    .append("</w:tc></w:tr>");
        }
        return sb.append("</w:tbl>").append(para("", "", null, 60, false)).toString();
    }

    private String signatureTable(List<OfficialDocument.Signature> list) throws IOException {
        int n = Math.max(1, list.size());
        int col = CONTENT_TWIPS / n;
        StringBuilder sb = new StringBuilder(para("", "", null, 240, true));
        sb.append("<w:tbl><w:tblPr><w:tblW w:w=\"").append(CONTENT_TWIPS).append("\" w:type=\"dxa\"/></w:tblPr><w:tblGrid>");
        for (int i = 0; i < n; i++) {
            sb.append("<w:gridCol w:w=\"").append(col).append("\"/>");
        }
        sb.append("</w:tblGrid><w:tr><w:trPr><w:cantSplit/></w:trPr>");
        BufferedImage sig = readImage(co.getSignatureImage());
        BufferedImage stamp = readImage(co.getStampImage());
        for (OfficialDocument.Signature s : list) {
            sb.append("<w:tc><w:tcPr><w:tcW w:w=\"").append(col).append("\" w:type=\"dxa\"/></w:tcPr>");
            sb.append(para(s.getLabel(), "<w:b/><w:color w:val=\"6B7280\"/><w:sz w:val=\"18\"/>", "left", 80, true));
            StringBuilder mark = new StringBuilder("<w:p><w:pPr><w:spacing w:after=\"0\"/></w:pPr>");
            if (s.isCompany() && sig != null) {
                long h = 34;
                long w = Math.min(130, h * sig.getWidth() / Math.max(1, sig.getHeight()));
                mark.append(imageRun(png(sig), addDocumentImage(png(sig)), w, h));
            } else if (s.getTypedSignature() != null && !s.getTypedSignature().isEmpty()) {
                mark.append(run(s.getTypedSignature(), "<w:i/><w:color w:val=\"1E293B\"/><w:sz w:val=\"30\"/>", false));
            } else {
                mark.append(run(" ", "<w:sz w:val=\"40\"/>", false));
            }
            if (s.isCompany() && stamp != null) {
                long h = 56;
                long w = h * stamp.getWidth() / Math.max(1, stamp.getHeight());
                mark.append(run("  ", "", false)).append(imageRun(png(stamp), addDocumentImage(png(stamp)), w, h));
            }
            sb.append(mark).append("</w:p>");
            sb.append("<w:p><w:pPr><w:pBdr><w:top w:val=\"single\" w:sz=\"6\" w:color=\"111827\"/></w:pBdr>"
                    + "<w:spacing w:after=\"0\"/></w:pPr>").append(run(s.getName(), "<w:b/><w:sz w:val=\"20\"/>",
                    OfficialDocument.isRtl(s.getName()))).append("</w:p>");
            if (!s.getTitle().isEmpty()) {
                sb.append(para(s.getTitle(), "<w:color w:val=\"6B7280\"/><w:sz w:val=\"17\"/>", null, 0, false));
            }
            if (s.getSignedAt() != null) {
                sb.append(para("Signed electronically " + HrDates.format(s.getSignedAt()),
                        "<w:color w:val=\"6B7280\"/><w:sz w:val=\"16\"/>", "left", 0, false));
            } else if (s.getTypedSignature() == null && !(s.isCompany() && sig != null)) {
                sb.append(para("Date: ____________", "<w:color w:val=\"6B7280\"/><w:sz w:val=\"17\"/>", "left", 0, false));
            }
            sb.append("</w:tc>");
        }
        return sb.append("</w:tr></w:tbl>").toString();
    }

    private String body() throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append(para(doc.getTitle().toUpperCase(), "<w:b/><w:color w:val=\"1E293B\"/><w:sz w:val=\"32\"/>",
                "center", 40, true));
        if (!doc.getTitleAr().isEmpty()) {
            sb.append(para(doc.getTitleAr(), "<w:b/><w:color w:val=\"1E293B\"/><w:sz w:val=\"26\"/>", "center", 60,
                    true));
        }
        sb.append("<w:p><w:pPr><w:tabs><w:tab w:val=\"right\" w:pos=\"").append(CONTENT_TWIPS)
                .append("\"/></w:tabs><w:spacing w:after=\"200\"/></w:pPr>")
                .append(run("Ref: " + doc.getReference(), "<w:color w:val=\"6B7280\"/><w:sz w:val=\"19\"/>", false))
                .append("<w:r><w:tab/></w:r>")
                .append(run("Date: " + HrDates.format(doc.getDate()), "<w:color w:val=\"6B7280\"/><w:sz w:val=\"19\"/>",
                        false)).append("</w:p>");
        if (doc.isDraft()) {
            sb.append("<w:p><w:pPr><w:shd w:val=\"clear\" w:color=\"auto\" w:fill=\"FEE2E2\"/><w:spacing w:after=\"160\"/>"
                    + "</w:pPr>").append(run("DRAFT - NOT SUBMITTED. This copy has no official status.",
                    "<w:b/><w:color w:val=\"991B1B\"/><w:sz w:val=\"19\"/>", false)).append("</w:p>");
        }
        if (doc.getConfidential() != null) {
            sb.append("<w:p><w:pPr><w:shd w:val=\"clear\" w:color=\"auto\" w:fill=\"FEF3C7\"/><w:spacing w:after=\"200\"/>"
                    + "</w:pPr>").append(run(doc.getConfidential(), "<w:color w:val=\"92400E\"/><w:sz w:val=\"17\"/>",
                    false)).append("</w:p>");
        }
        List<OfficialDocument.Block> fields = new ArrayList<>();
        for (OfficialDocument.Block b : doc.getBlocks()) {
            if (b.getKind() != OfficialDocument.Kind.FIELD && !fields.isEmpty()) {
                sb.append(fieldTable(fields));
                fields.clear();
            }
            switch (b.getKind()) {
                case HEADING:
                    sb.append(para(b.getText(), "<w:b/><w:color w:val=\"1E293B\"/><w:sz w:val=\"24\"/>", null, 80, true));
                    break;
                case FIELD:
                    fields.add(b);
                    break;
                case SIGNATURES:
                    sb.append(signatureTable(b.getSignatures()));
                    break;
                default:
                    sb.append(para(b.getText(), "<w:sz w:val=\"21\"/>", OfficialDocument.isRtl(b.getText())
                            ? "right" : "both", 120, false));
                    break;
            }
        }
        if (!fields.isEmpty()) {
            sb.append(fieldTable(fields));
        }
        return sb.toString();
    }

    private String header(String logoRel, BufferedImage logo) {
        StringBuilder sb = new StringBuilder(xmlHead("w:hdr"));
        sb.append("<w:p><w:pPr><w:tabs><w:tab w:val=\"right\" w:pos=\"").append(CONTENT_TWIPS)
                .append("\"/></w:tabs><w:spacing w:after=\"0\"/></w:pPr>");
        if (logo != null) {
            long h = 42;
            long w = h * logo.getWidth() / Math.max(1, logo.getHeight());
            sb.append(imageRunHeader(logoRel, w, h));
        }
        sb.append("<w:r><w:tab/></w:r>").append(run(co.getName(), "<w:b/><w:color w:val=\"1E293B\"/><w:sz w:val=\"28\"/>",
                false)).append("</w:p>");
        if (!co.getNameAr().isEmpty()) {
            sb.append(para(co.getNameAr(), "<w:b/><w:color w:val=\"1E293B\"/><w:sz w:val=\"21\"/>", "right", 0, false));
        }
        StringBuilder contact = new StringBuilder(co.getAddress());
        for (String part : new String[] {co.getCrNumber().isEmpty() ? "" : "C.R. " + co.getCrNumber(),
            co.getPhone().isEmpty() ? "" : "Tel " + co.getPhone(), co.getEmail(), co.getWebsite()}) {
            if (!part.isEmpty()) {
                contact.append(contact.length() > 0 ? "  |  " : "").append(part);
            }
        }
        sb.append("<w:p><w:pPr><w:pBdr><w:bottom w:val=\"single\" w:sz=\"12\" w:color=\"1E293B\"/></w:pBdr>"
                + "<w:spacing w:after=\"120\"/><w:jc w:val=\"right\"/></w:pPr>")
                .append(run(contact.toString(), "<w:color w:val=\"6B7280\"/><w:sz w:val=\"16\"/>", false))
                .append("</w:p></w:hdr>");
        return sb.toString();
    }

    private String imageRunHeader(String relId, long w, long h) {
        return imageRun(null, relId, w, h);
    }

    private String footer() {
        String left = (doc.getConfidential() != null ? "CONFIDENTIAL  |  " : "") + co.getFooter();
        String props = "<w:rPr><w:color w:val=\"6B7280\"/><w:sz w:val=\"15\"/></w:rPr>";
        return xmlHead("w:ftr") + "<w:p><w:pPr><w:pBdr><w:top w:val=\"single\" w:sz=\"4\" w:color=\"D1D5DB\"/></w:pBdr>"
                + "<w:tabs><w:tab w:val=\"right\" w:pos=\"" + CONTENT_TWIPS + "\"/></w:tabs></w:pPr>"
                + run(left, "<w:color w:val=\"6B7280\"/><w:sz w:val=\"15\"/>", false) + "<w:r><w:tab/></w:r>"
                + run("Ref " + doc.getReference() + "   |   Page ", "<w:color w:val=\"6B7280\"/><w:sz w:val=\"15\"/>", false)
                + "<w:r>" + props + "<w:fldChar w:fldCharType=\"begin\"/></w:r><w:r>" + props
                + "<w:instrText xml:space=\"preserve\"> PAGE </w:instrText></w:r><w:r>" + props
                + "<w:fldChar w:fldCharType=\"separate\"/></w:r><w:r>" + props + "<w:t>1</w:t></w:r><w:r>" + props
                + "<w:fldChar w:fldCharType=\"end\"/></w:r>"
                + run(" of ", "<w:color w:val=\"6B7280\"/><w:sz w:val=\"15\"/>", false)
                + "<w:r>" + props + "<w:fldChar w:fldCharType=\"begin\"/></w:r><w:r>" + props
                + "<w:instrText xml:space=\"preserve\"> NUMPAGES </w:instrText></w:r><w:r>" + props
                + "<w:fldChar w:fldCharType=\"separate\"/></w:r><w:r>" + props + "<w:t>1</w:t></w:r><w:r>" + props
                + "<w:fldChar w:fldCharType=\"end\"/></w:r></w:p></w:ftr>";
    }

    private static String xmlHead(String root) {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n<" + root
                + " xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\""
                + " xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\""
                + " xmlns:wp=\"http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing\">";
    }

    private byte[] build() throws IOException {
        BufferedImage logo = null;
        byte[] logoPng = null;
        try (InputStream in = DocumentWord.class.getResourceAsStream("/hrsystem/logo.png")) {
            if (in != null) {
                logo = ImageIO.read(in);
                logoPng = logo == null ? null : png(logo);
            }
        }
        String body = body();
        String document = xmlHead("w:document") + "<w:body>" + body
                + "<w:sectPr><w:headerReference w:type=\"default\" r:id=\"rIdHeader\"/>"
                + "<w:footerReference w:type=\"default\" r:id=\"rIdFooter\"/>"
                + "<w:pgSz w:w=\"11906\" w:h=\"16838\"/><w:pgMar w:top=\"2268\" w:right=\"1440\" w:bottom=\"1300\""
                + " w:left=\"1440\" w:header=\"567\" w:footer=\"567\" w:gutter=\"0\"/></w:sectPr></w:body></w:document>";
        StringBuilder rels = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n"
                + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                + "<Relationship Id=\"rIdStyles\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/"
                + "relationships/styles\" Target=\"styles.xml\"/>"
                + "<Relationship Id=\"rIdHeader\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/"
                + "relationships/header\" Target=\"header1.xml\"/>"
                + "<Relationship Id=\"rIdFooter\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/"
                + "relationships/footer\" Target=\"footer1.xml\"/>");
        for (String r : documentRels) {
            rels.append(r);
        }
        rels.append("</Relationships>");
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bos)) {
            put(zip, "[Content_Types].xml", "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n"
                    + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
                    + "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
                    + "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
                    + "<Default Extension=\"png\" ContentType=\"image/png\"/>"
                    + "<Override PartName=\"/word/document.xml\" ContentType=\"application/vnd.openxmlformats-"
                    + "officedocument.wordprocessingml.document.main+xml\"/>"
                    + "<Override PartName=\"/word/styles.xml\" ContentType=\"application/vnd.openxmlformats-"
                    + "officedocument.wordprocessingml.styles+xml\"/>"
                    + "<Override PartName=\"/word/header1.xml\" ContentType=\"application/vnd.openxmlformats-"
                    + "officedocument.wordprocessingml.header+xml\"/>"
                    + "<Override PartName=\"/word/footer1.xml\" ContentType=\"application/vnd.openxmlformats-"
                    + "officedocument.wordprocessingml.footer+xml\"/>"
                    + "<Override PartName=\"/docProps/core.xml\" ContentType=\"application/vnd.openxmlformats-"
                    + "package.core-properties+xml\"/></Types>");
            put(zip, "_rels/.rels", "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n"
                    + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                    + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/"
                    + "relationships/officeDocument\" Target=\"word/document.xml\"/>"
                    + "<Relationship Id=\"rId2\" Type=\"http://schemas.openxmlformats.org/package/2006/relationships/"
                    + "metadata/core-properties\" Target=\"docProps/core.xml\"/></Relationships>");
            put(zip, "docProps/core.xml", "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n"
                    + "<cp:coreProperties xmlns:cp=\"http://schemas.openxmlformats.org/package/2006/metadata/"
                    + "core-properties\" xmlns:dc=\"http://purl.org/dc/elements/1.1/\"><dc:title>" + x(doc.getTitle())
                    + " " + x(doc.getReference()) + "</dc:title><dc:creator>" + x(co.getName())
                    + "</dc:creator></cp:coreProperties>");
            put(zip, "word/document.xml", document);
            put(zip, "word/_rels/document.xml.rels", rels.toString());
            put(zip, "word/styles.xml", "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n"
                    + "<w:styles xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\">"
                    + "<w:docDefaults><w:rPrDefault><w:rPr><w:rFonts w:ascii=\"Calibri\" w:hAnsi=\"Calibri\""
                    + " w:cs=\"Arial\"/><w:sz w:val=\"21\"/><w:lang w:val=\"en-GB\" w:bidi=\"ar-BH\"/></w:rPr>"
                    + "</w:rPrDefault><w:pPrDefault><w:pPr><w:spacing w:after=\"120\" w:line=\"264\""
                    + " w:lineRule=\"auto\"/></w:pPr></w:pPrDefault></w:docDefaults>"
                    + "<w:style w:type=\"paragraph\" w:default=\"1\" w:styleId=\"Normal\"><w:name w:val=\"Normal\"/>"
                    + "</w:style></w:styles>");
            put(zip, "word/header1.xml", header("rIdLogo", logo));
            put(zip, "word/_rels/header1.xml.rels", "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n"
                    + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                    + (logoPng == null ? "" : "<Relationship Id=\"rIdLogo\" Type=\"http://schemas.openxmlformats.org/"
                    + "officeDocument/2006/relationships/image\" Target=\"media/logo.png\"/>") + "</Relationships>");
            put(zip, "word/footer1.xml", footer());
            if (logoPng != null) {
                zip.putNextEntry(new ZipEntry("word/media/logo.png"));
                zip.write(logoPng);
                zip.closeEntry();
            }
            for (int i = 0; i < media.size(); i++) {
                zip.putNextEntry(new ZipEntry("word/media/image" + (i + 1) + ".png"));
                zip.write(media.get(i));
                zip.closeEntry();
            }
        }
        return bos.toByteArray();
    }

    private static void put(ZipOutputStream zip, String name, String content) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(content.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }
}
