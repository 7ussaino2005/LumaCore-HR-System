# LumaCore HR System

A Java Swing HR management system for LumaCore Engineering, a company in the Kingdom of Bahrain. It was first built in NetBeans for the IT7008 project. It follows Bahrain Labour Law No. 36 of 2012 and covers employees, leave, attendance, payroll, documents and complaints. Version 6 adds personal themes, profiles and easier navigation.

## Features
- **Dashboard:** clickable KPI cards and charts with tooltips, plus a list of items needing attention, upcoming events and recent activity. Covers headcount, Bahraini/GCC/expatriate split, Bahrainisation, staff on leave, approvals, expiring documents and contracts, probation, payroll and attendance.
- **Employees and departments:** the original screens, plus profiles, contracts, documents, salary history, assets, training, reviews, notes and a timeline. Each department has its own colour.
- **Leave:** every statutory leave type with its legal checks (Arts 32, 34, 58, 59, 63, 65, 67), balances, encashment and an approval workflow.
- **Attendance:** lateness, absence, overtime (day and night), rest-day and holiday work, Ramadan hours, warnings at Art 107(4) absence thresholds, and monthly summaries.
- **Payroll:** a monthly run covering allowances, bonuses, overtime and premiums, lawful deductions (with the Art 44 caps) and SIO. It moves through Draft → Approved → Paid, with segregation of duties. Outputs: payslip PDFs, a WPS file and CSV. The original fortnightly report is still available.
- **Discipline:** cases follow the Arts 78–84 lifecycle (allegation, investigation, decision, grievance), with deadline checks and lifting of penalties.
- **Documents and contracts:** expiry alerts at 90/60/30/7 days (configurable), contract renewal, and the Art 98 limit on fixed-term contracts.
- **Offboarding:** legal checks before termination, a clearance checklist, final settlement (leave pay, notice pay, Art 111 compensation, Art 116 EOSB, loans), and a service certificate.
- **HR Policies & Legal Settings:** a rules engine of 79 configurable rules. Each rule records its law, article, source, category and verification status. Values cannot go below statutory minimums, and the compliance matrix exports to CSV.
- **Security:** role-based access, hashed passwords with lockout, salary confidentiality, an audit log, and CSV export with a formula-injection guard.

### New in version 4
- **Complaints & Employee Relations:** employees write a draft, attach evidence, sign with their typed name and submit (reference `CMP/YYYY/NNN`, receipt PDF). Case handlers assess, assign an investigator (conflict-of-interest declaration), record statements, tasks and confidential notes, complete findings, issue a decision and handle appeals. Complaints about HR or management go to the System Administrator, and complaints about the administrator go to the HR Manager. The person complained against never sees the case. Every view is written to the case's access log.
- **Evidence:** PDF, DOCX, TXT, PNG and JPG only, max 10 MB, content checked against the extension, stored read-only with a SHA-256 fingerprint that can be re-verified.
- **Letters & Certificates:** salary, employment and experience certificates, no-objection and salary-transfer letters in English, Arabic or both. The amount is written in words in both languages. Each letter gets a numbered reference and read-only PDF and Word copies with a SHA-256 fingerprint in the letter register. Letters can be revoked, and a returned PDF can be checked against the register. Employees request letters from their account.
- **Document engine:** company letterhead and logo, Arabic right-to-left text, "Page X of Y", DRAFT watermark, confidentiality banner, signature and stamp images. Open, print, copy text or prepare for e-mail.
- **Fleet & Fuel Cards:** cars, motorbikes and fuel cards; assign, hand over, return; odometer and expiry checks; full history; alerts 60 days before expiry and for items not returned.
- **Backup & Recovery:** ZIP backups with a SHA-256 manifest (manual, daily automatic, and a safety backup before any restore or Clean Start). Verify, import and export backups, and restore safely (zip-slip protection).
- **Safer storage:** atomic saves, a class allow-list when loading `hrsystem.ser`, a single-instance lock, and a damaged data file is set aside (never overwritten) with a choice to restore.
- **Accounts:** PBKDF2 passwords, new roles (Department Manager limited to their department, Investigation Officer, Compliance Officer, Auditor), per-user permissions, roles that can be switched off, admin password reset with forced change, change password and sign-in history from the account menu, and sign-out after inactivity.
- **Productivity:** Cmd (macOS) or Ctrl (Windows/Linux) shortcuts everywhere: C/V/X/A/Z in text, C and A in tables, F search, K feature finder, N new record, S save, R refresh, 1-9 pages, W close dialog, and F1 for the full list; right-click Copy on text, labels and tables (copying several rows needs the export permission and is audited); a reason is required for bulk "Mark Unrecorded Present".
- **Company Settings:** letterhead details, Arabic names, authorised signatory, stamp and signature, reference prefixes, session timeout and backup schedule.

