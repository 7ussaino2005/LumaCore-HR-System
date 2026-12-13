---
name: lumacore-swing-netbeans
description: Project rules for the LumaCore HR System, a Java Swing desktop app built with NetBeans and Ant. Use first for any change to this project's .java or .form files, its screens, build, tests or Javadoc, and together with any other Java skill. Says how to build without Maven, what keeps the NetBeans Design tab working, and which advice in the other Java skills does not apply here.
---

# LumaCore HR System: Swing and NetBeans rules

Written for this project; not from skills.sh. If sources disagree, follow the assignment brief first, then CLAUDE.md, then this file, then the other Java skills.

## Fixed choices

- Java and Swing only. No JavaFX, web code, Maven, Gradle or new libraries. `javac.classpath` is empty and stays empty.
- `nbproject/project.properties` sets Java 26. Do not change it, or `nbproject/build-impl.xml`.
- Data is saved with Java serialization, so JDBC does not apply.
- `HR System.pdf` is the reference for the screens (text and layout), not the assignment brief. The brief and marking criteria are not in this folder: ask the user for them when a change could affect a requirement.

## The other Java skills assume Maven

There is no `pom.xml`. Wherever a skill says `mvn compile`, `mvn validate` or `mvn verify`, build and test like this instead. Never create a `pom.xml`, and do not stop because Maven is missing.

```bash
OUT=$(mktemp -d)
export JAVA_HOME="/Applications/Apache NetBeans.app/Contents/Home"
"/Applications/Apache NetBeans.app/Contents/Resources/netbeans/extide/ant/bin/ant" -q -f "$PWD" -Dbuild.dir="$OUT/build" -Ddist.dir="$OUT/dist" compile
"$JAVA_HOME/bin/javac" -encoding UTF-8 -cp "$OUT/build/classes" -d "$OUT/build/classes" test/hrsystem/SelfTest.java
"$JAVA_HOME/bin/java" -cp "$OUT/build/classes" hrsystem.SelfTest
```

Run it from the project folder. It writes to a temporary folder, so the `build` and `dist` folders that NetBeans uses are not touched.

Also ignore:

- **JUnit, AssertJ, Mockito:** tests are in the plain Java class `SelfTest`. Add checks there. Propose JUnit to the user before adding it.
- **SLF4J, BCrypt, Argon2, Lombok:** these are libraries. Passwords already use PBKDF2 from the JDK.
- **REST, Spring, Docker, Kafka and cloud advice:** this is a desktop program.

## Keep the NetBeans Design tab working

`LoginFrame` and `DashboardFrame` each have a `.form` file.

- Never edit between `//GEN-BEGIN` and `//GEN-END`, or the `//GEN-FIRST` and `//GEN-LAST` marks. NetBeans overwrites that code from the `.form` file.
- Never delete, rename or hand-edit a `.form` file, and keep it beside its `.java` file.
- Put your own set-up code after the call to `initComponents()`.
- Moving, renaming or restyling a designed component is done by the user in the Design tab. Give them the steps.
- After a change, `git diff` must show no edited line inside those blocks. Only opening the form in NetBeans proves that Design works, so ask the user to check and do not claim it.

## Swing

- Create and change components only on the event thread (`SwingUtilities.invokeLater`). Put slow work such as saving, exporting or hashing in a `SwingWorker`, and show its result or error in `done()`.
- Call `revalidate()` and `repaint()` after adding or removing components.
- For custom drawing, override `paintComponent`, call `super`, and draw on a copy of the `Graphics` that you dispose.
- Use layout managers, never fixed positions. Check 1280 x 800, long names and larger text.
- A sorted table needs `convertRowIndexToModel` before the row is used.
- Never hide an exception. Show it with `AppDialog` and write it in plain words.

## Reuse what exists

- Colours, fonts, buttons: `UITheme`. Pages: `PagePanel`. Tables: `DataTable`. Forms: `FormDialog`. Messages: `AppDialog`. Labels for status: `Badges`.
- A new page is registered in `DashboardFrame`, `PageAccess` and `FeatureFinder`.
- Check permissions in the manager class with `HrSystem.require(...)` as well as hiding the button.
- Saved classes: new fields are null in old data, so guard them. Never change a `serialVersionUID`.
- Classes and methods follow the existing Javadoc style: `Name:` and `Purpose:`, then the tags.

## Before saying it is done

1. Build and run `SelfTest` as above. Report the real numbers and any failure.
2. Try the changed screen on a copy of `hrsystem.ser`, never on the real file.
3. Confirm that older features and each role's permissions still work.
4. Say which parts of the report in `docs/` need updating.
