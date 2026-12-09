# LumaCore HR System

A Java Swing desktop app Project. It manages employee records, leave, attendance, and payroll. Version 4 adds confidential complaints, letters and certificates, fleet tracking, and backup and recovery.

## Run locally

1. Open the project in Apache NetBeans with JDK 26 configured.
2. Select **Run Project**. The entry point is `hrsystem.HrSystemApp`.
3. Use the fresh demo login `Hussain Alaskari` / `3300`. Change the password before entering private data.

## Screenshots

| Dashboard | Complaints & Investigations |
|---|---|
| ![Dashboard](docs/screenshots/figure-33-dashboard-after-the-fixes-company-data.png) | ![Complaints](docs/screenshots/figure-39-complaints-and-investigations-page.png) |
| **Backup & Recovery** | **Users & Roles** |
| ![Backup](docs/screenshots/figure-43-backup-and-recovery-page.png) | ![Users](docs/screenshots/figure-44-users-and-roles-with-the-new-permissions-and-roles-buttons.png) |
| **Letters & Certificates** | **Fleet & Fuel Cards** |
| ![Letters](docs/screenshots/figure-40-letters-and-certificates-page-sample-data.png) | ![Fleet](docs/screenshots/figure-42-fleet-and-fuel-cards-page-sample-data.png) |

All screenshots from the report are in [docs/screenshots](docs/screenshots).

## Report

The full project report, including the version 4 changes (sections 4.9 – 4.16), is available as [Word](docs/LumaCore_HR_System_Report.docx) and [PDF](docs/LumaCore_HR_System_Report.pdf).

## Self-test

```bash
javac -encoding UTF-8 -d build/test src/hrsystem/*.java test/hrsystem/SelfTest.java
java -cp build/test hrsystem.SelfTest
```

Built by Hussain Alaskari.
