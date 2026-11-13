package com.acme.payroll.legacy.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.acme.payroll.legacy.calc.MoneyUtils;
import com.acme.payroll.legacy.calc.PayResult;
import com.acme.payroll.legacy.calc.PayrollCalculator;
import com.acme.payroll.legacy.model.DepartmentCost;
import com.acme.payroll.legacy.model.Employee;
import com.acme.payroll.legacy.model.PayRun;
import com.acme.payroll.legacy.model.Payslip;
import com.acme.payroll.legacy.util.DateUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class PayRunDao {
    private static final String PAYSLIP_SELECT =
            "SELECT p.*, e.first_name || ' ' || e.last_name AS employee_name, e.email, e.job_title, " +
                    "r.period_start, r.period_end, r.pay_date " +
                    "FROM payslips p JOIN employees e ON e._id = p.employee_id JOIN pay_runs r ON r._id = p.pay_run_id ";

    private final Context context;
    private final PayrollDbHelper helper;
    private final AuditDao audit;

    public PayRunDao(Context context) {
        this.context = context.getApplicationContext();
        helper = PayrollDbHelper.getInstance(context);
        audit = new AuditDao(context);
    }

    static ContentValues payslipValues(long runId, long employeeId, PayResult r) {
        ContentValues cv = new ContentValues();
        cv.put("pay_run_id", runId);
        cv.put("employee_id", employeeId);
        cv.put("regular_hours", r.regularHours.doubleValue());
        cv.put("overtime_hours", r.overtimeHours.doubleValue());
        cv.put("gross_cents", MoneyUtils.toCents(r.gross));
        cv.put("tax_cents", MoneyUtils.toCents(r.tax));
        cv.put("social_cents", MoneyUtils.toCents(r.social));
        cv.put("pension_cents", MoneyUtils.toCents(r.pension));
        cv.put("other_cents", MoneyUtils.toCents(r.other));
        cv.put("net_cents", MoneyUtils.toCents(r.net));
        return cv;
    }

    private static PayRun runFromCursor(Cursor c) {
        PayRun r = new PayRun();
        r.id = c.getLong(c.getColumnIndexOrThrow("_id"));
        r.periodStart = c.getString(c.getColumnIndexOrThrow("period_start"));
        r.periodEnd = c.getString(c.getColumnIndexOrThrow("period_end"));
        r.payDate = c.getString(c.getColumnIndexOrThrow("pay_date"));
        r.status = c.getString(c.getColumnIndexOrThrow("status"));
        r.approvedBy = c.getString(c.getColumnIndexOrThrow("approved_by"));
        r.paidAt = c.getString(c.getColumnIndexOrThrow("paid_at"));
        int idx = c.getColumnIndex("payslip_count");
        if (idx >= 0) {
            r.payslipCount = c.getInt(idx);
            r.grossCents = c.getLong(c.getColumnIndexOrThrow("gross"));
            r.netCents = c.getLong(c.getColumnIndexOrThrow("net"));
        }
        return r;
    }

    public List<PayRun> list() {
        List<PayRun> list = new ArrayList<PayRun>();
        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT r.*, COUNT(p._id) AS payslip_count, COALESCE(SUM(p.gross_cents), 0) AS gross, " +
                        "COALESCE(SUM(p.net_cents), 0) AS net FROM pay_runs r LEFT JOIN payslips p ON p.pay_run_id = r._id " +
                        "GROUP BY r._id ORDER BY r.period_start DESC", null);
        try {
            while (c.moveToNext()) list.add(runFromCursor(c));
        } finally {
            c.close();
        }
        return list;
    }

    public PayRun get(long id) {
        for (PayRun r : list()) {
            if (r.id == id) return r;
        }
        return null;
    }

    public PayRun lastPaid() {
        for (PayRun r : list()) {
            if (PayRun.PAID.equals(r.status)) return r;
        }
        return null;
    }

    public PayRun nextOpen() {
        PayRun next = null;
        for (PayRun r : list()) {
            if (!PayRun.PAID.equals(r.status)) next = r; // list is newest first, keep the oldest open one
        }
        return next;
    }

    /** @return the new id, or -1 if a run already exists for that month */
    public long create(String firstOfMonth) {
        SQLiteDatabase db = helper.getWritableDatabase();
        Cursor c = db.rawQuery("SELECT _id FROM pay_runs WHERE period_start = ?", new String[]{firstOfMonth});
        try {
            if (c.moveToFirst()) return -1;
        } finally {
            c.close();
        }
        ContentValues cv = new ContentValues();
        cv.put("period_start", firstOfMonth);
        cv.put("period_end", DateUtils.lastOfMonth(firstOfMonth));
        cv.put("pay_date", DateUtils.payDate(firstOfMonth));
        cv.put("status", PayRun.DRAFT);
        long id = db.insert("pay_runs", null, cv);
        audit.log(db, "CREATE", "PayRun", "Pay run " + DateUtils.month(firstOfMonth));
        return id;
    }

    public void calculate(PayRun run) {
        if (!PayRun.DRAFT.equals(run.status) && !PayRun.CALCULATED.equals(run.status)) {
            throw new IllegalStateException("Pay run can no longer be recalculated");
        }
        PayrollCalculator calc = new SettingsDao(context).calculator();
        List<Employee> employees = new EmployeeDao(context).listActive();
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete("payslips", "pay_run_id = ?", new String[]{String.valueOf(run.id)});
            for (Employee e : employees) {
                if (e.hireDate.compareTo(run.periodEnd) > 0) continue;
                BigDecimal other = MoneyUtils.fromCents(e.otherDeductionCents);
                PayResult r;
                if (e.isHourly()) {
                    List<BigDecimal> weeks = TimesheetDao.approvedWeeks(db, e.id, run.periodStart, run.periodEnd);
                    if (weeks.isEmpty()) continue;
                    r = calc.hourly(MoneyUtils.fromCents(e.hourlyRateCents), weeks, e.pensionOptIn, other);
                } else {
                    r = calc.salaried(MoneyUtils.fromCents(e.annualSalaryCents), e.pensionOptIn, other);
                }
                db.insert("payslips", null, payslipValues(run.id, e.id, r));
            }
            setStatus(db, run.id, PayRun.CALCULATED, null);
            audit.log(db, "CALCULATE", "PayRun", "Pay run " + DateUtils.month(run.periodStart) + " calculated");
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public void approve(PayRun run, String approver) {
        if (!PayRun.CALCULATED.equals(run.status)) throw new IllegalStateException("Calculate the pay run first");
        SQLiteDatabase db = helper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("status", PayRun.APPROVED);
        cv.put("approved_by", approver);
        db.update("pay_runs", cv, "_id = ?", new String[]{String.valueOf(run.id)});
        audit.log(db, "APPROVE", "PayRun", "Pay run " + DateUtils.month(run.periodStart) + " approved");
    }

    public void markPaid(PayRun run) {
        if (!PayRun.APPROVED.equals(run.status)) throw new IllegalStateException("Only approved pay runs can be paid");
        SQLiteDatabase db = helper.getWritableDatabase();
        setStatus(db, run.id, PayRun.PAID, DateUtils.today());
        audit.log(db, "PAY", "PayRun", "Pay run " + DateUtils.month(run.periodStart) + " marked as paid");
    }

    private void setStatus(SQLiteDatabase db, long id, String status, String paidAt) {
        ContentValues cv = new ContentValues();
        cv.put("status", status);
        if (paidAt != null) cv.put("paid_at", paidAt);
        db.update("pay_runs", cv, "_id = ?", new String[]{String.valueOf(id)});
    }

    private static Payslip payslipFromCursor(Cursor c) {
        Payslip p = new Payslip();
        p.id = c.getLong(c.getColumnIndexOrThrow("_id"));
        p.payRunId = c.getLong(c.getColumnIndexOrThrow("pay_run_id"));
        p.employeeId = c.getLong(c.getColumnIndexOrThrow("employee_id"));
        p.employeeName = c.getString(c.getColumnIndexOrThrow("employee_name"));
        p.employeeEmail = c.getString(c.getColumnIndexOrThrow("email"));
        p.jobTitle = c.getString(c.getColumnIndexOrThrow("job_title"));
        p.periodStart = c.getString(c.getColumnIndexOrThrow("period_start"));
        p.periodEnd = c.getString(c.getColumnIndexOrThrow("period_end"));
        p.payDate = c.getString(c.getColumnIndexOrThrow("pay_date"));
        p.regularHours = c.getDouble(c.getColumnIndexOrThrow("regular_hours"));
        p.overtimeHours = c.getDouble(c.getColumnIndexOrThrow("overtime_hours"));
        p.grossCents = c.getLong(c.getColumnIndexOrThrow("gross_cents"));
        p.taxCents = c.getLong(c.getColumnIndexOrThrow("tax_cents"));
        p.socialCents = c.getLong(c.getColumnIndexOrThrow("social_cents"));
        p.pensionCents = c.getLong(c.getColumnIndexOrThrow("pension_cents"));
        p.otherCents = c.getLong(c.getColumnIndexOrThrow("other_cents"));
        p.netCents = c.getLong(c.getColumnIndexOrThrow("net_cents"));
        return p;
    }

    private List<Payslip> queryPayslips(String where, String[] args) {
        List<Payslip> list = new ArrayList<Payslip>();
        Cursor c = helper.getReadableDatabase().rawQuery(PAYSLIP_SELECT + where, args);
        try {
            while (c.moveToNext()) list.add(payslipFromCursor(c));
        } finally {
            c.close();
        }
        return list;
    }

    public List<Payslip> payslipsForRun(long runId) {
        return queryPayslips("WHERE p.pay_run_id = ? ORDER BY e.last_name, e.first_name", new String[]{String.valueOf(runId)});
    }

    public List<Payslip> payslipsForEmployee(long employeeId) {
        return queryPayslips("WHERE p.employee_id = ? AND r.status IN ('APPROVED', 'PAID') ORDER BY r.period_start DESC",
                new String[]{String.valueOf(employeeId)});
    }

    public Payslip payslip(long id) {
        List<Payslip> list = queryPayslips("WHERE p._id = ?", new String[]{String.valueOf(id)});
        return list.isEmpty() ? null : list.get(0);
    }

    public List<DepartmentCost> costByDepartment(String from, String to) {
        List<DepartmentCost> list = new ArrayList<DepartmentCost>();
        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT d.name, COUNT(DISTINCT p.employee_id), SUM(p.gross_cents), SUM(p.tax_cents), " +
                        "SUM(p.social_cents), SUM(p.pension_cents), SUM(p.net_cents) " +
                        "FROM payslips p JOIN pay_runs r ON r._id = p.pay_run_id " +
                        "JOIN employees e ON e._id = p.employee_id JOIN departments d ON d._id = e.department_id " +
                        "WHERE r.status IN ('APPROVED', 'PAID') AND r.period_start >= ? AND r.period_end <= ? " +
                        "GROUP BY d._id ORDER BY d.name",
                new String[]{from, to});
        try {
            while (c.moveToNext()) {
                DepartmentCost dc = new DepartmentCost();
                dc.department = c.getString(0);
                dc.headcount = c.getInt(1);
                dc.grossCents = c.getLong(2);
                dc.taxCents = c.getLong(3);
                dc.socialCents = c.getLong(4);
                dc.pensionCents = c.getLong(5);
                dc.netCents = c.getLong(6);
                list.add(dc);
            }
        } finally {
            c.close();
        }
        return list;
    }
}
