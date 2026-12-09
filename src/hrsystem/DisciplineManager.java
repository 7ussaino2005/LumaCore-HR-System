package hrsystem;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Name: DisciplineManager
 * Purpose: Business-logic class for disciplinary cases. It enforces the
 * due-process safeguards of Labour Law No. 36 of 2012: written notice and
 * a recorded hearing (Art. 76), time limits (Art. 78(6) and 78(7)), the
 * closed list of lawful penalties (Art. 75), the limits on suspension
 * with deduction (Arts. 75(4) and 78(5)), the grievance period (Art. 76(d))
 * and the lifting of penalties (Art. 77). Fines are not offered, so no
 * unlawful wage deduction can be recorded.
 *
 * @author Hussain Alaskari
 * @version 3.0
 */
public class DisciplineManager {

    private final HrSystem system;
    private final PolicySettings policy;

    /**
     * Name: DisciplineManager Constructor
     * Purpose: Creates the manager for a system.
     *
     * @param system the HR system
     */
    public DisciplineManager(HrSystem system) {
        if (system == null) {
            throw new NullPointerException("System cannot be null.");
        }
        this.system = system;
        this.policy = system.getPolicy();
    }

    /**
     * Name: open
     * Purpose: Opens a case. A violation known for more than the time
     * limit cannot be pursued unless it is a criminal offence (Art. 78(6)).
     *
     * @param employeeId the employee
     * @param violation description
     * @param incident incident date
     * @param discovered date the employer learned of it
     * @param workRelated whether the act is connected with work
     * @param criminal whether the act is a criminal offence
     * @return the new case
     * @throws SecurityException without MANAGE_DISCIPLINE
     * @throws IllegalArgumentException if the case is not allowed
     */
    public DisciplinaryCase open(int employeeId, String violation, LocalDate incident,
            LocalDate discovered, boolean workRelated, boolean criminal) {
        system.require(UserAccount.Permission.MANAGE_DISCIPLINE);
        Employee employee = system.findEmployeeOrThrow(employeeId);
        if (!employee.getStatus().isEmployed()) {
            throw new IllegalArgumentException(employee.getFullName() + " is not currently employed.");
        }
        int limit = policy.intValue(PolicySettings.DISCIPLINE_LIMIT_DAYS);
        if (discovered != null && !criminal
                && ChronoUnit.DAYS.between(discovered, HrDates.today()) > limit) {
            throw new IllegalArgumentException("The employer has known of this violation for more than "
                    + limit + " days, so the worker can no longer be held accountable for it "
                    + "(Art. 78(6)), unless it is a criminal offence.");
        }
        DisciplinaryCase c = new DisciplinaryCase(system.takeCaseId(), employeeId, violation,
                incident, discovered, workRelated, criminal, system.getCurrentUserName());
        system.caseList().add(c);
        system.audit("CREATE", c.getFormattedId(), "Disciplinary case for " + employee.getFullName());
        system.timeline(employee, "Discipline", "Case " + c.getFormattedId() + " opened");
        return c;
    }

    /**
     * Name: notifyEmployee
     * Purpose: Records the written notice of the allegation (Art. 76(a)).
     *
     * @param c the case
     * @param date notice date
     */
    public void notifyAllegation(DisciplinaryCase c, LocalDate date) {
        system.require(UserAccount.Permission.MANAGE_DISCIPLINE);
        requireOpen(c);
        checkDate(date, c.getDiscoveredDate(), "The notice date");
        c.setNotified(date);
        c.setStatus(HrTypes.CaseStatus.INVESTIGATION);
        c.log("Written notice of the allegation given on " + HrDates.format(date));
        system.audit("UPDATE", c.getFormattedId(), "Allegation notified");
    }

