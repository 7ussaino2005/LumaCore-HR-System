package hrsystem;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Name: LetterManager
 * Purpose: Service class for the "Letters &amp; Certificates" module. It
 * prepares salary, employment and experience certificates, no-objection
 * certificates and salary-transfer letters from the employee's record in
 * English, Arabic or both, with the amount written in words in both
 * languages. Each issued letter receives a yearly reference number
 * (e.g. LC/HR/2026/014), is saved as a read-only PDF and Word file and is
 * entered in the letter register with the PDF's SHA-256 hash.
 *
 * <p>Employees can request a letter from their own account; HR issues or
 * rejects the request. Letters state facts from the record only (dates,
 * position, pay); they make no statement about performance.</p>
 *
 * @author Hussain Alaskari
 * @version 4.0
 */
public class LetterManager {

    private final HrSystem system;

    /**
     * Name: LetterManager Constructor
     *
     * @param system the HR system
     */
    public LetterManager(HrSystem system) {
        this.system = system;
    }

    private String user() {
        return system.getCurrentUserName();
    }

    private static String required(String text, String message) {
        String t = text == null ? "" : text.trim();
        if (t.isEmpty()) {
            throw new IllegalArgumentException(message);
        }
        return t;
    }

    // =====================================================================
    // Building the document
    // =====================================================================

    /**
     * Name: build
     * Purpose: Builds the letter for an employee (used for both the
     * preview and the issued copy).
     *
     * @param type letter type
     * @param e the employee
     * @param addressedTo recipient, e.g. "To Whom It May Concern" or a bank
     * @param purpose purpose stated by the employee
     * @param language language of the body
     * @param reference reference number, or null for a preview
     * @return the document
     */
    public OfficialDocument build(IssuedLetter.Type type, Employee e, String addressedTo, String purpose,
            IssuedLetter.Language language, String reference) {
        CompanySettings co = system.getCompany();
        boolean preview = reference == null;
        OfficialDocument d = new OfficialDocument(type.toString(), preview ? "PREVIEW" : reference);
        d.setTitleAr(language == IssuedLetter.Language.ENGLISH ? "" : type.getArabic());
        d.setDraft(preview);
        String to = addressedTo == null || addressedTo.trim().isEmpty() ? "To Whom It May Concern" : addressedTo.trim();
        String toAr = addressedTo == null || addressedTo.trim().isEmpty()
                || "To Whom It May Concern".equalsIgnoreCase(addressedTo.trim()) ? "إلى من يهمه الأمر" : addressedTo.trim();
        if (language != IssuedLetter.Language.ARABIC) {
            english(d, type, e, to, purpose, co);
        }
        if (language == IssuedLetter.Language.BILINGUAL) {
            d.heading("النص العربي");
        }
        if (language != IssuedLetter.Language.ENGLISH) {
            arabic(d, type, e, toAr, purpose, co);
        }
        String sigName = co.getSignatoryName();
        String sigTitle = co.getSignatoryTitle();
        if (language == IssuedLetter.Language.ARABIC) {
            sigName = co.getSignatoryNameAr().isEmpty() ? sigName : co.getSignatoryNameAr();
            sigTitle = co.getSignatoryTitleAr().isEmpty() ? sigTitle : co.getSignatoryTitleAr();
        }
        d.signatures(new OfficialDocument.Signature(language == IssuedLetter.Language.ARABIC ? "عن الشركة"
                : "For and on behalf of " + co.getName(), sigName, sigTitle, null, null, true));
        if (!preview) {
            d.paragraph("Verification: this letter is entered in the company's letter register under reference "
                    + reference + ". Any change to its content makes it invalid.");
        }
        return d;
    }

    private Department dept(Employee e) {
        return system.getDepartmentOf(e);
    }

    private static String nationality(Employee e) {
        String c = HrRecords.optional(e.getProfile().getCountryOfNationality());
        if (!c.isEmpty()) {
            return c;
        }
        return e.getProfile().getNationality() == null ? "-" : e.getProfile().getNationality().toString();
    }

