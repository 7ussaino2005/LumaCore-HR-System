package hrsystem;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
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
            ClipboardSupport.installGlobally();
            DataManager dataManager = new DataManager();
            if (!dataManager.acquireLock()) {
                AppDialog.showMessage(null, "Already Open",
                        "LumaCore HR is already open on this computer.\n\nUse the window that is already open, "
                        + "so two copies do not overwrite each other's changes.", AppDialog.Kind.WARNING);
                System.exit(0);
                return;
            }
            HrSystem system = load(dataManager);
            if (system == null) {
                System.exit(0);
                return;
            }
            System.out.println(dataManager.getLastMessage());
            new LoginFrame(dataManager, system).setVisible(true);
        });
    }

    /**
     * Name: load
     * Purpose: Loads the saved data. If the data file exists but cannot be
     * loaded, it is set aside (never deleted) and the user chooses to
     * restore the latest good backup, start again from startup.txt, or
     * exit - the data is never replaced without asking.
     *
     * @param dataManager the data manager
     * @return the system, or null to exit
     */
    private static HrSystem load(DataManager dataManager) {
        if (!dataManager.dataFileExists()) {
            return dataManager.loadData();
        }
        HrSystem saved = dataManager.loadSystem();
        if (saved != null) {
            return saved;
        }
        String reason = dataManager.getLastMessage();
        File moved = dataManager.quarantine();
        BackupManager.Info latest = null;
        for (BackupManager.Info info : BackupManager.list()) {
            if (BackupManager.verify(info.getFile()).isEmpty()) {
                latest = info;
                break;
            }
        }
        String restore = latest == null ? null : "Restore the latest good backup (" + latest + ")";
        String fresh = "Start again from " + DataManager.STARTUP_FILE;
        String exit = "Exit without changing anything";
        List<String> options = new ArrayList<>();
        if (restore != null) {
            options.add(restore);
        }
        options.add(fresh);
        options.add(exit);
        String choice = AppDialog.choose(null, "Saved Data Could Not Be Loaded", reason
                + "\n\nThe file was kept as " + (moved == null ? DataManager.DATA_FILE : moved.getName())
                + " so nothing is lost. What would you like to do?", options, "Choose an option", "Continue");
        if (choice == null || exit.equals(choice)) {
            return null;
        }
        if (choice.equals(restore)) {
            try {
                BackupManager.restore(latest.getFile(), "system");
                HrSystem restored = dataManager.loadSystem();
                if (restored != null) {
                    restored.audit("RESTORE", "SYSTEM", "Restored " + latest.getFile().getName()
                            + " after the data file could not be loaded");
                    dataManager.saveSystem(restored);
                    return restored;
                }
            } catch (IOException e) {
                AppDialog.showError(null, "Restore Failed", e.getMessage());
                return null;
            }
        }
        return dataManager.cleanStart();
    }
}
