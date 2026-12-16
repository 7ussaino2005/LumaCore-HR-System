package hrsystem;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;

/**
 * Name: LoginFrame
 * Purpose: Application-domain window (designed with the NetBeans GUI
 * Builder) where HR staff log in, matching the "Employee Login"
 * design. It checks the details with LoginManager, supports
 * "Remember me", and opens the dashboard on success. The window also
 * has an Exit button (Req-14).
 *
 * @author Hussain Alaskari
 * @version 2.0
 */
public class LoginFrame extends javax.swing.JFrame {

    private static final long serialVersionUID = 1L;

    /** True after the user pressed the language button on this screen. */
    private boolean languageChosen;

    /** Handles loading and saving of the data files. */
    private final DataManager dataManager;

    /** Checks log-in details and remembers the username. */
    private final LoginManager loginManager = new LoginManager();

    /** Seconds before the photo changes. */
    private static final int PHOTO_SECONDS = 45;

    /** Moving bar while the password is checked. */
    private final JProgressBar progress = new JProgressBar();

    /** True while the password is checked. */
    private boolean working;

    /** The HR system, or null until it is loaded. */
    private HrSystem system;

    /**
     * Name: LoginFrame Constructor
     * Purpose: Creates the login window; the data is loaded on log-in.
     * Used when the form is run directly from NetBeans.
     */
    public LoginFrame() {
        this(new DataManager(), null);
    }

    /**
     * Name: LoginFrame Constructor
     * Purpose: Creates the login window for already loaded data.
     *
     * @param dataManager object that saves and loads the data
     * @param system the loaded HR system, or null to load it on log-in
     * @throws NullPointerException if dataManager is null
     */
    public LoginFrame(DataManager dataManager, HrSystem system) {
        if (dataManager == null) {
            throw new NullPointerException("Data manager cannot be null.");
        }
        this.dataManager = dataManager;
        this.system = system;
        Lang.use(system == null ? null : system.workspace().language);
        UITheme.apply(RoleTheme.of(null));
        initComponents();
        applyStyle();
        buildSplitScreen();
    }

    /**
     * Name: applyStyle
     * Purpose: Applies the application theme to the components created
     * by the GUI Builder and restores a remembered username.
     */
    private void applyStyle() {
        UITheme.styleLabel(titleLabel, Font.BOLD, 26, UITheme.TEXT);
        UITheme.styleLabel(subtitleLabel, Font.PLAIN, 15, UITheme.TEXT_MUTED);
        UITheme.styleLabel(usernameLabel, Font.PLAIN, 14, UITheme.TEXT);
        UITheme.styleLabel(passwordLabel, Font.PLAIN, 14, UITheme.TEXT);
        UITheme.styleLabel(footerLabel, Font.PLAIN, 12, UITheme.PLACEHOLDER);
        UITheme.styleLabel(errorLabel, Font.PLAIN, 13, UITheme.DANGER);
        UITheme.styleTextField(usernameField, "Enter your username",
                SidebarIcon.of(SidebarIcon.EMPLOYEES, UITheme.PLACEHOLDER, 18));
        UITheme.styleTextField(passwordField, "Enter your password",
                SidebarIcon.of(SidebarIcon.LOCK, UITheme.PLACEHOLDER, 18));
        javax.swing.event.DocumentListener clearOnType =
                new javax.swing.event.DocumentListener() {
            @Override
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                clearLoginError();
            }

            @Override
            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                clearLoginError();
            }

