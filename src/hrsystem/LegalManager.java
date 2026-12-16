package hrsystem;

import hrsystem.UserAccount.Permission;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Name: LegalManager
 * Purpose: Business-domain class for the Legal Records page. It checks
 * permissions, validates and stores the records, and works out late-pay
 * compensation, equal pay, summer midday work and contract gaps. Article
 * numbers follow an English translation of Law No. 36 of 2012; they must be
 * confirmed with the current Arabic text before real use.
 *
 * @author Hussain Alaskari
 * @version 7.0
 */
public final class LegalManager {

    /** Groups smaller than this are hidden, so no one's pay can be guessed. */
    static final int MIN_GROUP = 3;

    /** Most people who may prepare or approve salaries. */
    static final int MAX_PAY_USERS = 5;

    private static final LocalTime MIDDAY_START = LocalTime.of(12, 0);
    private static final LocalTime MIDDAY_END = LocalTime.of(16, 0);

    private final HrSystem system;

    /** One line of a topic table. */
    static final class Row {
        final int employeeId;
        final String name;
        final String[] cells;
        final LegalRecord.Status status;
        /** The stored record, or null for a line that was worked out. */
        final LegalRecord record;

        Row(int employeeId, String name, String[] cells, LegalRecord.Status status, LegalRecord record) {
            this.employeeId = employeeId;
            this.name = name;
            this.cells = cells;
            this.status = status;
            this.record = record;
        }
    }

    /**
     * Name: LegalManager Constructor
     * Purpose: Creates the manager for an HR system.
     *
     * @param system the HR system
     * @throws NullPointerException if system is null
     */
    public LegalManager(HrSystem system) {
        if (system == null) {
            throw new NullPointerException("System cannot be null.");
        }
        this.system = system;
    }

    private LegalData data() {
        return system.workspace().legal();
    }

    // ---- Reading -----------------------------------------------------------

    /** True if the user may open a topic. */
    boolean mayOpen(LegalTopic topic) {
        if (topic.showsPay()) {
            return system.can(Permission.VIEW_SALARY);
        }
        return system.can(Permission.MANAGE_RECORDS);
    }

    /** True for staff; other users only see their own privacy requests. */
    boolean mayOpenAny() {
        return system.can(Permission.MANAGE_RECORDS) || system.can(Permission.VIEW_SALARY);
    }

    private void require(LegalTopic topic) {
        system.require(topic.showsPay() ? Permission.MANAGE_PAYROLL : Permission.MANAGE_RECORDS);
    }

    /**
     * Name: getRows
     * Purpose: Returns the lines of one topic, the newest first. Only
     * employees the user may see are included.
     *
     * @param topic the topic
     * @return the lines (empty without permission)
     */
    List<Row> getRows(LegalTopic topic) {
        if (!mayOpen(topic)) {
            return new ArrayList<>();
        }
        switch (topic) {
            case CONTRACT:
                return contractRows();
            case LATE_PAY:
                return latePayRows();
            case EQUAL_PAY:
                return equalPayRows();
            case MIDDAY:
                return middayRows();
            default:
                return recordRows(topic);
        }
    }

    private List<Row> recordRows(LegalTopic topic) {
        List<Row> rows = new ArrayList<>();
        for (LegalRecord r : data().records) {
            if (r.getTopic() == topic && (r.employeeId == 0 || system.isInScope(r.employeeId))) {
                rows.add(0, new Row(r.employeeId, name(r.employeeId), r.getCells(), r.getStatus(), r));
            }
        }
        return rows;
    }

    private String name(int employeeId) {
        Employee e = system.findEmployee(employeeId);
        return employeeId == 0 ? "Company" : e == null ? "EMP-" + employeeId : e.getFullName();
    }

    /** Counts the records of a topic that still need work. */
    int countOpen(LegalTopic topic) {
        int open = 0;
        for (Row r : getRows(topic)) {
            if (r.status != LegalRecord.Status.DONE) {
                open++;
            }
        }
        return open;
    }

    /** Overdue records for the alert centre: text of each alert. */
    List<String> getOverdue() {
        List<String> overdue = new ArrayList<>();
        for (LegalRecord r : data().records) {
            if (mayOpen(r.getTopic()) && (r.employeeId == 0 || system.isInScope(r.employeeId))
                    && r.getStatus() == LegalRecord.Status.OVERDUE) {
                overdue.add(r.getTopic().getTitle() + ": " + name(r.employeeId));
            }
        }
        return overdue;
    }

