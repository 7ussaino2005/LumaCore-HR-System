package hrsystem;

import java.awt.BorderLayout;
import java.awt.Font;
import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import javax.swing.JButton;

/**
 * Name: PoliciesPanel
 * Purpose: GUI class for "HR Policies & Legal Settings": the configurable
 * rules engine. Every rule shows its category (statutory, employee right,
 * employer discretion, company policy, above statutory), value, legal
 * basis, source, verification status and date. Values can be changed
 * only within the statutory limits; rules that could not be confirmed
 * from an official source are flagged for manual review. Working time,
 * rest days, Ramadan dates and public holidays are also configured here.
 *
 * @author Hussain Alaskari
 * @version 3.0
 */
public class PoliciesPanel extends PagePanel {

    private static final long serialVersionUID = 1L;

    private final DataTable<LegalRule> rules = new DataTable<>(64, "Search rules, articles or descriptions...");
    private final DataTable<PublicHoliday> holidays = new DataTable<>(54, "Search holidays...");
    private final javax.swing.JPanel handbook = new javax.swing.JPanel();

    /**
     * Handbook topics: title, plain-English summary, and the rule keys whose
     * live values (and verification status) are shown under the topic.
     */
    private static final String[][] TOPICS = {
        {"Working Hours", "Normal working time, the limits the law allows, rest breaks and the shorter "
            + "hours during Ramadan. The attendance module uses these values to detect late arrivals, "
            + "long days and weeks over the limit.",
            "hours.daily,hours.weeklyMax,hours.dailyMax,hours.spreadMax,hours.breakMin,hours.ramadanDaily,"
            + "hours.ramadanWeekly,att.graceMinutes"},
        {"Overtime", "Extra hours are paid with a premium on top of the normal hourly wage. Payroll "
            + "calculates overtime automatically from attendance records.",
            "ot.dayPremium,ot.nightPremium,ot.nightStart,ot.nightEnd,ot.restDayPremium"},
        {"Annual Leave", "Every worker earns paid annual leave. Leave balances in the system follow these "
            + "values, so a balance can never be lower than the legal minimum.",
            "leave.annualDays,leave.annualAccrual,leave.annualWorkingDays,leave.annualMinTaken,"
            + "leave.settleYears,leave.emergencyYear,leave.emergencyTime"},
        {"Sick Leave", "Paid sick leave after the qualifying service, in three pay stages. Payroll applies "
            + "full pay, half pay and unpaid days in this order.",
            "leave.sickQualify,leave.sickFull,leave.sickHalf,leave.sickUnpaid,leave.sickAccumulation"},
        {"Maternity and Family Leave", "Maternity leave, child-care leave and leave for family events. "
            + "The leave module checks each request against these limits.",
            "leave.maternityPaid,leave.maternityUnpaid,leave.postnatal,leave.childCareMonths,"
            + "leave.childCareTimes,leave.paternity,leave.marriage,leave.bereavement,leave.iddahPaid,"
            + "leave.hajj,leave.hajjYears"},
        {"Public Holidays", "Official holidays are paid days off. A worker who works on a holiday receives "
            + "the premium below or a substitute day. The holiday list is managed in the Public Holidays "
            + "tab; Islamic holiday dates stay 'expected' until officially announced.",
            "ot.holidayPremium"},
        {"Wage Payment (WPS)", "Wages are paid at least once a month into the worker's bank account through "
            + "the Wages Protection System (WPS). The WPS file format depends on the company's bank and is "
            + "marked 'to be verified'. Deductions for loans and advances are capped.",
            "pay.daysPerMonth,pay.finalPayDays,pay.lateWagePct,pay.loanPct,pay.housingLoanPct"},
        {"End-of-Service Benefits", "Workers not covered by social insurance end-of-service contributions "
            + "receive an indemnity from the employer. Since 2024 expatriate end-of-service is paid through "
            + "SIO contributions (rates to be verified). Compensation applies when a contract is ended "
            + "without a valid reason.",
            "eos.firstYears,eos.rateFirst,eos.rateAfter,sio.eosFirst,sio.eosAfter,unfair.daysPerMonth,"
            + "unfair.minMonths,unfair.maxMonths"},
        {"Probation", "A new worker may be placed on probation once with the same employer. During "
            + "probation either side may end the contract with short notice.",
            "probation.maxMonths,probation.noticeDays"},
        {"Notice Period and Contracts", "An indefinite contract is ended with written notice. Fixed-term "
            + "contracts have a maximum total length; the offboarding module checks these rules before a "
            + "termination is recorded.",
            "notice.minDays,contract.fixedMaxYears,contract.rehireGap,contract.retirementAge"},
        {"Discipline and Grievances", "Penalties must follow a fair process: a written allegation, an "
            + "investigation, a decision within the time limits and the right to submit a grievance. "
            + "The discipline module enforces each deadline.",
            "disc.limitDays,disc.investigationDays,disc.afterProofDays,disc.grievanceDays,disc.fineMaxMonth,"
            + "disc.suspensionMax,disc.suspensionYear,disc.minorLift,disc.majorLift,abs.consecutive,"
            + "abs.intermittent"},
        {"Social Insurance and Bahrainisation", "Monthly contributions to the Social Insurance "
            + "Organization (SIO) and the company's Bahrainisation target. These figures come from "
            + "secondary sources and must be confirmed with SIO and LMRA.",
            "sio.bhEmployee,sio.bhEmployer,sio.expEmployee,sio.expEmployer,sio.wageCap,lmra.bahrainisation"}
    };

