package com.acme.payroll.legacy.db;

import android.content.ContentValues;
import android.database.sqlite.SQLiteDatabase;

import com.acme.payroll.legacy.calc.MoneyUtils;
import com.acme.payroll.legacy.calc.PayResult;
import com.acme.payroll.legacy.calc.PayrollCalculator;
import com.acme.payroll.legacy.calc.TaxBand;
import com.acme.payroll.legacy.model.Employee;
import com.acme.payroll.legacy.model.PayRun;
import com.acme.payroll.legacy.model.Timesheet;
import com.acme.payroll.legacy.model.User;
import com.acme.payroll.legacy.util.DateUtils;
import com.acme.payroll.legacy.util.PasswordUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Loads demo data into a freshly created database. Dates are relative to today. */
class DataSeeder {
    static final String DEMO_PASSWORD = "Passw0rd!";

    private final SQLiteDatabase db;
    private final Map<String, Long> deptIds = new HashMap<String, Long>();
    private final List<Employee> employees = new ArrayList<Employee>();

    // first, last, dept, title, type, amount, hire date, active, pension, other deduction
    private static final String[][] PEOPLE = {
            {"Marcus", "Reed", "ENG", "Engineering Manager", "S", "132000", "2016-03-14", "1", "1", "120"},
            {"Priya", "Shah", "ENG", "Senior Software Engineer", "S", "118000", "2018-07-02", "1", "1", "120"},
            {"Daniel", "Kim", "ENG", "Software Engineer", "S", "96000", "2020-01-20", "1", "0", "120"},
            {"Sofia", "Alvarez", "ENG", "Software Engineer", "S", "92500", "2021-09-13", "1", "1", "120"},
            {"Emily", "Turner", "ENG", "QA Technician", "H", "38.50", "2022-04-04", "1", "0", "45"},
            {"Jonah", "Price", "ENG", "IT Support Technician", "H", "29.75", "2023-02-27", "1", "0", "0"},
            {"Lena", "Fischer", "ENG", "DevOps Engineer", "S", "104000", "2019-05-06", "0", "0", "0"},
            {"Grace", "Liu", "FIN", "Finance Director", "S", "128000", "2015-11-02", "1", "1", "150"},
            {"Omar", "Haddad", "FIN", "Payroll Specialist", "S", "64000", "2019-08-19", "1", "1", "90"},
            {"Hannah", "Wright", "FIN", "Accountant", "S", "71000", "2020-10-05", "1", "0", "90"},
            {"Victor", "Petrov", "FIN", "Accounts Clerk", "H", "24.00", "2023-06-12", "1", "0", "0"},
            {"Chloe", "Martin", "SAL", "Sales Director", "S", "121000", "2017-02-20", "1", "1", "120"},
            {"Ethan", "Brooks", "SAL", "Account Executive", "S", "68000", "2021-03-08", "1", "0", "0"},
            {"Mia", "Rossi", "SAL", "Account Executive", "S", "66000", "2022-01-17", "1", "1", "0"},
            {"Lucas", "Nguyen", "SAL", "Sales Development Rep", "H", "22.50", "2023-09-04", "1", "0", "0"},
            {"Ava", "Johnson", "SAL", "Sales Coordinator", "S", "52000", "2018-04-23", "0", "0", "0"},
            {"Noah", "Williams", "OPS", "Operations Manager", "S", "98000", "2016-08-01", "1", "1", "120"},
            {"Isabella", "Garcia", "OPS", "Warehouse Lead", "H", "27.00", "2019-03-18", "1", "1", "45"},
            {"Liam", "OConnor", "OPS", "Warehouse Associate", "H", "19.50", "2021-06-28", "1", "0", "0"},
            {"Zoe", "Clarke", "OPS", "Warehouse Associate", "H", "19.50", "2022-11-14", "1", "0", "0"},
            {"Samuel", "Okafor", "OPS", "Logistics Coordinator", "S", "58000", "2020-07-27", "1", "0", "0"},
            {"Ruby", "Evans", "OPS", "Delivery Driver", "H", "21.00", "2018-10-01", "0", "0", "0"},
            {"Olivia", "Bennett", "HR", "HR Director", "S", "112000", "2014-05-12", "1", "1", "150"},
            {"Henry", "Scott", "HR", "HR Generalist", "S", "61000", "2021-01-11", "1", "0", "0"},
            {"Amelia", "Ward", "HR", "Recruiter", "S", "59000", "2022-08-22", "1", "1", "0"},
    };

    DataSeeder(SQLiteDatabase db) {
        this.db = db;
    }

    void seed() {
        String today = DateUtils.today();
        seedSettings();
        seedDepartments();
        seedEmployees(today);
        seedTimesheets(today);
        seedPayRuns(today);
        seedUsers();
        seedAudit(today);
    }

