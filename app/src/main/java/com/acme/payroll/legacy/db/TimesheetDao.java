package com.acme.payroll.legacy.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.acme.payroll.legacy.model.Timesheet;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class TimesheetDao {
    private static final String SELECT =
            "SELECT t.*, e.first_name || ' ' || e.last_name AS employee_name, e.department_id, " +
                    "(SELECT COALESCE(SUM(hours), 0) FROM timesheet_entries x WHERE x.timesheet_id = t._id) AS total " +
                    "FROM timesheets t JOIN employees e ON e._id = t.employee_id ";

    private final PayrollDbHelper helper;
    private final AuditDao audit;

    public TimesheetDao(Context context) {
        helper = PayrollDbHelper.getInstance(context);
        audit = new AuditDao(context);
    }

    /**
     * @param status       null for all statuses
     * @param departmentId restrict to a department (managers), 0 for all
     * @param employeeId   restrict to one employee, 0 for all
     */
    public List<Timesheet> list(String status, long departmentId, long employeeId) {
        StringBuilder sql = new StringBuilder(SELECT).append("WHERE 1=1 ");
        List<String> args = new ArrayList<String>();
        if (status != null) {
            sql.append("AND t.status = ? ");
            args.add(status);
        }
        if (departmentId > 0) {
            sql.append("AND e.department_id = ? ");
            args.add(String.valueOf(departmentId));
        }
        if (employeeId > 0) {
            sql.append("AND t.employee_id = ? ");
            args.add(String.valueOf(employeeId));
        }
        sql.append("ORDER BY t.week_start DESC, employee_name");
        List<Timesheet> list = new ArrayList<Timesheet>();
        Cursor c = helper.getReadableDatabase().rawQuery(sql.toString(), args.toArray(new String[0]));
        try {
            while (c.moveToNext()) {
                Timesheet t = fromCursor(c);
                // list rows only need the total, keep it in slot 0
                t.hours[0] = c.getDouble(c.getColumnIndexOrThrow("total"));
                list.add(t);
            }
        } finally {
            c.close();
        }
        return list;
    }

    private static Timesheet fromCursor(Cursor c) {
        Timesheet t = new Timesheet();
        t.id = c.getLong(c.getColumnIndexOrThrow("_id"));
        t.employeeId = c.getLong(c.getColumnIndexOrThrow("employee_id"));
        t.employeeName = c.getString(c.getColumnIndexOrThrow("employee_name"));
        t.departmentId = c.getLong(c.getColumnIndexOrThrow("department_id"));
        t.weekStart = c.getString(c.getColumnIndexOrThrow("week_start"));
        t.status = c.getString(c.getColumnIndexOrThrow("status"));
        t.notes = c.getString(c.getColumnIndexOrThrow("notes"));
        t.rejectReason = c.getString(c.getColumnIndexOrThrow("reject_reason"));
        t.decidedBy = c.getString(c.getColumnIndexOrThrow("decided_by"));
        return t;
    }

    public Timesheet get(long id) {
        SQLiteDatabase db = helper.getReadableDatabase();
        Cursor c = db.rawQuery(SELECT + "WHERE t._id = ?", new String[]{String.valueOf(id)});
        Timesheet t;
        try {
            if (!c.moveToFirst()) return null;
            t = fromCursor(c);
        } finally {
            c.close();
        }
        Cursor e = db.rawQuery("SELECT day_index, hours FROM timesheet_entries WHERE timesheet_id = ?",
                new String[]{String.valueOf(id)});
        try {
            while (e.moveToNext()) {
                int day = e.getInt(0);
                if (day >= 0 && day < 7) t.hours[day] = e.getDouble(1);
            }
        } finally {
            e.close();
        }
        return t;
    }

    public boolean existsForWeek(long employeeId, String weekStart, long excludeId) {
        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT _id FROM timesheets WHERE employee_id = ? AND week_start = ? AND _id != ?",
                new String[]{String.valueOf(employeeId), weekStart, String.valueOf(excludeId)});
        try {
            return c.moveToFirst();
        } finally {
            c.close();
        }
    }

    public long save(Timesheet t) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues cv = new ContentValues();
            cv.put("employee_id", t.employeeId);
            cv.put("week_start", t.weekStart);
            cv.put("status", t.status);
            cv.put("notes", t.notes);
            cv.put("reject_reason", t.rejectReason);
            cv.put("updated_at", System.currentTimeMillis());
            if (t.id == 0) {
                t.id = db.insertOrThrow("timesheets", null, cv);
            } else {
                db.update("timesheets", cv, "_id = ?", new String[]{String.valueOf(t.id)});
                db.delete("timesheet_entries", "timesheet_id = ?", new String[]{String.valueOf(t.id)});
            }
            for (int day = 0; day < 7; day++) {
                ContentValues e = new ContentValues();
                e.put("timesheet_id", t.id);
                e.put("day_index", day);
                e.put("hours", t.hours[day]);
                db.insert("timesheet_entries", null, e);
            }
            if (Timesheet.SUBMITTED.equals(t.status)) {
                audit.log(db, "SUBMIT", "Timesheet", t.employeeName + ", week of " + t.weekStart);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        return t.id;
    }

    public void decide(Timesheet t, String status, String approver, String reason) {
        ContentValues cv = new ContentValues();
        cv.put("status", status);
        cv.put("decided_by", approver);
        cv.put("reject_reason", reason);
        cv.put("updated_at", System.currentTimeMillis());
        SQLiteDatabase db = helper.getWritableDatabase();
        db.update("timesheets", cv, "_id = ?", new String[]{String.valueOf(t.id)});
        audit.log(db, Timesheet.APPROVED.equals(status) ? "APPROVE" : "REJECT", "Timesheet",
                t.employeeName + ", week of " + t.weekStart);
    }

    public int countSubmitted(long departmentId) {
        String sql = "SELECT COUNT(*) FROM timesheets t JOIN employees e ON e._id = t.employee_id WHERE t.status = 'SUBMITTED'";
        String[] args = null;
        if (departmentId > 0) {
            sql += " AND e.department_id = ?";
            args = new String[]{String.valueOf(departmentId)};
        }
        Cursor c = helper.getReadableDatabase().rawQuery(sql, args);
        try {
            return c.moveToFirst() ? c.getInt(0) : 0;
        } finally {
            c.close();
        }
    }

    /** Totals of approved weeks starting inside [from, to]. Used by the pay run calculation. */
    static List<BigDecimal> approvedWeeks(SQLiteDatabase db, long employeeId, String from, String to) {
        List<BigDecimal> weeks = new ArrayList<BigDecimal>();
        Cursor c = db.rawQuery(
                "SELECT (SELECT COALESCE(SUM(hours), 0) FROM timesheet_entries x WHERE x.timesheet_id = t._id) " +
                        "FROM timesheets t WHERE t.employee_id = ? AND t.status = 'APPROVED' " +
                        "AND t.week_start >= ? AND t.week_start <= ?",
                new String[]{String.valueOf(employeeId), from, to});
        try {
            while (c.moveToNext()) {
                weeks.add(BigDecimal.valueOf(c.getDouble(0)));
            }
        } finally {
            c.close();
        }
        return weeks;
    }
}