    /**
     * Name: PoliciesPanel Constructor
     * Purpose: Builds the page.
     *
     * @param navigator page navigator
     */
    public PoliciesPanel(PageNavigator navigator) {
        super(navigator, "HR Policies & Legal Settings");
        JButton time = gate(actionButton("Working Time", SidebarIcon.LIST, UITheme.ButtonStyle.SECONDARY),
                UserAccount.Permission.MANAGE_POLICIES);
        time.addActionListener(e -> workingTime());
        addAction(time);
        JButton hol = gate(actionButton("Add Holiday", SidebarIcon.PLUS, UITheme.ButtonStyle.PRIMARY),
                UserAccount.Permission.MANAGE_POLICIES);
        hol.addActionListener(e -> addHoliday());
        addAction(hol);
        JButton who = gate(actionButton("Acceptance", SidebarIcon.USERS, UITheme.ButtonStyle.SECONDARY),
                UserAccount.Permission.MANAGE_POLICIES);
        who.setToolTipText("See who accepted the policies, or ask everyone to read them again");
        who.addActionListener(e -> {
            String choice = AppDialog.choose(this, "Policy Acceptance", "What do you want to do?",
                    Arrays.asList("See who accepted", "Ask everyone to read the policies again"), "Choose...", "Continue");
            if ("See who accepted".equals(choice)) {
                acceptance();
            } else if (choice != null) {
                askAgain();
            }
        });
        addAction(who);
        accept.addActionListener(e -> {
            if (AppDialog.confirm(this, "Accept the Policies", "Do you confirm that you have read and understood the "
                    + "company policies on this page?", "Yes, I Accept", false, null, null)) {
                run("Accept the Policies", () -> workspace().acceptPolicies());
            }
        });
        addAction(accept);

        rules.setNoun("rules").setSearch(r -> r.getName() + " " + r.getArticle() + " " + r.getDescription() + " "
                + r.getKey());
        rules.textColumn("Rule", 300, LegalRule::getName, r -> r.getAppliesTo(), Comparator.comparing(LegalRule::getName));
        rules.column("Category", 170, (t, i, r) -> StyledTable.badgeCell(t, i, Badges.category(r.getCategory())),
                Comparator.comparing(LegalRule::getCategory), r -> r.getCategory().getLabel());
        rules.column("Value", 150, (t, i, r) -> StyledTable.textCell(t, i, null, r.getDisplayValue(),
                limits(r), r.isCustomised() ? UITheme.PRIMARY : UITheme.TEXT),
                null, LegalRule::getDisplayValue);
        rules.textColumn("Legal Basis", 170, LegalRule::getArticle, r -> r.getLaw().replace("Labour Law No. 36 of 2012", "Labour Law 36/2012"), Comparator.comparing(LegalRule::getArticle));
        rules.column("Verification", 150, (t, i, r) -> StyledTable.badgeCell(t, i, Badges.verification(r.getVerification())),
                Comparator.comparing(LegalRule::getVerification), r -> r.getVerification().getLabel()
                + (r.getVerifiedDate() == null ? "" : " " + r.getVerifiedDate()));
        rules.textColumn("Next review", 130, r -> workspace().getRuleReview(r) == null ? "-"
                : HrDates.format(workspace().getRuleReview(r)), r -> workspace().getDueReviews().contains(r.getKey())
                ? "Review is due" : null, null);
        JButton review = gate(rules.addFooterButton("Set Review Date", SidebarIcon.CALENDAR, this::reviewDate),
                UserAccount.Permission.MANAGE_POLICIES);
        review.setToolTipText("Choose when a legal rule must be checked again");
        rules.addFilter("All Categories", Arrays.asList(HrTypes.RuleCategory.values()), (r, c) -> r.getCategory() == c);
        rules.addFilter("Any Status", Arrays.asList(HrTypes.Verification.values()), (r, v) -> r.getVerification() == v);
        rules.onClick(this::editRule);
        gate(rules.addFooterButton("Compliance Matrix CSV", SidebarIcon.FILE, () -> Exporter.exportCsv(this, getSystem(),
                "Legal compliance matrix", matrix())), UserAccount.Permission.EXPORT);

        holidays.setNoun("holidays").setSearch(PublicHoliday::getName);
        holidays.textColumn("Date", 160, h -> HrDates.format(h.getDate()), h -> h.getDate().getDayOfWeek().toString(),
                Comparator.comparing(PublicHoliday::getDate));
        holidays.textColumn("Holiday", 320, PublicHoliday::getName, null, Comparator.comparing(PublicHoliday::getName));
        holidays.column("Status", 200, (t, i, h) -> StyledTable.badgeCell(t, i, h.isConfirmed()
                ? Badges.of("Confirmed", Badges.GREEN) : Badges.of("Expected - confirm date", Badges.AMBER)),
                null, h -> h.isConfirmed() ? "Confirmed" : "Expected");
        holidays.textColumn("Note", 340, h -> getSystem().getPolicy().isDayOff(h.getDate())
                ? "Falls on a rest day - give a replacement day (Art. 64)" : "Paid holiday (Art. 64)", null, null);
        holidays.onClick(this::holidayActions);

        FlatTabs tabs = new FlatTabs();
        tabs.addTab("Policy Handbook", scrollable(handbook));
        tabs.addTab("Rules Engine", rules);
        tabs.addTab("Public Holidays", holidays);
        getContent().add(tabs, BorderLayout.CENTER);
    }