### New in version 5
- **Users & Access:** account statistics, profiles, history and four states (active, inactive, suspended, locked); one account for every employee without changing existing passwords.
- **Permissions:** 25 permissions, individual grants and removals, temporary access with a last day, and confirmation for sensitive changes.
- **View as User:** a read-only preview for the administrator, on a copy of the data.
- **Design:** three role themes and a separate dashboard for each of the nine roles. The administrator's dashboard shows the whole company: workforce, nationality, payroll and pay by department, alerts, then accounts and security.
- **Administrator controls:** a second person approves payroll, risky actions need the password again, the audit log survives a restore or Clean Start, and several accounts can be changed at once.
- **Privacy:** pay is hidden without the salary permission, and department users see only their own department.

### New in version 6
- **Login:** split page with a photo, show/hide password, remembered username and clear messages. After the sign-in, each group of roles sees its own photos, never the same one twice in a row.
- **Personal settings:** light, dark, computer setting and high contrast, 12 themes, own colours with readable text, text size, and a dashboard each user can arrange.
- **Profile:** picture, cover, biography, skills, links and privacy for each part. Phone and IBAN changes need HR approval.
- **For everyone:** news and events, recognition, feedback, calendar, people directory and organisation chart, notification page, My Attendance.
- **Role tools:** full employee record with contract renewal, one approvals page, new-employee checklist, salary advance and payroll comparison, stand-in approver, access review, security settings, policy acceptance, rule review dates, audit findings and report, case timeline and requests for more time.
- **Photos:** Wikimedia Commons, see [credits.txt](src/hrsystem/photos/credits.txt).

### New in version 6.1
- **Easy clicking:** a click also counts when the mouse moves a little, double clicks no longer open two things, and menu items, buttons, tabs, calendar days and scroll bars are larger. Menu groups can be closed.
- **Tabs and scrolling:** large flat tabs without empty boxes below them, smooth trackpad scrolling, and a message in empty lists.
- **Sample profiles:** 79% of the sample employees have a picture (free photos and drawn faces), and the users have a short biography. They are added once and never replace a user's own picture or text. The administrator is not changed. Sources: [avatars/credits.txt](src/hrsystem/avatars/credits.txt).

## Run
1. Open the folder in Apache NetBeans. It builds with JDK 26, and the code also compiles on Java 8.
2. Run the project. The main class is `hrsystem.HrSystemApp`.
3. For the first start, use the demo login `Hussain Alaskari` / `3300`. Change the password before you enter private data.

Existing data keeps working. To fill in sample profiles, leave, attendance, payroll and cases, use **Clean Start** (administrator only). Clean Start also creates these demo accounts (their first password is `DEMO_PASSWORD` in `DemoDataSeeder.java`, and it must be changed):

| Username | Role |
|---|---|
| `hr.manager` | HR Manager (everything except users) |
| `hr.officer` | HR Officer (salaries and discipline decisions hidden) |
| `payroll` | Payroll Officer |
| `employee` | Self-service (own leave and payslips) |

## Self-test
The automated checks need only the JDK and never touch the real data:

```bash
javac -encoding UTF-8 -d build/test src/hrsystem/*.java test/hrsystem/SelfTest.java
java -cp build/test hrsystem.SelfTest
```

## Known limitations
- PDF and Word files are written by the program itself (no PDFBox/Apache POI, so it builds offline). In PDFs, Arabic text is placed as high-resolution images, so it is not searchable; the Word copy keeps all text editable.
- "Share" opens the e-mail program and the file's folder. Nothing is sent automatically.
- Complaint periods (7-day appeal, 21-day investigation) are company policy, not statutory periods.

The full report is in [docs/LumaCore_HR_System_Report.docx](docs/LumaCore_HR_System_Report.docx).

## Author
Hussain Alaskari
