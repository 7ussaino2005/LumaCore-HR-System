package hrsystem;

import javax.swing.SwingUtilities;

/**
 * Name: HrSystemApp
 * Purpose: Application-domain class containing main(). It installs the
 * visual theme, loads the HR system (from the saved file, or from
 * startup.txt on the very first run) and opens the login window.
 *
 * @author Hussain Alaskari
 * @version 2.0
 */
public class HrSystemApp {

    /**
     * Name: HrSystemApp Constructor
     * Purpose: Private constructor - this class only holds main().
     */
    private HrSystemApp() {
    }

    /**
     * Name: main
     * Purpose: Starts the HR system application.
     *
     * @param args command-line arguments (not used)
     */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            UITheme.install();
            DataManager dataManager = new DataManager();
            HrSystem system = dataManager.loadData();
            System.out.println(dataManager.getLastMessage());
            new LoginFrame(dataManager, system).setVisible(true);
        });
    }
}
