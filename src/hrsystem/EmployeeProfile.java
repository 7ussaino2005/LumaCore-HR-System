package hrsystem;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Name: EmployeeProfile
 * Purpose: Business-domain class holding the extended HR file of an
 * employee required by Art. 68 of the Labour Law: identity (CPR,
 * nationality, date of birth), contact and bank details, employment
 * status, contract, allowances, emergency contact, documents, timeline,
 * salary history, notes, assets, training, performance reviews and
 * salary advances. It is attached to an Employee so the original
 * employee data and file format remain compatible.
 *
 * @author Hussain Alaskari
 * @version 3.0
 */
public class EmployeeProfile implements Serializable {

    private static final long serialVersionUID = 1L;

    private String cpr = "";
    private LocalDate dateOfBirth;
    private HrTypes.Nationality nationality;
    private String countryOfNationality = "";
    private Boolean muslimProvisions;
    private String phone = "";
    private String email = "";
    private String bankName = "";
    private String iban = "";
    private String jobTitle = "";
    private LocalDate hireDate;
    private HrTypes.EmploymentStatus status = HrTypes.EmploymentStatus.ACTIVE;
    private LocalDate statusSince;
    private double housingAllowance;
    private double transportAllowance;
    private double socialAllowance;
    private double otherAllowance;
    private String emergencyName = "";
    private String emergencyRelation = "";
    private String emergencyPhone = "";
    private Contract contract;
    private LocalDate leaveSettledUntil;
    private double leaveDaysEncashed;
    private boolean hajjTakenElsewhere;
    private LocalDate separationDate;
    private HrTypes.SeparationType separationType;
    private LocalDate archivedDate;
    private final ArrayList<HrRecords.EmployeeDocument> documents = new ArrayList<>();
    private final ArrayList<HrRecords.TimelineEvent> timeline = new ArrayList<>();
    private final ArrayList<HrRecords.SalaryChange> salaryHistory = new ArrayList<>();
    private final ArrayList<HrRecords.HrNote> notes = new ArrayList<>();
    private final ArrayList<HrRecords.AssetAssignment> assets = new ArrayList<>();
    private final ArrayList<HrRecords.TrainingRecord> trainings = new ArrayList<>();
    private final ArrayList<HrRecords.PerformanceReview> reviews = new ArrayList<>();
    private final ArrayList<HrRecords.SalaryAdvance> advances = new ArrayList<>();

    /**
     * Name: EmployeeProfile Constructor
     * Purpose: Creates an empty profile; details are added later.
     */
    public EmployeeProfile() {
    }

    // ---- Validation ---------------------------------------------------------

    /**
     * Name: checkCpr
     * Purpose: Validates a CPR number (9 digits) if present.
     *
     * @param value the CPR text
     * @return null if valid or empty, otherwise the problem
     */
    public static String checkCpr(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        return value.trim().matches("\\d{9}") ? null : "A CPR number must have exactly 9 digits.";
    }

    /**
     * Name: checkEmail
     * Purpose: Validates an e-mail address if present.
     *
     * @param value the e-mail text
     * @return null if valid or empty, otherwise the problem
     */
    public static String checkEmail(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        return value.trim().matches("[^@\\s]+@[^@\\s]+\\.[A-Za-z]{2,}") ? null
                : "Enter a valid e-mail address, e.g. name@company.bh.";
    }

    /**
     * Name: checkPhone
     * Purpose: Validates a phone number if present (digits, spaces, + and -).
     *
     * @param value the phone text
     * @return null if valid or empty, otherwise the problem
     */
    public static String checkPhone(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        String digits = value.replaceAll("[\\s+-]", "");
        return digits.matches("\\d{8,15}") ? null
                : "Enter a valid phone number (8 to 15 digits), e.g. +973 3333 4444.";
    }