    // ---- Adding and changing -------------------------------------------------

    private static String need(String value, String field) {
        String text = HrRecords.optional(value).trim();
        if (text.length() < 2) {
            throw new IllegalArgumentException(field + " is required.");
        }
        if (text.length() > 1000) {
            throw new IllegalArgumentException(field + " is too long.");
        }
        return text;
    }

    private static void notFuture(LocalDateTime time) {
        if (time.isAfter(HrDates.now())) {
            throw new IllegalArgumentException("The date and time cannot be in the future.");
        }
    }

    private Employee employee(Employee e) {
        if (e == null) {
            throw new IllegalArgumentException("Choose the employee.");
        }
        system.requireScope(e.getEmployeeId());
        return e;
    }

    private int takeId() {
        return system.workspace().takeId();
    }

    private String by() {
        return system.getCurrentUserName();
    }

    private <T extends LegalRecord> T save(T record) {
        data().records.add(record);
        // the audit log names the topic only, never medical or private details
        system.audit("CREATE", "LEGAL-" + record.id, record.getTopic().getTitle()
                + (record.employeeId == 0 ? "" : " for EMP-" + record.employeeId));
        return record;
    }

    private void changed(LegalRecord record, String what) {
        system.audit("UPDATE", "LEGAL-" + record.id, record.getTopic().getTitle() + ": " + what);
    }

    LegalRecord.Injury addInjury(Employee e, LocalDateTime known, String place, String description, String treatment,
            boolean death) {
        require(LegalTopic.INJURY);
        notFuture(known);
        return save(new LegalRecord.Injury(takeId(), employee(e).getEmployeeId(), by(), known,
                need(place, "Place"), need(description, "Description"), need(treatment, "Treatment"), death));
    }

    /** Records that an office was told about an accident. */
    void reportInjury(LegalRecord.Injury injury, String office, LocalDateTime time, String reference) {
        require(LegalTopic.INJURY);
        notFuture(time);
        if (time.isBefore(injury.known)) {
            throw new IllegalArgumentException("The report cannot be before the accident was known.");
        }
        injury.reported.put(office, time);
        injury.references.put(office, HrRecords.optional(reference));
        changed(injury, office + " informed");
    }

    LegalRecord.MedicalCheck addMedical(Employee e, String type, LocalDate date, String clinic, String result,
            String limits, LocalDate next) {
        require(LegalTopic.MEDICAL);
        int id = employee(e).getEmployeeId();
        notFuture(date.atStartOfDay());
        if (next != null && !next.isAfter(date)) {
            throw new IllegalArgumentException("The next check must be after this check.");
        }
        if (result.equals("Fit with limits")) {
            need(limits, "Limits at work");
        }
        LegalRecord.MedicalCheck check = new LegalRecord.MedicalCheck(takeId(), id, by(), type, date,
                need(clinic, "Clinic"), result, HrRecords.optional(limits), next);
        for (LegalRecord r : data().records) {
            if (r instanceof LegalRecord.MedicalCheck && r.employeeId == id
                    && !((LegalRecord.MedicalCheck) r).date.isAfter(date)) {
                ((LegalRecord.MedicalCheck) r).replaced = true;
            }
        }
        return save(check);
    }

    /** Opening a medical record is written to the audit log. */
    void recordMedicalView(LegalRecord.MedicalCheck check) {
        require(LegalTopic.MEDICAL);
        system.audit("VIEW", "LEGAL-" + check.id, "Medical check of EMP-" + check.employeeId + " opened");
    }

    /**
     * Name: addPrivacyRequest
     * Purpose: Stores a data request. Staff may enter it for anyone they
     * manage; every other user only for themselves.
     */
    LegalRecord.PrivacyRequest addPrivacyRequest(Employee e, String type, String text) {
        UserAccount me = system.getCurrentUser();
        boolean own = e != null && me != null && me.getEmployeeId() == e.getEmployeeId();
        if (!own) {
            require(LegalTopic.PRIVACY);
            employee(e);
        }
        LocalDate before = HrDates.addWorkingDays(HrDates.today(), LegalRecord.PrivacyRequest.TARGET_DAYS,
                system.getPolicy());
        return save(new LegalRecord.PrivacyRequest(takeId(), e.getEmployeeId(), by(), type, need(text, "Details"),
                before));
    }

