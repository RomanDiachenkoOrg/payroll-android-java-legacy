# Acme Payroll (Android, Java)

Payroll Android app for a small company: employees, weekly timesheets, monthly pay runs,
payslips and payroll cost reports. The app is fully offline: it keeps its data in a local
SQLite database that is created and filled with sample data on first launch.

The code base dates back to 2015 and has been kept building with current Android tooling
(AndroidX, AGP 8). It is plain Java with XML layouts.

## Tech stack

- Java (source level 1.8), Android SDK 35, minSdk 21
- XML layouts, Activities and a few Fragments, AppCompat + Material Components
- `ListView` + `BaseAdapter` (employees) and `RecyclerView` (timesheets, pay runs)
- `SQLiteOpenHelper` with raw SQL and `ContentValues` (no ORM)
- Background work through a small `Executor` + `Handler` helper (`BackgroundTask`, replaces `AsyncTask`)
- `SharedPreferences` for the session
- MVP-style presenter for login and the employee form
- JUnit 4 unit tests

## Prerequisites

| Tool | Version |
|------|---------|
| JDK | 17 or newer |
| Android SDK | Platform 35, Build-Tools 35 |
| Device / emulator | Android 5.0 (API 21) or newer |

Gradle is provided by the wrapper.

## Run

```bash
echo "sdk.dir=/path/to/Android/Sdk" > local.properties   # or open in Android Studio

./gradlew assembleDebug        # app/build/outputs/apk/debug/app-debug.apk
./gradlew installDebug
adb shell am start -n com.acme.payroll.legacy/.ui.login.LoginActivity
```

Reset the sample data with `adb shell pm clear com.acme.payroll.legacy`.

## Demo accounts

Password for all accounts: `Passw0rd!`

| Email | Role |
|-------|------|
| `admin@acme.test` | Admin - everything |
| `manager@acme.test` | Manager of Engineering - approves Engineering timesheets, sees reports |
| `employee@acme.test` | Employee (Emily Turner) - own profile, payslips and timesheets |

## Screens

Navigation is through the options menu (overflow) available on every screen.

| Screen | Class | Notes |
|--------|-------|-------|
| Login | `ui.login.LoginActivity` | validation, wrong password message |
| Dashboard | `ui.main.MainActivity` + `DashboardFragment` | headcount, last payroll, pending timesheets, next pay date, recent runs |
| Employees | `ui.employees.EmployeeListActivity` | search, department/status spinners, sort, paging |
| Employee detail | `ui.employees.EmployeeDetailActivity` | profile, salary history, add raise, payslips, deactivate |
| Employee form | `ui.employees.EmployeeEditActivity` | create/edit with validation, hire date picker |
| Timesheets | `ui.timesheets.TimesheetListActivity` | status filter |
| Timesheet | `ui.timesheets.TimesheetEditActivity` | 7 days (0-24 h), draft/submit, approve/reject with reason |
| Pay runs | `ui.payruns.PayRunListActivity` | create run for a month |
| Pay run | `ui.payruns.PayRunDetailActivity` | calculate, approve, mark paid (locked afterwards) |
| Payslip | `ui.payruns.PayslipActivity` | breakdown, print view, share CSV |
| Departments | `ui.departments.DepartmentsActivity` | add/edit/delete (blocked while active employees remain) |
| Reports | `ui.reports.ReportsActivity` | cost by department for a month range, CSV export |
| Settings | `ui.settings.SettingsActivity` | tabs: tax bands & rates, users, audit log |

## Payroll rules

- Salaried: annual salary / 12. Hourly: rate x regular + rate x 1.5 x overtime (over 40 h/week, approved timesheets).
- Monthly income tax: 0% up to 1,000, 15% from 1,000 to 4,000, 25% above (editable in Settings).
- Social 5%, pension 3% (opt-in), plus fixed other deductions. Rounded half-up to cents.

## Project structure

```
app/src/main/java/com/acme/payroll/legacy
├── PayrollApplication.java
├── calc      payroll calculator, money helpers
├── db        SQLiteOpenHelper, DAOs, sample data
├── model     plain data classes
├── ui        activities, fragments, adapters, presenters
└── util      session, dates, CSV, validation, background tasks
app/src/main/res/layout   XML layouts
app/src/test              JUnit tests
```

## Tests

```bash
./gradlew testDebugUnitTest
```