            @Override
            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                clearLoginError();
            }
        };
        // usernames and passwords are typed in Latin letters, so they stay left to right in Arabic
        Lang.keepLeftToRight(usernameField);
        Lang.keepLeftToRight(passwordField);
        usernameField.getDocument().addDocumentListener(clearOnType);
        passwordField.getDocument().addDocumentListener(clearOnType);
        UITheme.styleCheck(rememberCheckBox);
        UITheme.styleButton(forgotButton, UITheme.ButtonStyle.LINK);
        forgotButton.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        UITheme.styleButton(loginButton, UITheme.ButtonStyle.DARK);
        UITheme.styleButton(exitButton, UITheme.ButtonStyle.SECONDARY);
        exitButton.setIcon(SidebarIcon.of(SidebarIcon.EXIT, UITheme.TEXT, 18));
        getRootPane().setDefaultButton(loginButton);
        setIconImage(new javax.swing.ImageIcon(getClass()
                .getResource("/hrsystem/logo.png")).getImage());

        String remembered = loginManager.getRememberedUsername();
        if (!remembered.isEmpty()) {
            usernameField.setText(remembered);
            rememberCheckBox.setSelected(true);
            javax.swing.SwingUtilities.invokeLater(passwordField::requestFocusInWindow);
        }
    }

    /**
     * Name: attemptLogin
     * Purpose: Validates the entered details and opens the dashboard
     * when they are correct; otherwise shows an error under the fields.
     */
    private void attemptLogin() {
        if (working) {
            return;
        }
        String username = usernameField.getText();
        String password = new String(passwordField.getPassword());
        if (username.trim().isEmpty()) {
            showLoginError("Enter your username.", usernameField);
            return;
        }
        if (password.isEmpty()) {
            showLoginError("Enter your password.", passwordField);
            return;
        }
        // checking a password takes a moment on purpose, so it runs in the
        // background while the window shows that it is busy
        setWorking(true);
        new SwingWorker<UserAccount, Void>() {
            @Override
            protected UserAccount doInBackground() {
                if (system == null) {
                    system = dataManager.loadData();
                }
                return loginManager.authenticate(system, username, password);
            }

            @Override
            protected void done() {
                setWorking(false);
                try {
                    signedIn(get(), username);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                } catch (java.util.concurrent.ExecutionException exception) {
                    if (system != null) {
                        dataManager.saveSystem(system);
                    }
                    Throwable cause = exception.getCause();
                    showLoginError(cause instanceof SecurityException ? cause.getMessage()
                            : "The program could not sign you in: " + cause.getMessage(), null);
                    passwordField.setText("");
                    passwordField.requestFocusInWindow();
                }
            }
        }.execute();
    }

    /** Opens the dashboard after a correct password. */
    private void signedIn(UserAccount account, String username) {
        loginManager.setRememberedUsername(rememberCheckBox.isSelected() ? username : null);
        if (account.isMustChangePassword() && !AccountDialogs.forcedChange(this, system, account)) {
            system.audit("LOGOUT", "USER " + account.getUsername(), "Password change after reset was cancelled");
            system.setCurrentUser(null);
            dataManager.saveSystem(system);
            passwordField.setText("");
            showLoginError("You must choose a new password before you can continue.", passwordField);
            return;
        }
        if (languageChosen) {
            account.getPreferences().setLanguage(Lang.isArabic() ? "ar" : "en");
        }
        dataManager.saveSystem(system);
        new DashboardFrame(dataManager, system, account.getDisplayName()).setVisible(true);
        dispose();
    }

    /** Opens the sign-in screen again in the other language. */
    private void changeLanguage() {
        if (working) {
            return;
        }
        system.workspace().language = Lang.isArabic() ? "en" : "ar";
        languageChosen = true;
        LoginFrame fresh = new LoginFrame(dataManager, system);
        fresh.languageChosen = true;
        fresh.setBounds(getBounds());
        fresh.setVisible(true);
        dispose();
    }

    private void setWorking(boolean busy) {
        working = busy;
        loginButton.setText(busy ? "Signing in..." : "Log in");
        loginButton.setEnabled(!busy);
        usernameField.setEnabled(!busy);
        passwordField.setEnabled(!busy);
        progress.setVisible(busy);
    }

    /**
     * Name: buildSplitScreen
     * Purpose: Arranges the components of the GUI Builder in a split
     * screen: a company photo on 60% of the window and the form on 40%.
     * The photos are general, so they say nothing about the role of a user.
     */
    private void buildSplitScreen() {
        PhotoPanel photo = new PhotoPanel(new BorderLayout(), 0);
        photo.rotate(Wallpapers.LOGIN, PHOTO_SECONDS, true);
        JPanel words = new JPanel();
        words.setOpaque(false);
        words.setLayout(new BoxLayout(words, BoxLayout.Y_AXIS));
        words.setBorder(BorderFactory.createEmptyBorder(0, 48, 48, 48));
        // in Arabic the text block starts at the right edge and the title stays on one line
        String align = Lang.isArabic() ? " align='right'" : "";
        String titleWidth = Lang.isArabic() ? "420px" : "260px";
        words.add(UITheme.label("<html><div style='width:" + titleWidth + "'" + align + ">Welcome to LumaCore</div></html>",
                Font.BOLD, 34, Color.WHITE));
        words.add(Box.createVerticalStrut(10));
        words.add(UITheme.label("<html><div style='width:300px'" + align + ">People, pay and policies of LumaCore "
                + "Engineering in one secure place.</div></html>", Font.PLAIN, 16, new Color(0xE5E7EB)));
        words.add(Box.createVerticalStrut(18));
        words.add(UITheme.label("Manama, Kingdom of Bahrain", Font.PLAIN, 13, new Color(0xCBD5E1)));
        photo.add(words, BorderLayout.SOUTH);
        JButton credits = UITheme.button("Photo credits", UITheme.ButtonStyle.LINK);
        credits.setToolTipText("Sources and licences of the photos");
        credits.addActionListener(e -> new DocumentTextDialog(this, "Photo Credits", Wallpapers.credits()).open());

        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setPreferredSize(new Dimension(380, 600));
        titleLabel.setText("Sign in");
        subtitleLabel.setText("Use the account you received from HR.");
        UITheme.styleLabel(titleLabel, Font.BOLD, 30, UITheme.TEXT);
        errorLabel.setVerticalAlignment(SwingConstants.TOP);
        JPanel passwordRow = new JPanel(new BorderLayout(8, 0));
        passwordRow.setOpaque(false);
        passwordRow.add(passwordField, BorderLayout.CENTER);
        JToggleButton show = new JToggleButton("Show");
        UITheme.styleButton(show, UITheme.ButtonStyle.SECONDARY);
        show.setToolTipText("Show or hide the password");
        show.setPreferredSize(new Dimension(74, 46));
        char hidden = passwordField.getEchoChar();
        show.addActionListener(e -> {
            passwordField.setEchoChar(show.isSelected() ? (char) 0 : hidden);
            show.setText(show.isSelected() ? "Hide" : "Show");
        });
        passwordRow.add(show, BorderLayout.EAST);
        JPanel options = new JPanel(new BorderLayout());
        options.setOpaque(false);
        rememberCheckBox.setText("Remember my username");
        options.add(rememberCheckBox, BorderLayout.WEST);
        options.add(forgotButton, BorderLayout.EAST);
        progress.setIndeterminate(true);
        progress.setVisible(false);
        progress.setBorderPainted(false);
        progress.setForeground(UITheme.PRIMARY);
        progress.setBackground(UITheme.BORDER);

        stack(form, logoLabel, 60, 34);
        stack(form, titleLabel, 38, 6);
        stack(form, subtitleLabel, 22, 26);
        stack(form, usernameLabel, 20, 6);
        stack(form, usernameField, 46, 16);
        stack(form, passwordLabel, 20, 6);
        stack(form, passwordRow, 46, 12);
        stack(form, options, 30, 8);
        stack(form, errorLabel, 40, 6);
        stack(form, loginButton, 48, 6);
        stack(form, progress, 4, 8);
        stack(form, exitButton, 44, 0);

        JPanel side = new JPanel(new GridBagLayout());
        side.setBackground(UITheme.SURFACE);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weighty = 1;
        side.add(form, c);
        c.gridy = 1;
        c.weighty = 0;
        c.insets = new Insets(0, 0, 2, 0);
        JPanel links = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.CENTER, 8, 0));
        links.setOpaque(false);
        JButton language = UITheme.button(Lang.isArabic() ? Lang.ENGLISH_NAME : Lang.ARABIC_NAME,
                UITheme.ButtonStyle.SECONDARY);
        language.setToolTipText("Change the language");
        language.setVisible(system != null);
        language.addActionListener(e -> changeLanguage());
        links.add(language);
        links.add(credits);
        side.add(links, c);
        c.gridy = 2;
        c.insets = new Insets(0, 0, 18, 0);
        side.add(footerLabel, c);

        getContentPane().remove(backgroundPanel);
        getContentPane().add(new SplitPanel(photo, side), BorderLayout.CENTER);
        java.awt.Rectangle screen = getGraphicsConfiguration().getBounds();
        setMinimumSize(new Dimension(900, 720));
        setSize(Math.min(1240, screen.width - 40), Math.min(800, screen.height - 60));
        setLocationRelativeTo(null);
    }

    private static void stack(JPanel form, JComponent part, int height, int gap) {
        part.setAlignmentX(LEFT_ALIGNMENT);
        if (part instanceof JLabel) {
            ((JLabel) part).setHorizontalAlignment(SwingConstants.LEFT);
        }
        part.setPreferredSize(new Dimension(380, height));
        part.setMinimumSize(new Dimension(380, height));
        part.setMaximumSize(new Dimension(380, height));
        form.add(part);
        form.add(Box.createVerticalStrut(gap));
    }

    /** Places the photo on 60% of the width; the form keeps enough room. */
    private static final class SplitPanel extends JPanel {

        private static final long serialVersionUID = 1L;

        private final JComponent photo;
        private final JComponent form;

        SplitPanel(JComponent photo, JComponent form) {
            super(null);
            this.photo = photo;
            this.form = form;
            add(photo);
            add(form);
        }

        @Override
        public void doLayout() {
            int side = Math.max(440, getWidth() * 40 / 100);
            photo.setBounds(0, 0, getWidth() - side, getHeight());
            form.setBounds(getWidth() - side, 0, side, getHeight());
        }
    }

    /**
     * Name: clearLoginError
     * Purpose: Hides the login error message and the red outlines as
     * soon as the user starts typing again.
     */
    private void clearLoginError() {
        errorLabel.setIcon(null);
        errorLabel.setText(" ");
        UITheme.setInvalid(usernameField, false);
        UITheme.setInvalid(passwordField, false);
    }

    /**
     * Name: showLoginError
     * Purpose: Shows a red message above the Log in button and outlines
     * the fields in red.
     *
     * @param message the message to show
     * @param wrong the field to correct, or null for both
     */
    private void showLoginError(String message, JComponent wrong) {
        errorLabel.setIcon(SidebarIcon.of(SidebarIcon.ALERT, UITheme.DANGER, 16));
        errorLabel.setText("<html><div style='width:260px'>" + ModalDialog.escape(message) + "</div></html>");
        UITheme.setInvalid(usernameField, wrong != passwordField);
        UITheme.setInvalid(passwordField, wrong != usernameField);
        if (wrong != null) {
            wrong.requestFocusInWindow();
        }
    }

    /**
     * Name: exitProgram
     * Purpose: Saves the data (if loaded) and closes the program.
     */
    private void exitProgram() {
        if (system != null) {
            dataManager.saveSystem(system);
        }
        dispose();
        System.exit(0);
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        backgroundPanel = new javax.swing.JPanel();
        centerPanel = new javax.swing.JPanel();
        logoLabel = new javax.swing.JLabel();
        loginCard = new CardPanel(null);
        titleLabel = new javax.swing.JLabel();
        subtitleLabel = new javax.swing.JLabel();
        usernameLabel = new javax.swing.JLabel();
        usernameField = new javax.swing.JTextField();
        passwordLabel = new javax.swing.JLabel();
        passwordField = new javax.swing.JPasswordField();
        rememberCheckBox = new javax.swing.JCheckBox();
        forgotButton = new javax.swing.JButton();
        errorLabel = new javax.swing.JLabel();
        loginButton = new javax.swing.JButton();
        exitButton = new javax.swing.JButton();
        footerLabel = new javax.swing.JLabel();

        setDefaultCloseOperation(javax.swing.WindowConstants.DO_NOTHING_ON_CLOSE);
        setTitle("LumaCore HR - Employee Login");
        setMinimumSize(new java.awt.Dimension(900, 760));
        addWindowListener(new java.awt.event.WindowAdapter() {
            public void windowClosing(java.awt.event.WindowEvent evt) {
                formWindowClosing(evt);
            }
        });

        backgroundPanel.setBackground(new java.awt.Color(229, 231, 235));
        backgroundPanel.setLayout(new java.awt.GridBagLayout());

        centerPanel.setOpaque(false);
        centerPanel.setPreferredSize(new java.awt.Dimension(520, 640));
        centerPanel.setLayout(null);

        logoLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        logoLabel.setIcon(new javax.swing.ImageIcon(getClass().getResource("/hrsystem/logo.png"))); // NOI18N
        centerPanel.add(logoLabel);
        logoLabel.setBounds(0, 10, 520, 60);

        loginCard.setLayout(null);

        titleLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        titleLabel.setText("Employee Login");
        loginCard.add(titleLabel);
        titleLabel.setBounds(0, 40, 520, 34);

        subtitleLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        subtitleLabel.setText("Login to access your dashboard");
        loginCard.add(subtitleLabel);
        subtitleLabel.setBounds(0, 80, 520, 24);

        usernameLabel.setText("Username");
        loginCard.add(usernameLabel);
        usernameLabel.setBounds(40, 128, 440, 20);

        usernameField.addActionListener(this::usernameFieldActionPerformed);
        loginCard.add(usernameField);
        usernameField.setBounds(40, 154, 440, 46);

        passwordLabel.setText("Password");
        loginCard.add(passwordLabel);
        passwordLabel.setBounds(40, 218, 440, 20);

        passwordField.addActionListener(this::passwordFieldActionPerformed);
        loginCard.add(passwordField);
        passwordField.setBounds(40, 244, 440, 46);

        rememberCheckBox.setText("Remember me");
        loginCard.add(rememberCheckBox);
        rememberCheckBox.setBounds(40, 308, 200, 28);

        forgotButton.setText("Forgot password?");
        forgotButton.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        forgotButton.addActionListener(this::forgotButtonActionPerformed);
        loginCard.add(forgotButton);
        forgotButton.setBounds(300, 308, 180, 28);

        errorLabel.setText(" ");
        loginCard.add(errorLabel);
        errorLabel.setBounds(40, 342, 440, 24);

        loginButton.setText("Log in");
        loginButton.addActionListener(this::loginButtonActionPerformed);
        loginCard.add(loginButton);
        loginButton.setBounds(40, 374, 440, 48);

        exitButton.setText("Exit");
        exitButton.addActionListener(this::exitButtonActionPerformed);
        loginCard.add(exitButton);
        exitButton.setBounds(40, 434, 440, 44);

        footerLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        footerLabel.setText("LumaCore Engineering  -  HR Administration System");
        loginCard.add(footerLabel);
        footerLabel.setBounds(0, 496, 520, 20);

        centerPanel.add(loginCard);
        loginCard.setBounds(0, 96, 520, 540);

        backgroundPanel.add(centerPanel, new java.awt.GridBagConstraints());

        getContentPane().add(backgroundPanel, java.awt.BorderLayout.CENTER);

        pack();
        setLocationRelativeTo(null);
    }// </editor-fold>//GEN-END:initComponents

    private void loginButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_loginButtonActionPerformed
        attemptLogin();
    }//GEN-LAST:event_loginButtonActionPerformed

    private void passwordFieldActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_passwordFieldActionPerformed
        attemptLogin();
    }//GEN-LAST:event_passwordFieldActionPerformed

    private void usernameFieldActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_usernameFieldActionPerformed
        passwordField.requestFocusInWindow();
    }//GEN-LAST:event_usernameFieldActionPerformed

    private void forgotButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_forgotButtonActionPerformed
        AppDialog.showMessage(this, "Forgot Password",
                "For security reasons passwords cannot be reset here.\n"
                + "Please contact the HR system administrator to reset your password.",
                AppDialog.Kind.INFO);
    }//GEN-LAST:event_forgotButtonActionPerformed

    private void exitButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_exitButtonActionPerformed
        exitProgram();
    }//GEN-LAST:event_exitButtonActionPerformed

    private void formWindowClosing(java.awt.event.WindowEvent evt) {//GEN-FIRST:event_formWindowClosing
        exitProgram();
    }//GEN-LAST:event_formWindowClosing

    /**
     * Name: main
     * Purpose: Allows the form to be run directly from NetBeans; it
     * starts the full application.
     *
     * @param args the command line arguments
     */
    public static void main(String[] args) {
        HrSystemApp.main(args);
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JPanel backgroundPanel;
    private javax.swing.JPanel centerPanel;
    private javax.swing.JLabel errorLabel;
    private javax.swing.JButton exitButton;
    private javax.swing.JLabel footerLabel;
    private javax.swing.JButton forgotButton;
    private javax.swing.JButton loginButton;
    private javax.swing.JPanel loginCard;
    private javax.swing.JLabel logoLabel;
    private javax.swing.JPasswordField passwordField;
    private javax.swing.JLabel passwordLabel;
    private javax.swing.JCheckBox rememberCheckBox;
    private javax.swing.JLabel subtitleLabel;
    private javax.swing.JLabel titleLabel;
    private javax.swing.JTextField usernameField;
    private javax.swing.JLabel usernameLabel;
    // End of variables declaration//GEN-END:variables
}