    /** The privacy requests of the signed-in user. */
    List<Row> getOwnRequests() {
        List<Row> rows = new ArrayList<>();
        UserAccount me = system.getCurrentUser();
        for (LegalRecord r : data().records) {
            if (me != null && me.getEmployeeId() > 0 && r instanceof LegalRecord.PrivacyRequest
                    && r.employeeId == me.getEmployeeId()) {
                rows.add(0, new Row(r.employeeId, name(r.employeeId), r.getCells(), r.getStatus(), r));
            }
        }
        return rows;
    }

    void answerPrivacy(LegalRecord.PrivacyRequest request, String answer) {
        require(LegalTopic.PRIVACY);
        request.answer = need(answer, "Answer");
        changed(request, "answered");
    }

    LegalRecord.Breach addBreach(LocalDateTime found, String description, int people) {
        require(LegalTopic.BREACH);
        notFuture(found);
        if (people < 0) {
            throw new IllegalArgumentException("The number of people cannot be negative.");
        }
        return save(new LegalRecord.Breach(takeId(), by(), found, need(description, "Description"), people));
    }

    void reportBreach(LegalRecord.Breach breach, LocalDateTime time, String outcome) {
        require(LegalTopic.BREACH);
        notFuture(time);
        if (time.isBefore(breach.found)) {
            throw new IllegalArgumentException("The report cannot be before the breach was found.");
        }
        breach.outcome = need(outcome, "What was done");
        breach.reported = time;
        changed(breach, "reported to the authority");
    }

    LegalRecord.UnpaidSalary addUnpaid(Employee e, YearMonth month, double amount, String reason, String proof) {
        require(LegalTopic.UNPAID);
        if (amount <= 0 || amount > 100000) {
            throw new IllegalArgumentException("Enter an amount between 0 and 100,000 BHD.");
        }
        return save(new LegalRecord.UnpaidSalary(takeId(), employee(e).getEmployeeId(), by(), month,
                Payslip.round(amount), reason, need(proof, "Proof or explanation")));
    }

    void solveUnpaid(LegalRecord.UnpaidSalary record, LocalDate date) {
        require(LegalTopic.UNPAID);
        notFuture(date.atStartOfDay());
        record.solved = date;
        changed(record, "solved");
    }

    LegalRecord.NursingBreak addBreaks(Employee e, LocalDate birth, LocalTime first, LocalTime second) {
        require(LegalTopic.BREAKS);
        int id = employee(e).getEmployeeId();
        if (e.getGender() != 'F') {
            throw new IllegalArgumentException("These breaks are for female employees (Art. 35).");
        }
        notFuture(birth.atStartOfDay());
        if (!HrDates.today().isBefore(birth.plusYears(1))) {
            throw new IllegalArgumentException("The child is already one year old, so the breaks have ended.");
        }
        if (first == null || second == null || !second.isAfter(first)) {
            throw new IllegalArgumentException("Enter two times, the earlier one first.");
        }
        return save(new LegalRecord.NursingBreak(takeId(), id, by(), birth, first, second));
    }

    LegalRecord.Safety addSafety(Employee e, String hazard, String equipment, LocalDate trained) {
        require(LegalTopic.SAFETY);
        if (trained != null) {
            notFuture(trained.atStartOfDay());
        }
        return save(new LegalRecord.Safety(takeId(), employee(e).getEmployeeId(), by(), need(hazard, "Hazard"),
                need(equipment, "Protective equipment"), trained));
    }

    void setTrained(LegalRecord.Safety record, LocalDate date) {
        require(LegalTopic.SAFETY);
        notFuture(date.atStartOfDay());
        record.trained = date;
        changed(record, "training recorded");
    }

    LegalRecord.WorkRules addWorkRules(String title, LocalDate sent) {
        require(LegalTopic.WORK_RULES);
        notFuture(sent.atStartOfDay());
        return save(new LegalRecord.WorkRules(takeId(), by(), need(title, "Title"), sent));
    }

    void updateWorkRules(LegalRecord.WorkRules rules, String answer, LocalDate displayed) {
        require(LegalTopic.WORK_RULES);
        if (displayed != null) {
            notFuture(displayed.atStartOfDay());
        }
        rules.answer = answer;
        rules.displayed = displayed;
        changed(rules, answer);
    }

