package hrsystem;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InvalidClassException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.ObjectStreamClass;
import java.io.RandomAccessFile;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.NoSuchElementException;
import java.util.Scanner;

/**
 * Name: DataManager
 * Purpose: Architecture-domain class responsible for data storage.
 * It populates a brand new installation from the plain-text startup
 * file (startup.txt) and uses object serialization to save and load
 * the complete HR system to and from a binary file (hrsystem.ser),
 * so all information is remembered between runs of the program.
 *
 * <p>Version 4 hardening: saves go to a temporary file that is then moved
 * over the old one in a single step, so a crash or power cut never leaves
 * a half-written data file; loading accepts only the program's own
 * classes and standard Java value classes (an allow-list), so a tampered
 * file cannot run unexpected code; a lock file stops two copies of the
 * program from overwriting each other; and a data file that cannot be
 * loaded is set aside instead of being silently replaced.</p>
 *
 * @author Hussain Alaskari
 * @version 4.0
 */
public class DataManager {

    /** Plain-text file used for a clean start. */
    public static final String STARTUP_FILE = "startup.txt";

    /** Binary file holding the serialized HR system. */
    public static final String DATA_FILE = "hrsystem.ser";

    /** Startup file read by this manager. */
    private final File startupFile;

    /** Serialized data file written by this manager. */
    private final File dataFile;

    /** Message describing the outcome of the last load or save. */
    private String lastMessage;

    /** Lock that stops a second copy of the program using the same data. */
    private FileLock lock;

    /** Where a damaged data file was moved to, if loading failed. */
    private File quarantined;

    /**
     * Name: DataManager Constructor
     * Purpose: Creates a data manager that uses startup.txt and
     * hrsystem.ser in the program's working folder.
     */
    public DataManager() {
        this(new File(STARTUP_FILE), new File(DATA_FILE));
    }

    /**
     * Name: DataManager Constructor
     * Purpose: Creates a data manager that uses the given files.
     *
     * @param startupFile the plain-text startup file
     * @param dataFile the binary serialization file
     * @throws NullPointerException if either file is null
     */
    public DataManager(File startupFile, File dataFile) {
        if (startupFile == null || dataFile == null) {
            throw new NullPointerException("Data files cannot be null.");
        }
        this.startupFile = startupFile;
        this.dataFile = dataFile;
        this.lastMessage = "";
    }

    /**
     * Name: getLastMessage
     * Purpose: Returns a message describing the last load or save, so
     * the user interface can tell the user what happened.
     *
     * @return the last status message
     */
    public String getLastMessage() {
        return lastMessage;
    }

    /**
     * Name: dataFileExists
     * Purpose: Checks whether saved system data exists.
     *
     * @return true if the serialized data file exists
     */
    public boolean dataFileExists() {
        return dataFile.exists();
    }

    /**
     * Name: loadData
     * Purpose: Loads the saved system if it exists (normal run).
     * Only on the first run - when there is no saved data - it reads
     * startup.txt and immediately saves the result.
     *
     * @return the loaded HR system (never null)
     */
    public HrSystem loadData() {
        if (dataFileExists()) {
            HrSystem saved = loadSystem();
            if (saved != null) {
                return saved;
            }
            String why = lastMessage;
            quarantine();
            HrSystem fresh = cleanStart();
            lastMessage = why + " The damaged file was kept as "
                    + (quarantined == null ? "-" : quarantined.getName()) + ". " + lastMessage;
            return fresh;
        }
        return cleanStart();
    }

