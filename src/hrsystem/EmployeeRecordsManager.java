package hrsystem;

import java.time.LocalDate;

/**
 * Name: EmployeeRecordsManager
 * Purpose: Business-logic class for the extended employee file: personal
 * and contact details, employment and allowances, contracts (Arts. 21,
 * 98, 99), documents, notes, assets, training, performance reviews,
 * salary advances (Art. 44), status changes, leave encashment (Art. 59)
 * and archiving (Art. 68). Every change is permission-checked, audited
 * and written to the employee timeline.
 *
 * @author Hussain Alaskari
 * @version 3.0
 */
public class EmployeeRecordsManager {

    private final HrSystem system;
    private final PolicySettings policy;

    /**
     * Name: EmployeeRecordsManager Constructor
     * Purpose: Creates the manager for a system.
     *
     * @param system the HR system
     */
    public EmployeeRecordsManager(HrSystem system) {
        if (system == null) {
            throw new NullPointerException("System cannot be null.");
        }
        this.system = system;
        this.policy = system.getPolicy();
    }

    private Employee edit(int employeeId) {
        system.require(UserAccount.Permission.EDIT_EMPLOYEES);
        system.requireScope(employeeId);
        return system.findEmployeeOrThrow(employeeId);
    }

    /**
     * Name: updatePersonal
     * Purpose: Saves personal details. Religion-related eligibility is
     * sensitive personal data (PDPL) and is stored only when declared.
     *
     * @param employeeId the employee
     * @param cpr CPR number
     * @param dob date of birth
     * @param nationality nationality group
     * @param country country of nationality
     * @param muslim Muslim-specific provisions (null = not declared)
     */
    public void updatePersonal(int employeeId, String cpr, LocalDate dob,
            HrTypes.Nationality nationality, String country, Boolean muslim) {
        Employee e = edit(employeeId);
        String trimmed = HrRecords.optional(cpr);
        if (!trimmed.isEmpty()) {
            for (Employee other : system.getEmployees()) {
                if (other != e && trimmed.equals(other.getProfile().getCpr())) {
                    throw new IllegalArgumentException("CPR " + trimmed + " is already recorded for "
                            + other.getFullName() + ".");
                }
            }
        }
        e.getProfile().setPersonal(cpr, dob, nationality, country, muslim);
        system.audit("UPDATE", e.getFormattedId(), "Personal details updated");
    }

    /**
     * Name: updateContact
     * Purpose: Saves contact, bank and emergency-contact details.
     *
     * @param employeeId the employee
     * @param phone phone
     * @param email e-mail
     * @param bank bank name
     * @param iban IBAN
     * @param emergencyName emergency contact
     * @param relation relationship
     * @param emergencyPhone emergency phone
     */
    public void updateContact(int employeeId, String phone, String email, String bank, String iban,
            String emergencyName, String relation, String emergencyPhone) {
        Employee e = edit(employeeId);
        e.getProfile().setContact(phone, email, bank, iban, emergencyName, relation, emergencyPhone);
        system.audit("UPDATE", e.getFormattedId(), "Contact and bank details updated");
    }

    /**
     * Name: updateEmployment
     * Purpose: Saves job title, hire date and allowances, keeping the
     * salary history.
     *
     * @param employeeId the employee
     * @param jobTitle job title
     * @param hireDate hire date
     * @param housing housing allowance
     * @param transport transport allowance
     * @param social social allowance
     * @param other other allowances
     * @param reason reason for a pay change
     */
    public void updateEmployment(int employeeId, String jobTitle, LocalDate hireDate,
            double housing, double transport, double social, double other, String reason) {
        Employee e = edit(employeeId);
        EmployeeProfile p = e.getProfile();
        boolean payChanged = Math.abs(p.getHousingAllowance() - housing) > 0.0005
                || Math.abs(p.getTransportAllowance() - transport) > 0.0005
                || Math.abs(p.getSocialAllowance() - social) > 0.0005
                || Math.abs(p.getOtherAllowance() - other) > 0.0005;
        if (payChanged) {
            system.require(UserAccount.Permission.VIEW_SALARY);
        }
        String oldTitle = p.getJobTitle();
        double oldGross = e.getMonthlyGross();
        p.setEmployment(jobTitle, hireDate);
        p.setAllowances(housing, transport, social, other);
        if (payChanged) {
            p.addSalaryChange(new HrRecords.SalaryChange(HrDates.today(), oldGross, e.getMonthlyGross(),
                    HrRecords.optional(reason).isEmpty() ? "Allowances changed" : reason,
                    system.getCurrentUserName()));
            system.timeline(e, "Salary", "Monthly gross changed from " + PayrollManager.money(oldGross)
                    + " to " + PayrollManager.money(e.getMonthlyGross()) + " BHD");
        }
        if (!oldTitle.equals(p.getJobTitle()) && !oldTitle.isEmpty()) {
            system.timeline(e, "Position", "Job title changed from " + oldTitle + " to " + p.getJobTitle());
        }
        system.audit("UPDATE", e.getFormattedId(), "Employment details updated"
                + (payChanged ? " (pay changed)" : ""));
    }

