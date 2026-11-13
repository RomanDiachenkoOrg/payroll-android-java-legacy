package com.acme.payroll.legacy.db;

import android.content.Context;
import android.database.Cursor;

import com.acme.payroll.legacy.model.User;
import com.acme.payroll.legacy.util.PasswordUtils;

import java.util.ArrayList;
import java.util.List;

public class UserDao {
    private final PayrollDbHelper helper;

    public UserDao(Context context) {
        helper = PayrollDbHelper.getInstance(context);
    }

    private static User fromCursor(Cursor c) {
        User u = new User();
        u.id = c.getLong(c.getColumnIndexOrThrow("_id"));
        u.email = c.getString(c.getColumnIndexOrThrow("email"));
        u.displayName = c.getString(c.getColumnIndexOrThrow("display_name"));
        u.passwordHash = c.getString(c.getColumnIndexOrThrow("password_hash"));
        u.salt = c.getString(c.getColumnIndexOrThrow("salt"));
        u.role = c.getString(c.getColumnIndexOrThrow("role"));
        u.employeeId = c.getLong(c.getColumnIndexOrThrow("employee_id"));
        u.departmentId = c.getLong(c.getColumnIndexOrThrow("department_id"));
        return u;
    }

    /** @return the user if email and password match, otherwise null */
    public User authenticate(String email, String password) {
        Cursor c = helper.getReadableDatabase().rawQuery("SELECT * FROM users WHERE email = ?", new String[]{email.trim()});
        try {
            if (!c.moveToFirst()) return null;
            User u = fromCursor(c);
            return PasswordUtils.matches(password, u.salt, u.passwordHash) ? u : null;
        } finally {
            c.close();
        }
    }

    public List<User> list() {
        List<User> list = new ArrayList<User>();
        Cursor c = helper.getReadableDatabase().rawQuery("SELECT * FROM users ORDER BY role, email", null);
        try {
            while (c.moveToNext()) list.add(fromCursor(c));
        } finally {
            c.close();
        }
        return list;
    }
}
