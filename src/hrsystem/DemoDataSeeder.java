package hrsystem;

import java.math.BigInteger;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Name: DemoDataSeeder
 * Purpose: Fills employees that have no extended HR details with
 * realistic sample data, so every module and dashboard widget can be
 * demonstrated: personal and contact details, contracts, documents with
 * upcoming expiries, leave requests, attendance, payroll runs, loans,
 * disciplinary and offboarding cases, notes, assets, training, reviews
 * and demo user accounts. The data is generated from a fixed random seed,
 * so it is the same every time. Existing details are never overwritten.
 *
 * @author Hussain Alaskari
 * @version 3.0
 */
public final class DemoDataSeeder {

    /** Password of every demo account (see README). */
    public static final String DEMO_PASSWORD = "LumaCore2026";

    private static final String[] JOBS = {"Officer", "Senior Officer", "Specialist", "Analyst",
        "Coordinator", "Engineer", "Senior Engineer", "Team Leader", "Supervisor", "Manager"};
    private static final String[] EXPAT_COUNTRIES = {"Indian", "Filipino", "Pakistani", "Egyptian",
        "Jordanian", "British", "Sri Lankan", "Nepali", "Indian", "Bangladeshi"};
    private static final String[] GCC_COUNTRIES = {"Saudi", "Kuwaiti", "Omani", "Emirati", "Qatari"};
    private static final String[] BANKS = {"NBOB", "BBKU", "AUBB", "KFHB", "BIBB", "SCBL"};
    private static final String[] BANK_NAMES = {"National Bank of Bahrain", "BBK", "Ahli United Bank",
        "Kuwait Finance House", "Bahrain Islamic Bank", "Standard Chartered"};
    private static final String[] RELATIONS = {"Spouse", "Father", "Mother", "Brother", "Sister"};
    private static final String[] COURSES = {"Fire Safety Awareness", "PDPL Data Protection Basics",
        "First Aid at Work", "Leadership Essentials", "Excel for Professionals",
        "Customer Service Excellence", "Occupational Health and Safety"};

    private DemoDataSeeder() {
    }

    /**
     * Name: seed
     * Purpose: Generates sample HR data for every employee without
     * details, plus module records and demo users.
     *
     * @param system the HR system
     * @return the number of employees that received details
     */
    public static int seed(HrSystem system) {
        Random random = new Random(36_2012L);
        PolicySettings policy = system.getPolicy();
        LocalDate today = HrDates.today();
        int filled = 0;
        List<Employee> fresh = new ArrayList<>();
        for (Employee e : system.getEmployees()) {
            if (!e.hasProfileDetails()) {
                fillProfile(e, random, policy, today);
                fresh.add(e);
                filled++;
            }
        }
        if (fresh.isEmpty()) {
            return 0;
        }
        seedLeave(system, fresh, random, today);
        seedAttendance(system, fresh, random, today);
        seedCases(system, fresh, random, today);
        seedPayroll(system, today);
        seedUsers(system, fresh);
        system.audit("CREATE", "DEMO DATA", "Sample HR details generated for " + filled + " employees");
        return filled;
    }

    /**
     * Name: assignMissingNationalities
     * Purpose: Gives sample employees that have no nationality yet a
     * realistic one (about 55% Bahraini, 8% GCC, the rest expatriate)
     * and, if missing, a date of birth, so the nationality chart and the
     * Bahrainisation rate work with older data. Results are repeatable
     * because the random numbers are seeded from the employee ID.
     * Existing values are never changed.
     *
     * @param system the HR system
     * @return number of employees updated
     */
    public static int assignMissingNationalities(HrSystem system) {
        int count = 0;
        LocalDate today = HrDates.today();
        for (Employee e : system.getEmployees()) {
            EmployeeProfile p = e.getProfile();
            if (p.getNationality() != null) {
                continue;
            }
            Random r = new Random(36_2012L * 31 + e.getEmployeeId());
            int roll = r.nextInt(100);
            HrTypes.Nationality nat = roll < 55 ? HrTypes.Nationality.BAHRAINI
                    : roll < 63 ? HrTypes.Nationality.GCC : HrTypes.Nationality.EXPATRIATE;
            String country = nat == HrTypes.Nationality.BAHRAINI ? Nationalities.BAHRAINI
                    : nat == HrTypes.Nationality.GCC ? GCC_COUNTRIES[r.nextInt(GCC_COUNTRIES.length)]
                    : EXPAT_COUNTRIES[r.nextInt(EXPAT_COUNTRIES.length)];
            LocalDate dob = p.getDateOfBirth() != null ? p.getDateOfBirth()
                    : today.minusYears(23 + r.nextInt(36)).minusDays(r.nextInt(365));
            p.setPersonal(p.getCpr(), dob, nat, country, p.getMuslimProvisions());
            count++;
        }
        if (count > 0) {
            system.audit("UPDATE", "SAMPLE DATA", "Nationality added for " + count + " sample employees");
        }
        return count;
    }