    /**
     * Name: changeStatus
     * Purpose: Changes the employment status (for example to Suspended).
     * Separation is done through offboarding.
     *
     * @param employeeId the employee
     * @param status the new status
     * @param reason reason
     */
    public void changeStatus(int employeeId, HrTypes.EmploymentStatus status, String reason) {
        Employee e = edit(employeeId);
        if (status == HrTypes.EmploymentStatus.TERMINATED) {
            throw new IllegalArgumentException("Use Offboarding to separate an employee, so notice, "
                    + "clearance and the final settlement are handled.");
        }
        if (status == HrTypes.EmploymentStatus.ARCHIVED) {
            archive(employeeId);
            return;
        }
        if (!e.getStatus().isEmployed()) {
            throw new IllegalArgumentException("A separated employee cannot be re-activated here. "
                    + "Re-hire them as a new contract (Art. 118 rules on continuous service apply).");
        }
        HrTypes.EmploymentStatus old = e.getStatus();
        e.getProfile().setStatus(status);
        system.audit("UPDATE", e.getFormattedId(), "Status " + old.getLabel() + " -> " + status.getLabel()
                + (HrRecords.optional(reason).isEmpty() ? "" : ": " + reason));
        system.timeline(e, "Status", "Status changed to " + status.getLabel());
    }

    /**
     * Name: saveContract
     * Purpose: Creates or updates the employment contract.
     *
     * @param employeeId the employee
     * @param type contract type
     * @param start start date
     * @param end end date (fixed-term only)
     * @param probation probation months
     * @param notice notice days
     * @param jobTitle job title
     * @return the contract
     */
    public Contract saveContract(int employeeId, HrTypes.ContractType type, LocalDate start,
            LocalDate end, int probation, int notice, String jobTitle) {
        Employee e = edit(employeeId);
        EmployeeProfile p = e.getProfile();
        if (p.getHireDate() == null) {
            p.setEmployment(p.getJobTitle(), start);
        }
        Contract c = p.getContract();
        if (c == null) {
            c = new Contract(type, start, end, probation, notice, jobTitle, policy);
            p.setContract(c);
            system.audit("CREATE", e.getFormattedId(), "Contract created (" + type.getLabel() + ")");
            system.timeline(e, "Contract", type.getLabel() + " contract from " + HrDates.format(start));
        } else {
            c.update(type, start, end, probation, notice, jobTitle, policy);
            c.addAmendment(new HrRecords.ContractAmendment(HrDates.today(), "Contract terms edited",
                    system.getCurrentUserName()));
            p.setContract(c);
            system.audit("UPDATE", e.getFormattedId(), "Contract updated");
            system.timeline(e, "Contract", "Contract terms amended");
        }
        if (c.exceedsFixedTermLimit(policy)) {
            c.convertToIndefinite(system.getCurrentUserName());
            system.timeline(e, "Contract", "Converted to indefinite term (Art. 98)");
        }
        if (p.getStatus() == HrTypes.EmploymentStatus.ACTIVE && c.isInProbation(HrDates.today())) {
            p.setStatus(HrTypes.EmploymentStatus.PROBATION);
        } else if (p.getStatus() == HrTypes.EmploymentStatus.PROBATION && !c.isInProbation(HrDates.today())) {
            p.setStatus(HrTypes.EmploymentStatus.ACTIVE);
        }
        return c;
    }

    /**
     * Name: renewContract
     * Purpose: Renews a fixed-term contract to a new end date. Renewals
     * beyond the legal limit convert it to indefinite (Art. 98).
     *
     * @param employeeId the employee
     * @param newEnd new end date
     */
    public void renewContract(int employeeId, LocalDate newEnd) {
        Employee e = edit(employeeId);
        Contract c = e.getProfile().getContract();
        if (c == null) {
            throw new IllegalStateException("There is no contract to renew.");
        }
        c.renew(newEnd, system.getCurrentUserName(), policy);
        boolean converted = false;
        if (c.exceedsFixedTermLimit(policy)) {
            c.convertToIndefinite(system.getCurrentUserName());
            converted = true;
        }
        system.audit("UPDATE", e.getFormattedId(), "Contract renewed to " + HrDates.format(newEnd)
                + (converted ? " - converted to indefinite (Art. 98)" : ""));
        system.timeline(e, "Contract", converted ? "Contract converted to indefinite term (Art. 98)"
                : "Contract renewed until " + HrDates.format(newEnd));
    }

