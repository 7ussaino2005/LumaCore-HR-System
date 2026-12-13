package hrsystem;

import java.awt.BorderLayout;
import java.awt.Desktop;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.File;
import java.io.IOException;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

/**
 * Name: PayrollPanel
 * Purpose: Application-domain screen for Req-11. It shows summary
 * figures, a preview of the payroll report and a button that writes the
 * report to the plain-text file payroll.txt. Pay is monthly; the two-week
 * report that Req-11 asks for can be chosen in the list.
 *
 * @author Hussain Alaskari
 * @version 2.0
 */
public class PayrollPanel extends PagePanel {

    private static final long serialVersionUID = 1L;

    private final JLabel departmentsValue = statValue();
    private final JLabel employeesValue = statValue();
    private final JLabel periodCaption = UITheme.label("", Font.PLAIN, 13, UITheme.TEXT_MUTED);
    private final JLabel periodValue = statValue();
    private final JLabel basis = UITheme.label("", Font.PLAIN, 13, UITheme.TEXT_MUTED);
    private final JComboBox<PayrollReport.Period> periodCombo = new JComboBox<>(PayrollReport.Period.values());
    private final JLabel annualValue = statValue();
    private final JTextArea preview = new JTextArea();
    private final JButton openButton;

    /** Last report file written, or null. */
    private File lastReport;