    LegalRecord.NonCompete addNonCompete(Employee e, LocalDate signed, int months, String work, String place) {
        require(LegalTopic.NON_COMPETE);
        int id = employee(e).getEmployeeId();
        LocalDate birth = e.getProfile().getDateOfBirth();
        if (birth != null && HrDates.age(birth, signed) < 18) {
            throw new IllegalArgumentException("The employee must be 18 or older when signing (Art. 73).");
        }
        if (months < 1 || months > LegalRecord.NonCompete.MAX_MONTHS) {
            throw new IllegalArgumentException("The agreement may last 1 to 12 months after leaving (Art. 73).");
        }
        LegalRecord.NonCompete record = new LegalRecord.NonCompete(takeId(), id, by(), signed, months,
                need(work, "Type of work"), need(place, "Place"));
        record.left = e.getProfile().getSeparationDate();
        return save(record);
    }

    void setLeft(LegalRecord.NonCompete record, LocalDate date) {
        require(LegalTopic.NON_COMPETE);
        record.left = date;
        changed(record, "last day recorded");
    }

    // ---- Late salaries (Art. 40(c)) -------------------------------------------

    /**
     * Name: lateRate
     * Purpose: Returns the yearly rate for late wages: 6% for a delay of up
     * to six months, then 1% more for each further month, at most 12%.
     *
     * @param due the day the wage was due
     * @param paid the day it was paid
     * @return the rate in percent, 0 if the wage was not late
     */
    public static double lateRate(LocalDate due, LocalDate paid) {
        if (!paid.isAfter(due)) {
            return 0;
        }
        long months = ChronoUnit.MONTHS.between(due, paid);
        if (due.plusMonths(months).isBefore(paid)) {
            months++; // a started month counts
        }
        return Math.min(12, 6 + Math.max(0, months - 6));
    }

    /**
     * Name: lateCompensation
     * Purpose: Works out the compensation for wages paid late: the wage
     * x yearly rate x days late / 365.
     *
     * @param wage the late amount in BD
     * @param due the day the wage was due
     * @param paid the day it was paid
     * @return the compensation in BD
     */
    public static double lateCompensation(double wage, LocalDate due, LocalDate paid) {
        long days = Math.max(0, ChronoUnit.DAYS.between(due, paid));
        return Payslip.round(wage * lateRate(due, paid) / 100 * days / 365);
    }

    private List<Row> latePayRows() {
        List<Row> rows = new ArrayList<>();
        for (PayrollRun run : system.getPayrollRuns()) {
            LocalDate due = run.getWpsDueDate();
            boolean isPaid = run.getStatus() == HrTypes.PayrollStatus.PAID && run.getPaidDate() != null;
            LocalDate until = isPaid ? run.getPaidDate() : HrDates.today();
            if (!until.isAfter(due)) {
                continue;
            }
            double amount = lateCompensation(run.getTotalNet(), due, until);
            rows.add(new Row(0, "Company", new String[] {run.getMonth() + " (" + run.getPayslips().size()
                    + " payslips)", ChronoUnit.DAYS.between(due, until) + " days late, "
                    + LegalRule.format(lateRate(due, until)) + "% a year", PayScale.formatMonthly(amount)},
                    isPaid ? LegalRecord.Status.OPEN : LegalRecord.Status.OVERDUE, null));
        }
        return rows;
    }

    // ---- Equal pay (Art. 39) ----------------------------------------------------

    private List<Row> equalPayRows() {
        List<Employee> everyone = new ArrayList<>();
        List<Row> rows = new ArrayList<>();
        for (Department d : system.getDepartments()) {
            rows.add(compare(d.getName(), d.getEmployees()));
            everyone.addAll(d.getEmployees());
        }
        for (int level = PayScale.MIN_LEVEL; level <= PayScale.MAX_LEVEL; level++) {
            List<Employee> same = new ArrayList<>();
            for (Employee e : everyone) {
                if (e.getPayLevel() == level) {
                    same.add(e);
                }
            }
            rows.add(compare("Pay level " + level, same));
        }
        rows.add(0, compare("Whole company", everyone));
        return rows;
    }

