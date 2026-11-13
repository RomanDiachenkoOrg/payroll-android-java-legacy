package com.acme.payroll.legacy.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.acme.payroll.legacy.calc.PayrollCalculator;
import com.acme.payroll.legacy.calc.TaxBand;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class SettingsDao {
    public static final String SOCIAL = "social_percent";
    public static final String PENSION = "pension_percent";

    private final PayrollDbHelper helper;
    private final AuditDao audit;

    public SettingsDao(Context context) {
        helper = PayrollDbHelper.getInstance(context);
        audit = new AuditDao(context);
    }

    public List<TaxBand> taxBands() {
        List<TaxBand> list = new ArrayList<TaxBand>();
        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT from_amount, up_to_amount, rate_percent FROM tax_bands ORDER BY CAST(from_amount AS REAL)", null);
        try {
            while (c.moveToNext()) {
                list.add(new TaxBand(c.getString(0), c.getString(1), c.getString(2)));
            }
        } finally {
            c.close();
        }
        return list;
    }

    public String get(String key, String fallback) {
        Cursor c = helper.getReadableDatabase().rawQuery("SELECT value FROM settings WHERE key = ?", new String[]{key});
        try {
            return c.moveToFirst() ? c.getString(0) : fallback;
        } finally {
            c.close();
        }
    }

    public PayrollCalculator calculator() {
        List<TaxBand> bands = taxBands();
        if (bands.isEmpty()) bands = PayrollCalculator.defaultBands();
        return new PayrollCalculator(bands, new BigDecimal(get(SOCIAL, "5")), new BigDecimal(get(PENSION, "3")));
    }

    public void save(List<TaxBand> bands, String social, String pension) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete("tax_bands", null, null);
            StringBuilder summary = new StringBuilder();
            for (TaxBand b : bands) {
                ContentValues cv = new ContentValues();
                cv.put("from_amount", b.from.toPlainString());
                cv.put("up_to_amount", b.upTo == null ? null : b.upTo.toPlainString());
                cv.put("rate_percent", b.ratePercent.toPlainString());
                db.insert("tax_bands", null, cv);
                summary.append(b.from.toPlainString()).append('-')
                        .append(b.upTo == null ? "+" : b.upTo.toPlainString())
                        .append(": ").append(b.ratePercent.toPlainString()).append("%; ");
            }
            ContentValues s = new ContentValues();
            s.put("key", SOCIAL);
            s.put("value", social);
            db.insertWithOnConflict("settings", null, s, SQLiteDatabase.CONFLICT_REPLACE);
            ContentValues p = new ContentValues();
            p.put("key", PENSION);
            p.put("value", pension);
            db.insertWithOnConflict("settings", null, p, SQLiteDatabase.CONFLICT_REPLACE);
            audit.log(db, "UPDATE", "TaxSettings", summary + "social " + social + "%, pension " + pension + "%");
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }
}