    private final JButton accept = actionButton("I Accept", SidebarIcon.CHECK, UITheme.ButtonStyle.PRIMARY);

    private WorkspaceManager workspace() {
        return new WorkspaceManager(getSystem());
    }

    /** Publishes a policy change; every user must accept again. */
    private void askAgain() {
        FormDialog f = new FormDialog(this, "Ask Everyone to Read the Policies Again", 540);
        f.area("t", "What changed?", "", "This text is published in the news").onSave("Publish", null,
                form -> workspace().publishPolicies(form.getText("t")));
        if (f.open()) {
            getNavigator().dataChanged();
        }
    }

    /** Lists who accepted the current policies and who did not. */
    private void acceptance() {
        List<String> yes = new ArrayList<>();
        List<String> no = new ArrayList<>();
        for (UserAccount u : getSystem().getUsers()) {
            if (workspace().hasAcceptedPolicies(u)) {
                yes.add(u.getDisplayName() + "  -  " + HrDates.format(workspace().acceptedAt(u)));
            } else {
                no.add(u.getDisplayName());
            }
        }
        new DocumentTextDialog(this, "Policy Acceptance", yes.size() + " of " + (yes.size() + no.size())
                + " users accepted the current policies.\n\nACCEPTED\n" + String.join("\n", yes) + "\n\nNOT YET\n"
                + String.join("\n", no)).open();
    }

    private void reviewDate() {
        FormDialog f = new FormDialog(this, "Review Date of a Legal Rule", 560);
        f.combo("r", "Rule", new ArrayList<>(getSystem().getPolicy().getRules()), null)
                .date("d", "Check it again on", HrDates.today().plusMonths(6))
                .onSave("Save", null, form -> {
                    LegalRule r = form.getChoice("r");
                    if (r == null) {
                        throw new IllegalArgumentException("Choose a rule.");
                    }
                    workspace().setRuleReview(r, form.getDate("d"));
                });
        if (f.open()) {
            getNavigator().dataChanged();
        }
    }

