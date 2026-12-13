package hrsystem;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/**
 * Name: SystemTheme
 * Purpose: Foundation helper that finds out whether the computer uses a
 * dark appearance. Java has no method for this, so the setting is read
 * with a command of the operating system. Any problem means "light".
 *
 * @author Hussain Alaskari
 * @version 6.0
 */
final class SystemTheme {

    private SystemTheme() {
    }

    /** @return true if macOS or Windows is set to dark */
    static boolean isDark() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        if (os.contains("mac")) {
            return read("defaults", "read", "-g", "AppleInterfaceStyle").contains("Dark");
        }
        if (os.contains("win")) {
            return read("reg", "query", "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Themes\\Personalize",
                    "/v", "AppsUseLightTheme").contains("0x0");
        }
        return false;
    }

    private static String read(String... command) {
        Process process = null;
        try {
            process = new ProcessBuilder(command).redirectErrorStream(true).start();
            if (!process.waitFor(1, TimeUnit.SECONDS)) {
                return "";
            }
            StringBuilder text = new StringBuilder();
            try (BufferedReader in = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                String line = in.readLine();
                while (line != null) {
                    text.append(line).append('\n');
                    line = in.readLine();
                }
            }
            return text.toString();
        } catch (IOException exception) {
            return "";
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return "";
        } finally {
            if (process != null) {
                process.destroy();
            }
        }
    }
}