    /**
     * Name: assignMissingJoinDates
     * Purpose: Gives sample employees that have no join date a realistic
     * one (most joined 1-15 years ago, about 6% in the last 6 months), so
     * headcount, leave accrual and the payroll trend change from month to
     * month. Repeatable (seeded from the employee ID); existing dates are
     * never changed.
     *
     * @param system the HR system
     * @return number of employees updated
     */
    public static int assignMissingJoinDates(HrSystem system) {
        int count = 0;
        LocalDate today = HrDates.today();
        for (Employee e : system.getEmployees()) {
            EmployeeProfile p = e.getProfile();
            if (p.getHireDate() != null) {
                continue;
            }
            Random r = new Random(36_2012L * 17 + e.getEmployeeId());
            LocalDate hire = r.nextInt(100) < 6 ? today.minusDays(5 + r.nextInt(180))
                    : today.minusYears(1 + r.nextInt(15)).minusDays(r.nextInt(365));
            if (p.getDateOfBirth() != null && hire.isBefore(p.getDateOfBirth().plusYears(18))) {
                hire = p.getDateOfBirth().plusYears(18 + r.nextInt(4));
                if (hire.isAfter(today)) {
                    hire = today.minusDays(5 + r.nextInt(180));
                }
            }
            p.setEmployment(p.getJobTitle(), hire);
            // earlier years treated as settled (Art. 59(c)), as for the demo data
            LocalDate settled = LocalDate.of(today.getYear() - 1, 12, 31);
            if (p.getLeaveSettledUntil() == null && hire.isBefore(settled.minusMonths(6))) {
                double earned = HrDates.fullMonths(hire, settled.plusDays(1)) * 2.5;
                p.setLeaveSettlement(settled, Math.max(0, earned - (5 + r.nextInt(16))));
            }
            count++;
        }
        if (count > 0) {
            system.audit("UPDATE", "SAMPLE DATA", "Join date added for " + count + " sample employees");
        }
        return count;
    }