    /**
     * Name: recordInvestigation
     * Purpose: Records the investigation and hearing. The investigation
     * must start within the time limit from discovery (Art. 76(a)) and the
     * worker's statement (defence) must be recorded.
     *
     * @param c the case
     * @param date investigation date
     * @param investigator name of the investigator
     * @param levelConfirmed investigator is senior to the worker
     * @param oral true for an oral investigation (minor penalties only)
     * @param statement the worker's statement / defence
     * @param findings findings
     * @param proven date the violation was proven, or null if not proven
     * @throws IllegalArgumentException if a safeguard is not met
     */
    public void recordInvestigation(DisciplinaryCase c, LocalDate date, String investigator,
            boolean levelConfirmed, boolean oral, String statement, String findings, LocalDate proven) {
        system.require(UserAccount.Permission.MANAGE_DISCIPLINE);
        requireOpen(c);
        if (c.getNotifiedDate() == null) {
            throw new IllegalArgumentException("Give the worker written notice of the allegation "
                    + "first (Art. 76(a)).");
        }
        checkDate(date, c.getNotifiedDate(), "The investigation date");
        int start = policy.intValue(PolicySettings.INVESTIGATION_START_DAYS);
        if (ChronoUnit.DAYS.between(c.getDiscoveredDate(), date) > start && !c.isCriminalOffence()) {
            throw new IllegalArgumentException("The investigation must begin within " + start
                    + " days of discovering the violation (Art. 76(a)).");
        }
        if (HrRecords.optional(investigator).isEmpty()) {
            throw new IllegalArgumentException("Enter the investigator's name.");
        }
        if (HrRecords.optional(statement).isEmpty()) {
            throw new IllegalArgumentException("Record the worker's statement - no penalty may be "
                    + "imposed without hearing the worker's defence (Art. 76(a)).");
        }
        if (proven != null) {
            checkDate(proven, date, "The proven date");
        }
        c.setInvestigation(date, investigator, levelConfirmed, oral, statement, findings, proven);
        c.log("Investigation recorded by " + investigator + (oral ? " (oral)" : "")
                + (proven == null ? "; not proven" : "; proven on " + HrDates.format(proven)));
        system.audit("UPDATE", c.getFormattedId(), "Investigation recorded");
    }

    /**
     * Name: decide
     * Purpose: Imposes a lawful penalty after the safeguards are checked.
     *
     * @param c the case
     * @param penalty the penalty (Art. 75 list)
     * @param days suspension days (suspension only)
     * @param date decision date
     * @param reason reasons for the decision
     * @return warnings for the user (e.g. repeat offence, dismissal route)
     * @throws SecurityException without DECIDE_DISCIPLINE
     * @throws IllegalArgumentException if the penalty is not lawful
     */
    public List<String> decide(DisciplinaryCase c, HrTypes.PenaltyType penalty, int days,
            LocalDate date, String reason) {
        system.require(UserAccount.Permission.DECIDE_DISCIPLINE);
        requireOpen(c);
        List<String> warnings = new ArrayList<>();
        if (penalty == null) {
            throw new IllegalArgumentException("Choose a penalty.");
        }
        if (c.getInvestigationDate() == null) {
            throw new IllegalArgumentException("Record the investigation and the worker's defence "
                    + "before deciding (Art. 76(a)).");
        }
        if (c.getProvenDate() == null) {
            throw new IllegalArgumentException("The violation was not proven - close the case "
                    + "without action instead.");
        }
        checkDate(date, c.getProvenDate(), "The decision date");
        int afterProof = policy.intValue(PolicySettings.PENALTY_AFTER_PROOF_DAYS);
        if (ChronoUnit.DAYS.between(c.getProvenDate(), date) > afterProof) {
            throw new IllegalArgumentException("A penalty cannot be imposed more than " + afterProof
                    + " days after the violation was proven (Art. 78(7)).");
        }
        if (c.isOralInvestigation() && !penalty.isMinor()) {
            throw new IllegalArgumentException("An oral investigation only supports a verbal or "
                    + "written warning. Hold a written investigation for heavier penalties (Art. 76).");
        }
        if (HrRecords.optional(reason).isEmpty()) {
            throw new IllegalArgumentException("Enter the reasons for the decision.");
        }
        if (penalty == HrTypes.PenaltyType.SUSPENSION) {
            int max = policy.intValue(PolicySettings.SUSPENSION_MAX_DAYS);
            if (days < 1 || days > max) {
                throw new IllegalArgumentException("Suspension with deduction must be 1 to " + max
                        + " days for one violation (Arts. 75(4), 78(5)).");
            }
            int yearMax = policy.intValue(PolicySettings.SUSPENSION_MAX_DAYS_YEAR);
            int used = suspensionDaysInYear(c.getEmployeeId(), date.getYear(), c);
            if (used + days > yearMax) {
                throw new IllegalArgumentException("Suspension with deduction may not exceed "
                        + yearMax + " days in a year (Art. 75(4)); " + used + " already used.");
            }
            int monthUsed = suspensionDaysInMonth(c.getEmployeeId(), date, c);
            if (monthUsed + days > max) {
                throw new IllegalArgumentException("Suspension in one month may not exceed " + max
                        + " days (Art. 78(5)); " + monthUsed + " already this month.");
            }
        } else {
            days = 0;
        }
        if (penalty == HrTypes.PenaltyType.DISMISSAL) {
            warnings.add("Dismissal is lawful without notice only on a ground listed in Art. 107. "
                    + "Start an offboarding case with the ground, notice and settlement.");
        }
        DisciplinaryCase prior = findRepeat(c);
        if (prior != null) {
            warnings.add("Repeat of a similar violation (" + prior.getFormattedId()
                    + ") within " + policy.intValue(PolicySettings.REPEAT_WINDOW_MONTHS)
                    + " months: the company penalty schedule may allow a heavier penalty (Art. 79).");
        }
        c.setDecision(penalty, days, date, reason, system.getCurrentUserName());
        c.setStatus(HrTypes.CaseStatus.DECIDED);
        c.log("Decision: " + penalty.getLabel() + (days > 0 ? " (" + days + " days)" : "")
                + " by " + system.getCurrentUserName());
        Employee employee = system.findEmployee(c.getEmployeeId());
        system.audit("APPROVE", c.getFormattedId(), "Penalty " + penalty.getLabel()
                + (days > 0 ? ", " + days + " days" : ""));
        system.timeline(employee, "Discipline", c.getFormattedId() + ": " + penalty.getLabel());
        return warnings;
    }

