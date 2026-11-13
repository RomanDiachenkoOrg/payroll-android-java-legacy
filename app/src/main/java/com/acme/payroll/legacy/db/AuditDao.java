package com.acme.payroll.legacy.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.acme.payroll.legacy.model.AuditEntry;
import com.acme.payroll.legacy.util.SessionManager;

import java.util.ArrayList;
import java.util.List;

public class AuditDao {
    private final PayrollDbHelper helper;
    private final SessionManager session;

    public AuditDao(Context context) {
        helper = PayrollDbHelper.getInstance(context);
        session = SessionManager.get(context);
    }

    public void log(String action, String entity, String details) {
        log(helper.getWritableDatabase(), action, entity, details);
    }

    void log(SQLiteDatabase db, String action, String entity, String details) {
        String who = session.isLoggedIn() ? session.getEmail() : "anonymous";
        logAs(db, who, action, entity, details);
    }

    public void logAs(String who, String action, String entity, String details) {
        logAs(helper.getWritableDatabase(), who, action, entity, details);
    }

    private void logAs(SQLiteDatabase db, String who, String action, String entity, String details) {
        ContentValues cv = new ContentValues();
        cv.put("ts", System.currentTimeMillis());
        cv.put("user_email", who);
        cv.put("action", action);
        cv.put("entity", entity);
        cv.put("details", details);
        db.insert("audit_log", null, cv);
    }

    /** @param filter free text matched against user, entity and details; may be empty */
    public List<AuditEntry> list(String filter, String action) {
        StringBuilder sql = new StringBuilder("SELECT * FROM audit_log WHERE 1=1");
        List<String> args = new ArrayList<String>();
        if (filter != null && filter.trim().length() > 0) {
            sql.append(" AND (user_email LIKE ? OR entity LIKE ? OR details LIKE ?)");
            String like = "%" + filter.trim() + "%";
            args.add(like);
            args.add(like);
            args.add(like);
        }
        if (action != null) {
            sql.append(" AND action = ?");
            args.add(action);
        }
        sql.append(" ORDER BY ts DESC LIMIT 300");
        List<AuditEntry> list = new ArrayList<AuditEntry>();
        Cursor c = helper.getReadableDatabase().rawQuery(sql.toString(), args.toArray(new String[0]));
        try {
            while (c.moveToNext()) {
                AuditEntry a = new AuditEntry();
                a.id = c.getLong(c.getColumnIndexOrThrow("_id"));
                a.timestamp = c.getLong(c.getColumnIndexOrThrow("ts"));
                a.userEmail = c.getString(c.getColumnIndexOrThrow("user_email"));
                a.action = c.getString(c.getColumnIndexOrThrow("action"));
                a.entity = c.getString(c.getColumnIndexOrThrow("entity"));
                a.details = c.getString(c.getColumnIndexOrThrow("details"));
                list.add(a);
            }
        } finally {
            c.close();
        }
        return list;
    }

    public List<String> actions() {
        List<String> list = new ArrayList<String>();
        Cursor c = helper.getReadableDatabase().rawQuery("SELECT DISTINCT action FROM audit_log ORDER BY action", null);
        try {
            while (c.moveToNext()) list.add(c.getString(0));
        } finally {
            c.close();
        }
        return list;
    }
}