    private static void fillProfile(Employee e, Random r, PolicySettings policy, LocalDate today) {
        EmployeeProfile p = e.getProfile();
        int roll = r.nextInt(100);
        HrTypes.Nationality nat = roll < 55 ? HrTypes.Nationality.BAHRAINI
                : roll < 63 ? HrTypes.Nationality.GCC : HrTypes.Nationality.EXPATRIATE;
        String country = nat == HrTypes.Nationality.BAHRAINI ? Nationalities.BAHRAINI
                : nat == HrTypes.Nationality.GCC ? GCC_COUNTRIES[r.nextInt(GCC_COUNTRIES.length)]
                : EXPAT_COUNTRIES[r.nextInt(EXPAT_COUNTRIES.length)];
        LocalDate dob = today.minusYears(23 + r.nextInt(36)).minusDays(r.nextInt(365));
        Boolean muslim = nat == HrTypes.Nationality.EXPATRIATE ? (r.nextInt(100) < 45 ? Boolean.TRUE
                : r.nextInt(100) < 50 ? Boolean.FALSE : null) : Boolean.TRUE;
        String cpr = String.format("%02d%02d%05d", dob.getYear() % 100, dob.getMonthValue(),
                10000 + e.getEmployeeId() * 7 % 89999);
        p.setPersonal(cpr, dob, nat, country, muslim);
        String phone = (r.nextBoolean() ? "3" : "6") + String.format("%07d", r.nextInt(10_000_000));
        String email = (e.getFirstName() + "." + e.getLastName()).toLowerCase()
                .replaceAll("[^a-z.]", "") + e.getEmployeeId() + "@lumacore.bh";
        int bank = r.nextInt(BANKS.length);
        String iban = makeIban(BANKS[bank], String.format("%014d", Math.abs(r.nextLong()) % 100_000_000_000_000L));
        p.setContact(phone, email, BANK_NAMES[bank], iban,
                "Family contact of " + e.getFirstName(), RELATIONS[r.nextInt(RELATIONS.length)],
                "3" + String.format("%07d", r.nextInt(10_000_000)));
        LocalDate hire = today.minusDays(40 + r.nextInt(365 * 15));
        if (e.getEmployeeId() % 37 == 0) {
            hire = today.minusDays(20 + r.nextInt(50)); // recent joiners still on probation
        }
        if (HrDates.age(dob, hire) < 18) {
            hire = dob.plusYears(18 + r.nextInt(4));
            if (hire.isAfter(today)) {
                hire = today.minusDays(60);
            }
        }
        String job = JOBS[Math.min(JOBS.length - 1, e.getPayLevel() + r.nextInt(3))];
        p.setEmployment(job, hire);
        double basic = e.getMonthlyBasic();
        p.setAllowances(round(basic * (0.10 + r.nextInt(6) / 100.0)), 50 + r.nextInt(4) * 25,
                nat == HrTypes.Nationality.BAHRAINI ? 50 + r.nextInt(3) * 25 : 0,
                r.nextInt(5) == 0 ? 100 : 0);

        // Contract
        Contract contract;
        LocalDate fiveYears = hire.plusYears(policy.intValue(PolicySettings.FIXED_TERM_MAX_YEARS));
        if (nat == HrTypes.Nationality.EXPATRIATE && fiveYears.isAfter(today.plusDays(30))) {
            LocalDate end = hire.plusYears(2);
            while (!end.isAfter(today)) {
                end = end.plusYears(2);
            }
            if (end.isAfter(fiveYears)) {
                end = fiveYears;
            }
            if (e.getEmployeeId() % 23 == 0) {
                end = today.plusDays(10 + r.nextInt(70)); // expiring soon, for alerts
            }
            contract = new Contract(HrTypes.ContractType.FIXED_TERM, hire, end, 3, 30,
                    job, policy);
        } else {
            contract = new Contract(HrTypes.ContractType.INDEFINITE, hire, null, 3,
                    e.getPayLevel() >= 6 ? 60 : 30, job, policy);
        }
        p.setContract(contract);
        p.setStatus(contract.isInProbation(today) ? HrTypes.EmploymentStatus.PROBATION
                : HrTypes.EmploymentStatus.ACTIVE);

        // Documents
        LocalDate cprExpiry = today.plusDays(120 + r.nextInt(1500));
        if (e.getEmployeeId() % 41 == 0) {
            cprExpiry = today.plusDays(r.nextInt(25));
        }
        p.addDocument(new HrRecords.EmployeeDocument(HrTypes.DocumentType.CPR, cpr,
                cprExpiry.minusYears(5), cprExpiry, "", ""));
        if (nat != HrTypes.Nationality.BAHRAINI || r.nextInt(3) == 0) {
            LocalDate passport = today.plusDays(r.nextInt(2500) + 30);
            if (e.getEmployeeId() % 29 == 0) {
                passport = today.plusDays(r.nextInt(95));
            }
            p.addDocument(new HrRecords.EmployeeDocument(HrTypes.DocumentType.PASSPORT,
                    country.substring(0, 1).toUpperCase() + String.format("%08d", r.nextInt(100_000_000)),
                    passport.minusYears(10), passport, "", ""));
        }
        if (nat == HrTypes.Nationality.EXPATRIATE) {
            LocalDate permit = today.plusDays(r.nextInt(700) + 20);
            if (e.getEmployeeId() % 19 == 0) {
                permit = today.plusDays(r.nextInt(60) - 5);
            }
            p.addDocument(new HrRecords.EmployeeDocument(HrTypes.DocumentType.WORK_PERMIT,
                    "WP" + String.format("%07d", r.nextInt(10_000_000)), permit.minusYears(2), permit,
                    "", "LMRA work permit"));
            p.addDocument(new HrRecords.EmployeeDocument(HrTypes.DocumentType.RESIDENCE_PERMIT,
                    "RP" + String.format("%07d", r.nextInt(10_000_000)), permit.minusYears(2), permit,
                    "", ""));
        }
        if (e.getPayLevel() >= 6 && r.nextBoolean()) {
            LocalDate lic = today.plusDays(r.nextInt(900) + 10);
            p.addDocument(new HrRecords.EmployeeDocument(HrTypes.DocumentType.LICENCE,
                    "PL-" + r.nextInt(99999), lic.minusYears(3), lic, "", "Professional licence"));
        }

        // Timeline, assets, training, reviews, notes, loans
        p.addEvent(new HrRecords.TimelineEvent(hire.atTime(8, 0), "Employment",
                "Joined LumaCore as " + job, "HR"));
        if (r.nextInt(3) > 0) {
            p.addAsset(new HrRecords.AssetAssignment("Laptop", "LT-" + (10000 + e.getEmployeeId()), hire));
        }
        if (r.nextInt(4) == 0) {
            p.addAsset(new HrRecords.AssetAssignment("Access card", "AC-" + (5000 + e.getEmployeeId()), hire));
        }
        if (r.nextBoolean()) {
            LocalDate done = today.minusDays(r.nextInt(600));
            if (done.isBefore(hire)) {
                done = hire.plusDays(5);
            }
            if (!done.isAfter(today)) {
                p.addTraining(new HrRecords.TrainingRecord(COURSES[r.nextInt(COURSES.length)],
                        "LumaCore Academy", done, r.nextBoolean() ? done.plusYears(2) : null));
            }
        }
        if (HrDates.serviceYears(hire, today) >= 1) {
            p.addReview(new HrRecords.PerformanceReview(LocalDate.of(today.getYear() - 1, 12, 15)
                    .isBefore(hire) ? today.minusDays(30) : LocalDate.of(today.getYear() - 1, 12, 15),
                    2 + r.nextInt(4), "Department Head", "Annual performance review."));
        }
        if (r.nextInt(12) == 0) {
            double gross = e.getMonthlyGross();
            p.addAdvance(new HrRecords.SalaryAdvance(today.minusMonths(2), round(gross * 0.5),
                    round(gross * 0.08), false, true));
        }
        if (r.nextInt(15) == 0) {
            p.addNote(new HrRecords.HrNote(today.minusDays(r.nextInt(200)).atTime(10, 0), "HR",
                    "Requested flexible start time for family reasons - approved by line manager.", false));
        }
        LocalDate settled = LocalDate.of(today.getYear() - 1, 12, 31);
        if (hire.isBefore(settled.minusMonths(6))) {
            // Earlier years settled (Art. 59(c)); carry a small balance forward.
            double earned = HrDates.fullMonths(hire, settled.plusDays(1)) * 2.5;
            p.setLeaveSettlement(settled, Math.max(0, earned - (5 + r.nextInt(16))));
        }
    }