    private static String job(Employee e) {
        String j = HrRecords.optional(e.getProfile().getJobTitle());
        return j.isEmpty() ? "Employee" : j;
    }

    private static boolean female(Employee e) {
        return Character.toUpperCase(e.getGender()) == 'F';
    }

    private static LocalDate endDate(Employee e) {
        return e.getProfile().getSeparationDate();
    }

    private void english(OfficialDocument d, IssuedLetter.Type type, Employee e, String to, String purpose,
            CompanySettings co) {
        String title = female(e) ? "Ms." : "Mr.";
        String he = female(e) ? "she" : "he";
        String his = female(e) ? "her" : "his";
        Department dep = dept(e);
        String cpr = HrRecords.optional(e.getProfile().getCpr());
        String who = title + " " + e.getFullName() + " (Employee No. " + e.getFormattedId() + ")"
                + (cpr.isEmpty() ? "" : ", holder of CPR No. " + cpr) + ", " + nationality(e) + " national,";
        LocalDate hire = e.getProfile().getHireDate();
        String since = hire == null ? "" : " since " + HrDates.format(hire);
        String unit = dep == null ? "" : " in the " + dep.getName() + " department";
        d.paragraph(to + ",");
        switch (type) {
            case SALARY_CERTIFICATE:
                d.paragraph("This is to certify that " + who + " has been employed by " + co.getName() + since
                        + " and currently holds the position of " + job(e) + unit + ".");
                d.paragraph("According to our records, " + his + " current monthly salary is as follows:");
                salaryFields(d, e, false);
                d.paragraph("This certificate is issued at the employee's request"
                        + (purpose.isEmpty() ? "" : " for the purpose of " + purpose)
                        + ", without any financial or other liability on the part of the company.");
                break;
            case EMPLOYMENT_CERTIFICATE:
                d.paragraph("This is to certify that " + who + " has been employed by " + co.getName() + since
                        + " and currently holds the position of " + job(e) + unit + ". " + capital(he)
                        + " is still in our service as of the date of this certificate.");
                d.paragraph("This certificate is issued at the employee's request"
                        + (purpose.isEmpty() ? "" : " for the purpose of " + purpose)
                        + ", without any liability on the part of the company.");
                break;
            case EXPERIENCE_CERTIFICATE:
                LocalDate end = endDate(e);
                d.paragraph("This is to certify that " + who + " worked for " + co.getName()
                        + (hire == null ? "" : " from " + HrDates.format(hire))
                        + (end == null ? " to the date of this certificate" : " to " + HrDates.format(end))
                        + ", last holding the position of " + job(e) + unit + "."
                        + (hire == null ? "" : " Total service: " + HrDates.describeService(hire,
                                end == null ? HrDates.today() : end) + "."));
                d.paragraph("This certificate is issued at " + his + " request"
                        + (purpose.isEmpty() ? "" : " for the purpose of " + purpose)
                        + ". We wish " + (female(e) ? "her" : "him") + " every success.");
                break;
            case NO_OBJECTION:
                d.paragraph("This is to certify that " + who + " is employed by " + co.getName() + since
                        + " as " + job(e) + unit + ".");
                d.paragraph("The company has no objection to " + his + " request: "
                        + (purpose.isEmpty() ? "-" : purpose) + ".");
                d.paragraph("This letter does not change any term of " + his + " employment contract and creates no "
                        + "liability for the company.");
                break;
            default: // SALARY_TRANSFER
                d.paragraph("We confirm that " + who + " is employed by " + co.getName() + since
                        + " as " + job(e) + unit + ".");
                salaryFields(d, e, true);
                d.paragraph("At the employee's request, the company undertakes to transfer " + his
                        + " monthly salary to the account above with your bank, and not to transfer it to any other "
                        + "bank until it receives a clearance letter from you. If " + his + " employment ends, the "
                        + "company will inform you and transfer the end-of-service dues payable to " + (female(e)
                        ? "her" : "him") + " to the same account, after any amounts the law allows the company to "
                        + "deduct.");
                break;
        }
    }