    /** Compares the average monthly gross pay of women and men. */
    Row compare(String group, Collection<Employee> people) {
        double[] total = new double[2];
        int[] count = new int[2];
        for (Employee e : people) {
            if (e.getStatus().isEmployed() && system.isInScope(e.getEmployeeId())) {
                int sex = e.getGender() == 'F' ? 0 : 1;
                total[sex] += e.getMonthlyGross();
                count[sex]++;
            }
        }
        if (count[0] < MIN_GROUP || count[1] < MIN_GROUP) {
            return new Row(0, group, new String[] {"Group too small", "Group too small", "-"},
                    LegalRecord.Status.DONE, null);
        }
        double women = total[0] / count[0];
        double men = total[1] / count[1];
        double gap = (men - women) / men * 100;
        return new Row(0, group, new String[] {PayScale.formatMonthly(women) + " (" + count[0] + ")",
            PayScale.formatMonthly(men) + " (" + count[1] + ")", String.format("%.1f%%", gap)},
                Math.abs(gap) < 5 ? LegalRecord.Status.DONE : LegalRecord.Status.OPEN, null);
    }

    // ---- Summer midday work -------------------------------------------------------

    /**
     * Name: middayMinutes
     * Purpose: Counts the minutes of a shift inside the summer ban (15 June
     * to 31 August, 12:00 to 16:00).
     *
     * @param day the working day
     * @param in start of work (may be null)
     * @param out end of work (may be null)
     * @return the minutes, 0 outside the season
     */
    public static long middayMinutes(LocalDate day, LocalTime in, LocalTime out) {
        LocalDate start = LocalDate.of(day.getYear(), 6, 15);
        LocalDate end = LocalDate.of(day.getYear(), 8, 31);
        if (in == null || out == null || day.isBefore(start) || day.isAfter(end)) {
            return 0;
        }
        LocalTime from = in.isAfter(MIDDAY_START) ? in : MIDDAY_START;
        LocalTime to = out.isBefore(MIDDAY_END) ? out : MIDDAY_END;
        return Math.max(0, ChronoUnit.MINUTES.between(from, to));
    }

    private List<Row> middayRows() {
        List<Row> rows = new ArrayList<>();
        for (AttendanceRecord a : system.getAttendance()) {
            if (data().outdoorWorkers.contains(a.getEmployeeId()) && system.isInScope(a.getEmployeeId())) {
                long minutes = middayMinutes(a.getDate(), a.getCheckIn(), a.getCheckOut());
                if (minutes > 0) {
                    rows.add(0, new Row(a.getEmployeeId(), name(a.getEmployeeId()), new String[] {
                        HrDates.format(a.getDate()), a.getCheckIn() + " - " + a.getCheckOut(),
                        String.valueOf(minutes)}, LegalRecord.Status.OPEN, null));
                }
            }
        }
        return rows;
    }

    boolean isOutdoor(int employeeId) {
        return data().outdoorWorkers.contains(employeeId);
    }

    void setOutdoor(Employee e, boolean outdoor) {
        require(LegalTopic.MIDDAY);
        int id = employee(e).getEmployeeId();
        if (outdoor) {
            data().outdoorWorkers.add(id);
        } else {
            data().outdoorWorkers.remove(id);
        }
        system.audit("UPDATE", "EMP-" + id, outdoor ? "Marked as outdoor worker" : "No longer an outdoor worker");
    }

    // ---- Contracts (Arts. 19-20) ----------------------------------------------------

    private List<Row> contractRows() {
        List<Row> rows = new ArrayList<>();
        for (Employee e : system.getEmployeesInScope()) {
            if (!e.getStatus().isEmployed()) {
                continue;
            }
            Contract c = e.getProfile().getContract();
            List<String> missing = missingInContract(e);
            rows.add(new Row(e.getEmployeeId(), e.getFullName(), new String[] {c == null ? "No contract"
                    : c.getType().getLabel(), missing.isEmpty() ? "Nothing" : missing.size() + " details",
                c == null ? "-" : LegalRecord.text(c.getEndDate())},
                    missing.isEmpty() ? LegalRecord.Status.DONE : LegalRecord.Status.OPEN, null));
        }
        return rows;
    }

    /** Lists the Art. 20 details that are not recorded yet. */
    List<String> missingInContract(Employee e) {
        EmployeeProfile p = e.getProfile();
        CompanySettings co = system.getCompany();
        List<String> missing = new ArrayList<>();
        if (p.getContract() == null) {
            missing.add("Contract type and dates");
        }
        if (HrRecords.optional(co.getCrNumber()).isEmpty()) {
            missing.add("Company registration number (CR)");
        }
        if (p.getDateOfBirth() == null) {
            missing.add("Date of birth");
        }
        if (p.getNationality() == null) {
            missing.add("Nationality");
        }
        if (p.getCpr().isEmpty()) {
            missing.add("CPR number");
        }
        if (p.getJobTitle().isEmpty()) {
            missing.add("Job title");
        }
        return missing;
    }