    private static void seedLeave(HrSystem system, List<Employee> staff, Random r, LocalDate today) {
        LeaveManager lm = new LeaveManager(system);
        int pending = 0;
        for (Employee e : staff) {
            EmployeeProfile p = e.getProfile();
            if (!p.getStatus().isEmployed() || HrDates.serviceYears(p.getHireDate(), today) < 1) {
                continue;
            }
            int roll = r.nextInt(100);
            HrTypes.LeaveType type;
            LocalDate start;
            int length;
            if (roll < 9) {
                type = HrTypes.LeaveType.ANNUAL;
                start = today.minusDays(r.nextInt(6));
                length = 5 + r.nextInt(10);
            } else if (roll < 30) {
                type = HrTypes.LeaveType.ANNUAL;
                start = today.minusDays(20 + r.nextInt(150));
                length = 3 + r.nextInt(12);
            } else if (roll < 36) {
                type = HrTypes.LeaveType.SICK;
                start = today.minusDays(3 + r.nextInt(60));
                length = 1 + r.nextInt(4);
            } else if (roll < 40) {
                type = HrTypes.LeaveType.EMERGENCY;
                start = today.minusDays(5 + r.nextInt(90));
                length = 1;
            } else if (roll < 44 && pending < 12) {
                type = HrTypes.LeaveType.ANNUAL;
                start = today.plusDays(7 + r.nextInt(40));
                length = 4 + r.nextInt(8);
            } else {
                continue;
            }
            LocalDate end = start.plusDays(length - 1);
            try {
                double days = lm.validate(e, type, start, end, null);
                LeaveRequest lr = new LeaveRequest(system.takeLeaveId(), e.getEmployeeId(), type, start, end,
                        days, type == HrTypes.LeaveType.SICK ? "Medical certificate submitted"
                        : "Family time", type == HrTypes.LeaveType.SICK ? "MC-" + r.nextInt(99999) : "", e.getFullName());
                system.leaveList().add(lr);
                if (start.isAfter(today)) {
                    pending++;
                    if (pending % 4 == 0) {
                        lr.decide(HrTypes.ApprovalStatus.REJECTED, "HR Manager",
                                "Operational requirements - please choose other dates");
                    }
                } else {
                    lr.decide(HrTypes.ApprovalStatus.APPROVED, "HR Manager", "");
                }
            } catch (IllegalArgumentException ignored) {
                // Not eligible with the generated dates - skip.
            }
        }
    }