    private int suspensionDaysInYear(int employeeId, int year, DisciplinaryCase ignore) {
        int total = 0;
        for (DisciplinaryCase d : system.getDisciplinaryCases()) {
            if (d != ignore && d.getEmployeeId() == employeeId
                    && d.getPenalty() == HrTypes.PenaltyType.SUSPENSION
                    && d.getDecisionDate() != null && d.getDecisionDate().getYear() == year
                    && d.getStatus() != HrTypes.CaseStatus.CLOSED_NO_ACTION) {
                total += d.getDeductionDays();
            }
        }
        return total;
    }

    private int suspensionDaysInMonth(int employeeId, LocalDate date, DisciplinaryCase ignore) {
        int total = 0;
        for (DisciplinaryCase d : system.getDisciplinaryCases()) {
            if (d != ignore && d.getEmployeeId() == employeeId
                    && d.getPenalty() == HrTypes.PenaltyType.SUSPENSION && d.getDecisionDate() != null
                    && d.getDecisionDate().getYear() == date.getYear()
                    && d.getDecisionDate().getMonth() == date.getMonth()
                    && d.getStatus() != HrTypes.CaseStatus.CLOSED_NO_ACTION) {
                total += d.getDeductionDays();
            }
        }
        return total;
    }

    /**
     * Name: findRepeat
     * Purpose: Finds an earlier decided case of the same employee within
     * the repeat window (Art. 79).
     *
     * @param c the case
     * @return the earlier case, or null
     */
    public DisciplinaryCase findRepeat(DisciplinaryCase c) {
        int months = policy.intValue(PolicySettings.REPEAT_WINDOW_MONTHS);
        for (DisciplinaryCase d : system.getDisciplinaryCases()) {
            if (d != c && d.getEmployeeId() == c.getEmployeeId() && d.getDecisionDate() != null
                    && d.getStatus() == HrTypes.CaseStatus.DECIDED
                    && !d.getDecisionDate().isBefore(c.getIncidentDate().minusMonths(months))) {
                return d;
            }
        }
        return null;
    }

    /**
     * Name: closeNoAction
     * Purpose: Closes a case without a penalty.
     *
     * @param c the case
     * @param reason reason
     */
    public void closeNoAction(DisciplinaryCase c, String reason) {
        system.require(UserAccount.Permission.MANAGE_DISCIPLINE);
        requireOpen(c);
        c.setStatus(HrTypes.CaseStatus.CLOSED_NO_ACTION);
        c.log("Closed without action: " + HrRecords.optional(reason));
        system.audit("UPDATE", c.getFormattedId(), "Closed without action");
    }