    private void seedSettings() {
        for (TaxBand band : PayrollCalculator.defaultBands()) {
            ContentValues cv = new ContentValues();
            cv.put("from_amount", band.from.toPlainString());
            cv.put("up_to_amount", band.upTo == null ? null : band.upTo.toPlainString());
            cv.put("rate_percent", band.ratePercent.toPlainString());
            db.insert("tax_bands", null, cv);
        }
        putSetting("social_percent", "5");
        putSetting("pension_percent", "3");
        String[][] deductions = {
                {"HEALTH", "Health insurance", "FIXED", "120.00"},
                {"DENTAL", "Dental plan", "FIXED", "30.00"},
                {"PARKING", "Parking", "FIXED", "45.00"},
                {"UNION", "Union dues", "PERCENT", "1.0"},
        };
        for (String[] d : deductions) {
            ContentValues cv = new ContentValues();
            cv.put("code", d[0]);
            cv.put("name", d[1]);
            cv.put("kind", d[2]);
            cv.put("default_amount", d[3]);
            db.insert("deduction_types", null, cv);
        }
    }

    private void putSetting(String key, String value) {
        ContentValues cv = new ContentValues();
        cv.put("key", key);
        cv.put("value", value);
        db.insert("settings", null, cv);
    }

    private void seedDepartments() {
        String[][] depts = {
                {"Engineering", "ENG", "CC-100"},
                {"Finance", "FIN", "CC-200"},
                {"Sales", "SAL", "CC-300"},
                {"Operations", "OPS", "CC-400"},
                {"HR", "HR", "CC-500"},
        };
        for (String[] d : depts) {
            ContentValues cv = new ContentValues();
            cv.put("name", d[0]);
            cv.put("code", d[1]);
            cv.put("cost_center", d[2]);
            deptIds.put(d[1], db.insert("departments", null, cv));
        }
    }

    private void seedEmployees(String today) {
        String review = (Integer.parseInt(today.substring(0, 4)) - 1) + "-01-01";
        for (int i = 0; i < PEOPLE.length; i++) {
            String[] p = PEOPLE[i];
            Employee e = new Employee();
            e.firstName = p[0];
            e.lastName = p[1];
            e.email = (p[0] + "." + p[1]).toLowerCase() + "@acme.test";
            e.phone = "+1 555 01" + (10 + i);
            e.jobTitle = p[3];
            e.departmentId = deptIds.get(p[2]);
            e.payType = "H".equals(p[4]) ? Employee.PAY_HOURLY : Employee.PAY_SALARIED;
            long cents = MoneyUtils.toCents(new BigDecimal(p[5]));
            if (e.isHourly()) e.hourlyRateCents = cents;
            else e.annualSalaryCents = cents;
            e.hireDate = p[6];
            e.active = "1".equals(p[7]);
            e.pensionOptIn = "1".equals(p[8]);
            e.otherDeductionCents = MoneyUtils.toCents(new BigDecimal(p[9]));
            e.id = db.insert("employees", null, EmployeeDao.toValues(e));
            employees.add(e);

            if (e.hireDate.compareTo(review) < 0) {
                history(e, e.hireDate, cents * 88 / 100, "Starting pay");
                history(e, review, cents, "Annual review");
            } else {
                history(e, e.hireDate, cents, "Starting pay");
            }
        }
    }

    private void history(Employee e, String date, long cents, String reason) {
        ContentValues cv = new ContentValues();
        cv.put("employee_id", e.id);
        cv.put("effective_date", date);
        cv.put(e.isHourly() ? "hourly_rate_cents" : "annual_salary_cents", cents);
        cv.put("reason", reason);
        db.insert("salary_history", null, cv);
    }

    private void seedTimesheets(String today) {
        String currentWeek = DateUtils.weekStart(today);
        String start = DateUtils.addMonths(today, -2);
        String week = DateUtils.weekStart(start);
        if (week.compareTo(start) < 0) week = DateUtils.addDays(week, 7);

        int empIndex = 0;
        for (Employee e : employees) {
            if (!e.isHourly() || !e.active) continue;
            int weekIndex = 0;
            for (String w = week; w.compareTo(currentWeek) <= 0; w = DateUtils.addDays(w, 7)) {
                String status;
                if (w.equals(currentWeek)) status = Timesheet.DRAFT;
                else if (w.equals(DateUtils.addDays(currentWeek, -7)) && "Nguyen".equals(e.lastName)) status = Timesheet.REJECTED;
                else if (w.equals(DateUtils.addDays(currentWeek, -7))) status = Timesheet.SUBMITTED;
                else status = Timesheet.APPROVED;

                ContentValues cv = new ContentValues();
                cv.put("employee_id", e.id);
                cv.put("week_start", w);
                cv.put("status", status);
                cv.put("notes", "");
                if (Timesheet.REJECTED.equals(status)) {
                    cv.put("reject_reason", "Friday hours missing the client visit, please split them");
                }
                if (Timesheet.APPROVED.equals(status) || Timesheet.REJECTED.equals(status)) {
                    cv.put("decided_by", "manager@acme.test");
                }
                cv.put("updated_at", DateUtils.millis(DateUtils.addDays(w, 7)));
                long id = db.insert("timesheets", null, cv);

                boolean overtime = (empIndex + weekIndex) % 3 == 0;
                for (int day = 0; day < 7; day++) {
                    double h;
                    if (w.equals(currentWeek) && DateUtils.addDays(w, day).compareTo(today) > 0) h = 0;
                    else if (day < 5) h = ("Price".equals(e.lastName) && day == 4) ? 6 : 8;
                    else if (day == 5 && overtime) h = empIndex % 2 == 0 ? 5 : 4.5;
                    else h = 0;
                    ContentValues entry = new ContentValues();
                    entry.put("timesheet_id", id);
                    entry.put("day_index", day);
                    entry.put("hours", h);
                    db.insert("timesheet_entries", null, entry);
                }
                weekIndex++;
            }
            empIndex++;
        }
    }