    /**
     * Name: addDocument
     * Purpose: Adds an identity or employment document.
     *
     * @param employeeId the employee
     * @param document the document
     */
    public void addDocument(int employeeId, HrRecords.EmployeeDocument document) {
        system.require(UserAccount.Permission.MANAGE_RECORDS);
        Employee e = system.findEmployeeOrThrow(employeeId);
        e.getProfile().addDocument(document);
        system.audit("CREATE", e.getFormattedId(), document.getType().getLabel() + " added");
        system.timeline(e, "Document", document.getType().getLabel() + " recorded"
                + (document.getExpiryDate() == null ? "" : ", expires " + HrDates.format(document.getExpiryDate())));
    }

    /**
     * Name: updateDocument
     * Purpose: Updates a document (e.g. after renewal).
     *
     * @param employeeId the employee
     * @param document the document
     * @param number number
     * @param issue issue date
     * @param expiry expiry date
     * @param attachment attachment path
     * @param notes notes
     */
    public void updateDocument(int employeeId, HrRecords.EmployeeDocument document, String number,
            LocalDate issue, LocalDate expiry, String attachment, String notes) {
        system.require(UserAccount.Permission.MANAGE_RECORDS);
        Employee e = system.findEmployeeOrThrow(employeeId);
        document.update(number, issue, expiry, attachment, notes);
        system.audit("UPDATE", e.getFormattedId(), document.getType().getLabel() + " updated");
        system.timeline(e, "Document", document.getType().getLabel() + " renewed/updated");
    }

    /**
     * Name: removeDocument
     * Purpose: Removes a document.
     *
     * @param employeeId the employee
     * @param document the document
     */
    public void removeDocument(int employeeId, HrRecords.EmployeeDocument document) {
        system.require(UserAccount.Permission.MANAGE_RECORDS);
        Employee e = system.findEmployeeOrThrow(employeeId);
        e.getProfile().removeDocument(document);
        system.audit("DELETE", e.getFormattedId(), document.getType().getLabel() + " removed");
    }

    /**
     * Name: addNote
     * Purpose: Adds an HR note.
     *
     * @param employeeId the employee
     * @param text note text
     * @param confidential true if only salary-cleared users may read it
     */
    public void addNote(int employeeId, String text, boolean confidential) {
        Employee e = edit(employeeId);
        e.getProfile().addNote(new HrRecords.HrNote(HrDates.now(), system.getCurrentUserName(),
                HrRecords.require(text, "Note"), confidential));
        system.audit("CREATE", e.getFormattedId(), (confidential ? "Confidential note" : "Note") + " added");
    }

    /**
     * Name: assignAsset
     * Purpose: Records a company asset issued to an employee.
     *
     * @param employeeId the employee
     * @param asset asset name
     * @param serial serial number
     * @param date date issued
     */
    public void assignAsset(int employeeId, String asset, String serial, LocalDate date) {
        Employee e = edit(employeeId);
        e.getProfile().addAsset(new HrRecords.AssetAssignment(asset, serial, date));
        system.audit("CREATE", e.getFormattedId(), "Asset issued: " + asset);
        system.timeline(e, "Asset", "Issued " + asset);
    }

    /**
     * Name: returnAsset
     * Purpose: Records the return of an asset.
     *
     * @param employeeId the employee
     * @param asset the asset
     * @param date return date
     * @param condition condition on return
     */
    public void returnAsset(int employeeId, HrRecords.AssetAssignment asset, LocalDate date,
            String condition) {
        Employee e = edit(employeeId);
        asset.markReturned(date, condition);
        system.audit("UPDATE", e.getFormattedId(), "Asset returned: " + asset.getAsset());
        system.timeline(e, "Asset", "Returned " + asset.getAsset());
    }

    /**
     * Name: addTraining
     * Purpose: Records completed training.
     *
     * @param employeeId the employee
     * @param course course
     * @param provider provider
     * @param completed completion date
     * @param expiry certificate expiry or null
     */
    public void addTraining(int employeeId, String course, String provider, LocalDate completed,
            LocalDate expiry) {
        Employee e = edit(employeeId);
        e.getProfile().addTraining(new HrRecords.TrainingRecord(course, provider, completed, expiry));
        system.audit("CREATE", e.getFormattedId(), "Training: " + course);
        system.timeline(e, "Training", "Completed " + course);
    }

