package hrsystem;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.ObjectOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Name: SelfTest
 * Purpose: Automated checks of the version 4 rules, runnable without any
 * extra library:
 * <pre>
 * javac -encoding UTF-8 -d build/test src/hrsystem/*.java test/hrsystem/SelfTest.java
 * java -cp build/test hrsystem.SelfTest
 * </pre>
 * It works in a new temporary folder and never touches the real data.
 * The program exits with code 1 if any check fails.
 *
 * @author Hussain Alaskari
 * @version 4.0
 */
public final class SelfTest {

    private static int passed;
    private static int failed;

    private SelfTest() {
    }

    private static void check(String name, boolean ok) {
        if (ok) {
            passed++;
            System.out.println("  PASS  " + name);
        } else {
            failed++;
            System.out.println("  FAIL  " + name);
        }
    }

    /** Work that is expected to be refused. */
    private interface Work {
        void run() throws Exception;
    }

    private static void refused(String name, Work w) {
        try {
            w.run();
            check(name + " (should be refused)", false);
        } catch (Exception expected) {
            check(name, true);
        }
    }

    /**
     * Name: main
     * Purpose: Runs all checks.
     *
     * @param args not used
     * @throws Exception on unexpected errors
     */
    public static void main(String[] args) throws Exception {
        File dir = Files.createTempDirectory("lumacore-test").toFile();
        File startup = new File(System.getProperty("user.dir"), "startup.txt");
        System.setProperty("user.dir", dir.getAbsolutePath());
        DataManager dm = new DataManager(startup, new File(dir, "hrsystem.ser"));
        HrSystem s = dm.loadStartupData();
        System.out.println("Working folder: " + dir);

        System.out.println("\n[Amounts in words]");
        check("English words", AmountInWords.english(1250.5)
                .equals("One Thousand Two Hundred Fifty Bahraini Dinars and 500 Fils Only"));
        check("Arabic words", AmountInWords.arabic(1250.5).equals("فقط ألف ومائتان وخمسون دينارًا بحرينيًا و500 فلس لا غير"));
        check("Arabic dual", AmountInWords.arabic(2).equals("فقط ديناران بحرينيان لا غير"));
        check("Rounded to fils", AmountInWords.format(10.0005).equals("BHD 10.001"));

        System.out.println("\n[Passwords and storage]");
        UserAccount admin = new UserAccount("admin.test", "Admin Test", HrTypes.Role.ADMIN, "Adm1nPass99", 0);
        check("PBKDF2 password matches", admin.matches("Adm1nPass99"));
        check("Wrong password rejected", !admin.matches("adm1nPass99"));
        s.addUser(admin);
        check("Atomic save", dm.saveSystem(s) && !new File(dir, ".hrsystem.ser.tmp").exists());
        check("Safe load of own data", dm.loadSystem() != null);
        ByteArrayOutputStream bad = new ByteArrayOutputStream();
        try (ObjectOutputStream o = new ObjectOutputStream(bad)) {
            o.writeObject(new File("x"));
        }
        refused("Unexpected class in data file", () -> DataManager.readSafely(new ByteArrayInputStream(bad.toByteArray())));
        check("Single-instance lock", dm.acquireLock());

        // Users for the role tests
        List<Employee> emps = s.getEmployees();
        Employee complainant = emps.get(0);
        Employee hrPerson = emps.get(1);
        UserAccount hrManager = new UserAccount("hr.manager", "HR Manager", HrTypes.Role.HR_MANAGER, "Hrman4ger1", 0);
        UserAccount employee = new UserAccount("emp.one", "Emp One", HrTypes.Role.EMPLOYEE, "Employee11",
                complainant.getEmployeeId());
        UserAccount respondent = new UserAccount("hr.officer", "HR Officer", HrTypes.Role.HR_OFFICER, "Officer123",
                hrPerson.getEmployeeId());
        UserAccount investigator = new UserAccount("inv.one", "Investigator", HrTypes.Role.INVESTIGATION_OFFICER,
                "Investig8r", 0);
        s.addUser(hrManager);
        s.addUser(employee);
        s.addUser(respondent);
        s.addUser(investigator);

        System.out.println("\n[Complaints]");
        ComplaintManager cm = new ComplaintManager(s);
        s.setCurrentUser(employee);
        refused("Employee cannot complain for someone else", () -> cm.createDraft(hrPerson.getEmployeeId()));
        Complaint c = cm.createDraft(complainant.getEmployeeId());
        cm.saveDraft(c, Complaint.Category.BULLYING, "Shouting", Complaint.Party.HR_PERSONNEL,
                hrPerson.getEmployeeId(), "", HrDates.today().plusDays(1), "", "Office", "Too short", "", "", "",
                Complaint.Confidentiality.STANDARD);
        List<String> problems = cm.validate(c);
        check("Future date and short text are reported", problems.size() >= 2);
        cm.saveDraft(c, Complaint.Category.BULLYING, "Shouting in meetings", Complaint.Party.HR_PERSONNEL,
                hrPerson.getEmployeeId(), "", HrDates.today().minusDays(2), "10:00", "Office",
                "The officer shouted at me in front of colleagues on two occasions this week.", "", "", "Apology",
                Complaint.Confidentiality.STANDARD);
        refused("Signature must be the complainant's name", () -> cm.submit(c, "Someone Else", true));
        refused("Declaration is required", () -> cm.submit(c, complainant.getFullName(), false));
        String ref = cm.submit(c, complainant.getFullName(), true);
        check("Submitted with a reference", ref.startsWith("CMP/"));
        check("Submission is hashed", c.getOriginalHash() != null && c.getOriginalHash().length() == 64);

        File fake = new File(dir, "fake.pdf");
        Files.write(fake.toPath(), "MZ this is a program".getBytes(StandardCharsets.UTF_8));
        refused("File content must match its type", () -> cm.attach(c, fake, "fake"));
        File note = new File(dir, "note.txt");
        Files.write(note.toPath(), "Message from 3 May".getBytes(StandardCharsets.UTF_8));
        Complaint.Evidence ev = cm.attach(c, note, "Copy of the message");
        check("Evidence stored read-only and intact", !cm.evidenceFile(ev).canWrite()
                && cm.verifyEvidence(c, ev).startsWith("Intact"));
        cm.evidenceFile(ev).setWritable(true);
        Files.write(cm.evidenceFile(ev).toPath(), "changed".getBytes(StandardCharsets.UTF_8));
        check("Changed evidence is detected", cm.verifyEvidence(c, ev).startsWith("CHANGED"));

        s.setCurrentUser(respondent);
        check("Person complained against cannot see it", !cm.mayView(c) && cm.getVisible().isEmpty());
        s.setCurrentUser(hrManager);
        check("Complaint about HR goes to the administrator, not the HR manager", !cm.mayView(c));
        s.setCurrentUser(admin);
        check("Administrator handles the HR complaint", cm.mayManage(c));
        cm.assess(c, Complaint.Status.UNDER_REVIEW, Complaint.Priority.HIGH, "Needs investigation");
        refused("Investigator must declare no conflict", () -> cm.assignInvestigator(c, investigator,
                HrDates.today().plusDays(14), false));
        refused("A party cannot investigate", () -> cm.assignInvestigator(c, respondent,
                HrDates.today().plusDays(14), true));
        cm.assignInvestigator(c, investigator, HrDates.today().plusDays(14), true);
        s.setCurrentUser(investigator);
        check("Assigned investigator can open the case", cm.isInvestigator(c) && cm.mayView(c));
        cm.startInvestigation(c);
        refused("Respondent must be heard before findings", () -> cm.completeInvestigation(c, "Shouting confirmed",
                Complaint.Outcome.SUBSTANTIATED, ""));
        cm.addStatement(c, Complaint.StatementType.RESPONDENT_RESPONSE, hrPerson.getFullName(), HrDates.today(),
                "I was under pressure and regret raising my voice.");
        cm.completeInvestigation(c, "Shouting confirmed by two witnesses", Complaint.Outcome.SUBSTANTIATED,
                "Written warning through the Discipline module");
        refused("Investigator cannot issue the decision", () -> cm.issueDecision(c, "Warning"));
        s.setCurrentUser(admin);
        cm.issueDecision(c, "Substantiated - referred to the Discipline module.");
        s.setCurrentUser(employee);
        check("Complainant view hides internal notes", !cm.caseFileText(c).contains("CONFIDENTIAL INTERNAL NOTES"));
        cm.appeal(c, "I ask for mediation as well.");
        check("Appeal lodged", c.getStatus() == Complaint.Status.APPEAL_SUBMITTED);
        s.setCurrentUser(admin);
        cm.recordAccess(c, "Viewed case file");
        check("Access is logged", c.getAccessLog().size() >= 1);

        System.out.println("\n[Letters]");
        LetterManager lm = new LetterManager(s);
        IssuedLetter letter = lm.issue(IssuedLetter.Type.EMPLOYMENT_CERTIFICATE, complainant.getEmployeeId(), "",
                "bank account", IssuedLetter.Language.BILINGUAL);
        check("Letter numbered and stored", letter.getReference().contains("/" + HrDates.today().getYear() + "/")
                && lm.file(letter, false).isFile() && lm.file(letter, true).isFile());
        check("Letter verifies against the register", lm.verify(letter).startsWith("Intact"));
        check("Register finds the same PDF", lm.verifyFile(lm.file(letter, false)) == letter);
        refused("No-objection letter needs a purpose", () -> lm.issue(IssuedLetter.Type.NO_OBJECTION,
                complainant.getEmployeeId(), "", "", IssuedLetter.Language.ENGLISH));
        s.setCurrentUser(employee);
        IssuedLetter.Request req = lm.request(complainant.getEmployeeId(), IssuedLetter.Type.SALARY_CERTIFICATE,
                "", "loan", IssuedLetter.Language.ENGLISH);
        refused("Employee cannot issue letters", () -> lm.fulfil(req));
        s.setCurrentUser(admin);
        lm.fulfil(req);
        check("Request fulfilled", req.getStatus() == IssuedLetter.RequestStatus.ISSUED);

        System.out.println("\n[Fleet]");
        FleetManager fm = new FleetManager(s);
        FleetItem car = fm.add(FleetItem.Kind.CAR, " 12-345 ", "Corolla", 2023, "", HrDates.today().plusDays(30),
                HrDates.today().plusYears(1), 0, "");
        check("Plate normalised", car.getIdentifier().equals("12345"));
        refused("Duplicate plate", () -> fm.add(FleetItem.Kind.CAR, "12345", "", 2023, "", HrDates.today().plusYears(1),
                null, 0, ""));
        fm.assign(car, complainant.getEmployeeId(), HrDates.today(), null, 1000, "Good");
        refused("Odometer cannot go down", () -> fm.handOver(car, hrPerson.getEmployeeId(), HrDates.today(), null,
                900, ""));
        fm.handOver(car, hrPerson.getEmployeeId(), HrDates.today(), null, 1200, "");
        fm.returnItem(car, HrDates.today(), 1300, "", false);
        refused("Item with history cannot be deleted", () -> fm.delete(car));
        check("Expiry alert within 60 days", fm.getAlerts().size() == 1);

        System.out.println("\n[Department scope]");
        UserAccount manager = new UserAccount("dept.mgr", "Dept Manager", HrTypes.Role.DEPARTMENT_MANAGER, "Manag3r99",
                complainant.getEmployeeId());
        s.addUser(manager);
        s.setCurrentUser(manager);
        Employee other = null;
        for (Employee e : emps) {
            if (s.getDepartmentOf(e) != s.getDepartmentOf(complainant)) {
                other = e;
                break;
            }
        }
        check("Own department in scope", s.isInScope(complainant.getEmployeeId()));
        Employee outsider = other;
        check("Other department out of scope", outsider != null && !s.isInScope(outsider.getEmployeeId()));
        s.setCurrentUser(null);

        System.out.println("\n[Backups]");
        dm.saveSystem(s);
        File backup = BackupManager.create(BackupManager.Kind.MANUAL, "test", "tester");
        check("Backup verifies", BackupManager.verify(backup).isEmpty());
        File evil = new File(dir, "backups/evil.zip");
        try (ZipOutputStream z = new ZipOutputStream(new FileOutputStream(evil))) {
            byte[] data = Files.readAllBytes(new File(dir, "hrsystem.ser").toPath());
            z.putNextEntry(new ZipEntry("hrsystem.ser"));
            z.write(data);
            z.closeEntry();
            z.putNextEntry(new ZipEntry("../escaped.txt"));
            z.write("x".getBytes(StandardCharsets.UTF_8));
            z.closeEntry();
            z.putNextEntry(new ZipEntry(BackupManager.MANIFEST));
            z.write(("LumaCore HR backup\ncreated=" + HrDates.now() + "\nkind=MANUAL\n\n" + AppFiles.sha256(data)
                    + "  " + data.length + "  hrsystem.ser\n" + AppFiles.sha256("x".getBytes(StandardCharsets.UTF_8))
                    + "  1  ../escaped.txt\n").getBytes(StandardCharsets.UTF_8));
            z.closeEntry();
        }
        refused("Zip-slip entry is refused", () -> BackupManager.restore(evil, "tester"));
        check("Nothing escaped the folder", !new File(dir.getParentFile(), "escaped.txt").exists());
        evil.delete();
        File safety = BackupManager.restore(backup, "tester");
        check("Restore makes a safety backup", safety != null && safety.isFile());
        check("Restored data loads", dm.loadSystem() != null);

        System.out.println("\n" + passed + " passed, " + failed + " failed");
        System.exit(failed == 0 ? 0 : 1);
    }
}
