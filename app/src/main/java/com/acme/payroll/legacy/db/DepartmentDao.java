package com.acme.payroll.legacy.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteConstraintException;
import android.database.sqlite.SQLiteDatabase;

import com.acme.payroll.legacy.model.Department;

import java.util.ArrayList;
import java.util.List;

public class DepartmentDao {
    private final PayrollDbHelper helper;
    private final AuditDao audit;

    public DepartmentDao(Context context) {
        helper = PayrollDbHelper.getInstance(context);
        audit = new AuditDao(context);
    }

    public List<Department> listWithCounts() {
        List<Department> list = new ArrayList<Department>();
        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT d._id, d.name, d.code, d.cost_center, " +
                        "SUM(CASE WHEN e.active = 1 THEN 1 ELSE 0 END) AS active_count, COUNT(e._id) AS total_count " +
                        "FROM departments d LEFT JOIN employees e ON e.department_id = d._id " +
                        "GROUP BY d._id ORDER BY d.name", null);
        try {
            while (c.moveToNext()) {
                Department d = new Department(c.getLong(0), c.getString(1), c.getString(2), c.getString(3));
                d.activeCount = c.getInt(4);
                d.totalCount = c.getInt(5);
                list.add(d);
            }
        } finally {
            c.close();
        }
        return list;
    }

    public List<Department> list() {
        return listWithCounts();
    }

    /** @return null on success, otherwise an error message for the user */
    public String save(Department d) {
        if (d.name == null || d.name.trim().length() == 0) return "Name is required";
        String code = d.code == null ? "" : d.code.trim().toUpperCase();
        if (code.length() < 2 || code.length() > 6) return "Code must be 2-6 characters";
        ContentValues cv = new ContentValues();
        cv.put("name", d.name.trim());
        cv.put("code", code);
        cv.put("cost_center", d.costCenter == null ? "" : d.costCenter.trim());
        SQLiteDatabase db = helper.getWritableDatabase();
        try {
            if (d.id == 0) {
                db.insertOrThrow("departments", null, cv);
                audit.log(db, "CREATE", "Department", d.name);
            } else {
                db.update("departments", cv, "_id = ?", new String[]{String.valueOf(d.id)});
                audit.log(db, "UPDATE", "Department", d.name);
            }
        } catch (SQLiteConstraintException e) {
            return "Code " + code + " is already used";
        }
        return null;
    }

    /** @return null on success, otherwise an error message for the user */
    public String delete(Department d) {
        SQLiteDatabase db = helper.getWritableDatabase();
        Cursor c = db.rawQuery("SELECT COUNT(*) FROM employees WHERE department_id = ? AND active = 1",
                new String[]{String.valueOf(d.id)});
        int active;
        try {
            c.moveToFirst();
            active = c.getInt(0);
        } finally {
            c.close();
        }
        if (active > 0) {
            return "Cannot delete " + d.name + ": it still has " + active + " active employee(s).";
        }
        try {
            db.delete("departments", "_id = ?", new String[]{String.valueOf(d.id)});
        } catch (SQLiteConstraintException e) {
            return "Cannot delete " + d.name + ": former employees still reference it.";
        }
        audit.log(db, "DELETE", "Department", d.name);
        return null;
    }
}