    /**
     * Name: addReview
     * Purpose: Records a performance review.
     *
     * @param employeeId the employee
     * @param date review date
     * @param rating rating 1-5
     * @param comments comments
     */
    public void addReview(int employeeId, LocalDate date, int rating, String comments) {
        Employee e = edit(employeeId);
        e.getProfile().addReview(new HrRecords.PerformanceReview(date, rating,
                system.getCurrentUserName(), comments));
        system.audit("CREATE", e.getFormattedId(), "Performance review (" + rating + "/5)");
        system.timeline(e, "Performance", "Review rated " + rating + "/5");
    }

    /**
     * Name: addAdvance
     * Purpose: Records a loan or salary advance. The monthly recovery may
     * not exceed 10% of the wage (25% for a housing loan with written
     * consent) and no interest may be charged (Art. 44(a)).
     *
     * @param employeeId the employee
     * @param date date given
     * @param amount amount
     * @param instalment monthly recovery
     * @param housing true for a housing loan
     * @param consent written consent obtained
     */
    public void addAdvance(int employeeId, LocalDate date, double amount, double instalment,
            boolean housing, boolean consent) {
        system.require(UserAccount.Permission.MANAGE_PAYROLL);
        Employee e = system.findEmployeeOrThrow(employeeId);
        double gross = e.getMonthlyGross();
        double pct = policy.value(housing ? PolicySettings.HOUSING_LOAN_PCT : PolicySettings.LOAN_DEDUCTION_PCT);
        double existing = 0;
        for (HrRecords.SalaryAdvance a : e.getProfile().getAdvances()) {
            if (a.getOutstanding() > 0 && a.isHousingLoan() == housing) {
                existing += a.getMonthlyInstalment();
            }
        }
        if (gross > 0 && existing + instalment > gross * pct / 100.0 + 0.0005) {
            throw new IllegalArgumentException("Monthly recovery would be "
                    + PayrollManager.money(existing + instalment) + " BHD, above " + LegalRule.format(pct)
                    + "% of the wage (" + PayrollManager.money(gross * pct / 100.0) + " BHD) - Art. 44(a).");
        }
        e.getProfile().addAdvance(new HrRecords.SalaryAdvance(date, amount, instalment, housing, consent));
        system.audit("CREATE", e.getFormattedId(), (housing ? "Housing loan " : "Advance ")
                + PayrollManager.money(amount) + " BHD");
        system.timeline(e, "Payroll", (housing ? "Housing loan" : "Salary advance") + " recorded");
    }

    /**
     * Name: encashLeave
     * Purpose: Pays out part of the annual leave balance (Art. 59(c)
     * requires settlement at least every two years). The minimum leave
     * that must actually be taken each year is kept (Art. 59(a)).
     *
     * @param employeeId the employee
     * @param days days to pay out
     * @return the amount payable
     */
    public double encashLeave(int employeeId, double days) {
        system.require(UserAccount.Permission.MANAGE_PAYROLL);
        Employee e = system.findEmployeeOrThrow(employeeId);
        LeaveManager.LeaveBalance b = new LeaveManager(system).getAnnualBalance(e, HrDates.today());
        if (days <= 0 || days > b.getAvailable() + 1e-9) {
            throw new IllegalArgumentException("Enter between 0 and " + LegalRule.format(b.getAvailable())
                    + " days.");
        }
        double amount = Payslip.round(days * e.getStatutoryWageBase()
                / policy.value(PolicySettings.DAYS_PER_MONTH));
        e.getProfile().setLeaveSettlement(HrDates.today(), days);
        system.audit("UPDATE", e.getFormattedId(), "Leave encashed: " + LegalRule.format(days)
                + " days = " + PayrollManager.money(amount) + " BHD");
        system.timeline(e, "Leave", LegalRule.format(days) + " leave days paid out (Art. 59(c))");
        return amount;
    }

    /**
     * Name: archive
     * Purpose: Archives a separated employee. Records are kept for the
     * retention period (Art. 68) instead of being deleted.
     *
     * @param employeeId the employee
     */
    public void archive(int employeeId) {
        Employee e = edit(employeeId);
        e.getProfile().archive();
        system.audit("ARCHIVE", e.getFormattedId(), "Employee archived; retain until "
                + HrDates.format(system.getRetentionEnd(e)));
        system.timeline(e, "Status", "Record archived");
    }
}