    /**
     * Name: checkIban
     * Purpose: Validates a Bahraini IBAN (BH + 2 digits + 18 characters)
     * using the ISO 13616 check digits.
     *
     * @param value the IBAN text
     * @return null if valid or empty, otherwise the problem
     */
    public static String checkIban(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        String iban = value.replaceAll("\\s", "").toUpperCase();
        if (!iban.matches("BH\\d{2}[A-Z]{4}[A-Z0-9]{14}")) {
            return "A Bahraini IBAN has 22 characters: BH, 2 digits, a 4-letter bank code "
                    + "and 14 account characters.";
        }
        String rearranged = iban.substring(4) + iban.substring(0, 4);
        StringBuilder digits = new StringBuilder();
        for (char ch : rearranged.toCharArray()) {
            digits.append(Character.isDigit(ch) ? String.valueOf(ch - '0')
                    : String.valueOf(ch - 'A' + 10));
        }
        int mod = 0;
        for (int i = 0; i < digits.length(); i++) {
            mod = (mod * 10 + (digits.charAt(i) - '0')) % 97;
        }
        return mod == 1 ? null : "The IBAN check digits are not valid.";
    }

    /**
     * Name: checkAllowance
     * Purpose: Validates an allowance amount.
     *
     * @param amount the amount in BHD
     * @return null if valid, otherwise the problem
     */
    public static String checkAllowance(double amount) {
        if (Double.isNaN(amount) || amount < 0 || amount > 100000) {
            return "Allowances must be between 0 and 100,000 BHD.";
        }
        return null;
    }

    // ---- Updates -----------------------------------------------------------

    /**
     * Name: setPersonal
     * Purpose: Changes identity details after validation.
     *
     * @param cpr CPR number (9 digits) or empty
     * @param dateOfBirth date of birth or null
     * @param nationality nationality group or null
     * @param country country of nationality
     * @param muslim eligibility for Muslim-specific provisions, or null if
     * not declared (sensitive data - collected only with consent)
     * @throws IllegalArgumentException if a value is invalid
     */
    public void setPersonal(String cpr, LocalDate dateOfBirth,
            HrTypes.Nationality nationality, String country, Boolean muslim) {
        String error = checkCpr(cpr);
        if (error != null) {
            throw new IllegalArgumentException(error);
        }
        if (dateOfBirth != null) {
            int age = HrDates.age(dateOfBirth, HrDates.today());
            if (age < 15) {
                throw new IllegalArgumentException(
                        "Employment of persons under 15 is prohibited (Art. 24).");
            }
            if (age > 100) {
                throw new IllegalArgumentException("Check the date of birth.");
            }
        }
        this.cpr = HrRecords.optional(cpr);
        this.dateOfBirth = dateOfBirth;
        this.nationality = nationality;
        this.countryOfNationality = HrRecords.optional(country);
        this.muslimProvisions = muslim;
    }

    /**
     * Name: setContact
     * Purpose: Changes contact, bank and emergency details after validation.
     *
     * @param phone phone number
     * @param email e-mail address
     * @param bankName bank name
     * @param iban IBAN (Bahraini)
     * @param emergencyName emergency contact name
     * @param emergencyRelation relationship
     * @param emergencyPhone emergency phone
     * @throws IllegalArgumentException if a value is invalid
     */
    public void setContact(String phone, String email, String bankName, String iban,
            String emergencyName, String emergencyRelation, String emergencyPhone) {
        String error = checkPhone(phone);
        if (error == null) {
            error = checkEmail(email);
        }
        if (error == null) {
            error = checkIban(iban);
        }
        if (error == null && checkPhone(emergencyPhone) != null) {
            error = "Emergency contact: " + checkPhone(emergencyPhone);
        }
        if (error != null) {
            throw new IllegalArgumentException(error);
        }
        this.phone = HrRecords.optional(phone);
        this.email = HrRecords.optional(email);
        this.bankName = HrRecords.optional(bankName);
        this.iban = HrRecords.optional(iban).replaceAll("\\s", "").toUpperCase();
        this.emergencyName = HrRecords.optional(emergencyName);
        this.emergencyRelation = HrRecords.optional(emergencyRelation);
        this.emergencyPhone = HrRecords.optional(emergencyPhone);
    }

