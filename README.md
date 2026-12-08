# LumaCore HR System

A Java Swing desktop app for managing the employees, departments and payroll of LumaCore Engineering. It was built in NetBeans for the IT7008 project.

## Features
- Add, edit and delete employees and departments, with input validation
- Automatic IDs (EMP-1001, DEP-101) that are never re-used
- Assign employees to departments and set department heads
- Department staff list and a `payroll.txt` report (fortnightly pay = annual ÷ 26)
- Data saved between runs using serialization; `startup.txt` is loaded on the first run, and Clean Start reloads it

## Run
1. Open the folder in Apache NetBeans (JDK 26; the code also compiles on Java 8).
2. Run the project. The main class is `hrsystem.HrSystemApp`.
3. Log in with the demo account: **Hussain Alaskari** / **3300**

## Author
Hussain Alaskari
