package hrsystem;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * Name: PayrollRunPanel
 * Purpose: GUI class for monthly payroll: prepare (calculate) the payroll
 * of a month, review payslips with overtime, premiums, lawful deductions
 * and social insurance, add bonuses, approve (with segregation of duties),
 * mark as paid, export the WPS salary file and payslips as PDF. Salary
 * data is only shown to users with the salary permission; self-service
 * users see their own payslips.
 *
 * @author Hussain Alaskari
 * @version 3.0
 */
public class PayrollRunPanel extends PagePanel {

    private static final long serialVersionUID = 1L;

    private final DataTable<Payslip> slips = new DataTable<>(58, "Search payslips...");
    private final StatCard gross = new StatCard("Gross Pay", SidebarIcon.PAYROLL, UITheme.PRIMARY, null);
    private final StatCard deductions = new StatCard("Deductions", SidebarIcon.TRASH, UITheme.DANGER, null);
    private final StatCard net = new StatCard("Net Pay (WPS)", SidebarIcon.CHECK, UITheme.SUCCESS, null);
    private final StatCard cost = new StatCard("Employer Cost", SidebarIcon.DEPARTMENTS, new Color(124, 58, 237), null);
    private final JLabel monthLabel = UITheme.label("", Font.BOLD, 18, UITheme.TEXT);
    private final JLabel statusLabel = new JLabel();
    private final JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
    private YearMonth month = YearMonth.from(HrDates.today()).minusMonths(1);

