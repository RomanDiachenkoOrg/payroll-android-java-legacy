package com.acme.payroll.legacy.ui.employees;

import android.app.DatePickerDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import com.acme.payroll.legacy.R;
import com.acme.payroll.legacy.calc.MoneyUtils;
import com.acme.payroll.legacy.db.EmployeeDao;
import com.acme.payroll.legacy.db.PayRunDao;
import com.acme.payroll.legacy.model.Employee;
import com.acme.payroll.legacy.model.Payslip;
import com.acme.payroll.legacy.model.SalaryChange;
import com.acme.payroll.legacy.ui.BaseActivity;
import com.acme.payroll.legacy.ui.payruns.PayslipActivity;
import com.acme.payroll.legacy.util.BackgroundTask;
import com.acme.payroll.legacy.util.DateUtils;

import java.math.BigDecimal;
import java.util.Calendar;
import java.util.List;

public class EmployeeDetailActivity extends BaseActivity {
    public static final String EXTRA_EMPLOYEE_ID = "employee_id";

    private long employeeId;
    private Employee employee;
    private EmployeeDao employeeDao;

    private TextView tvName, tvTitle, tvStatus, tvDepartment, tvEmail, tvPhone, tvHireDate, tvPay, tvDeductions;
    private LinearLayout llHistory, llPayslips;
    private Button btnAddRaise, btnToggleActive;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) return;
        setContentView(R.layout.activity_employee_detail);
        enableUp();

        employeeId = getIntent().getLongExtra(EXTRA_EMPLOYEE_ID, 0);
        if (session.isEmployee() && employeeId != session.getEmployeeId()) {
            // employees may only look at their own record
            employeeId = session.getEmployeeId();
        }
        employeeDao = new EmployeeDao(this);

        tvName = (TextView) findViewById(R.id.tv_detail_name);
        tvTitle = (TextView) findViewById(R.id.tv_detail_title);
        tvStatus = (TextView) findViewById(R.id.tv_detail_status);
        tvDepartment = (TextView) findViewById(R.id.tv_detail_department);
        tvEmail = (TextView) findViewById(R.id.tv_detail_email);
        tvPhone = (TextView) findViewById(R.id.tv_detail_phone);
        tvHireDate = (TextView) findViewById(R.id.tv_detail_hire_date);
        tvPay = (TextView) findViewById(R.id.tv_detail_pay);
        tvDeductions = (TextView) findViewById(R.id.tv_detail_deductions);
        llHistory = (LinearLayout) findViewById(R.id.ll_salary_history);
        llPayslips = (LinearLayout) findViewById(R.id.ll_payslips);
        btnAddRaise = (Button) findViewById(R.id.btn_add_raise);
        btnToggleActive = (Button) findViewById(R.id.btn_toggle_active);

        btnAddRaise.setVisibility(session.isAdmin() ? View.VISIBLE : View.GONE);
        btnToggleActive.setVisibility(session.isAdmin() ? View.VISIBLE : View.GONE);
        btnAddRaise.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showRaiseDialog();
            }
        });
        btnToggleActive.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toggleActive();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (employeeDao != null) load();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        super.onCreateOptionsMenu(menu);
        if (session.isAdmin()) getMenuInflater().inflate(R.menu.employee_detail_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.menu_edit_employee) {
            Intent i = new Intent(this, EmployeeEditActivity.class);
            i.putExtra(EmployeeEditActivity.EXTRA_EMPLOYEE_ID, employeeId);
            startActivity(i);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private static class DetailData {
        Employee employee;
        List<SalaryChange> history;
        List<Payslip> payslips;
    }

    private void load() {
        new BackgroundTask<DetailData>() {
            @Override
            protected DetailData doInBackground() {
                DetailData d = new DetailData();
                d.employee = employeeDao.get(employeeId);
                d.history = employeeDao.salaryHistory(employeeId);
                d.payslips = new PayRunDao(EmployeeDetailActivity.this).payslipsForEmployee(employeeId);
                return d;
            }

            @Override
            protected void onPostExecute(DetailData d) {
                if (d.employee == null) {
                    Toast.makeText(EmployeeDetailActivity.this, "Employee not found", Toast.LENGTH_SHORT).show();
                    finish();
                    return;
                }
                bind(d);
            }
        }.execute();
    }

    private String payText(Employee e) {
        return e.isHourly()
                ? MoneyUtils.format(e.hourlyRateCents) + " per hour"
                : MoneyUtils.format(e.annualSalaryCents) + " per year";
    }

    private void bind(DetailData d) {
        employee = d.employee;
        setTitle(employee.getFullName());
        tvName.setText(employee.getFullName());
        tvTitle.setText(employee.jobTitle);
        tvStatus.setText(employee.active ? "Active" : "Inactive");
        tvStatus.setTextColor(ContextCompat.getColor(this, employee.active ? R.color.status_approved : R.color.status_draft));
        tvDepartment.setText(employee.departmentName);
        tvEmail.setText(employee.email);
        tvPhone.setText(employee.phone == null || employee.phone.length() == 0 ? "-" : employee.phone);
        tvHireDate.setText(DateUtils.display(employee.hireDate));
        tvPay.setText(payText(employee));
        tvDeductions.setText((employee.pensionOptIn ? "Pension plan · " : "") + "Other: "
                + MoneyUtils.format(employee.otherDeductionCents) + " / month");
        btnToggleActive.setText(employee.active ? R.string.action_deactivate : R.string.action_reactivate);
        btnAddRaise.setEnabled(employee.active);

        llHistory.removeAllViews();
        for (SalaryChange s : d.history) {
            TextView tv = new TextView(this);
            long cents = employee.isHourly() ? s.hourlyRateCents : s.annualSalaryCents;
            tv.setText(DateUtils.display(s.effectiveDate) + "  " + MoneyUtils.format(cents) + "  " + s.reason);
            tv.setPadding(0, 6, 0, 6);
            llHistory.addView(tv);
        }

        llPayslips.removeAllViews();
        if (d.payslips.isEmpty()) {
            TextView tv = new TextView(this);
            tv.setText("No payslips yet");
            llPayslips.addView(tv);
        }
        for (final Payslip p : d.payslips) {
            TextView tv = new TextView(this);
            tv.setText(DateUtils.month(p.periodStart) + "   Net " + MoneyUtils.format(p.netCents));
            tv.setPadding(0, 12, 0, 12);
            tv.setTextColor(ContextCompat.getColor(this, R.color.primary));
            tv.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Intent i = new Intent(EmployeeDetailActivity.this, PayslipActivity.class);
                    i.putExtra(PayslipActivity.EXTRA_PAYSLIP_ID, p.id);
                    startActivity(i);
                }
            });
            llPayslips.addView(tv);
        }
    }

    private void toggleActive() {
        if (employee == null) return;
        if (!employee.active) {
            setActive(true);
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Deactivate " + employee.getFullName() + "?")
                .setMessage(R.string.confirm_deactivate)
                .setPositiveButton(R.string.action_deactivate, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        setActive(false);
                    }
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void setActive(final boolean active) {
        new BackgroundTask<Void>() {
            @Override
            protected Void doInBackground() {
                employeeDao.setActive(employeeId, active);
                return null;
            }

            @Override
            protected void onPostExecute(Void result) {
                load();
            }
        }.execute();
    }

    private void showRaiseDialog() {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_raise, null);
        final EditText etAmount = (EditText) view.findViewById(R.id.et_raise_amount);
        final EditText etDate = (EditText) view.findViewById(R.id.et_raise_date);
        final EditText etReason = (EditText) view.findViewById(R.id.et_raise_reason);
        etDate.setText(DateUtils.today());
        etReason.setText("Annual review");
        etDate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Calendar c = DateUtils.parse(etDate.getText().toString());
                new DatePickerDialog(EmployeeDetailActivity.this, new DatePickerDialog.OnDateSetListener() {
                    @Override
                    public void onDateSet(DatePicker picker, int year, int month, int day) {
                        etDate.setText(DateUtils.toIso(year, month, day));
                    }
                }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
            }
        });

        final AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.action_add_raise)
                .setView(view)
                .setPositiveButton(R.string.action_save, null)
                .setNegativeButton(R.string.action_cancel, null)
                .create();
        dialog.setOnShowListener(new DialogInterface.OnShowListener() {
            @Override
            public void onShow(DialogInterface d) {
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        final BigDecimal amount = MoneyUtils.parse(etAmount.getText().toString());
                        if (amount == null || amount.signum() <= 0) {
                            etAmount.setError("Enter an amount greater than 0");
                            return;
                        }
                        final String reason = etReason.getText().toString().trim();
                        if (reason.length() == 0) {
                            etReason.setError("Reason is required");
                            return;
                        }
                        final String date = etDate.getText().toString();
                        new BackgroundTask<Void>() {
                            @Override
                            protected Void doInBackground() {
                                employeeDao.addRaise(employee, MoneyUtils.toCents(amount), date, reason);
                                return null;
                            }

                            @Override
                            protected void onPostExecute(Void result) {
                                dialog.dismiss();
                                load();
                            }
                        }.execute();
                    }
                });
            }
        });
        dialog.show();
    }
}