    /**
     * Name: setAllowances
     * Purpose: Changes the monthly allowances.
     *
     * @param housing housing allowance
     * @param transport transport allowance
     * @param social social allowance (counts towards EOSB base, Art. 47)
     * @param other other allowances
     * @throws IllegalArgumentException if an amount is invalid
     */
    public void setAllowances(double housing, double transport, double social, double other) {
        for (double a : new double[] {housing, transport, social, other}) {
            String error = checkAllowance(a);
            if (error != null) {
                throw new IllegalArgumentException(error);
            }
        }
        this.housingAllowance = housing;
        this.transportAllowance = transport;
        this.socialAllowance = social;
        this.otherAllowance = other;
    }

    /**
     * Name: setEmployment
     * Purpose: Changes the job title and hire date.
     *
     * @param jobTitle job title
     * @param hireDate hire date or null
     * @throws IllegalArgumentException if the hire date is in the future
     * by more than a year
     */
    public void setEmployment(String jobTitle, LocalDate hireDate) {
        if (hireDate != null && hireDate.isAfter(HrDates.today().plusYears(1))) {
            throw new IllegalArgumentException("The hire date is too far in the future.");
        }
        this.jobTitle = HrRecords.optional(jobTitle);
        this.hireDate = hireDate;
    }

    /**
     * Name: setStatus
     * Purpose: Changes the employment status.
     *
     * @param status the new status
     * @throws NullPointerException if status is null
     */
    public void setStatus(HrTypes.EmploymentStatus status) {
        if (status == null) {
            throw new NullPointerException("Status cannot be null.");
        }
        if (status != this.status) {
            this.status = status;
            this.statusSince = HrDates.today();
        }
    }

    /**
     * Name: setContract
     * Purpose: Attaches the employment contract.
     *
     * @param contract the contract, or null
     */
    public void setContract(Contract contract) {
        this.contract = contract;
        if (contract != null && hireDate == null) {
            hireDate = contract.getStartDate();
        }
        if (contract != null && !contract.getJobTitle().isEmpty()) {
            jobTitle = contract.getJobTitle();
        }
    }

    /**
     * Name: setLeaveSettlement
     * Purpose: Records that the leave balance was settled (Art. 59(c)).
     *
     * @param until date up to which leave was settled
     * @param encashedDays days paid in cash
     */
    public void setLeaveSettlement(LocalDate until, double encashedDays) {
        this.leaveSettledUntil = until;
        this.leaveDaysEncashed += Math.max(0, encashedDays);
    }

    /**
     * Name: setHajjTakenElsewhere
     * Purpose: Records that Hajj leave was already taken with another
     * employer (Art. 67).
     *
     * @param value true if taken elsewhere
     */
    public void setHajjTakenElsewhere(boolean value) {
        this.hajjTakenElsewhere = value;
    }

    /**
     * Name: recordSeparation
     * Purpose: Records the end of employment.
     *
     * @param date last working day
     * @param type separation type
     */
    public void recordSeparation(LocalDate date, HrTypes.SeparationType type) {
        this.separationDate = date;
        this.separationType = type;
        setStatus(HrTypes.EmploymentStatus.TERMINATED);
    }

    /**
     * Name: archive
     * Purpose: Archives the record after separation.
     *
     * @throws IllegalStateException if the employee has not separated
     */
    public void archive() {
        if (status.isEmployed()) {
            throw new IllegalStateException("Only separated employees can be archived.");
        }
        status = HrTypes.EmploymentStatus.ARCHIVED;
        archivedDate = HrDates.today();
    }

    // ---- Collections -----------------------------------------------------------

    /**
     * Name: addDocument
     * Purpose: Adds a document.
     *
     * @param document the document
     * @throws NullPointerException if document is null
     */
    public void addDocument(HrRecords.EmployeeDocument document) {
        if (document == null) {
            throw new NullPointerException("Document cannot be null.");
        }
        documents.add(document);
    }

    /**
     * Name: removeDocument
     * Purpose: Removes a document.
     *
     * @param document the document
     */
    public void removeDocument(HrRecords.EmployeeDocument document) {
        documents.remove(document);
    }