    /**
     * Name: quarantine
     * Purpose: Moves a data file that cannot be loaded aside (it is never
     * deleted), so it can be examined or restored later.
     *
     * @return the new location, or null if it could not be moved
     */
    public File quarantine() {
        if (!dataFile.exists()) {
            return null;
        }
        File target = new File(dataFile.getAbsoluteFile().getParentFile(), dataFile.getName() + ".damaged-"
                + DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss").format(LocalDateTime.now()));
        try {
            Files.move(dataFile.toPath(), target.toPath());
            quarantined = target;
        } catch (IOException e) {
            quarantined = null;
        }
        return quarantined;
    }

    /**
     * Name: getQuarantined
     * Purpose: Returns where a damaged data file was moved, if any.
     *
     * @return the file or null
     */
    public File getQuarantined() {
        return quarantined;
    }

    /**
     * Name: acquireLock
     * Purpose: Takes the lock file next to the data file so only one copy
     * of the program works on the data at a time.
     *
     * @return true if this program now holds the lock
     */
    @SuppressWarnings("resource")
    public boolean acquireLock() {
        if (lock != null && lock.isValid()) {
            return true;
        }
        try {
            File lockFile = new File(dataFile.getAbsoluteFile().getParentFile(), "hrsystem.lock");
            FileChannel channel = new RandomAccessFile(lockFile, "rw").getChannel();
            lock = channel.tryLock();
            if (lock == null) {
                channel.close();
                return false;
            }
            return true;
        } catch (IOException | java.nio.channels.OverlappingFileLockException e) {
            return false;
        }
    }

    /**
     * Name: cleanStartFor
     * Purpose: Clean Start for the signed-in System Administrator. The
     * audit log of the replaced data is kept.
     *
     * @param current the system that is replaced
     * @return the new HR system
     * @throws SecurityException for every other user
     */
    HrSystem cleanStartFor(HrSystem current) {
        UserAccount user = current.getCurrentUser();
        if (PreviewMode.isActive() || user == null || !user.isActive() || user.getRole() != HrTypes.Role.ADMIN) {
            current.audit("DENIED", "SYSTEM", "Attempted Clean Start");
            throw new SecurityException("Only a System Administrator can use Clean Start.");
        }
        current.audit("DELETE", "SYSTEM", "Clean Start requested");
        HrSystem fresh = cleanStart();
        String message = lastMessage;
        fresh.keepAuditOf(current);
        saveSystem(fresh);
        lastMessage = message;
        return fresh;
    }

    /**
     * Name: cleanStart
     * Purpose: Builds a brand new system from startup.txt and saves
     * it, replacing any previously saved data. If the startup file
     * cannot be used, an empty system is returned.
     *
     * @return the new HR system (never null)
     */
    public HrSystem cleanStart() {
        HrSystem system;
        String message;
        try {
            system = loadStartupData();
            int seeded = DemoDataSeeder.seed(system);
            SampleProfiles.fill(system);
            message = lastMessage + (seeded > 0 ? " Sample HR details were generated for "
                    + seeded + " employees." : "");
        } catch (FileNotFoundException exception) {
            system = new HrSystem();
            message = STARTUP_FILE + " was not found - started with an empty system.";
        } catch (IllegalArgumentException | NoSuchElementException exception) {
            system = new HrSystem();
            message = STARTUP_FILE + " could not be read ("
                    + exception.getMessage() + ") - started with an empty system.";
        }
        saveSystem(system);
        lastMessage = message;
        return system;
    }

    /**
     * Name: loadStartupData
     * Purpose: Reads departments and employees from startup.txt.
     * File format (one item per line): number of departments, then for
     * each department its name, location and number of employees,
     * followed by each employee's first name, last name, gender (M/F),
     * address and pay level. IDs are generated by the program. An
     * employee record with invalid data is skipped and counted.
     *
     * @return HR system containing the startup data
     * @throws FileNotFoundException if startup.txt does not exist
     * @throws IllegalArgumentException if a count is not a valid number
     * or a department record is invalid
     * @throws NoSuchElementException if the file ends too early
     */
    public HrSystem loadStartupData() throws FileNotFoundException {
        HrSystem system = new HrSystem();
        int skipped = 0;

        try (Scanner scanner = new Scanner(startupFile, "UTF-8")) {
            int departmentCount = readCount(scanner, "department count");

            for (int d = 0; d < departmentCount; d++) {
                String name = nextLine(scanner);
                String location = nextLine(scanner);
                int employeeCount = readCount(scanner,
                        "employee count for " + name);

                Department department = system.addDepartment(name, location);

                for (int e = 0; e < employeeCount; e++) {
                    // Read all five lines first so a bad record never
                    // shifts the position of the following records.
                    String firstName = nextLine(scanner);
                    String lastName = nextLine(scanner);
                    String gender = nextLine(scanner);
                    String address = nextLine(scanner);
                    String level = nextLine(scanner);
                    try {
                        if (gender.length() != 1) {
                            throw new IllegalArgumentException(
                                    "Gender must be M or F.");
                        }
                        system.addEmployee(firstName, lastName,
                                gender.charAt(0), address,
                                Integer.parseInt(level),
                                department.getDepartmentId());
                    } catch (IllegalArgumentException exception) {
                        // NumberFormatException is a subclass of this.
                        skipped++;
                    }
                }
            }
        }

        lastMessage = "Loaded " + system.getDepartments().size()
                + " departments and " + system.getEmployees().size()
                + " employees from " + STARTUP_FILE
                + (skipped > 0 ? " (" + skipped + " invalid record(s) skipped)." : ".");
        return system;
    }

    /**
     * Name: readCount
     * Purpose: Reads a line that must contain a non-negative whole number.
     *
     * @param scanner the scanner reading the startup file
     * @param what description of the number, used in error messages
     * @return the number read
     * @throws IllegalArgumentException if the line is not a valid count
     */
    private int readCount(Scanner scanner, String what) {
        String line = nextLine(scanner);
        try {
            int count = Integer.parseInt(line);
            if (count < 0) {
                throw new IllegalArgumentException("negative " + what);
            }
            return count;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("invalid " + what
                    + ": \"" + line + "\"", exception);
        }
    }

    /**
     * Name: nextLine
     * Purpose: Returns the next trimmed line of the startup file.
     *
     * @param scanner the scanner reading the startup file
     * @return the trimmed line
     * @throws NoSuchElementException if the file has no more lines
     */
    private String nextLine(Scanner scanner) {
        if (!scanner.hasNextLine()) {
            throw new NoSuchElementException("the file ended unexpectedly");
        }
        return scanner.nextLine().trim();
    }

    /**
     * Name: saveSystem
     * Purpose: Serializes the complete HR system to hrsystem.ser.
     *
     * @param system HR system to save
     * @return true if the data was saved successfully
     * @throws NullPointerException if system is null
     */
    public boolean saveSystem(HrSystem system) {
        if (system == null) {
            throw new NullPointerException("HR system cannot be null.");
        }
        if (PreviewMode.isActive()) {
            lastMessage = PreviewMode.MESSAGE;
            return false;
        }
        File folder = dataFile.getAbsoluteFile().getParentFile();
        File tmp = new File(folder, "." + dataFile.getName() + ".tmp");
        try {
            try (FileOutputStream file = new FileOutputStream(tmp);
                    ObjectOutputStream output = new ObjectOutputStream(file)) {
                output.writeObject(system);
                output.flush();
                file.getFD().sync();
            }
            try {
                Files.move(tmp.toPath(), dataFile.toPath(), StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException atomicNotSupported) {
                Files.move(tmp.toPath(), dataFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
            AppFiles.restrict(dataFile);
            lastMessage = "All changes saved.";
            return true;
        } catch (IOException exception) {
            tmp.delete();
            lastMessage = "Data could not be saved: " + exception.getMessage();
            return false;
        }
    }

    /**
     * Name: loadSystem
     * Purpose: Loads the HR system previously serialized to hrsystem.ser.
     *
     * @return the loaded HR system, or null if loading fails (for
     * example after the classes were changed and recompiled)
     */
    public HrSystem loadSystem() {
        try (InputStream input = new FileInputStream(dataFile)) {
            HrSystem system = readSafely(input);
            lastMessage = "Saved data loaded from " + DATA_FILE + ".";
            int added = DemoDataSeeder.assignMissingNationalities(system);
            if (added > 0) {
                lastMessage += " Nationality added for " + added + " sample employees.";
            }
            int joined = DemoDataSeeder.assignMissingJoinDates(system);
            if (joined > 0) {
                lastMessage += " Join date added for " + joined + " sample employees.";
            }
            int pictures = SampleProfiles.fill(system);
            if (pictures > 0) {
                lastMessage += " Sample pictures and biographies added to " + pictures + " profiles.";
            }
            return system;
        } catch (FileNotFoundException exception) {
            lastMessage = "Saved data file was not found.";
        } catch (InvalidClassException exception) {
            lastMessage = "Saved data is from an older version of the program.";
        } catch (IOException | ClassCastException exception) {
            lastMessage = "Saved data could not be loaded: " + exception.getMessage();
        } catch (ClassNotFoundException exception) {
            lastMessage = "Saved data refers to a missing or unexpected class.";
        } catch (RuntimeException exception) {
            lastMessage = "Saved data is damaged: " + exception;
        }
        return null;
    }

    /**
     * Name: readSafely
     * Purpose: Reads a serialized HR system accepting only an allow-list
     * of classes: the program's own (package hrsystem), Java collections,
     * dates, numbers, strings and colours. Anything else is rejected
     * before it is created.
     *
     * @param in the stream
     * @return the system
     * @throws IOException if the stream is damaged
     * @throws ClassNotFoundException if a class is not allowed
     */
    public static HrSystem readSafely(InputStream in) throws IOException, ClassNotFoundException {
        try (ObjectInputStream input = new SafeObjectInputStream(in)) {
            Object o = input.readObject();
            if (!(o instanceof HrSystem)) {
                throw new InvalidClassException("The file does not contain an HR system.");
            }
            return (HrSystem) o;
        }
    }

    /** Object stream that only creates allowed classes. */
    private static final class SafeObjectInputStream extends ObjectInputStream {

        SafeObjectInputStream(InputStream in) throws IOException {
            super(in);
        }

        @Override
        protected Class<?> resolveClass(ObjectStreamClass desc) throws IOException, ClassNotFoundException {
            String name = desc.getName();
            if (!allowed(name)) {
                throw new InvalidClassException(name, "class not allowed in the HR data file");
            }
            return super.resolveClass(desc);
        }

        private static boolean allowed(String name) {
            String n = name;
            while (n.startsWith("[")) {
                n = n.substring(1);
            }
            if (n.length() == 1) {
                return true; // primitive arrays
            }
            if (n.startsWith("L") && n.endsWith(";")) {
                n = n.substring(1, n.length() - 1);
            }
            return n.startsWith("hrsystem.")
                    || n.startsWith("java.lang.") && !n.startsWith("java.lang.reflect")
                    && !n.startsWith("java.lang.invoke") && !n.equals("java.lang.Runtime")
                    && !n.equals("java.lang.ProcessBuilder") && !n.equals("java.lang.Thread")
                    || n.startsWith("java.time.")
                    || n.startsWith("java.math.")
                    || n.equals("java.util.ArrayList") || n.equals("java.util.LinkedList")
                    || n.equals("java.util.HashMap") || n.equals("java.util.LinkedHashMap")
                    || n.equals("java.util.TreeMap") || n.equals("java.util.HashSet")
                    || n.equals("java.util.LinkedHashSet") || n.equals("java.util.TreeSet")
                    || n.equals("java.util.EnumMap") || n.startsWith("java.util.EnumSet")
                    || n.startsWith("java.util.RegularEnumSet") || n.startsWith("java.util.JumboEnumSet")
                    || n.equals("java.util.Date") || n.startsWith("java.util.Collections$")
                    || n.startsWith("java.util.Arrays$ArrayList") || n.startsWith("java.util.ImmutableCollections$")
                    || n.equals("java.util.Locale")
                    || n.equals("java.awt.Color") || n.startsWith("java.awt.color.")
                    || n.equals("java.lang.Enum");
        }
    }
}