    /**
     * Name: recordEmployeeNotified
     * Purpose: Records that the worker received the written decision, and
     * whether they signed an acknowledgement.
     *
     * @param c the case
     * @param date date notified
     * @param acknowledged true if the worker signed
     */
    public void recordDecisionNotified(DisciplinaryCase c, LocalDate date, boolean acknowledged) {
        system.require(UserAccount.Permission.MANAGE_DISCIPLINE);
        if (c.getDecisionDate() == null) {
            throw new IllegalStateException("No decision has been issued yet.");
        }
        checkDate(date, c.getDecisionDate(), "The notification date");
        c.setEmployeeNotified(date);
        c.setAcknowledged(acknowledged ? date : null);
        c.log("Decision notified to the worker on " + HrDates.format(date)
                + (acknowledged ? " (acknowledged)" : " (acknowledgement refused or pending)"));
        system.audit("UPDATE", c.getFormattedId(), "Decision notified");
    }

    /**
     * Name: getGrievanceDeadline
     * Purpose: Last day for the worker's grievance (Art. 76(d)).
     *
     * @param c the case
     * @return the deadline, or null if the decision was not notified
     */
    public LocalDate getGrievanceDeadline(DisciplinaryCase c) {
        if (c.getEmployeeNotifiedDate() == null) {
            return null;
        }
        return HrDates.addWorkingDays(c.getEmployeeNotifiedDate(),
                policy.intValue(PolicySettings.GRIEVANCE_WORKING_DAYS), policy);
    }

    /**
     * Name: fileGrievance
     * Purpose: Records the worker's grievance against a penalty.
     *
     * @param c the case
     * @param date grievance date
     * @param text the grievance
     * @throws IllegalArgumentException if it is late
     */
    public void fileGrievance(DisciplinaryCase c, LocalDate date, String text) {
        system.require(UserAccount.Permission.MANAGE_DISCIPLINE);
        LocalDate deadline = getGrievanceDeadline(c);
        if (deadline == null) {
            throw new IllegalStateException("Record when the decision was notified first.");
        }
        if (date.isAfter(deadline)) {
            throw new IllegalArgumentException("The grievance period ended on " + HrDates.format(deadline)
                    + " (" + policy.intValue(PolicySettings.GRIEVANCE_WORKING_DAYS)
                    + " working days, Art. 76(d)).");
        }
        c.setGrievance(date, HrRecords.require(text, "Grievance"));
        c.setStatus(HrTypes.CaseStatus.GRIEVANCE);
        c.log("Grievance filed on " + HrDates.format(date));
        system.audit("UPDATE", c.getFormattedId(), "Grievance filed");
    }

    /**
     * Name: resolveGrievance
     * Purpose: Records the outcome of a grievance.
     *
     * @param c the case
     * @param upheld true if the penalty stands
     * @param outcome explanation
     */
    public void resolveGrievance(DisciplinaryCase c, boolean upheld, String outcome) {
        system.require(UserAccount.Permission.DECIDE_DISCIPLINE);
        if (c.getStatus() != HrTypes.CaseStatus.GRIEVANCE) {
            throw new IllegalStateException("There is no open grievance on this case.");
        }
        c.setGrievanceOutcome(HrRecords.require(outcome, "Outcome"));
        c.setStatus(upheld ? HrTypes.CaseStatus.DECIDED : HrTypes.CaseStatus.CLOSED_NO_ACTION);
        c.log("Grievance " + (upheld ? "rejected - penalty stands" : "accepted - penalty cancelled"));
        system.audit(upheld ? "REJECT" : "APPROVE", c.getFormattedId(), "Grievance outcome: " + outcome);
    }

    /**
     * Name: getLiftDate
     * Purpose: Date a penalty is lifted from the file (Art. 77).
     *
     * @param c the case
     * @return the date, or null if no penalty
     */
    public LocalDate getLiftDate(DisciplinaryCase c) {
        if (c.getPenalty() == null || c.getDecisionDate() == null
                || c.getPenalty() == HrTypes.PenaltyType.DISMISSAL) {
            return null;
        }
        int months = c.getPenalty().isMinor() ? policy.intValue(PolicySettings.MINOR_LIFT_MONTHS)
                : policy.intValue(PolicySettings.MAJOR_LIFT_MONTHS);
        return c.getDecisionDate().plusMonths(months);
    }