    /**
     * Name: findDocument
     * Purpose: Finds the latest document of a type.
     *
     * @param type document type
     * @return the document or null
     */
    public HrRecords.EmployeeDocument findDocument(HrTypes.DocumentType type) {
        HrRecords.EmployeeDocument found = null;
        for (HrRecords.EmployeeDocument d : documents) {
            if (d.getType() == type && (found == null || (d.getExpiryDate() != null
                    && (found.getExpiryDate() == null
                    || d.getExpiryDate().isAfter(found.getExpiryDate()))))) {
                found = d;
            }
        }
        return found;
    }

    /**
     * Name: addEvent
     * Purpose: Adds a timeline event.
     *
     * @param event the event
     */
    public void addEvent(HrRecords.TimelineEvent event) {
        if (event != null) {
            timeline.add(event);
        }
    }

    /**
     * Name: addSalaryChange
     * Purpose: Adds a salary change record.
     *
     * @param change the change
     */
    public void addSalaryChange(HrRecords.SalaryChange change) {
        if (change != null) {
            salaryHistory.add(change);
        }
    }

    /**
     * Name: addNote
     * Purpose: Adds an HR note.
     *
     * @param note the note
     */
    public void addNote(HrRecords.HrNote note) {
        if (note != null) {
            notes.add(note);
        }
    }

    /**
     * Name: addAsset
     * Purpose: Adds an asset assignment.
     *
     * @param asset the asset
     */
    public void addAsset(HrRecords.AssetAssignment asset) {
        if (asset != null) {
            assets.add(asset);
        }
    }

    /**
     * Name: addTraining
     * Purpose: Adds a training record.
     *
     * @param training the training record
     */
    public void addTraining(HrRecords.TrainingRecord training) {
        if (training != null) {
            trainings.add(training);
        }
    }

    /**
     * Name: addReview
     * Purpose: Adds a performance review.
     *
     * @param review the review
     */
    public void addReview(HrRecords.PerformanceReview review) {
        if (review != null) {
            reviews.add(review);
        }
    }

    /**
     * Name: addAdvance
     * Purpose: Adds a salary advance.
     *
     * @param advance the advance
     */
    public void addAdvance(HrRecords.SalaryAdvance advance) {
        if (advance != null) {
            advances.add(advance);
        }
    }

    // ---- Getters ---------------------------------------------------------------

    /** @return CPR number */
    public String getCpr() {
        return cpr;
    }

    /** @return date of birth or null */
    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    /** @return nationality group or null */
    public HrTypes.Nationality getNationality() {
        return nationality;
    }

    /** @return country of nationality */
    public String getCountryOfNationality() {
        return countryOfNationality;
    }

    /** @return Muslim-provision eligibility or null if not declared */
    public Boolean getMuslimProvisions() {
        return muslimProvisions;
    }

    /** @return true only if eligibility was declared */
    public boolean isMuslimProvisions() {
        return Boolean.TRUE.equals(muslimProvisions);
    }

    /** @return phone */
    public String getPhone() {
        return phone;
    }

    /** @return e-mail */
    public String getEmail() {
        return email;
    }

    /** @return bank name */
    public String getBankName() {
        return bankName;
    }

    /** @return IBAN */
    public String getIban() {
        return iban;
    }

    /** @return job title */
    public String getJobTitle() {
        return jobTitle;
    }

    /** @return hire date or null */
    public LocalDate getHireDate() {
        return hireDate;
    }

    /** @return employment status */
    public HrTypes.EmploymentStatus getStatus() {
        return status;
    }

    /** @return date the status last changed, or null */
    public LocalDate getStatusSince() {
        return statusSince;
    }

    /** @return housing allowance */
    public double getHousingAllowance() {
        return housingAllowance;
    }

    /** @return transport allowance */
    public double getTransportAllowance() {
        return transportAllowance;
    }

    /** @return social allowance */
    public double getSocialAllowance() {
        return socialAllowance;
    }

    /** @return other allowances */
    public double getOtherAllowance() {
        return otherAllowance;
    }

