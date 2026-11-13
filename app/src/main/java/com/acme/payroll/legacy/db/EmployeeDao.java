package com.acme.payroll.legacy.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.acme.payroll.legacy.model.Employee;
import com.acme.payroll.legacy.model.SalaryChange;

import java.util.ArrayList;
import java.util.List;

public class EmployeeDao {
    public static final int STATUS_ALL = 0;
    public static final int STATUS_ACTIVE = 1;
    public static final int STATUS_INACTIVE = 2;

    private static final String SELECT =
            "SELECT e.*, d.name AS department_name FROM employees e JOIN departments d ON d._id = e.department_id ";

    private final PayrollDbHelper helper;
    private final AuditDao audit;

    public EmployeeDao(Context context) {
        helper = PayrollDbHelper.getInstance(context);
        audit = new AuditDao(context);
    }

    static ContentValues toValues(Employee e) {
        ContentValues cv = new ContentValues();
        cv.put("first_name", e.firstName);
        cv.put("last_name", e.lastName);
        cv.put("email", e.email);
        cv.put("phone", e.phone);
        cv.put("job_title", e.jobTitle);
        cv.put("department_id", e.departmentId);
        cv.put("pay_type", e.payType);
        cv.put("annual_salary_cents", e.annualSalaryCents);
        cv.put("hourly_rate_cents", e.hourlyRateCents);
        cv.put("hire_date", e.hireDate);
        cv.put("active", e.active ? 1 : 0);
        cv.put("pension_opt_in", e.pensionOptIn ? 1 : 0);
        cv.put("other_deduction_cents", e.otherDeductionCents);
        return cv;
    }

    static Employee fromCursor(Cursor c) {
        Employee e = new Employee();
        e.id = c.getLong(c.getColumnIndexOrThrow("_id"));
        e.firstName = c.getString(c.getColumnIndexOrThrow("first_name"));
        e.lastName = c.getString(c.getColumnIndexOrThrow("last_name"));
        e.email = c.getString(c.getColumnIndexOrThrow("email"));
        e.phone = c.getString(c.getColumnIndexOrThrow("phone"));
        e.jobTitle = c.getString(c.getColumnIndexOrThrow("job_title"));
        e.departmentId = c.getLong(c.getColumnIndexOrThrow("department_id"));
        int deptName = c.getColumnIndex("department_name");
        if (deptName >= 0) e.departmentName = c.getString(deptName);
        e.payType = c.getString(c.getColumnIndexOrThrow("pay_type"));
        e.annualSalaryCents = c.getLong(c.getColumnIndexOrThrow("annual_salary_cents"));
        e.hourlyRateCents = c.getLong(c.getColumnIndexOrThrow("hourly_rate_cents"));
        e.hireDate = c.getString(c.getColumnIndexOrThrow("hire_date"));
        e.active = c.getInt(c.getColumnIndexOrThrow("active")) == 1;
        e.pensionOptIn = c.getInt(c.getColumnIndexOrThrow("pension_opt_in")) == 1;
        e.otherDeductionCents = c.getLong(c.getColumnIndexOrThrow("other_deduction_cents"));
        return e;
    }

    private String where(String search, long departmentId, int status, List<String> args) {
        StringBuilder sb = new StringBuilder("WHERE 1=1 ");
        if (search != null && search.trim().length() > 0) {
            String like = "%" + search.trim() + "%";
            sb.append("AND (e.first_name || ' ' || e.last_name LIKE ? OR e.email LIKE ? OR e.job_title LIKE ?) ");
            args.add(like);
            args.add(like);
            args.add(like);
        }
        if (departmentId > 0) {
            sb.append("AND e.department_id = ? ");
            args.add(String.valueOf(departmentId));
        }
        if (status == STATUS_ACTIVE) sb.append("AND e.active = 1 ");
        else if (status == STATUS_INACTIVE) sb.append("AND e.active = 0 ");
        return sb.toString();
    }

    public int count(String search, long departmentId, int status) {
        List<String> args = new ArrayList<String>();
        String sql = "SELECT COUNT(*) FROM employees e " + where(search, departmentId, status, args);
        Cursor c = helper.getReadableDatabase().rawQuery(sql, args.toArray(new String[0]));
        try {
            return c.moveToFirst() ? c.getInt(0) : 0;
        } finally {
            c.close();
        }
    }