    private static String limits(LegalRule r) {
        StringBuilder sb = new StringBuilder();
        if (r.getStatutoryMin() != null) {
            sb.append("min ").append(LegalRule.format(r.getStatutoryMin()));
        }
        if (r.getStatutoryMax() != null) {
            sb.append(sb.length() == 0 ? "" : ", ").append("max ").append(LegalRule.format(r.getStatutoryMax()));
        }
        if (r.isCustomised()) {
            sb.append(sb.length() == 0 ? "" : "  •  ").append("law: ").append(LegalRule.format(r.getStatutoryValue()));
        }
        return sb.length() == 0 ? null : sb.toString();
    }

    /**
     * Name: buildHandbook
     * Purpose: Builds the readable policy handbook. Every value comes from
     * the rules engine, so it always matches what the system applies.
     */
    private void buildHandbook() {
        handbook.removeAll();
        handbook.setOpaque(false);
        handbook.setLayout(new javax.swing.BoxLayout(handbook, javax.swing.BoxLayout.Y_AXIS));
        javax.swing.JLabel intro = new javax.swing.JLabel("<html><div style='width:760px'><b>LumaCore "
                + "Engineering - HR Policies</b><br>Based on the <b>Labour Law for the Private Sector "
                + "(Law No. 36 of 2012)</b>, Kingdom of Bahrain. Articles and values were checked against "
                + "the official text published by the Legislation &amp; Legal Opinion Commission "
                + "(lloc.gov.bh). Guidance: Ministry of Labour (mol.gov.bh). Values marked <b>To be "
                + "verified</b> could not be confirmed from an official source and must be checked "
                + "before use.</div></html>");
        intro.setFont(UITheme.font(Font.PLAIN, 14));
        intro.setForeground(UITheme.TEXT);
        intro.setOpaque(true);
        intro.setBackground(UITheme.SURFACE_MUTED);
        intro.setBorder(javax.swing.BorderFactory.createEmptyBorder(14, 16, 14, 16));
        intro.setAlignmentX(0f);
        handbook.add(intro);
        PolicySettings policy = getSystem().getPolicy();
        javax.swing.JPanel grid = new javax.swing.JPanel(new java.awt.GridLayout(0, 2, 16, 16));
        grid.setOpaque(false);
        grid.setAlignmentX(0f);
        grid.setBorder(javax.swing.BorderFactory.createEmptyBorder(16, 0, 16, 0));
        for (String[] topic : TOPICS) {
            javax.swing.JPanel body = new javax.swing.JPanel();
            body.setOpaque(false);
            body.setLayout(new javax.swing.BoxLayout(body, javax.swing.BoxLayout.Y_AXIS));
            javax.swing.JLabel text = new javax.swing.JLabel("<html><div style='width:360px;color:" + UITheme.html(UITheme.TEXT) + "'>"
                    + ModalDialog.escape(topic[1]) + "</div></html>");
            text.setFont(UITheme.font(Font.PLAIN, 13));
            text.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 0, 8, 0));
            body.add(text);
            for (String key : topic[2].split(",")) {
                LegalRule r = policy.getRule(key);
                if (r != null) {
                    body.add(ruleRow(r));
                }
            }
            if ("Public Holidays".equals(topic[0])) {
                int expected = 0;
                for (PublicHoliday h : policy.getHolidays()) {
                    if (!h.isConfirmed()) {
                        expected++;
                    }
                }
                body.add(infoRow(policy.getHolidays().size() + " holidays configured", expected
                        + " expected dates", expected > 0));
            }
            if (topic[0].startsWith("Wage")) {
                body.add(infoRow("WPS file layout", "Bank-specific", true));
            }
            grid.add(card(topic[0], body));
        }
        handbook.add(grid);
    }

    private javax.swing.JComponent ruleRow(LegalRule r) {
        boolean verified = r.getVerification() == HrTypes.Verification.VERIFIED;
        String article = r.getArticle() == null || r.getArticle().equals("-") ? r.getCategory().getLabel()
                : r.getArticle();
        javax.swing.JPanel row = infoRow(r.getName(), r.getDisplayValue() + "   •   " + article, !verified);
        row.setToolTipText(r.getDescription());
        row.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        EasyClick.highlight(row);
        EasyClick.on(row, e -> {
            editRule(r);
        });
        return row;
    }

    private static javax.swing.JPanel infoRow(String name, String value, boolean toVerify) {
        javax.swing.JPanel row = new javax.swing.JPanel(new BorderLayout(10, 0));
        row.setOpaque(false);
        row.setBorder(javax.swing.BorderFactory.createCompoundBorder(
                javax.swing.BorderFactory.createMatteBorder(1, 0, 0, 0, UITheme.BORDER),
                javax.swing.BorderFactory.createEmptyBorder(9, 4, 9, 4)));
        javax.swing.JLabel left = new javax.swing.JLabel("<html><b>" + ModalDialog.escape(name)
                + "</b><br><span style='color:" + UITheme.html(UITheme.TEXT_MUTED) + "'>" + ModalDialog.escape(value) + "</span></html>");
        left.setFont(UITheme.font(Font.PLAIN, 13));
        left.setForeground(UITheme.TEXT);
        row.add(left, BorderLayout.CENTER);
        javax.swing.JPanel badge = new javax.swing.JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 0, 4));
        badge.setOpaque(false);
        badge.add(toVerify ? Badges.of("To be verified", Badges.AMBER) : Badges.of("Verified", Badges.GREEN));
        row.add(badge, BorderLayout.EAST);
        row.setAlignmentX(0f);
        row.setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE, 56));
        return row;
    }

    @Override
    public void refresh() {
        buildHandbook();
        accept.setVisible(getSystem().getCurrentUser() != null
                && !workspace().hasAcceptedPolicies(getSystem().getCurrentUser()));
        handbook.revalidate();
        handbook.repaint();
        List<LegalRule> list = new ArrayList<>(getSystem().getPolicy().getRules());
        rules.setRows(list);
        holidays.setRows(getSystem().getPolicy().getHolidays());
        setTitle("HR Policies  •  " + getSystem().getPolicy().countNeedingReview()
                + " need review");
    }

    private void editRule(LegalRule r) {
        boolean canEdit = can(UserAccount.Permission.MANAGE_POLICIES);
        FormDialog f = new FormDialog(this, r.getName(), 640);
        f.note(r.getDescription())
                .note("Legal basis: " + r.getLaw() + ", " + r.getArticle() + "\nSource: " + r.getSource()
                        + "\nApplies to: " + r.getAppliesTo() + "\nEffective: " + HrDates.format(r.getEffectiveDate())
                        + "   Verified: " + HrDates.format(r.getVerifiedDate()) + " (" + r.getVerification().getLabel()
                        + ")\nMethod: " + r.getMethod() + (r.getReviewNote() == null || r.getReviewNote().isEmpty() ? ""
                        : "\nReview note: " + r.getReviewNote()));
        if (!canEdit) {
            f.onSave("Close", null, form -> { });
            f.open();
            return;
        }
        f.number("v", "Value (" + r.getUnit() + ")" + (limits(r) == null ? "" : " - " + limits(r)), r.getValue())
                .check("ver", "I have confirmed this rule against the official source", false)
                .text("note", "Verification note", "", "e.g. Checked SIO circular dated ...")
                .onSave("Save", null, form -> {
                    double v = form.getNumber("v");
                    if (v != r.getValue()) {
                        String old = r.getDisplayValue();
                        r.setValue(v);
                        getSystem().audit("UPDATE", "RULE " + r.getKey(), r.getName() + ": " + old + " -> "
                                + r.getDisplayValue());
                    }
                    if (form.isChecked("ver")) {
                        if (form.getText("note").isEmpty()) {
                            throw new IllegalArgumentException("Enter how and where you verified the rule.");
                        }
                        r.markVerified(HrDates.today(), form.getText("note") + " (by " + getSystem().getCurrentUserName() + ")");
                        getSystem().audit("APPROVE", "RULE " + r.getKey(), "Marked verified: " + form.getText("note"));
                    }
                });
        if (f.open()) {
            getNavigator().dataChanged();
        }
    }

    private void workingTime() {
        PolicySettings p = getSystem().getPolicy();
        FormDialog f = new FormDialog(this, "Working Time & Calendar", 580);
        f.time("start", "Work starts", p.getWorkStart())
                .time("end", "Work ends", p.getWorkEnd())
                .combo("rest", "Weekly rest day", Arrays.asList(DayOfWeek.values()), p.getRestDay())
                .combo("second", "Second day off (company policy)", Arrays.asList(DayOfWeek.values()), p.getSecondDayOff())
                .date("rs", "Ramadan starts", p.getRamadanStart())
                .date("re", "Ramadan ends", p.getRamadanEnd())
                .note("Max 8 hours a day / 48 a week (Art. 51(a)); Ramadan 6 hours a day / 36 a week for Muslim "
                        + "workers (Art. 51(b)); at least a 30-minute break (Art. 52). Friday is the weekly rest day "
                        + "unless replaced for some workers (Art. 57(a)). Ramadan dates follow the official announcement.")
                .onSave("Save", null, form -> {
                    getSystem().require(UserAccount.Permission.MANAGE_POLICIES);
                    p.setWorkingHours(form.getTime("start"), form.getTime("end"));
                    p.setDaysOff(form.getChoice("rest"), form.getChoice("second"));
                    p.setRamadan(form.getOptionalDate("rs"), form.getOptionalDate("re"));
                    getSystem().audit("UPDATE", "POLICY", "Working time " + p.getWorkStart() + "-" + p.getWorkEnd()
                            + ", rest day " + p.getRestDay());
                });
        if (f.open()) {
            getNavigator().dataChanged();
        }
    }

    private void addHoliday() {
        FormDialog f = new FormDialog(this, "Add Public Holiday", 500);
        f.date("d", "Date", null).text("n", "Name", "", "e.g. Eid Al Fitr")
                .check("c", "Date officially confirmed (Cabinet / Ministry announcement)", false)
                .onSave("Add", null, form -> {
                    getSystem().require(UserAccount.Permission.MANAGE_POLICIES);
                    PublicHoliday h = new PublicHoliday(form.getDate("d"), HrRecords.require(form.getText("n"), "Name"),
                            form.isChecked("c"));
                    getSystem().getPolicy().addHoliday(h);
                    getSystem().audit("CREATE", "HOLIDAY", h.getName() + " " + HrDates.format(h.getDate()));
                });
        if (f.open()) {
            getNavigator().dataChanged();
        }
    }

    private void holidayActions(PublicHoliday h) {
        if (!can(UserAccount.Permission.MANAGE_POLICIES)) {
            return;
        }
        String choice = AppDialog.choose(this, h.getName(), HrDates.format(h.getDate()) + (h.isConfirmed()
                ? " (confirmed)" : " (expected date)"), Arrays.asList(h.isConfirmed() ? "Mark as expected"
                : "Mark as confirmed", "Remove"), "Choose an action...", "Continue");
        if ("Remove".equals(choice)) {
            run("Remove Holiday", () -> {
                getSystem().getPolicy().removeHoliday(h);
                getSystem().audit("DELETE", "HOLIDAY", h.getName());
            });
        } else if (choice != null) {
            run("Holiday", () -> {
                getSystem().getPolicy().removeHoliday(h);
                getSystem().getPolicy().addHoliday(new PublicHoliday(h.getDate(), h.getName(), !h.isConfirmed()));
                getSystem().audit("UPDATE", "HOLIDAY", h.getName() + (h.isConfirmed() ? " unconfirmed" : " confirmed"));
            });
        }
    }

    private List<String[]> matrix() {
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[] {"Rule", "Category", "Applies to", "Law", "Article", "Source", "Value", "Statutory value",
            "Verification", "Verified on", "System feature / method", "Review note"});
        for (LegalRule r : getSystem().getPolicy().getRules()) {
            rows.add(new String[] {r.getName(), r.getCategory().getLabel(), r.getAppliesTo(), r.getLaw(), r.getArticle(),
                r.getSource(), r.getDisplayValue(), LegalRule.format(r.getStatutoryValue()), r.getVerification().getLabel(),
                HrDates.format(r.getVerifiedDate()), r.getMethod(), r.getReviewNote() == null ? "" : r.getReviewNote()});
        }
        return rows;
    }
}