    private static void seedAttendance(HrSystem system, List<Employee> staff, Random r, LocalDate today) {
        PolicySettings policy = system.getPolicy();
        LeaveManager lm = new LeaveManager(system);
        LocalDate from = today.minusDays(30);
        for (Employee e : staff) {
            EmployeeProfile p = e.getProfile();
            boolean restWorker = e.getEmployeeId() % 31 == 0;
            for (LocalDate d = from; !d.isAfter(today); d = d.plusDays(1)) {
                if (d.isBefore(p.getHireDate()) || lm.getLeaveOn(e.getEmployeeId(), d) != null) {
                    continue;
                }
                boolean workingDay = policy.isWorkingDay(d);
                if (!workingDay && !(restWorker && d.getDayOfWeek() == DayOfWeek.SATURDAY)) {
                    continue;
                }
                int roll = r.nextInt(1000);
                HrTypes.AttendanceStatus status;
                LocalTime in = null;
                LocalTime out = null;
                if (!workingDay) {
                    status = policy.findHoliday(d) != null ? HrTypes.AttendanceStatus.HOLIDAY_WORK
                            : HrTypes.AttendanceStatus.REST_DAY_WORK;
                    in = LocalTime.of(8, 0);
                    out = LocalTime.of(13, 0);
                } else if (roll < 18 || (e.getEmployeeId() == 44 && d.getDayOfMonth() % 3 == 0)) {
                    status = HrTypes.AttendanceStatus.ABSENT;
                } else if (roll < 35) {
                    status = HrTypes.AttendanceStatus.EXCUSED;
                } else {
                    status = HrTypes.AttendanceStatus.PRESENT;
                    in = LocalTime.of(6, 45).plusMinutes(r.nextInt(roll < 120 ? 50 : 22));
                    int extra = roll > 900 ? 60 + r.nextInt(150) : r.nextInt(25);
                    out = policy.getWorkEnd().plusMinutes(extra - (roll % 97 == 0 ? 45 : 0));
                    if (roll > 985) {
                        out = LocalTime.of(20, 30);
                    }
                }
                AttendanceRecord rec = new AttendanceRecord(e.getEmployeeId(), d, status, in, out,
                        status == HrTypes.AttendanceStatus.EXCUSED ? "Medical appointment" : "", "Time clock");
                system.attendanceList().add(rec);
            }
        }
    }