    public List<Employee> list(String search, long departmentId, int status, String orderBy, int limit, int offset) {
        List<String> args = new ArrayList<String>();
        String sql = SELECT + where(search, departmentId, status, args) +
                "ORDER BY " + orderBy + " LIMIT " + limit + " OFFSET " + offset;
        List<Employee> result = new ArrayList<Employee>();
        Cursor c = helper.getReadableDatabase().rawQuery(sql, args.toArray(new String[0]));
        try {
            while (c.moveToNext()) {
                result.add(fromCursor(c));
            }
        } finally {
            c.close();
        }
        return result;
    }

    public List<Employee> listActive() {
        return list(null, 0, STATUS_ACTIVE, "e.last_name, e.first_name", 1000, 0);
    }

    public Employee get(long id) {
        Cursor c = helper.getReadableDatabase().rawQuery(SELECT + "WHERE e._id = ?", new String[]{String.valueOf(id)});
        try {
            return c.moveToFirst() ? fromCursor(c) : null;
        } finally {
            c.close();
        }
    }

    public boolean emailExists(String email, long excludeId) {
        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT _id FROM employees WHERE email = ? COLLATE NOCASE AND _id != ?",
                new String[]{email.trim(), String.valueOf(excludeId)});
        try {
            return c.moveToFirst();
        } finally {
            c.close();
        }
    }

    public long save(Employee e) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            if (e.id == 0) {
                e.id = db.insertOrThrow("employees", null, toValues(e));
                ContentValues h = new ContentValues();
                h.put("employee_id", e.id);
                h.put("effective_date", e.hireDate);
                h.put("annual_salary_cents", e.annualSalaryCents);
                h.put("hourly_rate_cents", e.hourlyRateCents);
                h.put("reason", "Starting pay");
                db.insert("salary_history", null, h);
                audit.log(db, "CREATE", "Employee", "Created " + e.getFullName());
            } else {
                db.update("employees", toValues(e), "_id = ?", new String[]{String.valueOf(e.id)});
                audit.log(db, "UPDATE", "Employee", "Updated " + e.getFullName());
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        return e.id;
    }

    public void setActive(long id, boolean active) {
        ContentValues cv = new ContentValues();
        cv.put("active", active ? 1 : 0);
        SQLiteDatabase db = helper.getWritableDatabase();
        db.update("employees", cv, "_id = ?", new String[]{String.valueOf(id)});
        audit.log(db, active ? "REACTIVATE" : "DEACTIVATE", "Employee", "Employee #" + id);
    }

    public List<SalaryChange> salaryHistory(long employeeId) {
        List<SalaryChange> list = new ArrayList<SalaryChange>();
        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT * FROM salary_history WHERE employee_id = ? ORDER BY effective_date DESC, _id DESC",
                new String[]{String.valueOf(employeeId)});
        try {
            while (c.moveToNext()) {
                SalaryChange s = new SalaryChange();
                s.id = c.getLong(c.getColumnIndexOrThrow("_id"));
                s.employeeId = employeeId;
                s.effectiveDate = c.getString(c.getColumnIndexOrThrow("effective_date"));
                s.annualSalaryCents = c.getLong(c.getColumnIndexOrThrow("annual_salary_cents"));
                s.hourlyRateCents = c.getLong(c.getColumnIndexOrThrow("hourly_rate_cents"));
                s.reason = c.getString(c.getColumnIndexOrThrow("reason"));
                list.add(s);
            }
        } finally {
            c.close();
        }
        return list;
    }

    public void addRaise(Employee e, long newCents, String effectiveDate, String reason) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues cv = new ContentValues();
            cv.put(e.isHourly() ? "hourly_rate_cents" : "annual_salary_cents", newCents);
            db.update("employees", cv, "_id = ?", new String[]{String.valueOf(e.id)});
            ContentValues h = new ContentValues();
            h.put("employee_id", e.id);
            h.put("effective_date", effectiveDate);
            h.put(e.isHourly() ? "hourly_rate_cents" : "annual_salary_cents", newCents);
            h.put("reason", reason);
            db.insert("salary_history", null, h);
            audit.log(db, "RAISE", "Employee", e.getFullName() + " from " + effectiveDate);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }
}
