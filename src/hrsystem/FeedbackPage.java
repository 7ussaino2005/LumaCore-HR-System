package hrsystem;

import hrsystem.Workspace.Feedback;
import hrsystem.Workspace.State;
import java.awt.BorderLayout;
import java.util.Arrays;
import javax.swing.JButton;

/**
 * Name: FeedbackPage
 * Purpose: GUI class - suggestions and ideas with a visible progress. A
 * user sees only their own entries; HR sees all and answers them. A
 * complaint is not feedback and goes to the confidential module.
 *
 * @author Hussain Alaskari
 * @version 6.0
 */
public class FeedbackPage extends PagePanel {

    private static final long serialVersionUID = 1L;

    private final DataTable<Feedback> table = new DataTable<>(56, "Search feedback...");

    /**
     * Name: FeedbackPage Constructor
     * Purpose: Builds the page.
     *
     * @param navigator page navigator
     */
    public FeedbackPage(PageNavigator navigator) {
        super(navigator, "Feedback & Ideas");
        JButton add = actionButton("Send Feedback", SidebarIcon.PLUS, UITheme.ButtonStyle.PRIMARY);
        add.addActionListener(e -> send());
        addAction(add);
        JButton complaint = actionButton("Confidential Complaint", SidebarIcon.LOCK, UITheme.ButtonStyle.SECONDARY);
        complaint.setToolTipText("Opens the protected complaints module");
        complaint.addActionListener(e -> getNavigator().navigate("complaints"));
        addAction(complaint);
        table.setNoun("entries").setSearch(f -> f.subject + " " + f.text + " " + f.type);
        table.textColumn("Subject", 380, f -> f.subject, f -> f.type, null);
        table.textColumn("From", 190, f -> manager().senderOf(f), null, null);
        table.textColumn("Sent", 130, f -> HrDates.format(f.sent.toLocalDate()), null, null);
        table.column("Status", 130, (t, i, f) -> StyledTable.badgeCell(t, i, badge(f.state)), null, f -> f.state.toString());
        table.textColumn("Answer", 330, f -> f.answer.isEmpty() ? "-" : f.answer, f -> f.answered == null ? null
                : HrDates.format(f.answered), null);
        table.addFilter("All Statuses", Arrays.asList(State.values()), (f, s) -> f.state == s);
        table.onClick(this::open);
        getContent().add(table, BorderLayout.CENTER);
    }

    private WorkspaceManager manager() {
        return new WorkspaceManager(getSystem());
    }

    static StyledTable.Badge badge(State s) {
        return Badges.of(s.toString(), s == State.DONE ? Badges.GREEN : s == State.DECLINED ? Badges.RED
                : s == State.NEW ? Badges.BLUE : Badges.AMBER);
    }

    private void send() {
        FormDialog f = new FormDialog(this, "Send Feedback", 560);
        f.combo("type", "Type", Arrays.asList("Workplace suggestion", "System improvement", "General feedback"),
                "Workplace suggestion")
                .wideText("subject", "Subject", "", "")
                .area("text", "Your idea or suggestion", "", "Describe it and why it helps")
                .check("hide", "Hide my name from the people who answer", false)
                .note("Do not write complaints about a person here. Use the confidential complaint instead. If you "
                        + "hide your name, the program still keeps it, so that you can see the answer.")
                .onSave("Send", "Thank you for your feedback", form -> manager().sendFeedback(form.getChoice("type"),
                        form.getText("subject"), form.getText("text"), form.isChecked("hide")));
        if (f.open()) {
            getNavigator().dataChanged();
        }
    }

    private void open(Feedback f) {
        UserAccount me = getSystem().getCurrentUser();
        boolean own = me != null && f.username.equals(me.getUsername());
        if (own || !can(UserAccount.Permission.PUBLISH_NEWS)) {
            AppDialog.showMessage(this, f.subject, f.text + "\n\nStatus: " + f.state + (f.answer.isEmpty() ? ""
                    : "\nAnswer: " + f.answer), AppDialog.Kind.INFO);
            return;
        }
        FormDialog d = new FormDialog(this, f.subject, 560);
        d.note(f.text).combo("state", "Status", Arrays.asList(State.values()), f.state == State.NEW ? State.IN_REVIEW : f.state)
                .area("answer", "Answer", f.answer, "The sender can read this")
                .onSave("Save Answer", null, form -> manager().answerFeedback(f, form.getChoice("state"),
                        form.getText("answer")));
        if (d.open()) {
            getNavigator().dataChanged();
        }
    }

    @Override
    public void refresh() {
        table.setRows(manager().getFeedback());
    }
}