    /** @return total monthly allowances */
    public double getTotalAllowances() {
        return housingAllowance + transportAllowance + socialAllowance + otherAllowance;
    }

    /** @return emergency contact name */
    public String getEmergencyName() {
        return emergencyName;
    }

    /** @return emergency contact relation */
    public String getEmergencyRelation() {
        return emergencyRelation;
    }

    /** @return emergency contact phone */
    public String getEmergencyPhone() {
        return emergencyPhone;
    }

    /** @return the contract or null */
    public Contract getContract() {
        return contract;
    }

    /** @return date up to which leave was settled, or null */
    public LocalDate getLeaveSettledUntil() {
        return leaveSettledUntil;
    }

    /** @return leave days paid in cash */
    public double getLeaveDaysEncashed() {
        return leaveDaysEncashed;
    }

    /** @return true if Hajj leave was taken with another employer */
    public boolean isHajjTakenElsewhere() {
        return hajjTakenElsewhere;
    }

    /** @return separation date or null */
    public LocalDate getSeparationDate() {
        return separationDate;
    }

    /** @return separation type or null */
    public HrTypes.SeparationType getSeparationType() {
        return separationType;
    }

    /** @return archive date or null */
    public LocalDate getArchivedDate() {
        return archivedDate;
    }

    /** @return read-only documents */
    public List<HrRecords.EmployeeDocument> getDocuments() {
        return Collections.unmodifiableList(documents);
    }

    /** @return read-only timeline, newest first */
    public List<HrRecords.TimelineEvent> getTimeline() {
        ArrayList<HrRecords.TimelineEvent> copy = new ArrayList<>(timeline);
        copy.sort((a, b) -> b.getTime().compareTo(a.getTime()));
        return Collections.unmodifiableList(copy);
    }

    /** @return read-only salary history */
    public List<HrRecords.SalaryChange> getSalaryHistory() {
        return Collections.unmodifiableList(salaryHistory);
    }

    /** @return read-only notes */
    public List<HrRecords.HrNote> getNotes() {
        return Collections.unmodifiableList(notes);
    }

    /** @return read-only assets */
    public List<HrRecords.AssetAssignment> getAssets() {
        return Collections.unmodifiableList(assets);
    }

    /** @return read-only training */
    public List<HrRecords.TrainingRecord> getTrainings() {
        return Collections.unmodifiableList(trainings);
    }

    /** @return read-only reviews */
    public List<HrRecords.PerformanceReview> getReviews() {
        return Collections.unmodifiableList(reviews);
    }

    /** @return read-only advances */
    public List<HrRecords.SalaryAdvance> getAdvances() {
        return Collections.unmodifiableList(advances);
    }

    /**
     * Name: getOutstandingAdvances
     * Purpose: Total outstanding balance of advances and loans.
     *
     * @return BHD outstanding
     */
    public double getOutstandingAdvances() {
        double total = 0;
        for (HrRecords.SalaryAdvance a : advances) {
            total += a.getOutstanding();
        }
        return total;
    }

    /**
     * Name: getUnreturnedAssets
     * Purpose: Counts assets not yet returned.
     *
     * @return number of assets
     */
    public int getUnreturnedAssets() {
        int count = 0;
        for (HrRecords.AssetAssignment a : assets) {
            if (!a.isReturned()) {
                count++;
            }
        }
        return count;
    }

    /**
     * Name: getCompleteness
     * Purpose: Percentage of key profile fields that are filled in.
     *
     * @return 0 to 100
     */
    public int getCompleteness() {
        int filled = 0;
        Object[] fields = {cpr.isEmpty() ? null : cpr, dateOfBirth, nationality, hireDate,
            jobTitle.isEmpty() ? null : jobTitle, phone.isEmpty() ? null : phone,
            emergencyName.isEmpty() ? null : emergencyName, contract,
            iban.isEmpty() ? null : iban, documents.isEmpty() ? null : documents};
        for (Object f : fields) {
            if (f != null) {
                filled++;
            }
        }
        return filled * 100 / fields.length;
    }
}