    /**
     * Name: PayrollPanel Constructor
     * Purpose: Builds the payroll report screen.
     *
     * @param navigator object used for navigation and saving
     */
    public PayrollPanel(PageNavigator navigator) {
        super(navigator, "Payroll Report");
        openButton = actionButton("Open payroll.txt", SidebarIcon.FILE,
                UITheme.ButtonStyle.SECONDARY);
        openButton.addActionListener(e -> openReport());
        addAction(openButton);
        JButton generate = actionButton("Generate payroll.txt", SidebarIcon.PAYROLL,
                UITheme.ButtonStyle.PRIMARY);
        generate.addActionListener(e -> generateReport());
        addAction(generate);

        JPanel stats = new JPanel(new GridLayout(1, 4, 18, 0));
        stats.setOpaque(false);
        stats.setBorder(BorderFactory.createEmptyBorder(0, 0, 20, 0));
        stats.add(statCard(UITheme.label("Departments", Font.PLAIN, 13, UITheme.TEXT_MUTED), departmentsValue, SidebarIcon.DEPARTMENTS));
        stats.add(statCard(UITheme.label("Employees", Font.PLAIN, 13, UITheme.TEXT_MUTED), employeesValue, SidebarIcon.EMPLOYEES));
        stats.add(statCard(periodCaption, periodValue, SidebarIcon.PAYROLL));
        stats.add(statCard(UITheme.label("Annual Payroll", Font.PLAIN, 13, UITheme.TEXT_MUTED), annualValue, SidebarIcon.FILE));
        getContent().add(stats, BorderLayout.NORTH);

        CardPanel card = new CardPanel(new BorderLayout());
        JPanel cardHeader = new JPanel(new BorderLayout());
        cardHeader.setOpaque(false);
        cardHeader.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.BORDER),
                BorderFactory.createEmptyBorder(18, 24, 16, 24)));
        JPanel titles = new JPanel(new GridLayout(2, 1, 0, 2));
        titles.setOpaque(false);
        titles.add(UITheme.label("Report Preview", Font.BOLD, 16, UITheme.TEXT));
        titles.add(basis);
        cardHeader.add(titles, BorderLayout.CENTER);
        UITheme.styleComboBox(periodCombo, "Pay period");
        periodCombo.setPreferredSize(new java.awt.Dimension(240, 42));
        periodCombo.setToolTipText("Salaries are paid monthly. The two-week report is for the IT7008 brief.");
        periodCombo.addActionListener(e -> refresh());
        cardHeader.add(periodCombo, BorderLayout.EAST);
        card.add(cardHeader, BorderLayout.NORTH);

        preview.setEditable(false);
        preview.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        preview.setForeground(UITheme.TEXT);
        preview.setBackground(UITheme.SURFACE_MUTED);
        preview.setMargin(new java.awt.Insets(16, 22, 16, 22));
        JScrollPane scroll = new JScrollPane(preview);
        UITheme.styleScrollPane(scroll, UITheme.SURFACE_MUTED);
        card.add(scroll, BorderLayout.CENTER);
        getContent().add(card, BorderLayout.CENTER);
    }

    /**
     * Name: statValue
     * Purpose: Creates the large number label of a summary card.
     *
     * @return the label
     */
    private static JLabel statValue() {
        return UITheme.label("0", Font.BOLD, 22, UITheme.TEXT);
    }

    /**
     * Name: statCard
     * Purpose: Creates one summary card (icon, caption and value).
     *
     * @param caption label holding the caption
     * @param value label holding the value
     * @param iconType SidebarIcon type constant
     * @return the card
     */
    private static JPanel statCard(JLabel caption, JLabel value, int iconType) {
        CardPanel card = new CardPanel(new BorderLayout(16, 0));
        card.setBorder(BorderFactory.createEmptyBorder(18, 20, 20, 20));
        card.add(new JLabel(new AvatarIcon(SidebarIcon.of(iconType, UITheme.PRIMARY, 22),
                44, UITheme.PRIMARY_SOFT)), BorderLayout.WEST);
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.add(caption);
        text.add(value);
        card.add(text, BorderLayout.CENTER);
        return card;
    }

    /** Shows whole dinars, so a large total fits; the tooltip is exact. */
    private static void showAmount(JLabel label, double amount, String exact) {
        label.setFont(UITheme.font(Font.BOLD, 17));
        label.setText(String.format("BD %,.0f", amount));
        label.setToolTipText(exact);
    }

    /** @return the report for the chosen pay period */
    private PayrollReport report() {
        return new PayrollReport(getSystem(), chosenPeriod());
    }

    private PayrollReport.Period chosenPeriod() {
        Object chosen = periodCombo.getSelectedItem();
        return chosen == null ? PayrollReport.Period.MONTHLY : (PayrollReport.Period) chosen;
    }

    /**
     * Name: refresh
     * Purpose: Recalculates the summary figures and the report preview.
     */
    @Override
    public void refresh() {
        HrSystem system = getSystem();
        departmentsValue.setText(String.valueOf(system.getDepartments().size()));
        employeesValue.setText(String.valueOf(system.getEmployees().size()));
        PayrollReport report = report();
        periodCaption.setText(chosenPeriod().getColumn());
        showAmount(periodValue, report.calculateCompanyTotal(), report.format(report.calculateCompanyTotal()));
        basis.setText(chosenPeriod().getBasis());
        showAmount(annualValue, system.getCompanyAnnualTotal(), PayScale.formatAmount(system.getCompanyAnnualTotal()));
        preview.setText(report.buildReport());
        preview.setCaretPosition(0);
        openButton.setEnabled(new File(PayrollReport.REPORT_FILE).exists());
    }

    /**
     * Name: generateReport
     * Purpose: Writes payroll.txt and tells the user where it was saved.
     */
    private void generateReport() {
        try {
            lastReport = report().generatePayrollReport();
            refresh();
            AppDialog.showMessage(this, "Payroll Report",
                    "The payroll report was saved as:\n"
                    + lastReport.getAbsolutePath(), AppDialog.Kind.SUCCESS);
        } catch (IOException | SecurityException exception) {
            AppDialog.showError(this, "Payroll Report",
                    "The report could not be saved: " + exception.getMessage());
        }
    }

    /**
     * Name: openReport
     * Purpose: Opens payroll.txt with the computer's default text editor.
     */
    private void openReport() {
        File file = lastReport != null ? lastReport : new File(PayrollReport.REPORT_FILE);
        if (!file.exists()) {
            AppDialog.showError(this, "Payroll Report",
                    "payroll.txt has not been generated yet.");
            return;
        }
        try {
            if (!Desktop.isDesktopSupported()) {
                throw new UnsupportedOperationException("Opening files is not supported.");
            }
            Desktop.getDesktop().open(file);
        } catch (IOException | UnsupportedOperationException
                | IllegalArgumentException exception) {
            AppDialog.showError(this, "Payroll Report", "payroll.txt could not be opened: "
                    + exception.getMessage() + "\n\nIt is saved at " + file.getAbsolutePath());
        }
    }
}
