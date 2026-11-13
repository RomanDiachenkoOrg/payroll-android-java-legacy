package com.acme.payroll.legacy.ui;

import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.acme.payroll.legacy.R;
import com.acme.payroll.legacy.db.AuditDao;
import com.acme.payroll.legacy.ui.departments.DepartmentsActivity;
import com.acme.payroll.legacy.ui.employees.EmployeeDetailActivity;
import com.acme.payroll.legacy.ui.employees.EmployeeListActivity;
import com.acme.payroll.legacy.ui.login.LoginActivity;
import com.acme.payroll.legacy.ui.main.MainActivity;
import com.acme.payroll.legacy.ui.payruns.PayRunListActivity;
import com.acme.payroll.legacy.ui.reports.ReportsActivity;
import com.acme.payroll.legacy.ui.settings.SettingsActivity;
import com.acme.payroll.legacy.ui.timesheets.TimesheetListActivity;
import com.acme.payroll.legacy.util.SessionManager;

/** Common options menu and session guard for every signed-in screen. */
public abstract class BaseActivity extends AppCompatActivity {

    protected SessionManager session;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        session = SessionManager.get(this);
        if (!session.isLoggedIn()) {
            goToLogin();
        }
    }

    protected void enableUp() {
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        boolean admin = session.isAdmin();
        boolean employee = session.isEmployee();
        menu.findItem(R.id.menu_employees).setVisible(!employee);
        menu.findItem(R.id.menu_my_profile).setVisible(employee);
        menu.findItem(R.id.menu_payruns).setVisible(admin);
        menu.findItem(R.id.menu_departments).setVisible(!employee);
        menu.findItem(R.id.menu_reports).setVisible(session.canApprove());
        menu.findItem(R.id.menu_settings).setVisible(admin);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == android.R.id.home) {
            finish();
            return true;
        } else if (id == R.id.menu_dashboard) {
            open(MainActivity.class);
        } else if (id == R.id.menu_employees) {
            open(EmployeeListActivity.class);
        } else if (id == R.id.menu_my_profile) {
            Intent i = new Intent(this, EmployeeDetailActivity.class);
            i.putExtra(EmployeeDetailActivity.EXTRA_EMPLOYEE_ID, session.getEmployeeId());
            startActivity(i);
        } else if (id == R.id.menu_timesheets) {
            open(TimesheetListActivity.class);
        } else if (id == R.id.menu_payruns) {
            open(PayRunListActivity.class);
        } else if (id == R.id.menu_departments) {
            open(DepartmentsActivity.class);
        } else if (id == R.id.menu_reports) {
            open(ReportsActivity.class);
        } else if (id == R.id.menu_settings) {
            open(SettingsActivity.class);
        } else if (id == R.id.menu_logout) {
            confirmLogout();
        } else {
            return super.onOptionsItemSelected(item);
        }
        return true;
    }

    private void open(Class<?> cls) {
        if (cls.isInstance(this)) return;
        Intent i = new Intent(this, cls);
        if (cls == MainActivity.class) i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
        startActivity(i);
    }

    private void confirmLogout() {
        new AlertDialog.Builder(this)
                .setMessage(R.string.confirm_logout)
                .setPositiveButton(R.string.action_logout, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        new AuditDao(BaseActivity.this).log("LOGOUT", "User", "Signed out");
                        session.logout();
                        goToLogin();
                    }
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    protected void goToLogin() {
        Intent i = new Intent(this, LoginActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }
}
