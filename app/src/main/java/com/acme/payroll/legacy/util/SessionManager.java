package com.acme.payroll.legacy.util;

import android.content.Context;
import android.content.SharedPreferences;

import com.acme.payroll.legacy.model.User;

/** Keeps the signed-in user in SharedPreferences. */
public class SessionManager {
    private static final String PREFS = "payroll_session";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_EMAIL = "email";
    private static final String KEY_NAME = "display_name";
    private static final String KEY_ROLE = "role";
    private static final String KEY_EMPLOYEE_ID = "employee_id";
    private static final String KEY_DEPARTMENT_ID = "department_id";
    private static final String KEY_LAST_EMAIL = "last_email";

    private static SessionManager instance;
    private final SharedPreferences prefs;

    private SessionManager(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static synchronized SessionManager get(Context context) {
        if (instance == null) {
            instance = new SessionManager(context);
        }
        return instance;
    }

    public void login(User user) {
        prefs.edit()
                .putLong(KEY_USER_ID, user.id)
                .putString(KEY_EMAIL, user.email)
                .putString(KEY_NAME, user.displayName)
                .putString(KEY_ROLE, user.role)
                .putLong(KEY_EMPLOYEE_ID, user.employeeId)
                .putLong(KEY_DEPARTMENT_ID, user.departmentId)
                .putString(KEY_LAST_EMAIL, user.email)
                .apply();
    }

    public void logout() {
        String last = getLastEmail();
        prefs.edit().clear().putString(KEY_LAST_EMAIL, last).apply();
    }

    public boolean isLoggedIn() {
        return prefs.getLong(KEY_USER_ID, 0) > 0;
    }

    public String getEmail() {
        return prefs.getString(KEY_EMAIL, "");
    }

    public String getDisplayName() {
        return prefs.getString(KEY_NAME, "");
    }

    public String getRole() {
        return prefs.getString(KEY_ROLE, User.ROLE_EMPLOYEE);
    }

    public long getEmployeeId() {
        return prefs.getLong(KEY_EMPLOYEE_ID, 0);
    }

    public long getDepartmentId() {
        return prefs.getLong(KEY_DEPARTMENT_ID, 0);
    }

    public String getLastEmail() {
        return prefs.getString(KEY_LAST_EMAIL, "");
    }

    public boolean isAdmin() {
        return User.ROLE_ADMIN.equals(getRole());
    }

    public boolean isManager() {
        return User.ROLE_MANAGER.equals(getRole());
    }

    public boolean isEmployee() {
        return User.ROLE_EMPLOYEE.equals(getRole());
    }

    public boolean canApprove() {
        return isAdmin() || isManager();
    }
}
