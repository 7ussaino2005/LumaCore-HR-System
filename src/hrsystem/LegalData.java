package hrsystem;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.LinkedHashSet;

/**
 * Name: LegalData
 * Purpose: Architecture-domain container for the legal records added in
 * version 7. Data saved by an older version simply starts with an empty one.
 *
 * @author Hussain Alaskari
 * @version 7.0
 */
final class LegalData implements Serializable {

    private static final long serialVersionUID = 1L;

    final ArrayList<LegalRecord> records = new ArrayList<>();

    /** Employees who work outdoors (summer midday rule). */
    final LinkedHashSet<Integer> outdoorWorkers = new LinkedHashSet<>();

    /** Users who may prepare (makers) and approve (checkers) salaries. */
    final LinkedHashSet<String> payMakers = new LinkedHashSet<>();
    final LinkedHashSet<String> payCheckers = new LinkedHashSet<>();
}