    /**
     * Name: buildContract
     * Purpose: Writes the employment contract in Arabic, with an English
     * translation below it if wanted. It stays a draft while a detail the
     * law asks for is missing.
     *
     * @param e the employee
     * @param english true to add the English translation
     * @return the document
     */
    OfficialDocument buildContract(Employee e, boolean english) {
        require(LegalTopic.CONTRACT);
        system.require(Permission.VIEW_SALARY);
        system.requireScope(e.getEmployeeId());
        EmployeeProfile p = e.getProfile();
        Contract c = p.getContract();
        if (c == null) {
            throw new IllegalArgumentException("Record the contract type and dates in the employee file first.");
        }
        CompanySettings co = system.getCompany();
        String company = co.getNameAr().isEmpty() ? co.getName() : co.getNameAr();
        String address = co.getAddressAr().isEmpty() ? co.getAddress() : co.getAddressAr();
        String basic = PayScale.formatMonthly(e.getMonthlyBasic()).replace("BD", "د.ب");
        String allowances = PayScale.formatMonthly(p.getTotalAllowances()).replace("BD", "د.ب");
        String country = HrRecords.optional(p.getCountryOfNationality()).isEmpty() && p.getNationality() != null
                ? p.getNationality().getLabel() : HrRecords.optional(p.getCountryOfNationality());
        OfficialDocument d = new OfficialDocument("Employment Contract", "CON-" + e.getEmployeeId());
        d.setTitleAr("عقد عمل");
        d.setDraft(!missingInContract(e).isEmpty());
        d.heading("الطرف الأول: صاحب العمل").field("الاسم", company).field("العنوان", address)
                .field("رقم السجل التجاري", co.getCrNumber());
        d.heading("الطرف الثاني: العامل").field("الاسم", e.getFullName()).field("تاريخ الميلاد", arabicDate(p.getDateOfBirth()))
                .field("الجنسية", Lang.arabic(country)).field("الرقم الشخصي", p.getCpr()).field("العنوان", e.getAddress())
                .field("المهنة", Lang.arabic(p.getJobTitle()));
        d.heading("شروط العقد").field("نوع العقد", Lang.arabic(c.getType().getLabel()))
                .field("تاريخ البدء", arabicDate(c.getStartDate()))
                .field("تاريخ الانتهاء", c.getEndDate() == null ? "غير محدد المدة" : arabicDate(c.getEndDate()))
                .field("فترة الاختبار بالأشهر", String.valueOf(c.getProbationMonths()))
                .field("مهلة الإشعار بالأيام", String.valueOf(c.getNoticeDays()))
                .field("الأجر الأساسي الشهري", basic).field("البدلات الشهرية", allowances)
                .field("طريقة الدفع", "تحويل بنكي مرة واحدة كل شهر");
        d.paragraph("حُرر هذا العقد من نسختين، ويستلم كل طرف نسخة منه. ويخضع لقانون العمل في القطاع الأهلي رقم 36 لسنة 2012 وتعديلاته.");
        if (english) {
            d.heading("English translation").field("Employer", co.getName()).field("Employer address", co.getAddress())
                    .field("CR number", co.getCrNumber()).field("Employee", e.getFullName())
                    .field("Date of birth", LegalRecord.text(p.getDateOfBirth())).field("Nationality", country)
                    .field("CPR number", p.getCpr()).field("Employee address", e.getAddress())
                    .field("Job", p.getJobTitle()).field("Contract type", c.getType().getLabel())
                    .field("Start date", LegalRecord.text(c.getStartDate()))
                    .field("End date", c.getEndDate() == null ? "Indefinite term" : LegalRecord.text(c.getEndDate()))
                    .field("Probation (months)", String.valueOf(c.getProbationMonths()))
                    .field("Notice (days)", String.valueOf(c.getNoticeDays()))
                    .field("Monthly basic pay", PayScale.formatMonthly(e.getMonthlyBasic()))
                    .field("Monthly allowances", PayScale.formatMonthly(p.getTotalAllowances()))
                    .field("Payment", "Bank transfer, once a month");
            d.paragraph("This contract is made in two copies, one for each party, under Labour Law No. 36 of 2012 "
                    + "as amended. The Arabic text applies if the two texts differ.");
        }
        d.signatures(new OfficialDocument.Signature("صاحب العمل / Employer", co.getSignatoryName(),
                co.getSignatoryTitle(), null, null, false),
                new OfficialDocument.Signature("العامل / Employee", e.getFullName(), "", null, null, false));
        system.audit("VIEW", "EMP-" + e.getEmployeeId(), "Employment contract document opened");
        return d;
    }