    private void seedPayRuns(String today) {
        PayrollCalculator calc = PayrollCalculator.withDefaults();
        for (int offset = -2; offset <= -1; offset++) {
            String first = DateUtils.addMonths(today, offset);
            String last = DateUtils.lastOfMonth(first);
            ContentValues run = new ContentValues();
            run.put("period_start", first);
            run.put("period_end", last);
            run.put("pay_date", DateUtils.payDate(first));
            run.put("status", PayRun.PAID);
            run.put("approved_by", "admin@acme.test");
            run.put("paid_at", DateUtils.payDate(first));
            long runId = db.insert("pay_runs", null, run);
            for (Employee e : employees) {
                if (!e.active) continue;
                PayResult r;
                BigDecimal other = MoneyUtils.fromCents(e.otherDeductionCents);
                if (e.isHourly()) {
                    List<BigDecimal> weeks = TimesheetDao.approvedWeeks(db, e.id, first, last);
                    if (weeks.isEmpty()) continue;
                    r = calc.hourly(MoneyUtils.fromCents(e.hourlyRateCents), weeks, e.pensionOptIn, other);
                } else {
                    r = calc.salaried(MoneyUtils.fromCents(e.annualSalaryCents), e.pensionOptIn, other);
                }
                db.insert("payslips", null, PayRunDao.payslipValues(runId, e.id, r));
            }
        }
        String current = DateUtils.firstOfMonth(today);
        ContentValues draft = new ContentValues();
        draft.put("period_start", current);
        draft.put("period_end", DateUtils.lastOfMonth(current));
        draft.put("pay_date", DateUtils.payDate(current));
        draft.put("status", PayRun.DRAFT);
        db.insert("pay_runs", null, draft);
    }

    private void seedUsers() {
        Employee manager = employees.get(0);   // Marcus Reed
        Employee employee = employees.get(4);  // Emily Turner
        insertUser("admin@acme.test", "Alex Morgan", User.ROLE_ADMIN, 0, 0);
        insertUser("manager@acme.test", manager.getFullName(), User.ROLE_MANAGER, manager.id, manager.departmentId);
        insertUser("employee@acme.test", employee.getFullName(), User.ROLE_EMPLOYEE, employee.id, employee.departmentId);
    }

    private void insertUser(String email, String name, String role, long employeeId, long deptId) {
        String salt = Long.toHexString(email.hashCode() & 0xffffffffL);
        ContentValues cv = new ContentValues();
        cv.put("email", email);
        cv.put("display_name", name);
        cv.put("salt", salt);
        cv.put("password_hash", PasswordUtils.hash(DEMO_PASSWORD, salt));
        cv.put("role", role);
        if (employeeId > 0) cv.put("employee_id", employeeId);
        if (deptId > 0) cv.put("department_id", deptId);
        db.insert("users", null, cv);
    }

    private void seedAudit(String today) {
        audit(DateUtils.addMonths(today, -3), "system", "IMPORT", "Employee", "Imported 25 employee records");
        for (int offset = -2; offset <= -1; offset++) {
            String first = DateUtils.addMonths(today, offset);
            String label = DateUtils.month(first);
            audit(DateUtils.addDays(first, 19), "admin@acme.test", "CREATE", "PayRun", "Pay run " + label);
            audit(DateUtils.addDays(first, 20), "admin@acme.test", "CALCULATE", "PayRun", "Pay run " + label + " calculated");
            audit(DateUtils.addDays(first, 21), "admin@acme.test", "APPROVE", "PayRun", "Pay run " + label + " approved");
            audit(DateUtils.payDate(first), "admin@acme.test", "PAY", "PayRun", "Pay run " + label + " marked as paid");
        }
        audit(DateUtils.addDays(DateUtils.addMonths(today, -1), 4), "admin@acme.test", "DEACTIVATE", "Employee", "Ruby Evans");
        audit(DateUtils.firstOfMonth(today), "admin@acme.test", "CREATE", "PayRun", "Pay run " + DateUtils.month(today));
        audit(DateUtils.addDays(today, -1), "employee@acme.test", "SUBMIT", "Timesheet", "Emily Turner, week of " + DateUtils.addDays(DateUtils.weekStart(today), -7));
    }

    private void audit(String date, String who, String action, String entity, String details) {
        ContentValues cv = new ContentValues();
        cv.put("ts", DateUtils.millis(date) + 9 * 3600 * 1000L);
        cv.put("user_email", who);
        cv.put("action", action);
        cv.put("entity", entity);
        cv.put("details", details);
        db.insert("audit_log", null, cv);
    }
}
