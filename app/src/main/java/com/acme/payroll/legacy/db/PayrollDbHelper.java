package com.acme.payroll.legacy.db;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

public class PayrollDbHelper extends SQLiteOpenHelper {
    private static final String TAG = "PayrollDbHelper";
    public static final String DATABASE_NAME = "payroll_legacy.db";
    // v1: initial schema, v2: pension opt-in, v3: timesheet notes + audit log
    public static final int DATABASE_VERSION = 3;

    private static PayrollDbHelper instance;

    public static synchronized PayrollDbHelper getInstance(Context context) {
        if (instance == null) {
            instance = new PayrollDbHelper(context.getApplicationContext());
        }
        return instance;
    }

    private PayrollDbHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE departments (" +
                "_id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "name TEXT NOT NULL," +
                "code TEXT NOT NULL UNIQUE," +
                "cost_center TEXT)");
        db.execSQL("CREATE TABLE employees (" +
                "_id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "first_name TEXT NOT NULL," +
                "last_name TEXT NOT NULL," +
                "email TEXT NOT NULL UNIQUE COLLATE NOCASE," +
                "phone TEXT," +
                "job_title TEXT," +
                "department_id INTEGER NOT NULL REFERENCES departments(_id)," +
                "pay_type TEXT NOT NULL," +
                "annual_salary_cents INTEGER DEFAULT 0," +
                "hourly_rate_cents INTEGER DEFAULT 0," +
                "hire_date TEXT NOT NULL," +
                "active INTEGER NOT NULL DEFAULT 1," +
                "pension_opt_in INTEGER NOT NULL DEFAULT 0," +
                "other_deduction_cents INTEGER NOT NULL DEFAULT 0)");
        db.execSQL("CREATE TABLE salary_history (" +
                "_id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "employee_id INTEGER NOT NULL REFERENCES employees(_id) ON DELETE CASCADE," +
                "effective_date TEXT NOT NULL," +
                "annual_salary_cents INTEGER DEFAULT 0," +
                "hourly_rate_cents INTEGER DEFAULT 0," +
                "reason TEXT)");
        db.execSQL("CREATE TABLE timesheets (" +
                "_id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "employee_id INTEGER NOT NULL REFERENCES employees(_id) ON DELETE CASCADE," +
                "week_start TEXT NOT NULL," +
                "status TEXT NOT NULL DEFAULT 'DRAFT'," +
                "notes TEXT DEFAULT ''," +
                "reject_reason TEXT," +
                "decided_by TEXT," +
                "updated_at INTEGER," +
                "UNIQUE(employee_id, week_start))");
        db.execSQL("CREATE TABLE timesheet_entries (" +
                "_id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "timesheet_id INTEGER NOT NULL REFERENCES timesheets(_id) ON DELETE CASCADE," +
                "day_index INTEGER NOT NULL," +
                "hours REAL NOT NULL DEFAULT 0)");
        db.execSQL("CREATE TABLE pay_runs (" +
                "_id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "period_start TEXT NOT NULL UNIQUE," +
                "period_end TEXT NOT NULL," +
                "pay_date TEXT NOT NULL," +
                "status TEXT NOT NULL DEFAULT 'DRAFT'," +
                "approved_by TEXT," +
                "paid_at TEXT)");
        db.execSQL("CREATE TABLE payslips (" +
                "_id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "pay_run_id INTEGER NOT NULL REFERENCES pay_runs(_id) ON DELETE CASCADE," +
                "employee_id INTEGER NOT NULL REFERENCES employees(_id)," +
                "regular_hours REAL DEFAULT 0," +
                "overtime_hours REAL DEFAULT 0," +
                "gross_cents INTEGER, tax_cents INTEGER, social_cents INTEGER," +
                "pension_cents INTEGER, other_cents INTEGER, net_cents INTEGER)");
        db.execSQL("CREATE TABLE deduction_types (" +
                "_id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "code TEXT UNIQUE, name TEXT, kind TEXT, default_amount TEXT)");
        db.execSQL("CREATE TABLE users (" +
                "_id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "email TEXT NOT NULL UNIQUE COLLATE NOCASE," +
                "display_name TEXT," +
                "password_hash TEXT NOT NULL," +
                "salt TEXT NOT NULL," +
                "role TEXT NOT NULL," +
                "employee_id INTEGER," +
                "department_id INTEGER)");
        createAuditTable(db);
        db.execSQL("CREATE TABLE tax_bands (" +
                "_id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "from_amount TEXT NOT NULL, up_to_amount TEXT, rate_percent TEXT NOT NULL)");
        db.execSQL("CREATE TABLE settings (key TEXT PRIMARY KEY, value TEXT)");

        db.execSQL("CREATE INDEX idx_employees_department ON employees(department_id)");
        db.execSQL("CREATE INDEX idx_payslips_run ON payslips(pay_run_id)");

        Log.i(TAG, "Schema created, loading sample data");
        new DataSeeder(db).seed();
    }

    private void createAuditTable(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE audit_log (" +
                "_id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "ts INTEGER NOT NULL," +
                "user_email TEXT," +
                "action TEXT," +
                "entity TEXT," +
                "details TEXT)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        Log.i(TAG, "Upgrading database " + oldVersion + " -> " + newVersion);
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE employees ADD COLUMN pension_opt_in INTEGER NOT NULL DEFAULT 0");
        }
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE timesheets ADD COLUMN notes TEXT DEFAULT ''");
            createAuditTable(db);
        }
    }
}