    private static String arabicDate(LocalDate date) {
        return date == null ? "-" : HrDates.formatInput(date);
    }

    /** Writes the accident report that goes to the three offices. */
    OfficialDocument buildInjuryReport(LegalRecord.Injury i) {
        require(LegalTopic.INJURY);
        Employee e = system.findEmployeeOrThrow(i.employeeId);
        EmployeeProfile p = e.getProfile();
        OfficialDocument d = new OfficialDocument("Work Injury Report", "LEGAL-" + i.id);
        d.setTitleAr("بلاغ إصابة عمل");
        d.setConfidential("CONFIDENTIAL");
        d.heading("Employee / العامل").field("Name / الاسم", e.getFullName()).field("Job / المهنة", p.getJobTitle())
                .field("Address / العنوان", e.getAddress()).field("Nationality / الجنسية", p.getNationality() == null
                ? "" : p.getNationality().getLabel());
        d.heading("Accident / الحادث").field("Known on / وقت العلم", HrDates.format(i.known))
                .field("Place / المكان", i.place).field("Result / النتيجة", i.death ? "Death / وفاة" : "Injury / إصابة")
                .field("Description / الوصف", i.description).field("Treatment / العلاج", i.treatment);
        d.heading("Reported to / الجهات المبلغة");
        for (String office : LegalRecord.Injury.OFFICES) {
            LocalDateTime time = i.reported.get(office);
            d.field(office, time == null ? "Not yet" : HrDates.format(time) + "  " + i.references.get(office));
        }
        d.paragraph("Art. 86 of Labour Law No. 36 of 2012: report before " + HrDates.format(i.getDeadline()) + ".");
        return d;
    }

    // ---- People who prepare and approve salaries ---------------------------------------

    boolean isPayMaker(String username) {
        return data().payMakers.contains(username);
    }

    boolean isPayChecker(String username) {
        return data().payCheckers.contains(username);
    }

    /**
     * Name: setPayRoles
     * Purpose: Chooses who prepares and who approves salaries. With empty
     * lists the normal permissions decide alone.
     *
     * @param makers usernames that prepare salaries
     * @param checkers usernames that approve salaries
     */
    void setPayRoles(Collection<String> makers, Collection<String> checkers) {
        system.require(Permission.MANAGE_USERS);
        if (makers.size() + checkers.size() > MAX_PAY_USERS) {
            throw new IllegalArgumentException("Choose at most " + MAX_PAY_USERS + " people in total.");
        }
        if (makers.isEmpty() != checkers.isEmpty()) {
            throw new IllegalArgumentException("Choose at least one person for each task, or nobody at all.");
        }
        for (String maker : makers) {
            if (checkers.contains(maker)) {
                throw new IllegalArgumentException("The same person cannot prepare and approve salaries: " + maker);
            }
        }
        data().payMakers.clear();
        data().payMakers.addAll(makers);
        data().payCheckers.clear();
        data().payCheckers.addAll(checkers);
        system.audit("UPDATE", "PAYROLL", "Salary tasks: " + makers + " prepare, " + checkers + " approve");
    }

    /** Stops a user who was not chosen for a salary task. */
    static void checkPayRole(HrSystem system, boolean approve) {
        LegalData data = system.workspace().legal();
        Collection<String> allowed = approve ? data.payCheckers : data.payMakers;
        UserAccount me = system.getCurrentUser();
        if (me != null && !allowed.isEmpty() && !allowed.contains(me.getUsername())) {
            system.audit("DENIED", "PAYROLL", approve ? "Not chosen to approve salaries" : "Not chosen to prepare salaries");
            throw new SecurityException(approve ? "You were not chosen to approve salaries. An administrator can change "
                    + "this under Legal Records." : "You were not chosen to prepare salaries. An administrator can change "
                    + "this under Legal Records.");
        }
    }

    /** Removes the records of a deleted employee. */
    static void purge(LegalData data, int employeeId) {
        data.records.removeIf(r -> r.employeeId == employeeId);
        data.outdoorWorkers.remove(employeeId);
    }
}
