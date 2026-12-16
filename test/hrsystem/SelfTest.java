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
 * Purpose: Automated checks of the version 4 and 5 rules, runnable without any
 * extra library:
 * <pre>
 * javac -encoding UTF-8 -d build/test src/hrsystem/*.java test/hrsystem/SelfTest.java
 * java -cp build/test hrsystem.SelfTest
 * </pre>
 * It works in a new temporary folder and never touches the real data.
 * The program exits with code 1 if any check fails.
 *
 * @author Hussain Alaskari
 * @version 5.0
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

        accounts(s, admin, complainant, outsider, manager);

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

    /** Checks of the version 5 account, permission and preview rules. */
    private static void accounts(HrSystem s, UserAccount admin, Employee linked, Employee outsider,
            UserAccount manager) throws Exception {
        LoginManager login = new LoginManager();
        AccountManager am = new AccountManager(s);
        UserAccount emp = s.findUser("emp.one");
        java.util.Map<UserAccount.Permission, java.time.LocalDate> none = java.util.Collections.emptyMap();

        System.out.println("\n[Account rules]");
        check("Last administrator is counted", s.countAdmins() >= 1);
        s.setCurrentUser(s.findUser("hr.manager"));
        refused("HR Manager cannot manage accounts", () -> am.setStatus(emp, UserAccount.Status.SUSPENDED, "testing"));
        s.setCurrentUser(admin);
        refused("Own role cannot be changed", () -> am.setAccess(admin, HrTypes.Role.AUDITOR,
                UserAccount.permissions(HrTypes.Role.AUDITOR), none, "testing"));
        refused("Status change needs a reason", () -> am.setStatus(emp, UserAccount.Status.SUSPENDED, ""));
        am.setStatus(emp, UserAccount.Status.SUSPENDED, "Testing a suspension");
        s.setCurrentUser(null);
        refused("Suspended account cannot sign in", () -> login.authenticate(s, "emp.one", "Employee11"));
        s.setCurrentUser(admin);
        am.setStatus(emp, UserAccount.Status.LOCKED, "Testing a lock");
        s.setCurrentUser(null);
        refused("Locked account cannot sign in", () -> login.authenticate(s, "emp.one", "Employee11"));
        s.setCurrentUser(admin);
        am.setStatus(emp, UserAccount.Status.INACTIVE, "Testing deactivation");
        s.setCurrentUser(null);
        refused("Inactive account cannot sign in", () -> login.authenticate(s, "emp.one", "Employee11"));
        s.setCurrentUser(admin);
        am.setStatus(emp, UserAccount.Status.ACTIVE, "");
        s.setCurrentUser(null);
        check("Reactivated account signs in with the same password",
                login.authenticate(s, "emp.one", "Employee11") == emp);
        s.setCurrentUser(null);
        for (int i = 0; i < 5; i++) {
            refused("Wrong password " + (i + 1), () -> login.authenticate(s, "emp.one", "Wrong12345"));
        }
        check("Five wrong passwords lock the account", emp.getStatus() == UserAccount.Status.LOCKED);
        s.setCurrentUser(admin);
        am.resetPassword(emp, "Temporary77");
        check("Reset unlocks and asks for a new password", emp.getStatus() == UserAccount.Status.ACTIVE
                && emp.isMustChangePassword() && emp.matches("Temporary77"));
        emp.changePassword("Temporary77", "Employee11");
        check("First sign-in change clears the request", !emp.isMustChangePassword());
        boolean leaked = false;
        for (AuditEntry a : s.getAuditLog()) {
            leaked |= a.getDetails().contains("Temporary77");
        }
        check("Passwords are not in the audit log", !leaked);

        System.out.println("\n[Permissions]");
        for (HrTypes.Role r : HrTypes.Role.values()) {
            UserAccount u = new UserAccount("role." + r.name().toLowerCase(), "Role test", r, "RoleTest123",
                    linked.getEmployeeId());
            check(r + " has exactly its default permissions", u.getEffectivePermissions().equals(UserAccount.permissions(r)));
        }
        java.util.EnumSet<UserAccount.Permission> extra = java.util.EnumSet.of(UserAccount.Permission.VIEW_ATTENDANCE,
                UserAccount.Permission.MANAGE_ATTENDANCE);
        java.util.Map<UserAccount.Permission, java.time.LocalDate> until =
                new java.util.EnumMap<>(UserAccount.Permission.class);
        until.put(UserAccount.Permission.MANAGE_ATTENDANCE, HrDates.today());
        am.setAccess(emp, HrTypes.Role.EMPLOYEE, extra, until, "Covers attendance today");
        s.setCurrentUser(emp);
        check("Employee with an extra permission opens the page", PageAccess.mayOpen(s, "attendance"));
        check("Other pages stay closed", !PageAccess.mayOpen(s, "payrollReport") && !PageAccess.mayOpen(s, "users"));
        check("Extra permission is limited to the own department", s.isInScope(linked.getEmployeeId())
                && !s.isInScope(outsider.getEmployeeId()));
        refused("Attendance of another department", () -> new AttendanceManager(s).record(outsider.getEmployeeId(),
                HrDates.today(), HrTypes.AttendanceStatus.PRESENT, null, null, "", false));
        s.setCurrentUser(admin);
        refused("A last day in the past", () -> {
            java.util.Map<UserAccount.Permission, java.time.LocalDate> past =
                    new java.util.EnumMap<>(UserAccount.Permission.class);
            past.put(UserAccount.Permission.EXPORT, HrDates.today().minusDays(1));
            am.setAccess(emp, HrTypes.Role.EMPLOYEE, java.util.EnumSet.of(UserAccount.Permission.EXPORT), past, "testing");
        });
        until.put(UserAccount.Permission.MANAGE_ATTENDANCE, HrDates.today().minusDays(1));
        emp.setCustomPermissions(extra, until); // as it would look one day later
        check("Temporary permission ends by itself", !emp.can(UserAccount.Permission.MANAGE_ATTENDANCE)
                && emp.can(UserAccount.Permission.VIEW_ATTENDANCE));
        am.restoreDefaults(emp, "Back to normal");
        check("Role defaults restored", emp.getEffectivePermissions().isEmpty() && !emp.hasCustomPermissions());
        check("Permission history is kept", am.getHistory(emp).get(0).getAction().equals(AccountManager.PERMISSIONS));
        UserAccount helper = s.findUser("hr.officer");
        java.util.Set<UserAccount.Permission> plus = helper.getEffectivePermissions();
        plus.add(UserAccount.Permission.MANAGE_USERS);
        am.setAccess(helper, helper.getRole(), plus, none, "Helps with accounts");
        s.setCurrentUser(helper);
        refused("Helper cannot give a permission they do not have", () -> am.setAccess(emp, HrTypes.Role.EMPLOYEE,
                java.util.EnumSet.of(UserAccount.Permission.VIEW_SALARY), none, "testing"));
        refused("Helper cannot change an administrator", () -> am.resetPassword(admin, "Hacked1234"));
        refused("Helper cannot create an administrator", () -> am.create("new.admin", "New", HrTypes.Role.ADMIN, 0,
                "Password99"));
        s.setCurrentUser(admin);
        am.restoreDefaults(helper, "Back to normal");
        check("Removed permission stops at once", !helper.can(UserAccount.Permission.MANAGE_USERS));

        System.out.println("\n[Employee accounts]");
        int users = s.getUsers().size();
        List<AccountManager.Plan> plans = am.planAccounts();
        int missing = am.getStats().getWithoutAccount();
        check("One planned account for each employee without one", plans.size() == missing && missing > 0);
        java.util.Set<String> names = new java.util.HashSet<>();
        boolean heads = true;
        for (AccountManager.Plan p : plans) {
            names.add(p.username);
            Department d = s.getDepartmentOf(p.employee);
            heads &= (d != null && d.isHead(p.employee)) == (p.role == HrTypes.Role.DEPARTMENT_MANAGER);
        }
        check("Usernames are unique", names.size() == plans.size());
        check("Only heads of department become managers", heads);
        List<AccountManager.Plan> few = plans.subList(0, 3);
        List<UserAccount> made = AccountManager.prepareAccounts(few, "Initial_123", n -> { });
        check("Accounts added", am.addPrepared(made) == 3 && s.getUsers().size() == users + 3);
        check("Running again adds nothing twice", am.addPrepared(made) == 0 && s.getUsers().size() == users + 3);
        check("New users must change the password", made.get(0).isMustChangePassword());
        check("Existing password unchanged", emp.matches("Employee11") && admin.matches("Adm1nPass99"));
        check("Two people with the same password have different hashes", !java.util.Arrays.equals(hash(made.get(0)),
                hash(made.get(1))));
        refused("Second account for the same employee", () -> am.create("second.one", "x", HrTypes.Role.EMPLOYEE,
                linked.getEmployeeId(), "Password99"));

        System.out.println("\n[View as User]");
        s.setCurrentUser(emp);
        refused("Only an administrator can preview", () -> s.previewCopy(manager));
        s.setCurrentUser(admin);
        HrSystem copy = s.previewCopy(emp);
        int log = s.getAuditLog().size();
        PreviewMode.begin();
        try {
            check("Preview uses the rights of the user", copy.getCurrentUser().getUsername().equals("emp.one")
                    && !copy.can(UserAccount.Permission.VIEW_EMPLOYEES));
            refused("Preview cannot change data", () -> new LeaveManager(copy).submit(linked.getEmployeeId(),
                    HrTypes.LeaveType.ANNUAL, HrDates.today().plusDays(40), HrDates.today().plusDays(41), "", ""));
            refused("Preview cannot make a backup", () -> BackupManager.create(BackupManager.Kind.MANUAL, "x", "x"));
            check("Preview cannot save", !new DataManager(new File("none.txt"), new File("preview.ser")).saveSystem(copy));
            check("Preview does not show the user's confidential complaint", new ComplaintManager(copy).getVisible()
                    .stream().allMatch(c -> c.getStatus() != Complaint.Status.DRAFT));
        } finally {
            PreviewMode.end();
        }
        check("Real audit log untouched by the preview", s.getAuditLog().size() == log);
        check("Administrator stays signed in", s.getCurrentUser() == admin);

        System.out.println("\n[Keyboard shortcuts]");
        shortcuts(s);

        adminControls(s, admin, emp);
        System.out.println("\n[Personal settings, profiles and engagement]");
        version6(s, admin, s.findUser("hr.manager"), s.findUser("emp.one"), new DataManager(
                new File("startup.txt"), File.createTempFile("version6", ".ser")));
        easyClicksAndPictures(new DataManager(new File("startup.txt"),
                File.createTempFile("pictures", ".ser")).cleanStart());

        System.out.println("\n[Monthly pay]");
        monthlyPay(s);

        System.out.println("\n[Legal records]");
        legalRecords(s, admin, emp);

        System.out.println("\n[Arabic and highlighting]");
        arabicAndHighlighting();

        System.out.println("\n[Themes]");
        java.util.Map<RoleTheme, Integer> count = new java.util.EnumMap<>(RoleTheme.class);
        for (HrTypes.Role r : HrTypes.Role.values()) {
            count.merge(RoleTheme.of(r), 1, Integer::sum);
        }
        check("Three themes with three roles each", count.size() == 3 && new java.util.HashSet<>(count.values()).size() == 1);
        boolean readable = true;
        for (RoleTheme t : RoleTheme.values()) {
            readable &= contrast(t.getSidebarText(), t.getSidebar()) >= 4.5
                    && contrast(java.awt.Color.WHITE, t.getSelected()) >= 4.5
                    && contrast(t.getHeading(), t.getSidebar()) >= 4.5;
        }
        check("Sidebar text contrast is at least 4.5 to 1", readable);
        s.setCurrentUser(null);
    }

    /** Presses a key on a component without showing a window. */
    private static void press(javax.swing.JComponent c, javax.swing.KeyStroke k) {
        javax.swing.SwingUtilities.processKeyBindings(new java.awt.event.KeyEvent(c, java.awt.event.KeyEvent.KEY_PRESSED,
                0, k.getModifiers(), k.getKeyCode(), java.awt.event.KeyEvent.CHAR_UNDEFINED));
    }

    private static void shortcuts(HrSystem s) {
        int[] calls = new int[3]; // copy, paste, cut - the real clipboard is not touched
        javax.swing.JTextField field = new javax.swing.JTextField("Hello world") {
            private static final long serialVersionUID = 1L;

            @Override
            public void copy() {
                calls[0]++;
            }

            @Override
            public void paste() {
                calls[1]++;
            }

            @Override
            public void cut() {
                calls[2]++;
            }
        };
        ClipboardSupport.install(field);
        press(field, KeyboardShortcuts.key(java.awt.event.KeyEvent.VK_C));
        press(field, KeyboardShortcuts.key(java.awt.event.KeyEvent.VK_V));
        press(field, KeyboardShortcuts.key(java.awt.event.KeyEvent.VK_X));
        check("Copy, paste and cut keys", calls[0] == 1 && calls[1] == 1 && calls[2] == 1);
        press(field, KeyboardShortcuts.key(java.awt.event.KeyEvent.VK_A));
        check("Select all key", "Hello world".equals(field.getSelectedText()));
        field.replaceSelection("New");
        press(field, KeyboardShortcuts.key(java.awt.event.KeyEvent.VK_Z));
        press(field, KeyboardShortcuts.key(java.awt.event.KeyEvent.VK_Z));
        check("Undo key", "Hello world".equals(field.getText()));

        check("HTML label becomes plain text", ClipboardSupport.plainText(
                "<html><div>A &amp; B</div><div>x &lt; y</div></html>", " - ").equals("A & B - x < y"));
        DataTable<String> data = new DataTable<>(40, "Search...");
        data.column("Name", 100, (t, r, v) -> StyledTable.textCell(t, r, null, v, "ID 1", UITheme.TEXT), null, null);
        data.column("State", 100, (t, r, v) -> StyledTable.badgeCell(t, r,
                new StyledTable.Badge("Active", UITheme.SURFACE, UITheme.TEXT)), null, null);
        data.setRows(java.util.Arrays.asList("Ali", "Sara"));
        StyledTable table = data.getTable();
        table.setRowSelectionInterval(0, 0);
        check("One row is copied as shown", table.selectionText().equals("Ali - ID 1\tActive"));
        press(table, KeyboardShortcuts.key(java.awt.event.KeyEvent.VK_A));
        check("All rows are copied with titles", table.selectionText()
                .equals("Name\tState\nAli - ID 1\tActive\nSara - ID 1\tActive"));
        String[] opened = new String[1];
        data.onClick(v -> opened[0] = v);
        table.setRowSelectionInterval(1, 1);
        press(table, javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_ENTER, 0));
        check("Enter opens the selected row", "Sara".equals(opened[0]));

        UserAccount before = s.getCurrentUser();
        s.setCurrentUser(new UserAccount("no.export", "No Export", HrTypes.Role.EMPLOYEE, "Emp1oyeePass",
                s.getEmployees().get(0).getEmployeeId()));
        check("One row may be copied without the export permission", StyledTable.copyRefusal(s, 1) == null);
        check("Several rows need the export permission", StyledTable.copyRefusal(s, 2) != null
                && StyledTable.copyRefusal(null, 2) != null);
        s.setCurrentUser(before);
        check("Administrator may copy several rows", StyledTable.copyRefusal(s, 2) == null);
    }

    /** Checks of the controls on the System Administrator. */
    private static void adminControls(HrSystem s, UserAccount admin, UserAccount emp) throws Exception {
        System.out.println("\n[Administrator controls]");
        File dir = new File(System.getProperty("user.dir"));
        DataManager dm = new DataManager(new File(dir, "none.txt"), new File(dir, "hrsystem.ser"));
        AccountManager am = new AccountManager(s);
        UserAccount hr = s.findUser("hr.manager");
        PayrollManager pm = new PayrollManager(s);
        java.time.YearMonth month = java.time.YearMonth.from(HrDates.today());
        s.setCurrentUser(admin);
        PayrollRun run = pm.run(month);
        refused("Administrator cannot approve a payroll they prepared", () -> pm.approve(run));
        String name = admin.getDisplayName();
        am.updateDetails(admin, "Another Name", admin.getEmployeeId());
        refused("Changing the display name does not help", () -> pm.approve(run));
        am.updateDetails(admin, name, admin.getEmployeeId());
        s.setCurrentUser(hr);
        pm.setBonus(run, run.getPayslips().get(0).getEmployeeId(), 10, "Test");
        refused("A person who changed a bonus cannot approve", () -> pm.approve(run));
        PayrollRun again = pm.run(month);
        s.setCurrentUser(admin);
        refused("Recalculating by someone else keeps the first preparer", () -> pm.approve(again));
        UserAccount pay = am.create("pay.two", "Pay Two", HrTypes.Role.PAYROLL_OFFICER, 0, "Password99");
        s.setCurrentUser(pay);
        pm.approve(again);
        check("A third person approves", again.getStatus() == HrTypes.PayrollStatus.APPROVED);

        s.setCurrentUser(emp);
        File any = new File(dir, "any.zip");
        refused("Employee cannot create a backup", () -> BackupManager.createFor(s, "x"));
        refused("Employee cannot restore a backup", () -> BackupManager.restoreFor(s, any, dm));
        refused("Employee cannot export a backup", () -> BackupManager.exportFor(s, any, any));
        refused("Employee cannot use Clean Start", () -> dm.cleanStartFor(s));
        s.setCurrentUser(hr);
        refused("HR Manager cannot use Clean Start", () -> dm.cleanStartFor(s));

        s.setCurrentUser(admin);
        dm.saveSystem(s);
        File backup = BackupManager.createFor(s, "Before the test");
        s.audit("TRACE", "X", "Done after the backup");
        BackupManager.restoreFor(s, backup, dm);
        HrSystem restored = dm.loadSystem();
        check("Audit entries survive a restore", has(restored, "TRACE") == 1 && has(restored, "RESTORE") >= 2);
        java.util.Set<String> seen = new java.util.HashSet<>();
        int doubled = 0;
        for (AuditEntry a : restored.getAuditLog()) {
            doubled += seen.add(a.getTime() + a.getUser() + a.getAction() + a.getRecord() + a.getDetails()) ? 0 : 1;
        }
        check("No audit entry is doubled", doubled == 0);
        HrSystem fresh = dm.cleanStartFor(s);
        check("Audit entries survive Clean Start", has(fresh, "TRACE") == 1);
        dm.saveSystem(s);

        java.util.List<UserAccount> some = java.util.Arrays.asList(emp, pay, admin);
        refused("Bulk change needs a reason", () -> am.setStatusOf(some, UserAccount.Status.SUSPENDED, ""));
        List<String> skipped = am.setStatusOf(some, UserAccount.Status.SUSPENDED, "Testing a bulk change");
        check("Bulk change skips the own account", skipped.size() == 1 && skipped.get(0).startsWith("admin.test")
                && emp.getStatus() == UserAccount.Status.SUSPENDED && admin.getStatus() == UserAccount.Status.ACTIVE);
        check("Bulk activation", am.setStatusOf(java.util.Arrays.asList(emp, pay), UserAccount.Status.ACTIVE, "").isEmpty()
                && emp.getStatus() == UserAccount.Status.ACTIVE);
    }

    /** Version 6: preferences, profiles, news, requests and the new rules. */
    private static void version6(HrSystem s, UserAccount admin, UserAccount hr, UserAccount emp, DataManager dm)
            throws Exception {
        // themes: text must stay readable in every combination
        double worst = 99;
        for (UserPreferences.Mode mode : UserPreferences.Mode.values()) {
            for (UserPreferences.Preset preset : UserPreferences.Preset.values()) {
                UserPreferences p = new UserPreferences();
                p.setMode(mode);
                p.setSidebar(preset.getSidebar());
                p.setAccent(preset.getAccent());
                UITheme.apply(RoleTheme.CHARCOAL, p);
                worst = Math.min(worst, contrast(UITheme.TEXT, UITheme.SURFACE));
                worst = Math.min(worst, contrast(UITheme.TEXT, UITheme.PAGE));
                worst = Math.min(worst, contrast(UITheme.SIDEBAR_TEXT, UITheme.SIDEBAR));
                worst = Math.min(worst, contrast(UITheme.ON_SELECTED, UITheme.SIDEBAR_ACTIVE));
                worst = Math.min(worst, contrast(UITheme.ON_PRIMARY, UITheme.PRIMARY));
                worst = Math.min(worst, contrast(UITheme.TEXT_MUTED, UITheme.SURFACE));
            }
        }
        check("Text contrast is at least 4.5 in all themes (worst " + Math.round(worst * 100) / 100.0 + ")", worst >= 4.5);
        for (java.awt.Color odd : new java.awt.Color[] {java.awt.Color.WHITE, java.awt.Color.YELLOW, java.awt.Color.GRAY}) {
            UserPreferences p = new UserPreferences();
            p.setSidebar(odd);
            p.setSelected(odd);
            p.setAccent(odd);
            UITheme.apply(RoleTheme.CHARCOAL, p);
            check("Own colour stays readable: " + ColorMath.hex(odd), contrast(UITheme.SIDEBAR_TEXT, UITheme.SIDEBAR) >= 4.5
                    && contrast(UITheme.ON_SELECTED, UITheme.SIDEBAR_ACTIVE) >= 4.5
                    && contrast(UITheme.ON_PRIMARY, UITheme.PRIMARY) >= 4.5);
        }
        UITheme.apply(RoleTheme.CHARCOAL);
        check("HEX and RGB colours", ColorMath.parse("#102030").equals(ColorMath.parse("16, 32, 48")));
        refused("Wrong colour text", () -> ColorMath.parse("blueish"));

        // photos
        for (String g : new String[] {Wallpapers.LOGIN, "governance", "hr", "operations"}) {
            boolean twice = false;
            int last = 0;
            for (int i = 0; i < 200; i++) {
                int n = Wallpapers.next(g);
                twice |= n == last;
                last = n;
            }
            check("Photos of " + g + ": " + Wallpapers.count(g) + ", never the same twice", Wallpapers.count(g) >= 7 && !twice);
        }

        // profile
        s.setCurrentUser(emp);
        WorkspaceManager w = new WorkspaceManager(s);
        w.editProfile().setTexts("I like <b>design</b>.", "CAD, Excel, CAD", "Reading", "Safety award 2025");
        check("Skills are cleaned", emp.getProfile().getSkills().size() == 2);
        refused("Biography is limited", () -> w.editProfile().setTexts(new String(new char[401]).replace('\0', 'x'), "", "", ""));
        java.util.Map<UserProfile.Link, String> links = new java.util.EnumMap<>(UserProfile.Link.class);
        links.put(UserProfile.Link.GITHUB, "https://github.com.evil.example/x");
        refused("Link of another site", () -> w.editProfile().setLinks(links));
        links.put(UserProfile.Link.GITHUB, "javascript:alert(1)");
        refused("Link that is not a web address", () -> w.editProfile().setLinks(links));
        links.put(UserProfile.Link.GITHUB, "https://github.com/example");
        w.editProfile().setLinks(links);
        w.editProfile().setVisibility(UserProfile.Part.SKILLS, UserProfile.Visibility.ONLY_ME);
        s.setCurrentUser(hr);
        check("Private part is hidden, also from HR", !new WorkspaceManager(s).maySee(emp, UserProfile.Part.SKILLS)
                && new WorkspaceManager(s).maySee(emp, UserProfile.Part.BIOGRAPHY));
        File fake = File.createTempFile("picture", ".png");
        java.nio.file.Files.write(fake.toPath(), "not a picture".getBytes("UTF-8"));
        refused("File that is not a picture", () -> PictureDialog.check(fake));
        java.awt.image.BufferedImage small = new java.awt.image.BufferedImage(40, 40, 1);
        javax.imageio.ImageIO.write(small, "png", fake);
        refused("Picture that is too small", () -> PictureDialog.check(fake));
        javax.imageio.ImageIO.write(new java.awt.image.BufferedImage(400, 300, 1), "png", fake);
        check("Good picture is accepted", PictureDialog.check(fake).getWidth() == 400);

        // news, recognition, feedback
        s.setCurrentUser(emp);
        refused("Employee cannot publish news", () -> w.publish(Workspace.NewsType.NEWS, Workspace.Priority.NORMAL, "Title here",
                "Text of the news", 0, null, null));
        refused("Employee cannot give an award", () -> w.recognise(hr.getEmployeeId(), Workspace.Award.MONTH, "Great work done"));
        refused("Nobody thanks themself", () -> w.recognise(emp.getEmployeeId(), Workspace.Award.THANKS, "Thank you to me"));
        Workspace.Feedback f = w.sendFeedback("Workplace suggestion", "More plants", "Plants make the office nicer.", true);
        s.setCurrentUser(hr);
        check("Name is hidden in feedback", !w.senderOf(f).contains(emp.getDisplayName()));
        w.answerFeedback(f, Workspace.State.PLANNED, "We will buy some plants.");
        Workspace.Announcement a = w.publish(Workspace.NewsType.EVENT, Workspace.Priority.IMPORTANT, "Staff lunch",
                "Lunch for all staff.", 0, HrDates.today().plusDays(3), null);
        s.setCurrentUser(emp);
        check("Employee sees the news", w.getAnnouncements().contains(a) && !w.isRead(a));
        int unread = new Notifications(s).getUnread();
        for (Notifications.Item i : new Notifications(s).getItems()) {
            if (i.key.equals("N|" + a.id)) {
                new Notifications(s).setRead(i, true);
            }
        }
        check("Read news is counted", new Notifications(s).getUnread() == unread - 1 && w.isRead(a));
        boolean event = false;
        for (CalendarEvents.Entry e : new CalendarEvents(s).between(HrDates.today(), HrDates.today().plusDays(7))) {
            event |= e.title.contains("Staff lunch");
            check("Employee does not see leave of others", !e.category.equals("Leave") || e.title.equals("My leave"));
        }
        check("Event is in the calendar", event);

        // contact change needs HR
        Employee e = s.findEmployee(emp.getEmployeeId());
        String before = e.getProfile().getPhone();
        Workspace.ContactRequest r = w.requestContactChange("+973 3900 1122", e.getProfile().getEmail(),
                e.getProfile().getBankName(), e.getProfile().getIban());
        check("Nothing changes before HR approves", e.getProfile().getPhone().equals(before));
        refused("Employee cannot approve the own request", () -> w.decideContactRequest(r, true, ""));
        refused("Wrong IBAN is refused", () -> w.requestContactChange("", "", "", "BH00TEST"));
        s.setCurrentUser(hr);
        w.decideContactRequest(r, true, "");
        check("Approved contact change", !e.getProfile().getPhone().equals(before));

        // policies and security settings
        s.setCurrentUser(emp);
        w.acceptPolicies();
        check("Policies accepted", w.hasAcceptedPolicies(emp));
        refused("Employee cannot publish policies", () -> w.publishPolicies("A change of the rules"));
        refused("Employee cannot add audit findings", () -> w.addFinding("Payroll", "High", "Something is wrong here"));
        refused("Too weak security settings", () -> s.getCompany().setSecurity(4, 100, 1));
        check("Password strength", AccountDialogs.strength("abc") == 0 && AccountDialogs.strength("Blue-River-2041") == 4);

        // records used by the employee record form
        s.setCurrentUser(hr);
        EmployeeRecordsManager rec = new EmployeeRecordsManager(s);
        rec.saveContract(e.getEmployeeId(), HrTypes.ContractType.FIXED_TERM, HrDates.today().minusMonths(6),
                HrDates.today().plusMonths(6), 3, 30, "Designer");
        rec.renewContract(e.getEmployeeId(), HrDates.today().plusMonths(18));
        check("Contract is renewed", e.getProfile().getContract().getEndDate().equals(HrDates.today().plusMonths(18)));
        s.setCurrentUser(emp);
        refused("Employee cannot change own record", () -> rec.addTraining(e.getEmployeeId(), "Course", "X", HrDates.today(), null));

        // more time for an investigation
        s.setCurrentUser(emp);
        ComplaintManager cm = new ComplaintManager(s);
        Complaint c = cm.createDraft(emp.getEmployeeId());
        cm.saveDraft(c, Complaint.Category.BULLYING, "Version 6 case", Complaint.Party.values()[0],
                s.getEmployees().get(60).getEmployeeId(), "", HrDates.today().minusDays(2), "10:00", "Office",
                "Sample text for the test of the deadline request.", "", "", "Apology", Complaint.Confidentiality.STANDARD);
        cm.submit(c, e.getFullName(), true);
        UserAccount inv = s.findUser("inv.one");
        s.setCurrentUser(hr);
        cm.assess(c, Complaint.Status.UNDER_REVIEW, Complaint.Priority.HIGH, "Investigation needed");
        cm.assignInvestigator(c, inv, HrDates.today().plusDays(5), true);
        java.time.LocalDate due = c.getInvestigationDue();
        s.setCurrentUser(emp);
        refused("Complainant cannot ask for more time", () -> cm.requestMoreTime(c, due.plusDays(5), "A long enough reason"));
        s.setCurrentUser(inv);
        cm.startInvestigation(c);
        refused("More time needs a later date", () -> cm.requestMoreTime(c, due, "A long enough reason"));
        refused("More time needs a reason", () -> cm.requestMoreTime(c, due.plusDays(5), "short"));
        cm.requestMoreTime(c, due.plusDays(5), "A witness is on leave this week");
        refused("Investigator cannot approve the own request", () -> cm.decideMoreTime(c, true, ""));
        check("Deadline is unchanged before the decision", c.getInvestigationDue().equals(due));
        s.setCurrentUser(hr);
        cm.decideMoreTime(c, true, "Agreed");
        check("Deadline moves after approval", c.getInvestigationDue().equals(due.plusDays(5)) && c.getRequestedDue() == null);

        // rule review dates, access review, payroll comparison, salary advance
        LegalRule rule = s.getPolicy().getRules().iterator().next();
        refused("Employee cannot open the access review", () -> {
            s.setCurrentUser(emp);
            new AccountManager(s).getAccessReview();
        });
        refused("Employee cannot set a rule review", () -> w.setRuleReview(rule, HrDates.today().plusDays(1)));
        refused("Employee cannot give a salary advance", () -> rec.addAdvance(e.getEmployeeId(), HrDates.today(), 100, 50,
                false, true));
        s.setCurrentUser(admin);
        w.setRuleReview(rule, HrDates.today().plusDays(1));
        check("Rule review is not due yet", !w.getDueReviews().contains(rule.getKey())
                && w.getRuleReview(rule).equals(HrDates.today().plusDays(1)));
        check("Access review lists the administrator", new AccountManager(s).getAccessReview().contains("admin.test"));
        java.time.YearMonth month = java.time.YearMonth.of(2031, 5);
        PayrollManager pm = new PayrollManager(s);
        check("Payroll comparison of equal months", PayrollRunPanel.changes(pm, s, month).isEmpty());
        rec.updateEmployment(e.getEmployeeId(), "Designer", e.getProfile().getHireDate(), 10, 0, 0, 0, "Test of allowances");
        check("Payroll comparison reads both months", PayrollRunPanel.changes(pm, s, month).isEmpty());

        // everything is still there after a restart
        emp.getPreferences().setMode(UserPreferences.Mode.DARK);
        emp.getPreferences().setTextPercent(110);
        emp.getPreferences().setWidgets(java.util.Arrays.asList("work", "banner"), new java.util.HashSet<>(
                java.util.Arrays.asList("news")));
        s.setCurrentUser(admin);
        dm.saveSystem(s);
        HrSystem again = dm.loadSystem();
        UserAccount same = again.findUser(emp.getUsername());
        check("Settings and profile survive a restart", same.getPreferences().getMode() == UserPreferences.Mode.DARK
                && same.getPreferences().getTextPercent() == 110 && same.getPreferences().getHiddenWidgets().contains("news")
                && same.getProfile().getSkills().size() == 2 && again.workspace().announcements.size()
                == s.workspace().announcements.size());
        check("Settings belong to one user", again.findUser(hr.getUsername()).getPreferences().getMode()
                == UserPreferences.Mode.LIGHT);
    }

    /** Version 6.1: reliable clicks, and the sample pictures and texts. */
    private static void easyClicksAndPictures(HrSystem s) throws Exception {
        int[] clicks = {0};
        javax.swing.JPanel card = new javax.swing.JPanel();
        card.setSize(200, 80);
        EasyClick.on(card, e -> clicks[0]++);
        click(card, 0, 1);
        check("A normal click works", clicks[0] == 1);
        Thread.sleep(EasyClick.DOUBLE + 30);
        click(card, 8, 1);
        check("A click with a moving hand works", clicks[0] == 2);
        Thread.sleep(EasyClick.DOUBLE + 30);
        click(card, 60, 1);
        check("Dragging is not a click", clicks[0] == 2);
        click(card, 0, 1);
        click(card, 0, 2);
        check("A double click does not open twice", clicks[0] == 3);
        Thread.sleep(EasyClick.DOUBLE + 30);
        click(card, 0, 2);
        check("A quick new click is not lost", clicks[0] == 4);

        FlatTabs tabs = new FlatTabs();
        javax.swing.JPanel tall = new javax.swing.JPanel();
        tall.setPreferredSize(new java.awt.Dimension(300, 600));
        javax.swing.JPanel low = new javax.swing.JPanel();
        low.setPreferredSize(new java.awt.Dimension(300, 60));
        tabs.addTab("Tall", tall);
        tabs.addTab("Low", low);
        tabs.setSize(tabs.getPreferredSize());
        tabs.doLayout();
        int high = tabs.getPreferredSize().height;
        tabs.setSelectedIndex(1);
        check("A short tab has no hollow area", high > 600 && tabs.getPreferredSize().height < 160);

        // a list inside a page: first the list moves, then the page
        javax.swing.JPanel page = new javax.swing.JPanel(new java.awt.BorderLayout());
        javax.swing.JPanel rows = new javax.swing.JPanel();
        rows.setPreferredSize(new java.awt.Dimension(200, 260));
        javax.swing.JScrollPane inner = new javax.swing.JScrollPane(rows);
        inner.setPreferredSize(new java.awt.Dimension(200, 200));
        UITheme.styleScrollPane(inner, java.awt.Color.WHITE);
        page.add(inner, java.awt.BorderLayout.NORTH);
        page.add(javax.swing.Box.createVerticalStrut(800), java.awt.BorderLayout.CENTER);
        javax.swing.JScrollPane outer = new javax.swing.JScrollPane(page);
        UITheme.styleScrollPane(outer, java.awt.Color.WHITE);
        outer.setSize(260, 300);
        layout(outer);
        wheel(inner, 0.3);
        check("Small trackpad movements scroll", inner.getVerticalScrollBar().getValue() == 5);
        for (int i = 0; i < 12; i++) {
            wheel(inner, 1);
        }
        check("At the end of a list the page goes on", outer.getVerticalScrollBar().getValue() > 50);

        check("Nothing is added while most employees have no account", SampleProfiles.fill(s) == 0);
        UserAccount admin = s.findUser("admin");
        for (UserAccount u : s.getUsers()) {
            if (u.getRole() == HrTypes.Role.ADMIN) {
                admin = u;
            }
        }
        s.setCurrentUser(admin);
        AccountManager am = new AccountManager(s);
        am.addPrepared(AccountManager.prepareAccounts(am.planAccounts(), "Test-" + System.nanoTime() + "aZ", n -> { }));
        UserAccount own = null;
        for (UserAccount u : s.getUsers()) {
            if (u.getRole() == HrTypes.Role.ADMIN) {
                admin = admin == null ? u : admin;
            } else if (u.getEmployeeId() > 0 && own == null) {
                own = u;
            }
            u.getProfile().setAvatarStyle(0);
            u.getProfile().setTexts("", "", "", "");
        }
        own.getProfile().setAvatarStyle(3);
        own.getProfile().setTexts("My own words", "", "", "");
        s.workspace().sampleProfiles = false;
        SampleProfiles.fill(s);
        int linked = 0;
        int pictures = 0;
        boolean texts = true;
        boolean loads = true;
        for (UserAccount u : s.getUsers()) {
            int style = u.getProfile().getAvatarStyle();
            if (u.getEmployeeId() > 0) {
                linked++;
                pictures += SampleProfiles.hasPicture(u) ? 1 : 0;
            }
            if (u.getRole() != HrTypes.Role.ADMIN && !u.getDisplayName().equalsIgnoreCase(admin.getDisplayName())) {
                texts &= !u.getProfile().getBiography().isEmpty()
                        && u.getProfile().getBiography().length() <= UserProfile.MAX_BIO;
            }
            loads &= style <= AvatarPainter.PHOTO || AvatarPainter.ready(style, false) != null;
        }
        check("79% of the employees have a picture (" + pictures + " of " + linked + ")",
                pictures == Math.round(linked * 79 / 100f));
        check("Every sample user has a biography", texts);
        check("Every assigned picture can be shown", loads);
        check("The administrator is not touched", admin.getProfile().getAvatarStyle() == 0
                && admin.getProfile().getBiography().isEmpty());
        check("An own picture and text are kept", own.getProfile().getAvatarStyle() == 3
                && own.getProfile().getBiography().equals("My own words"));
        own.getProfile().setAvatarStyle(0);
        check("The samples are added only once", SampleProfiles.fill(s) == 0 && own.getProfile().getAvatarStyle() == 0);
        boolean all = true;
        for (int i = 1; i <= AvatarPainter.PHOTOS; i++) {
            all &= AvatarPainter.ready(AvatarPainter.PHOTO + i, true) != null;
        }
        check("All " + AvatarPainter.PHOTOS + " photos are in the program", all);
        UserPreferences p = new UserPreferences();
        p.toggleGroup("PEOPLE");
        boolean hidden = p.isFolded("PEOPLE");
        p.toggleGroup("PEOPLE");
        check("A menu group can be hidden and shown", hidden && !p.isFolded("PEOPLE"));
    }

    private static void layout(java.awt.Container c) {
        c.doLayout();
        for (java.awt.Component k : c.getComponents()) {
            if (k instanceof java.awt.Container) {
                layout((java.awt.Container) k);
            }
        }
    }

    private static void wheel(java.awt.Component c, double steps) {
        c.dispatchEvent(new java.awt.event.MouseWheelEvent(c, java.awt.event.MouseEvent.MOUSE_WHEEL,
                System.currentTimeMillis(), 0, 20, 20, 0, 0, 0, false, 0, 1, (int) steps, steps));
    }

    private static void click(java.awt.Component c, int move, int count) {
        long t = System.currentTimeMillis();
        int down = java.awt.event.InputEvent.BUTTON1_DOWN_MASK;
        c.dispatchEvent(new java.awt.event.MouseEvent(c, 501, t, down, 40, 30, count, false, 1));
        c.dispatchEvent(new java.awt.event.MouseEvent(c, 502, t + 50, 0, 40 + move, 31, count, false, 1));
    }

    private static int has(HrSystem s, String action) {
        int n = 0;
        for (AuditEntry a : s.getAuditLog()) {
            n += a.getAction().equals(action) ? 1 : 0;
        }
        return n;
    }

    private static void legalRecords(HrSystem s, UserAccount admin, UserAccount employee) throws Exception {
        s.setCurrentUser(admin);
        LegalManager lm = new LegalManager(s);
        java.time.LocalDate due = java.time.LocalDate.of(2026, 1, 31);
        check("No late-pay compensation when paid on time", LegalManager.lateRate(due, due) == 0
                && LegalManager.lateCompensation(1000, due, due) == 0);
        check("6% a year for up to six months late", LegalManager.lateRate(due, due.plusMonths(3)) == 6);
        check("1% more for each later month, at most 12%", LegalManager.lateRate(due, due.plusMonths(7)) == 7
                && LegalManager.lateRate(due, due.plusMonths(20)) == 12);
        check("Compensation is wage x rate x days / 365",
                Math.abs(LegalManager.lateCompensation(1000, due, due.plusDays(73)) - 12.0) < 0.001);
        check("Midday minutes are counted in summer", LegalManager.middayMinutes(java.time.LocalDate.of(2026, 7, 1),
                java.time.LocalTime.of(8, 0), java.time.LocalTime.of(14, 0)) == 120);
        check("No midday rule outside 15 June to 31 August", LegalManager.middayMinutes(
                java.time.LocalDate.of(2026, 3, 1), java.time.LocalTime.of(8, 0), java.time.LocalTime.of(17, 0)) == 0
                && LegalManager.middayMinutes(java.time.LocalDate.of(2026, 8, 31), java.time.LocalTime.of(6, 0),
                        java.time.LocalTime.of(11, 0)) == 0);

        Employee e = s.getEmployees().get(0);
        java.time.LocalDateTime known = HrDates.now().minusHours(2);
        LegalRecord.Injury injury = lm.addInjury(e, known, "Workshop", "Fell from a ladder", "First aid", false);
        check("Injury must be reported within 24 hours", injury.getDeadline().equals(known.plusHours(24))
                && injury.getStatus() == LegalRecord.Status.OPEN);
        refused("Injury report cannot be before the accident", () -> lm.reportInjury(injury, "Police station",
                known.minusHours(1), ""));
        for (String office : LegalRecord.Injury.OFFICES) {
            lm.reportInjury(injury, office, known.plusHours(1), "R-1");
        }
        check("Injury is complete after the three offices", injury.getStatus() == LegalRecord.Status.DONE
                && !injury.wasLate() && lm.buildInjuryReport(injury) != null);

        lm.addMedical(e, "Before starting work", HrDates.today(), "Clinic A", "Fit for work", "", null);
        boolean leak = false;
        for (AuditEntry a : s.getAuditLog()) {
            leak |= a.getDetails().contains("Clinic A") || a.getDetails().contains("Fit for work");
        }
        check("Audit log has no medical details", !leak);

        LegalRecord.Breach breach = lm.addBreach(HrDates.now().minusHours(80), "Laptop with staff list lost", 3);
        check("Breach older than 72 hours is overdue", breach.getStatus() == LegalRecord.Status.OVERDUE
                && !lm.getOverdue().isEmpty());

        refused("Non-compete over 12 months is refused", () -> lm.addNonCompete(e, HrDates.today(), 13, "Sales",
                "Bahrain"));
        LegalRecord.NonCompete nc = lm.addNonCompete(e, HrDates.today(), 6, "Sales", "Bahrain");
        check("Non-compete runs 6 months after leaving", nc.getCells()[2].equals("6 months after leaving"));

        LegalRecord.NursingBreak nb = new LegalRecord.NursingBreak(1, 0, "t", java.time.LocalDate.of(2026, 1, 1),
                java.time.LocalTime.of(10, 0), java.time.LocalTime.of(14, 0));
        check("Nursing breaks: 60 minutes to six months, 30 to one year, then none",
                nb.getMinutes(java.time.LocalDate.of(2026, 3, 1)) == 60
                && nb.getMinutes(java.time.LocalDate.of(2026, 9, 1)) == 30
                && nb.getMinutes(java.time.LocalDate.of(2027, 1, 1)) == 0);
        LegalRecord.WorkRules wr = new LegalRecord.WorkRules(2, "t", "Penalty list", java.time.LocalDate.of(2026, 1, 1));
        check("Work rules are in force one month after sending", !wr.isInForce(java.time.LocalDate.of(2026, 1, 20))
                && wr.isInForce(java.time.LocalDate.of(2026, 2, 1)));
        refused("Ministry must be told 30 days before the worker (Art. 110)",
                () -> OffboardingManager.checkClosure(HrDates.today().minusDays(10), HrDates.today()));
        OffboardingManager.checkClosure(HrDates.today().minusDays(30), HrDates.today());
        check("Closure notice 30 days after the Ministry is accepted", true);

        Employee signed = null;
        for (Employee x : s.getEmployees()) {
            if (x.getProfile().getContract() != null && signed == null) {
                signed = x;
            }
        }
        check("Employment contract document is built in Arabic", signed == null || lm.buildContract(signed, true) != null);

        s.setCurrentUser(employee);
        Employee me = s.findEmployee(employee.getEmployeeId());
        Employee other = s.getEmployees().get(1);
        refused("Employee cannot file a privacy request for someone else",
                () -> lm.addPrivacyRequest(other, "See my data", "Please send me my file"));
        LegalRecord.PrivacyRequest pr = lm.addPrivacyRequest(me, "See my data", "Please send me my file");
        check("Employee sees only their own requests", lm.getOwnRequests().size() == 1
                && lm.getRows(LegalTopic.PRIVACY).isEmpty() && !lm.mayOpenAny());
        refused("Employee cannot answer a privacy request", () -> lm.answerPrivacy(pr, "Done"));
        refused("Employee cannot read medical checks", () -> lm.addMedical(me, "Regular check", HrDates.today(), "X",
                "Fit for work", "", null));

        s.setCurrentUser(admin);
        refused("Same person cannot prepare and approve salaries",
                () -> lm.setPayRoles(java.util.Arrays.asList("admin.test"), java.util.Arrays.asList("admin.test")));
        lm.setPayRoles(java.util.Arrays.asList("hr.manager"), java.util.Arrays.asList("admin.test"));
        refused("A user not chosen as maker cannot prepare salaries", () -> LegalManager.checkPayRole(s, false));
        LegalManager.checkPayRole(s, true);
        lm.setPayRoles(java.util.Collections.emptyList(), java.util.Collections.emptyList());
        LegalManager.checkPayRole(s, false);
        check("Chosen checker may approve; without a choice everyone with the permission may", true);

        LegalManager.purge(s.workspace().legal(), e.getEmployeeId());
        boolean left = false;
        for (LegalRecord r : s.workspace().legal().records) {
            left |= r.employeeId == e.getEmployeeId();
        }
        check("Legal records of a deleted employee are removed", !left);
        s.setCurrentUser(null);
    }

    private static void arabicAndHighlighting() {
        Lang.use("ar");
        String employees = Lang.tr("Employees");
        check("Known phrases are shown in Arabic", !employees.equals("Employees") && employees.matches(".*[\\u0600-\\u06FF].*"));
        check("Names stay as they are", Lang.tr("Hussain Alaskari").equals("Hussain Alaskari"));
        String filled = Lang.tr("Choose at most 5 people in total.");
        check("Phrases with changing parts are filled", filled.contains("5") && !filled.contains("Choose"));
        check("HTML tags are kept", Lang.tr("<html><b>Employees</b></html>").equals("<html><b>" + employees + "</b></html>"));
        check("Dates get Arabic months", Lang.tr("13 Dec 2026").equals("13 ديسمبر 2026"));
        Lang.use("en");
        check("English is unchanged", Lang.tr("Employees").equals("Employees") && !Lang.isArabic());
        javax.swing.JLabel label = new javax.swing.JLabel("Hello world");
        label.setSize(300, 24);
        check("Label text can be highlighted letter by letter", TextLabelUI.shownText(label).equals("Hello world")
                && TextLabelUI.letterAt(label, 2, 12) == 0 && TextLabelUI.letterAt(label, 290, 12) == 11);
        TextHighlighter.installGlobally();
        javax.swing.JLabel words = new javax.swing.JLabel("Hello brave new world");
        words.setFont(UITheme.font(java.awt.Font.PLAIN, 14));
        words.setSize(400, 24);
        java.awt.FontMetrics fm = words.getFontMetrics(words.getFont());
        int from = fm.stringWidth("Hello ") + 1;
        int to = fm.stringWidth("Hello brave new") - 1;
        long t = System.currentTimeMillis();
        int down = java.awt.event.InputEvent.BUTTON1_DOWN_MASK;
        words.dispatchEvent(new java.awt.event.MouseEvent(words, java.awt.event.MouseEvent.MOUSE_PRESSED, t, down,
                from, 12, 1, false, 1));
        words.dispatchEvent(new java.awt.event.MouseEvent(words, java.awt.event.MouseEvent.MOUSE_DRAGGED, t + 20,
                down, to, 12, 1, false, 1));
        words.dispatchEvent(new java.awt.event.MouseEvent(words, java.awt.event.MouseEvent.MOUSE_RELEASED, t + 40,
                0, to, 12, 1, false, 1));
        check("Dragging over words highlights them", TextHighlighter.getText().equals("brave new"));
        words.dispatchEvent(new java.awt.event.MouseEvent(words, java.awt.event.MouseEvent.MOUSE_PRESSED, t + 100,
                down, from + 3, 12, 2, false, 1));
        check("A double click highlights one word", TextHighlighter.getText().equals("brave"));
        words.dispatchEvent(new java.awt.event.MouseEvent(words, java.awt.event.MouseEvent.MOUSE_PRESSED, t + 200,
                down, from + 3, 12, 3, false, 1));
        check("A triple click highlights the whole text", TextHighlighter.getText().equals("Hello brave new world"));
    }

    private static void monthlyPay(HrSystem s) {
        check("Monthly pay is a twelfth of the year", PayScale.formatMonthly(44245.75 / 12).equals("BD 3,687.146"));
        PayrollReport monthly = new PayrollReport(s);
        PayrollReport twoWeeks = new PayrollReport(s, PayrollReport.Period.FORTNIGHTLY);
        boolean each = true;
        double month = 0;
        double weeks = 0;
        for (Department d : s.getDepartments()) {
            for (Employee e : d.getEmployees()) {
                each &= Math.abs(monthly.getPay(e) - e.getAnnualPay() / 12) < 0.0006
                        && Math.abs(twoWeeks.getPay(e) - e.getAnnualPay() / 26) < 0.006;
                month += monthly.getPay(e);
                weeks += twoWeeks.getPay(e);
            }
        }
        check("Every employee is paid 1/12 a month, or 1/26 in the Req-11 report", each && month > 0);
        check("Monthly company total adds up", Math.abs(month - monthly.calculateCompanyTotal()) < 0.0006);
        check("Two-week company total adds up", Math.abs(weeks - twoWeeks.calculateCompanyTotal()) < 0.006);
        String text = monthly.buildReport();
        check("The normal report is monthly", text.contains("MONTHLY PAYROLL REPORT") && !text.contains("FORTNIGHTLY")
                && text.contains(PayScale.formatMonthly(monthly.calculateCompanyTotal())));
        check("The Req-11 report is still available", twoWeeks.buildReport().contains("FORTNIGHTLY PAYROLL REPORT"));
    }

    private static byte[] hash(UserAccount u) throws Exception {
        java.lang.reflect.Field f = UserAccount.class.getDeclaredField("hash");
        f.setAccessible(true);
        return (byte[]) f.get(u);
    }

    private static double contrast(java.awt.Color a, java.awt.Color b) {
        double x = luminance(a);
        double y = luminance(b);
        return (Math.max(x, y) + 0.05) / (Math.min(x, y) + 0.05);
    }

    private static double luminance(java.awt.Color c) {
        double[] v = {c.getRed() / 255.0, c.getGreen() / 255.0, c.getBlue() / 255.0};
        for (int i = 0; i < 3; i++) {
            v[i] = v[i] <= 0.03928 ? v[i] / 12.92 : Math.pow((v[i] + 0.055) / 1.055, 2.4);
        }
        return 0.2126 * v[0] + 0.7152 * v[1] + 0.0722 * v[2];
    }
}
