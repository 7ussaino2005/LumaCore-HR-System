package hrsystem;

import java.awt.Font;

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

    /** Handles loading and saving of the data files. */
    private final DataManager dataManager;

    /** Checks log-in details and remembers the username. */
    private final LoginManager loginManager = new LoginManager();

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
        initComponents();
        applyStyle();
    }

    /**
     * Name: applyStyle
     * Purpose: Applies the application theme to the components created
     * by the GUI Builder and restores a remembered username.
     */
    private void applyStyle() {
        UITheme.styleLabel(titleLabel, Font.BOLD, 26, UITheme.TEXT);
        UITheme.styleLabel(subtitleLabel, Font.PLAIN, 15, UITheme.TEXT_MUTED);
        UITheme.styleLabel(usernameLabel, Font.PLAIN, 14, new java.awt.Color(55, 65, 81));
        UITheme.styleLabel(passwordLabel, Font.PLAIN, 14, new java.awt.Color(55, 65, 81));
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
        String username = usernameField.getText();
        String password = new String(passwordField.getPassword());
        if (username.trim().isEmpty() || password.isEmpty()) {
            showLoginError("Please enter your username and password.");
            return;
        }
        if (system == null) {
            system = dataManager.loadData();
        }
        UserAccount account;
        try {
            account = loginManager.authenticate(system, username, password);
        } catch (SecurityException exception) {
            dataManager.saveSystem(system);
            showLoginError(exception.getMessage());
            passwordField.setText("");
            passwordField.requestFocusInWindow();
            return;
        }
        loginManager.setRememberedUsername(rememberCheckBox.isSelected() ? username : null);
        if (account.isMustChangePassword() && !AccountDialogs.forcedChange(this, system, account)) {
            system.audit("LOGOUT", "USER " + account.getUsername(), "Password change after reset was cancelled");
            system.setCurrentUser(null);
            dataManager.saveSystem(system);
            passwordField.setText("");
            showLoginError("You must choose a new password before you can continue.");
            return;
        }
        dataManager.saveSystem(system);
        new DashboardFrame(dataManager, system, account.getDisplayName()).setVisible(true);
        dispose();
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
     */
    private void showLoginError(String message) {
        errorLabel.setIcon(SidebarIcon.of(SidebarIcon.ALERT, UITheme.DANGER, 16));
        errorLabel.setText(message);
        UITheme.setInvalid(usernameField, true);
        UITheme.setInvalid(passwordField, true);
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