    /**
     * Name: liftDuePenalties
     * Purpose: Lifts every penalty whose period has passed (Art. 77).
     *
     * @return the number of penalties lifted
     */
    public int liftDuePenalties() {
        int count = 0;
        for (DisciplinaryCase c : system.getDisciplinaryCases()) {
            LocalDate lift = getLiftDate(c);
            if (c.getStatus() == HrTypes.CaseStatus.DECIDED && lift != null
                    && !lift.isAfter(HrDates.today())) {
                c.setLifted(lift);
                c.setStatus(HrTypes.CaseStatus.LIFTED);
                c.log("Penalty lifted automatically after the Art. 77 period");
                system.audit("UPDATE", c.getFormattedId(), "Penalty lifted (Art. 77)");
                count++;
            }
        }
        return count;
    }

    /**
     * Name: casesOf
     * Purpose: Returns the cases of one employee, newest first.
     *
     * @param employeeId the employee
     * @return the cases
     */
    public List<DisciplinaryCase> casesOf(int employeeId) {
        List<DisciplinaryCase> list = new ArrayList<>();
        for (DisciplinaryCase c : system.getDisciplinaryCases()) {
            if (c.getEmployeeId() == employeeId) {
                list.add(c);
            }
        }
        list.sort(Comparator.comparing(DisciplinaryCase::getIncidentDate).reversed());
        return list;
    }

    /**
     * Name: getOpenCases
     * Purpose: Returns cases that are still in progress.
     *
     * @return open cases
     */
    public List<DisciplinaryCase> getOpenCases() {
        List<DisciplinaryCase> list = new ArrayList<>();
        for (DisciplinaryCase c : system.getDisciplinaryCases()) {
            if (c.getStatus().isActive()) {
                list.add(c);
            }
        }
        return list;
    }

    /**
     * Name: getDeadlineWarnings
     * Purpose: Lists approaching legal deadlines on open cases.
     *
     * @return warnings
     */
    public List<String> getDeadlineWarnings() {
        List<String> list = new ArrayList<>();
        LocalDate today = HrDates.today();
        for (DisciplinaryCase c : getOpenCases()) {
            Employee e = system.findEmployee(c.getEmployeeId());
            String who = c.getFormattedId() + (e == null ? "" : " (" + e.getFullName() + ")");
            if (c.getInvestigationDate() == null && !c.isCriminalOffence()) {
                LocalDate due = c.getDiscoveredDate().plusDays(policy.intValue(
                        PolicySettings.INVESTIGATION_START_DAYS));
                list.add(who + ": investigation must start by " + HrDates.format(due) + " (Art. 76(a))"
                        + (due.isBefore(today) ? " - OVERDUE" : ""));
            } else if (c.getProvenDate() != null && c.getDecisionDate() == null) {
                LocalDate due = c.getProvenDate().plusDays(policy.intValue(
                        PolicySettings.PENALTY_AFTER_PROOF_DAYS));
                list.add(who + ": decision must be issued by " + HrDates.format(due) + " (Art. 78(7))"
                        + (due.isBefore(today) ? " - OVERDUE" : ""));
            }
        }
        return list;
    }

    private void requireOpen(DisciplinaryCase c) {
        if (c == null) {
            throw new NullPointerException("Case cannot be null.");
        }
        if (c.getStatus() == HrTypes.CaseStatus.CLOSED_NO_ACTION
                || c.getStatus() == HrTypes.CaseStatus.LIFTED
                || c.getStatus() == HrTypes.CaseStatus.DECIDED
                || c.getStatus() == HrTypes.CaseStatus.GRIEVANCE) {
            throw new IllegalStateException("This case is " + c.getStatus().getLabel().toLowerCase()
                    + " and cannot be changed at this stage.");
        }
    }

    private static void checkDate(LocalDate date, LocalDate notBefore, String label) {
        if (date == null) {
            throw new IllegalArgumentException(label + " is required.");
        }
        if (notBefore != null && date.isBefore(notBefore)) {
            throw new IllegalArgumentException(label + " cannot be before " + HrDates.format(notBefore) + ".");
        }
        if (date.isAfter(HrDates.today())) {
            throw new IllegalArgumentException(label + " cannot be in the future.");
        }
    }
}