    /**
     * Name: PayrollRunPanel Constructor
     * Purpose: Builds the page.
     *
     * @param navigator page navigator
     */
    public PayrollRunPanel(PageNavigator navigator) {
        super(navigator, "Monthly Payroll");
        slips.setNoun("payslips").setSearch(s -> s.getEmployeeName() + " " + s.getDepartmentName());
        slips.textColumn("Employee", 210, Payslip::getEmployeeName, s -> s.getDepartmentName() + "  •  "
                + s.getNationality(), Comparator.comparing(Payslip::getEmployeeName));
        slips.textColumn("Basic + Allowances", 150, s -> money(s.getBasic() + s.getAllowances()),
                s -> "Basic " + money(s.getBasic()), Comparator.comparingDouble(s -> s.getBasic() + s.getAllowances()));
        slips.textColumn("Overtime / Premium", 140, s -> money(s.getOvertimePay() + s.getHolidayPay()),
                s -> LegalRule.format(s.getOvertimeHours()) + " h OT", Comparator.comparingDouble(Payslip::getOvertimePay));
        slips.textColumn("Deductions", 140, s -> money(s.getTotalDeductions()), s -> "SIO " + money(s.getSioEmployee()),
                Comparator.comparingDouble(Payslip::getTotalDeductions));
        slips.column("Net Pay", 140, (t, r, s) -> StyledTable.textCell(t, r, null, money(s.getNet()),
                s.getIban().isEmpty() ? "No IBAN!" : "WPS", s.getIban().isEmpty() ? UITheme.DANGER : UITheme.TEXT),
                Comparator.comparingDouble(Payslip::getNet), s -> money(s.getNet()));
        slips.column("Notes", 120, (t, r, s) -> s.getNotes().isEmpty()
                ? StyledTable.textCell(t, r, null, "-", null, UITheme.TEXT_MUTED)
                : StyledTable.badgeCell(t, r, Badges.of(s.getNotes().size() + " note(s)", Badges.BLUE)),
                null, s -> String.join(" | ", s.getNotes()));
        slips.onClick(this::openSlip);
        gate(slips.addFooterButton("Export CSV", SidebarIcon.FILE, () -> Exporter.exportCsv(this, getSystem(),
                "Payroll " + month, slips.exportRows())), UserAccount.Permission.EXPORT);
        gate(slips.addFooterButton("Payroll PDF", SidebarIcon.FILE, this::exportPdf), UserAccount.Permission.EXPORT);
        gate(slips.addFooterButton("Compare With Last Month", SidebarIcon.SEARCH, this::compare),
                UserAccount.Permission.VIEW_SALARY);
        gate(slips.addFooterButton("Salary Advance", SidebarIcon.PLUS, () -> EmployeeRecordPanel.advance(this,
                getNavigator(), null)), UserAccount.Permission.MANAGE_PAYROLL);
        gate(slips.addFooterButton("WPS File", SidebarIcon.FILE, this::exportWps), UserAccount.Permission.EXPORT);

        JPanel top = new JPanel(new BorderLayout(0, 14));
        top.setOpaque(false);
        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);
        JButton prev = UITheme.button("<", UITheme.ButtonStyle.OUTLINE);
        prev.addActionListener(e -> {
            month = month.minusMonths(1);
            refresh();
        });
        JButton next = UITheme.button(">", UITheme.ButtonStyle.OUTLINE);
        next.addActionListener(e -> {
            month = month.plusMonths(1);
            refresh();
        });
        left.add(prev);
        left.add(monthLabel);
        left.add(next);
        left.add(statusLabel);
        bar.add(left, BorderLayout.WEST);
        buttons.setOpaque(false);
        bar.add(buttons, BorderLayout.EAST);
        top.add(bar, BorderLayout.NORTH);
        JPanel cards = new JPanel(new GridLayout(1, 4, 14, 0));
        cards.setOpaque(false);
        cards.add(gross);
        cards.add(deductions);
        cards.add(net);
        cards.add(cost);
        top.add(cards, BorderLayout.CENTER);
        JPanel page = new JPanel(new BorderLayout(0, 14));
        page.setOpaque(false);
        page.add(top, BorderLayout.NORTH);
        page.add(slips, BorderLayout.CENTER);
        getContent().add(page, BorderLayout.CENTER);
    }

    /** Lists every employee whose net pay is different from the month before. */
    private void compare() {
        List<String> lines = new ArrayList<>(changes(pm(), getSystem(), month));
        new DocumentTextDialog(this, "Compared With " + month.minusMonths(1), lines.isEmpty()
                ? "No differences were found." : String.join("\n", lines)).open();
    }

    /**
     * Name: changes
     * Purpose: Compares the net pay of a month with the month before.
     *
     * @param pm the payroll manager
     * @param system the HR system
     * @param month the month
     * @return one line for every difference, largest first
     */
    static List<String> changes(PayrollManager pm, HrSystem system, YearMonth month) {
        java.util.Map<Integer, Payslip> before = new java.util.HashMap<>();
        for (Payslip s : slipsOf(pm, month.minusMonths(1))) {
            before.put(s.getEmployeeId(), s);
        }
        List<String[]> rows = new ArrayList<>();
        for (Payslip s : slipsOf(pm, month)) {
            Payslip old = before.remove(s.getEmployeeId());
            double diff = s.getNet() - (old == null ? 0 : old.getNet());
            if (system.isInScope(s.getEmployeeId()) && Math.abs(diff) >= 0.001) {
                rows.add(new String[] {String.valueOf(Math.abs(diff)), s.getEmployeeName() + ": " + (old == null
                        ? "new on the payroll, BD " + money(s.getNet()) : "BD " + money(old.getNet()) + " -> BD "
                        + money(s.getNet()) + "  (" + (diff > 0 ? "+" : "-") + money(Math.abs(diff)) + ")")});
            }
        }
        for (Payslip s : before.values()) {
            if (system.isInScope(s.getEmployeeId())) {
                rows.add(new String[] {String.valueOf(s.getNet()), s.getEmployeeName() + ": no longer on the payroll, was BD "
                        + money(s.getNet())});
            }
        }
        rows.sort((a, b) -> Double.compare(Double.parseDouble(b[0]), Double.parseDouble(a[0])));
        List<String> lines = new ArrayList<>();
        for (String[] r : rows) {
            lines.add(r[1]);
        }
        return lines;
    }

    private static List<Payslip> slipsOf(PayrollManager pm, YearMonth month) {
        PayrollRun run = pm.findRun(month);
        return run == null ? pm.preview(month) : run.getPayslips();
    }

    private static String money(double v) {
        return String.format("%,.3f", v);
    }

    private PayrollManager pm() {
        return new PayrollManager(getSystem());
    }

    @Override
    protected boolean isSelfService() {
        return PageAccess.isPersonal(getSystem(), "payroll");
    }

    @Override
    public void refresh() {
        buttons.removeAll();
        monthLabel.setText(" " + month.getMonth().toString().charAt(0)
                + month.getMonth().toString().substring(1).toLowerCase() + " " + month.getYear() + " ");
        if (isSelfService()) {
            refreshSelf();
            return;
        }
        if (!can(UserAccount.Permission.VIEW_SALARY)) {
            setTitle("Monthly Payroll - restricted");
            slips.setRows(new ArrayList<>());
            statusLabel.setText("You do not have permission to view salary data.");
            return;
        }
        PayrollRun run = pm().findRun(month);
        List<Payslip> rows;
        if (run == null) {
            rows = pm().preview(month);
            statusLabel.setIcon(null);
            statusLabel.setText("<html><span>Not prepared - preview of calculated pay</span></html>");
            if (can(UserAccount.Permission.MANAGE_PAYROLL)) {
                addButton("Prepare Payroll", UITheme.ButtonStyle.PRIMARY, () -> run("Prepare Payroll", () -> pm().run(month)));
            }
        } else {
            rows = new ArrayList<>(run.getPayslips());
            statusLabel.setText("<html>&nbsp;&nbsp;<b>" + run.getStatus().getLabel() + "</b> &nbsp;•&nbsp; prepared by "
                    + ModalDialog.escape(run.getCreatedBy()) + (run.getApprovedBy() == null ? ""
                    : " &nbsp;•&nbsp; approved by " + ModalDialog.escape(run.getApprovedBy()))
                    + (run.getPaidDate() == null ? " &nbsp;•&nbsp; WPS due " + HrDates.format(run.getWpsDueDate())
                    : " &nbsp;•&nbsp; paid " + HrDates.format(run.getPaidDate())) + "</html>");
            statusLabel.setForeground(run.getStatus() == HrTypes.PayrollStatus.PAID ? UITheme.SUCCESS_TEXT
                    : run.getStatus() == HrTypes.PayrollStatus.APPROVED ? UITheme.PRIMARY : UITheme.WARNING);
            statusLabel.setFont(UITheme.font(Font.PLAIN, 13));
            boolean manage = can(UserAccount.Permission.MANAGE_PAYROLL);
            if (run.getStatus() == HrTypes.PayrollStatus.DRAFT) {
                if (manage) {
                    addButton("Delete Draft", UITheme.ButtonStyle.SECONDARY, () -> {
                        if (AppDialog.confirm(this, "Delete Draft", "Delete the draft payroll for " + month + "?",
                                "Delete", true, null, null)) {
                            run("Delete Draft", () -> pm().deleteDraft(run));
                        }
                    });
                    addButton("Recalculate", UITheme.ButtonStyle.SECONDARY, () -> run("Recalculate", () -> pm().run(month)));
                }
                if (can(UserAccount.Permission.APPROVE_PAYROLL)) {
                    addButton("Approve", UITheme.ButtonStyle.PRIMARY, () -> {
                        if (AppDialog.confirm(this, "Approve Payroll", "Approve and lock the payroll for " + month
                                + "?\nNet total: BD " + money(run.getTotalNet()) + "\nLoan repayments will be recorded.",
                                "Approve", false, null, null)) {
                            run("Approve Payroll", () -> pm().approve(run));
                        }
                    });
                }
            } else if (manage && run.getStatus() == HrTypes.PayrollStatus.APPROVED) {
                addButton("Mark as Paid", UITheme.ButtonStyle.PRIMARY, () -> markPaid(run));
            }
        }
        // department-limited users see only their own department
        rows = new ArrayList<>(rows);
        rows.removeIf(s -> !getSystem().isInScope(s.getEmployeeId()));
        double g = 0;
        double d = 0;
        double n = 0;
        double c = 0;
        for (Payslip s : rows) {
            g += s.getGross();
            d += s.getTotalDeductions();
            n += s.getNet();
            c += s.getEmployerCost();
        }
        gross.setValue("BD " + String.format("%,.0f", g), rows.size() + " payslips", null);
        deductions.setValue("BD " + String.format("%,.0f", d), "SIO, loans, unpaid leave, lawful penalties", null);
        net.setValue("BD " + String.format("%,.0f", n), pm().wpsProblems(run == null ? new PayrollRun(month, rows, "")
                : run).size() + " WPS issue(s)", null);
        cost.setValue("BD " + String.format("%,.0f", c), "Gross + employer SIO (rates need review)", null);
        slips.setRows(rows);
        setTitle("Monthly Payroll");
        buttons.revalidate();
        buttons.repaint();
    }

    private void refreshSelf() {
        setTitle("My Payslips");
        int me = getSystem().getCurrentUser().getEmployeeId();
        PayrollRun run = pm().findRun(month);
        List<Payslip> rows = new ArrayList<>();
        if (run != null && run.getStatus() != HrTypes.PayrollStatus.DRAFT && run.findPayslip(me) != null) {
            rows.add(run.findPayslip(me));
        }
        statusLabel.setText(rows.isEmpty() ? "No approved payslip for this month." : "");
        slips.setRows(rows);
        Payslip s = rows.isEmpty() ? null : rows.get(0);
        gross.setValue(s == null ? "-" : "BD " + money(s.getGross()), "", null);
        deductions.setValue(s == null ? "-" : "BD " + money(s.getTotalDeductions()), "", null);
        net.setValue(s == null ? "-" : "BD " + money(s.getNet()), "", null);
        cost.setValue("-", "", null);
    }

    private void addButton(String text, UITheme.ButtonStyle style, Runnable action) {
        JButton b = UITheme.button(text, style);
        b.setPreferredSize(new java.awt.Dimension(b.getPreferredSize().width + 16, 42));
        b.addActionListener(e -> action.run());
        buttons.add(b);
    }

    private void markPaid(PayrollRun run) {
        FormDialog f = new FormDialog(this, "Mark Payroll as Paid", 460);
        f.date("d", "Payment date (WPS transfer)", HrDates.today().isAfter(run.getWpsDueDate())
                ? run.getWpsDueDate() : HrDates.today())
                .note("Wages of monthly-paid workers must be paid at least once a month (Art. 40(b)(1)). "
                        + "Late payment attracts compensation of 6% a year (Art. 40(c)).")
                .onSave("Mark Paid", null, form -> pm().markPaid(run, form.getDate("d")));
        if (f.open()) {
            getNavigator().dataChanged();
        }
    }

    private void openSlip(Payslip s) {
        String text = slipText(s);
        PayrollRun run = pm().findRun(month);
        boolean draft = run != null && run.getStatus() == HrTypes.PayrollStatus.DRAFT
                && can(UserAccount.Permission.MANAGE_PAYROLL);
        List<String> options = new ArrayList<>();
        options.add("Export payslip PDF");
        if (draft) {
            options.add("Set bonus");
        }
        if (!isSelfService()) {
            options.add("Open employee profile");
        }
        String choice = AppDialog.choose(this, "Payslip - " + s.getEmployeeName() + " - " + month, text, options,
                "Choose an action...", "Continue");
        if ("Export payslip PDF".equals(choice)) {
            Exporter.Pdf pdf = new Exporter.Pdf("Payslip " + month, false);
            pdf.heading("Payslip - " + month).paragraph(text);
            if (isSelfService()) {
                Exporter.exportOwnPdf(this, getSystem(), "Payslip " + s.getEmployeeName() + " " + month, pdf);
                return;
            }
            Exporter.exportPdf(this, getSystem(), "Payslip " + s.getEmployeeName() + " " + month, pdf);
        } else if ("Set bonus".equals(choice)) {
            FormDialog f = new FormDialog(this, "Bonus - " + s.getEmployeeName(), 460);
            f.number("amt", "Bonus amount (BD)", s.getBonus()).text("why", "Reason", "", "e.g. Performance bonus")
                    .onSave("Save", null, form -> pm().setBonus(run, s.getEmployeeId(), form.getNumber("amt"),
                            form.getText("why")));
            if (f.open()) {
                getNavigator().dataChanged();
            }
        } else if ("Open employee profile".equals(choice)) {
            Employee e = getSystem().findEmployee(s.getEmployeeId());
            if (e != null) {
                getNavigator().showEmployeeProfile(e, "Pay");
            }
        }
    }

    /**
     * Name: slipText
     * Purpose: Formats a payslip as text.
     *
     * @param s the payslip
     * @return the text
     */
    static String slipText(Payslip s) {
        StringBuilder sb = new StringBuilder();
        sb.append(s.getEmployeeName()).append(" (EMP-").append(String.format("%03d", s.getEmployeeId()))
                .append(")  ").append(s.getDepartmentName()).append("\nCPR ").append(s.getCpr().isEmpty() ? "-" : s.getCpr())
                .append("   IBAN ").append(s.getIban().isEmpty() ? "-" : s.getIban()).append("\n\nEARNINGS\n");
        line(sb, "Basic salary", s.getBasic());
        line(sb, "Housing allowance", s.getHousing());
        line(sb, "Transport allowance", s.getTransport());
        line(sb, "Social allowance", s.getSocial());
        line(sb, "Other allowances", s.getOther());
        line(sb, "Overtime (" + LegalRule.format(s.getOvertimeHours()) + " h)", s.getOvertimePay());
        line(sb, "Rest-day / holiday premium", s.getHolidayPay());
        line(sb, "Bonus", s.getBonus());
        sb.append("Gross pay: BD ").append(PayrollManager.money(s.getGross())).append("\n\nDEDUCTIONS\n");
        line(sb, "Social insurance (employee)", s.getSioEmployee());
        line(sb, "Unpaid leave / absence (" + LegalRule.format(s.getUnpaidDays()) + " d)", s.getUnpaidDeduction());
        line(sb, "Sick leave at half pay (" + LegalRule.format(s.getHalfPaySickDays()) + " d)", s.getSickDeduction());
        line(sb, "Loan / advance recovery (max 10%, Art. 44)", s.getLoanDeduction());
        line(sb, "Disciplinary deduction (Art. 78 cap)", s.getDisciplinaryDeduction());
        sb.append("Total deductions: BD ").append(PayrollManager.money(s.getTotalDeductions())).append("\n\nNET PAY: BD ")
                .append(PayrollManager.money(s.getNet())).append("\n\nEmployer contributions: SIO BD ")
                .append(PayrollManager.money(s.getSioEmployer()));
        if (s.getSioEos() > 0) {
            sb.append(", end-of-service BD ").append(PayrollManager.money(s.getSioEos()));
        }
        if (!s.getNotes().isEmpty()) {
            sb.append("\n\nNotes:\n");
            for (String n : s.getNotes()) {
                sb.append("  - ").append(n).append("\n");
            }
        }
        return sb.toString();
    }

    private static void line(StringBuilder sb, String label, double v) {
        if (v != 0) {
            sb.append("  ").append(label).append(": BD ").append(PayrollManager.money(v)).append("\n");
        }
    }

    private void exportWps() {
        PayrollRun run = pm().findRun(month);
        if (run == null || run.getStatus() == HrTypes.PayrollStatus.DRAFT) {
            AppDialog.showError(this, "WPS File", "Approve the payroll for " + month + " first.");
            return;
        }
        List<String> problems = pm().wpsProblems(run);
        if (!problems.isEmpty() && !AppDialog.confirm(this, "WPS File", problems.size()
                + " payslip(s) are missing an IBAN or CPR and will be rejected by the bank:\n"
                + String.join("\n", problems.subList(0, Math.min(8, problems.size())))
                + "\n\nExport anyway? (The bank's exact WPS/SIF format must be confirmed - flagged for review.)",
                "Export", true, null, null)) {
            return;
        }
        Exporter.exportCsv(this, getSystem(), "WPS salary file " + month, pm().wpsRows(run));
    }

    private void exportPdf() {
        Exporter.Pdf pdf = new Exporter.Pdf("Payroll " + month, true);
        pdf.heading("Monthly Payroll - " + month).table(slips.exportRows());
        Exporter.exportPdf(this, getSystem(), "Payroll " + month, pdf);
    }
}