    private static void seedCases(HrSystem system, List<Employee> staff, Random r, LocalDate today) {
        List<Employee> active = new ArrayList<>();
        for (Employee e : staff) {
            if (e.getStatus().isEmployed() && HrDates.serviceYears(e.getProfile().getHireDate(), today) > 1) {
                active.add(e);
            }
        }
        if (active.size() < 6) {
            return;
        }
        // Decided case: written warning two months ago
        Employee a = active.get(3);
        DisciplinaryCase c1 = new DisciplinaryCase(system.takeCaseId(), a.getEmployeeId(),
                "Repeated late arrival after verbal reminders", today.minusDays(70), today.minusDays(68),
                true, false, "HR Officer");
        c1.setNotified(today.minusDays(67));
        c1.setInvestigation(today.minusDays(65), "Department Head", true, false,
                "Traffic and childcare issues; will adjust schedule.", "Lateness confirmed by time clock.",
                today.minusDays(65));
        c1.setDecision(HrTypes.PenaltyType.WRITTEN_WARNING, 0, today.minusDays(60),
                "Third documented lateness in a month", "HR Manager");
        c1.setEmployeeNotified(today.minusDays(59));
        c1.setAcknowledged(today.minusDays(59));
        c1.setStatus(HrTypes.CaseStatus.DECIDED);
        c1.log("Decision issued and acknowledged");
        system.caseList().add(c1);
        system.timeline(a, "Discipline", c1.getFormattedId() + ": Written Warning");
        // Open case awaiting investigation
        Employee b = active.get(9 % active.size());
        DisciplinaryCase c2 = new DisciplinaryCase(system.takeCaseId(), b.getEmployeeId(),
                "Breach of the IT acceptable-use policy", today.minusDays(4), today.minusDays(3),
                true, false, "HR Officer");
        c2.setNotified(today.minusDays(2));
        c2.setStatus(HrTypes.CaseStatus.INVESTIGATION);
        c2.addEvidence("Firewall log extract");
        system.caseList().add(c2);

        // Resignation in progress
        Employee c = active.get(15 % active.size());
        OffboardingCase exit = new OffboardingCase(system.takeExitId(), c.getEmployeeId(),
                HrTypes.SeparationType.RESIGNATION, today.minusDays(20), today.plusDays(10),
                "Relocating abroad", 0, true, "HR Officer");
        exit.getChecklist().get(0).setCleared(true, "IT");
        exit.getChecklist().get(1).setCleared(true, "Finance");
        system.exitList().add(exit);
        c.getProfile().setStatus(HrTypes.EmploymentStatus.NOTICE_PERIOD);
        system.timeline(c, "Separation", "Resignation received - last day " + HrDates.format(today.plusDays(10)));

        // Completed separation earlier in the year
        Employee d = active.get(21 % active.size());
        OffboardingCase done = new OffboardingCase(system.takeExitId(), d.getEmployeeId(),
                HrTypes.SeparationType.CONTRACT_EXPIRY, today.minusDays(90), today.minusDays(45),
                "Fixed-term contract not renewed", 0, true, "HR Officer");
        for (HrRecords.ClearanceItem item : done.getChecklist()) {
            item.setCleared(true, "HR Officer");
        }
        for (HrRecords.AssetAssignment asset : d.getProfile().getAssets()) {
            asset.markReturned(today.minusDays(45), "Good");
        }
        system.exitList().add(done);
        d.getProfile().recordSeparation(today.minusDays(45), HrTypes.SeparationType.CONTRACT_EXPIRY);
        done.setSettlement(new OffboardingManager(system).calculate(done));
        done.setStage(OffboardingCase.Stage.COMPLETED);
        done.setCertificateIssued(today.minusDays(44));
    }

    private static void seedPayroll(HrSystem system, LocalDate today) {
        PayrollManager pm = new PayrollManager(system);
        for (int i = 3; i >= 1; i--) {
            YearMonth month = YearMonth.from(today).minusMonths(i);
            if (pm.findRun(month) != null) {
                continue;
            }
            PayrollRun run = pm.run(month);
            run.approve("HR Manager");
            run.markPaid(month.atEndOfMonth().minusDays(2));
        }
    }

    private static void seedUsers(HrSystem system, List<Employee> staff) {
        addUser(system, "hr.manager", "Mariam Al Khalifa (HR Manager)", HrTypes.Role.HR_MANAGER, 0);
        addUser(system, "hr.officer", "Yousif Ahmed (HR Officer)", HrTypes.Role.HR_OFFICER, 0);
        addUser(system, "payroll", "Fatima Hasan (Payroll)", HrTypes.Role.PAYROLL_OFFICER, 0);
        Employee self = staff.get(0);
        addUser(system, "employee", self.getFullName() + " (Self-service)", HrTypes.Role.EMPLOYEE,
                self.getEmployeeId());
    }

    private static void addUser(HrSystem system, String username, String name, HrTypes.Role role, int id) {
        if (system.findUser(username) == null) {
            system.addUser(new UserAccount(username, name, role, DEMO_PASSWORD, id));
        }
    }

    /**
     * Name: makeIban
     * Purpose: Builds a Bahraini IBAN with correct ISO 13616 check digits.
     *
     * @param bank 4-letter bank code
     * @param account 14-character account number
     * @return the IBAN
     */
    static String makeIban(String bank, String account) {
        String rearranged = bank + account + "BH00";
        StringBuilder digits = new StringBuilder();
        for (char ch : rearranged.toCharArray()) {
            digits.append(Character.isDigit(ch) ? String.valueOf(ch) : String.valueOf(ch - 'A' + 10));
        }
        int check = 98 - new BigInteger(digits.toString()).mod(BigInteger.valueOf(97)).intValue();
        return String.format("BH%02d%s%s", check, bank, account);
    }

    private static double round(double value) {
        return Math.round(value * 1000.0) / 1000.0;
    }
}