    private static String capital(String s) {
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    private void salaryFields(OfficialDocument d, Employee e, boolean bank) {
        EmployeeProfile p = e.getProfile();
        d.field("Basic salary", AmountInWords.format(e.getMonthlyBasic()));
        if (p.getHousingAllowance() > 0) {
            d.field("Housing allowance", AmountInWords.format(p.getHousingAllowance()));
        }
        if (p.getTransportAllowance() > 0) {
            d.field("Transport allowance", AmountInWords.format(p.getTransportAllowance()));
        }
        if (p.getSocialAllowance() > 0) {
            d.field("Social allowance", AmountInWords.format(p.getSocialAllowance()));
        }
        if (p.getOtherAllowance() > 0) {
            d.field("Other allowances", AmountInWords.format(p.getOtherAllowance()));
        }
        d.field("Total monthly salary", AmountInWords.format(e.getMonthlyGross()));
        d.field("In words", AmountInWords.english(e.getMonthlyGross()));
        if (bank) {
            d.field("Bank", HrRecords.optional(p.getBankName()));
            d.field("IBAN", HrRecords.optional(p.getIban()));
        }
    }

    private void arabic(OfficialDocument d, IssuedLetter.Type type, Employee e, String to, String purpose,
            CompanySettings co) {
        boolean f = female(e);
        String title = f ? "السيدة" : "السيد";
        String company = co.getNameAr().isEmpty() ? co.getName() : co.getNameAr();
        Department dep = dept(e);
        String cpr = HrRecords.optional(e.getProfile().getCpr());
        String who = title + " " + e.getFullName() + " (الرقم الوظيفي " + e.getFormattedId() + ")"
                + (cpr.isEmpty() ? "" : "، " + (f ? "حاملة" : "حامل") + " البطاقة الشخصية رقم " + cpr)
                + "، الجنسية: " + nationality(e) + "،";
        LocalDate hire = e.getProfile().getHireDate();
        String since = hire == null ? "" : " منذ " + arDate(hire);
        String unit = dep == null ? "" : " في قسم " + dep.getName();
        String works = f ? "تعمل" : "يعمل";
        String holds = f ? "تشغل" : "يشغل";
        String hisReq = f ? "طلبها" : "طلبه";
        String purposeAr = purpose.isEmpty() ? "" : " لغرض: " + purpose;
        ar(d, to + "،");
        ar(d, "تحية طيبة وبعد،");
        switch (type) {
            case SALARY_CERTIFICATE:
                ar(d, "تشهد " + company + " بأن " + who + " " + works + " لديها" + since + "، و" + holds
                        + " حاليًا وظيفة " + job(e) + unit + ".");
                ar(d, "ووفقًا لسجلاتنا، " + (f ? "تتقاضى" : "يتقاضى") + " راتبًا شهريًا إجماليًا قدره "
                        + String.format("%,.3f", AmountInWords.round(e.getMonthlyGross())) + " دينار بحريني ("
                        + AmountInWords.arabic(e.getMonthlyGross()) + ")، منها راتب أساسي قدره "
                        + String.format("%,.3f", AmountInWords.round(e.getMonthlyBasic())) + " دينار بحريني.");
                ar(d, "وقد أُعطيت هذه الشهادة بناءً على " + hisReq + purposeAr
                        + "، دون أدنى مسؤولية مالية أو غيرها على الشركة.");
                break;
            case EMPLOYMENT_CERTIFICATE:
                ar(d, "تشهد " + company + " بأن " + who + " " + works + " لديها" + since + "، و" + holds
                        + " حاليًا وظيفة " + job(e) + unit + "، و" + (f ? "لا تزال" : "لا يزال")
                        + " على رأس عمله" + (f ? "ا" : "") + " حتى تاريخ هذه الشهادة.");
                ar(d, "وقد أُعطيت هذه الشهادة بناءً على " + hisReq + purposeAr + "، دون أدنى مسؤولية على الشركة.");
                break;
            case EXPERIENCE_CERTIFICATE:
                LocalDate end = endDate(e);
                ar(d, "تشهد " + company + " بأن " + who + " " + (f ? "عملت" : "عمل") + " لديها"
                        + (hire == null ? "" : " من " + arDate(hire))
                        + (end == null ? " حتى تاريخ هذه الشهادة" : " إلى " + arDate(end))
                        + "، وكانت آخر وظيفة " + (f ? "شغلتها" : "شغلها") + ": " + job(e) + unit + ".");
                ar(d, "وقد أُعطيت هذه الشهادة بناءً على " + hisReq + purposeAr + "، مع تمنياتنا "
                        + (f ? "لها" : "له") + " بالتوفيق.");
                break;
            case NO_OBJECTION:
                ar(d, "تشهد " + company + " بأن " + who + " " + works + " لديها" + since + " بوظيفة "
                        + job(e) + unit + ".");
                ar(d, "ولا مانع لدى الشركة من " + hisReq + ": " + (purpose.isEmpty() ? "-" : purpose) + ".");
                ar(d, "ولا يُعدّ هذا الخطاب تعديلًا لأي شرط من شروط عقد العمل، ولا يرتب أي مسؤولية على الشركة.");
                break;
            default:
                ar(d, "نفيدكم بأن " + who + " " + works + " لدى " + company + since + " بوظيفة " + job(e)
                        + unit + "، " + (f ? "وتتقاضى" : "ويتقاضى") + " راتبًا شهريًا إجماليًا قدره "
                        + String.format("%,.3f", AmountInWords.round(e.getMonthlyGross())) + " دينار بحريني ("
                        + AmountInWords.arabic(e.getMonthlyGross()) + ").");
                ar(d, "وبناءً على " + hisReq + "، تتعهد الشركة بتحويل راتب" + (f ? "ها" : "ه")
                        + " الشهري إلى الحساب رقم " + HrRecords.optional(e.getProfile().getIban())
                        + " لدى بنككم، وبعدم تحويله إلى أي بنك آخر قبل استلام خطاب براءة ذمة منكم. وفي حال انتهاء "
                        + "خدمت" + (f ? "ها" : "ه") + "، تقوم الشركة بإبلاغكم وتحويل مستحقات نهاية الخدمة إلى الحساب "
                        + "نفسه، بعد خصم ما يجيز القانون للشركة خصمه.");
                break;
        }
        ar(d, "وتفضلوا بقبول فائق الاحترام والتقدير،");
    }

    /** Adds an Arabic paragraph, forced right-to-left even if it starts with Latin text. */
    private static void ar(OfficialDocument d, String text) {
        d.paragraph("\u200F" + text);
    }

    /** Numeric date for Arabic text, so it does not break across lines. */
    private static String arDate(LocalDate date) {
        return date == null ? "-" : String.format("%02d/%02d/%d", date.getDayOfMonth(), date.getMonthValue(),
                date.getYear());
    }

    // =====================================================================
    // Issuing
    // =====================================================================

    /**
     * Name: checkEligible
     * Purpose: Checks that the letter makes sense for the employee.
     */
    private void checkEligible(IssuedLetter.Type type, Employee e, String purpose) {
        boolean active = e.getStatus() == null || e.getStatus().isEmployed();
        if (type != IssuedLetter.Type.EXPERIENCE_CERTIFICATE && !active) {
            throw new IllegalArgumentException(e.getFullName() + " is no longer employed. Only an experience "
                    + "certificate can be issued for a former employee.");
        }
        if (type == IssuedLetter.Type.SALARY_TRANSFER && HrRecords.optional(e.getProfile().getIban()).isEmpty()) {
            throw new IllegalArgumentException("Add the employee's IBAN and bank before issuing a salary transfer letter.");
        }
        if (type == IssuedLetter.Type.NO_OBJECTION && HrRecords.optional(purpose).isEmpty()) {
            throw new IllegalArgumentException("State what the company has no objection to (the purpose).");
        }
        if (type.showsSalary() && e.getMonthlyGross() <= 0) {
            throw new IllegalArgumentException("The employee has no salary on record.");
        }
    }

    /**
     * Name: preview
     * Purpose: Builds an unnumbered DRAFT copy for checking before issue.
     */
    public OfficialDocument preview(IssuedLetter.Type type, int employeeId, String addressedTo, String purpose,
            IssuedLetter.Language language) {
        system.require(UserAccount.Permission.ISSUE_LETTERS);
        system.requireScope(employeeId);
        Employee e = system.findEmployeeOrThrow(employeeId);
        if (type.showsSalary()) {
            system.require(UserAccount.Permission.VIEW_SALARY);
        }
        return build(type, e, addressedTo, HrRecords.optional(purpose), language, null);
    }

    /**
     * Name: issue
     * Purpose: Issues a letter: gives it a reference number, saves
     * read-only PDF and Word copies, records the PDF's hash and enters it
     * in the register.
     *
     * @return the register entry
     * @throws IOException if the files cannot be written
     */
    public IssuedLetter issue(IssuedLetter.Type type, int employeeId, String addressedTo, String purpose,
            IssuedLetter.Language language) throws IOException {
        system.require(UserAccount.Permission.ISSUE_LETTERS);
        system.requireScope(employeeId);
        if (type == null || language == null) {
            throw new IllegalArgumentException("Choose the letter type and language.");
        }
        if (type.showsSalary()) {
            system.require(UserAccount.Permission.VIEW_SALARY);
        }
        Employee e = system.findEmployeeOrThrow(employeeId);
        String cleanPurpose = HrRecords.optional(purpose);
        checkEligible(type, e, cleanPurpose);
        CompanySettings co = system.getCompany();
        int year = HrDates.today().getYear();
        String ref = co.nextNumber(co.getLetterPrefix(), year);
        OfficialDocument d = build(type, e, addressedTo, cleanPurpose, language, ref);
        File folder = AppFiles.folder(AppFiles.DOCUMENTS, "letters", String.valueOf(year));
        String base = AppFiles.safeName(ref.replace('/', '-') + " " + type + " " + e.getFullName());
        File pdf = AppFiles.unique(folder, base + ".pdf");
        File docx = AppFiles.unique(folder, base + ".docx");
        byte[] pdfBytes = DocumentExport.render(d, co, DocumentExport.Format.PDF);
        DocumentExport.writeAtomic(pdf, pdfBytes);
        DocumentExport.save(d, co, DocumentExport.Format.WORD, docx);
        for (File f : new File[] {pdf, docx}) {
            AppFiles.restrict(f);
            f.setWritable(false, false);
        }
        String rel = AppFiles.DOCUMENTS + "/letters/" + year + "/";
        String summary = type.showsSalary() ? "Salary stated: " + AmountInWords.format(e.getMonthlyGross()) : "";
        IssuedLetter letter = new IssuedLetter(ref, type, employeeId,
                HrRecords.optional(addressedTo).isEmpty() ? "To Whom It May Concern" : addressedTo.trim(),
                cleanPurpose, language, user(), rel + pdf.getName(), rel + docx.getName(),
                AppFiles.sha256(pdfBytes), summary);
        system.letterList().add(letter);
        system.audit("LETTER_ISSUE", ref, type + " for " + e.getFormattedId() + " (" + language + ")");
        return letter;
    }

    /**
     * Name: revoke
     * Purpose: Marks an issued letter as revoked (it stays in the register).
     */
    public void revoke(IssuedLetter letter, String reason) {
        system.require(UserAccount.Permission.ISSUE_LETTERS);
        if (letter.isRevoked()) {
            throw new IllegalStateException("This letter is already revoked.");
        }
        letter.revoke(required(reason, "Give the reason for revoking the letter."), user());
        system.audit("LETTER_REVOKE", letter.getReference(), reason);
    }

    /**
     * Name: verify
     * Purpose: Checks that the stored PDF still matches the hash recorded
     * when it was issued.
     *
     * @param letter the register entry
     * @return a plain-English result
     */
    public String verify(IssuedLetter letter) {
        mayOpen(letter);
        File f = file(letter, false);
        try {
            if (!f.isFile()) {
                return "MISSING: the stored PDF of " + letter.getReference() + " was not found.";
            }
            return AppFiles.sha256(f).equals(letter.getSha256())
                    ? "Intact: the PDF of " + letter.getReference() + " matches the register (SHA-256)."
                    : "CHANGED: the PDF of " + letter.getReference() + " no longer matches the register.";
        } catch (IOException ex) {
            return "The file could not be read: " + ex.getMessage();
        }
    }

    /**
     * Name: verifyFile
     * Purpose: Checks any PDF (e.g. one an embassy or bank sends back)
     * against the register.
     *
     * @param f the PDF
     * @return the matching register entry, or null
     * @throws IOException if the file cannot be read
     */
    public IssuedLetter verifyFile(File f) throws IOException {
        system.require(UserAccount.Permission.ISSUE_LETTERS);
        String hash = AppFiles.sha256(f);
        for (IssuedLetter l : system.getLetters()) {
            if (l.getSha256().equals(hash)) {
                return l;
            }
        }
        return null;
    }

    /**
     * Name: file
     * Purpose: Returns the stored PDF or Word copy.
     *
     * @param letter the letter
     * @param word true for the Word copy
     * @return the file
     */
    public File file(IssuedLetter letter, boolean word) {
        mayOpen(letter);
        return new File(AppFiles.base(), word ? letter.getDocxPath() : letter.getPdfPath());
    }

    private void mayOpen(IssuedLetter letter) {
        UserAccount u = system.getCurrentUser();
        boolean own = u != null && u.getEmployeeId() == letter.getEmployeeId();
        if (!own && !system.can(UserAccount.Permission.ISSUE_LETTERS)) {
            throw new SecurityException("You can open only your own letters.");
        }
    }

    /**
     * Name: getVisibleLetters
     * Purpose: Letters the user may see (own letters for employees).
     */
    public List<IssuedLetter> getVisibleLetters() {
        List<IssuedLetter> out = new ArrayList<>();
        UserAccount u = system.getCurrentUser();
        boolean staff = system.can(UserAccount.Permission.ISSUE_LETTERS);
        for (IssuedLetter l : system.getLetters()) {
            if ((staff && system.isInScope(l.getEmployeeId())) || (u != null && u.getEmployeeId() == l.getEmployeeId())) {
                out.add(l);
            }
        }
        Collections.reverse(out);
        return out;
    }

    // =====================================================================
    // Requests
    // =====================================================================

    /**
     * Name: request
     * Purpose: An employee asks HR for a letter.
     */
    public IssuedLetter.Request request(int employeeId, IssuedLetter.Type type, String addressedTo, String purpose,
            IssuedLetter.Language language) {
        UserAccount u = system.getCurrentUser();
        boolean self = u == null || u.getEmployeeId() == employeeId;
        if (!self && !system.can(UserAccount.Permission.ISSUE_LETTERS)) {
            throw new SecurityException("You can request letters only for yourself.");
        }
        if (type == null || language == null) {
            throw new IllegalArgumentException("Choose the letter type and language.");
        }
        system.findEmployeeOrThrow(employeeId);
        for (IssuedLetter.Request r : system.getLetterRequests()) {
            if (r.getEmployeeId() == employeeId && r.getType() == type
                    && r.getStatus() == IssuedLetter.RequestStatus.PENDING) {
                throw new IllegalStateException("A " + type + " request is already waiting for HR.");
            }
        }
        IssuedLetter.Request r = new IssuedLetter.Request(system.takeRequestId(), employeeId, type,
                HrRecords.optional(addressedTo), HrRecords.optional(purpose), language,
                u == null ? "system" : u.getUsername());
        system.requestList().add(r);
        system.audit("LETTER_REQUEST", "REQ-" + r.getId(), type.toString());
        return r;
    }

    /**
     * Name: fulfil
     * Purpose: Issues the letter asked for in a request.
     */
    public IssuedLetter fulfil(IssuedLetter.Request r) throws IOException {
        return fulfil(r, r.getType(), r.getAddressedTo(), r.getPurpose(), r.getLanguage());
    }

    /**
     * Name: fulfil
     * Purpose: Issues the letter for a request after HR adjusted the
     * details (e.g. corrected the recipient).
     */
    public IssuedLetter fulfil(IssuedLetter.Request r, IssuedLetter.Type type, String addressedTo, String purpose,
            IssuedLetter.Language language) throws IOException {
        if (r.getStatus() != IssuedLetter.RequestStatus.PENDING) {
            throw new IllegalStateException("This request was already handled.");
        }
        IssuedLetter l = issue(type, r.getEmployeeId(), addressedTo, purpose, language);
        r.close(IssuedLetter.RequestStatus.ISSUED, user(), "", l.getReference());
        return l;
    }

    /**
     * Name: reject
     * Purpose: Rejects a request with a reason the employee can see.
     */
    public void reject(IssuedLetter.Request r, String reason) {
        system.require(UserAccount.Permission.ISSUE_LETTERS);
        system.requireScope(r.getEmployeeId());
        if (r.getStatus() != IssuedLetter.RequestStatus.PENDING) {
            throw new IllegalStateException("This request was already handled.");
        }
        r.close(IssuedLetter.RequestStatus.REJECTED, user(), required(reason, "Give the reason."), null);
        system.audit("LETTER_REQUEST", "REQ-" + r.getId(), "Rejected: " + reason);
    }

    /**
     * Name: cancel
     * Purpose: The employee withdraws a pending request.
     */
    public void cancel(IssuedLetter.Request r) {
        UserAccount u = system.getCurrentUser();
        if (u != null && u.getEmployeeId() != r.getEmployeeId()) {
            throw new SecurityException("You can cancel only your own requests.");
        }
        if (r.getStatus() != IssuedLetter.RequestStatus.PENDING) {
            throw new IllegalStateException("This request was already handled.");
        }
        r.close(IssuedLetter.RequestStatus.CANCELLED, user(), "Cancelled by the employee", null);
    }

    /**
     * Name: getVisibleRequests
     * Purpose: Requests the user may see, newest first.
     */
    public List<IssuedLetter.Request> getVisibleRequests() {
        List<IssuedLetter.Request> out = new ArrayList<>();
        UserAccount u = system.getCurrentUser();
        boolean staff = system.can(UserAccount.Permission.ISSUE_LETTERS);
        for (IssuedLetter.Request r : system.getLetterRequests()) {
            if ((staff && system.isInScope(r.getEmployeeId())) || (u != null && u.getEmployeeId() == r.getEmployeeId())) {
                out.add(r);
            }
        }
        Collections.reverse(out);
        return out;
    }

    /**
     * Name: pendingCount
     * Purpose: Number of requests waiting for HR.
     */
    public int pendingCount() {
        int n = 0;
        for (IssuedLetter.Request r : system.getLetterRequests()) {
            if (r.getStatus() == IssuedLetter.RequestStatus.PENDING) {
                n++;
            }
        }
        return n;
    }
}
