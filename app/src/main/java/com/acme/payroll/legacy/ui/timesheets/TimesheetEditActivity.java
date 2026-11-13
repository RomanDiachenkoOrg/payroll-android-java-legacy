package com.acme.payroll.legacy.ui.timesheets;

import android.app.DatePickerDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import com.acme.payroll.legacy.R;
import com.acme.payroll.legacy.db.EmployeeDao;
import com.acme.payroll.legacy.db.TimesheetDao;
import com.acme.payroll.legacy.model.Employee;
import com.acme.payroll.legacy.model.Timesheet;
import com.acme.payroll.legacy.ui.BaseActivity;
import com.acme.payroll.legacy.util.BackgroundTask;
import com.acme.payroll.legacy.util.DateUtils;
import com.acme.payroll.legacy.util.Validation;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/** Create, edit, submit and approve/reject a weekly timesheet. */
public class TimesheetEditActivity extends BaseActivity {
    public static final String EXTRA_TIMESHEET_ID = "timesheet_id";

    private static final int[] HOUR_FIELDS = {
            R.id.et_hours_mon, R.id.et_hours_tue, R.id.et_hours_wed, R.id.et_hours_thu,
            R.id.et_hours_fri, R.id.et_hours_sat, R.id.et_hours_sun,
    };
    private static final int[] DAY_LABELS = {
            R.id.tv_day_0, R.id.tv_day_1, R.id.tv_day_2, R.id.tv_day_3, R.id.tv_day_4, R.id.tv_day_5, R.id.tv_day_6,
    };

    private TimesheetDao dao;
    private Timesheet timesheet;
    private final EditText[] hourFields = new EditText[7];
    private TextView tvEmployee, tvStatus, tvRejectReason, tvTotal;
    private EditText etWeekStart, etNotes;
    private Spinner spinnerEmployee;
    private final List<Employee> employeeChoices = new ArrayList<Employee>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) return;
        setContentView(R.layout.activity_timesheet_edit);
        enableUp();
        dao = new TimesheetDao(this);

        tvEmployee = (TextView) findViewById(R.id.tv_ts_edit_employee);
        tvStatus = (TextView) findViewById(R.id.tv_ts_edit_status);
        tvRejectReason = (TextView) findViewById(R.id.tv_ts_reject_reason);
        tvTotal = (TextView) findViewById(R.id.tv_ts_total);
        etWeekStart = (EditText) findViewById(R.id.et_week_start);
        etNotes = (EditText) findViewById(R.id.et_ts_notes);
        spinnerEmployee = (Spinner) findViewById(R.id.spinner_ts_employee);

        TextWatcher totalWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                updateTotal();
            }
        };
        for (int i = 0; i < 7; i++) {
            hourFields[i] = (EditText) findViewById(HOUR_FIELDS[i]);
            hourFields[i].addTextChangedListener(totalWatcher);
        }

        etWeekStart.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickWeek();
            }
        });
        findViewById(R.id.btn_save_draft).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                save(false);
            }
        });
        findViewById(R.id.btn_submit_timesheet).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                save(true);
            }
        });
        findViewById(R.id.btn_approve_timesheet).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                decide(Timesheet.APPROVED, null);
            }
        });
        findViewById(R.id.btn_reject_timesheet).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                askRejectReason();
            }
        });

        long id = getIntent().getLongExtra(EXTRA_TIMESHEET_ID, 0);
        if (id > 0) {
            load(id);
        } else {
            timesheet = new Timesheet();
            timesheet.weekStart = DateUtils.weekStart(DateUtils.today());
            timesheet.employeeId = session.getEmployeeId();
            timesheet.employeeName = session.getDisplayName();
            if (session.isAdmin()) loadEmployeeChoices();
            bind();
        }
    }

    private void load(final long id) {
        new BackgroundTask<Timesheet>() {
            @Override
            protected Timesheet doInBackground() {
                return dao.get(id);
            }

            @Override
            protected void onPostExecute(Timesheet result) {
                if (result == null) {
                    finish();
                    return;
                }
                timesheet = result;
                bind();
            }
        }.execute();
    }

    private void loadEmployeeChoices() {
        new BackgroundTask<List<Employee>>() {
            @Override
            protected List<Employee> doInBackground() {
                return new EmployeeDao(TimesheetEditActivity.this).listActive();
            }

            @Override
            protected void onPostExecute(List<Employee> result) {
                employeeChoices.clear();
                employeeChoices.addAll(result);
                List<String> names = new ArrayList<String>();
                for (Employee e : result) names.add(e.getFullName());
                ArrayAdapter<String> a = new ArrayAdapter<String>(TimesheetEditActivity.this,
                        android.R.layout.simple_spinner_item, names);
                a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                spinnerEmployee.setAdapter(a);
                spinnerEmployee.setVisibility(View.VISIBLE);
                tvEmployee.setVisibility(View.GONE);
            }
        }.execute();
    }

    private boolean isOwner() {
        return timesheet.employeeId == session.getEmployeeId();
    }

    private boolean canEdit() {
        return timesheet.isEditable() && (isOwner() || session.isAdmin());
    }

    private boolean canDecide() {
        if (!Timesheet.SUBMITTED.equals(timesheet.status) || isOwner()) return false;
        if (session.isAdmin()) return true;
        return session.isManager() && timesheet.departmentId == session.getDepartmentId();
    }

    private void bind() {
        tvEmployee.setText(timesheet.employeeName);
        tvStatus.setText(timesheet.status);
        tvStatus.setTextColor(ContextCompat.getColor(this, TimesheetAdapter.colorFor(timesheet.status)));
        if (timesheet.rejectReason != null && Timesheet.REJECTED.equals(timesheet.status)) {
            tvRejectReason.setText("Rejected: " + timesheet.rejectReason);
            tvRejectReason.setVisibility(View.VISIBLE);
        }
        etWeekStart.setText(timesheet.weekStart);
        etNotes.setText(timesheet.notes);
        boolean editable = canEdit();
        for (int i = 0; i < 7; i++) {
            ((TextView) findViewById(DAY_LABELS[i])).setText(DateUtils.dayLabel(DateUtils.addDays(timesheet.weekStart, i)));
            hourFields[i].setText(formatHours(timesheet.hours[i]));
            hourFields[i].setEnabled(editable);
        }
        etWeekStart.setEnabled(editable && timesheet.id == 0);
        etNotes.setEnabled(editable);
        findViewById(R.id.btn_save_draft).setVisibility(editable ? View.VISIBLE : View.GONE);
        findViewById(R.id.btn_submit_timesheet).setVisibility(editable ? View.VISIBLE : View.GONE);
        findViewById(R.id.ll_approval).setVisibility(canDecide() ? View.VISIBLE : View.GONE);
        updateTotal();
    }

    private static String formatHours(double h) {
        return h == Math.floor(h) ? String.valueOf((long) h) : String.valueOf(h);
    }

    private double parseHours(int i) {
        String s = hourFields[i].getText().toString().trim();
        if (s.length() == 0) return 0;
        try {
            return Double.parseDouble(s);
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
    }

    private void updateTotal() {
        double total = 0;
        for (int i = 0; i < 7; i++) {
            double h = parseHours(i);
            if (!Double.isNaN(h)) total += h;
        }
        tvTotal.setText(String.format(Locale.US, "Total: %.2f h", total));
    }

    private void pickWeek() {
        Calendar c = DateUtils.parse(etWeekStart.getText().toString());
        new DatePickerDialog(this, new DatePickerDialog.OnDateSetListener() {
            @Override
            public void onDateSet(DatePicker view, int year, int month, int day) {
                timesheet.weekStart = DateUtils.weekStart(DateUtils.toIso(year, month, day));
                etWeekStart.setText(timesheet.weekStart);
                for (int i = 0; i < 7; i++) {
                    ((TextView) findViewById(DAY_LABELS[i])).setText(DateUtils.dayLabel(DateUtils.addDays(timesheet.weekStart, i)));
                }
            }
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void save(final boolean submit) {
        boolean ok = true;
        double total = 0;
        for (int i = 0; i < 7; i++) {
            double h = parseHours(i);
            if (Double.isNaN(h) || !Validation.isValidHours(h)) {
                hourFields[i].setError("0 - 24");
                ok = false;
            } else {
                timesheet.hours[i] = h;
                total += h;
            }
        }
        if (!ok) return;
        if (submit && total == 0) {
            Toast.makeText(this, "Enter hours before submitting", Toast.LENGTH_SHORT).show();
            return;
        }
        if (timesheet.id == 0 && spinnerEmployee.getVisibility() == View.VISIBLE) {
            int pos = spinnerEmployee.getSelectedItemPosition();
            if (pos >= 0 && pos < employeeChoices.size()) {
                timesheet.employeeId = employeeChoices.get(pos).id;
                timesheet.employeeName = employeeChoices.get(pos).getFullName();
            }
        }
        if (timesheet.employeeId <= 0) {
            Toast.makeText(this, "Your account is not linked to an employee", Toast.LENGTH_LONG).show();
            return;
        }
        timesheet.notes = etNotes.getText().toString().trim();
        timesheet.status = submit ? Timesheet.SUBMITTED : Timesheet.DRAFT;
        if (submit) timesheet.rejectReason = null;

        new BackgroundTask<String>() {
            @Override
            protected String doInBackground() {
                if (dao.existsForWeek(timesheet.employeeId, timesheet.weekStart, timesheet.id)) {
                    return "A timesheet for this week already exists";
                }
                dao.save(timesheet);
                return null;
            }

            @Override
            protected void onPostExecute(String error) {
                if (error != null) {
                    Toast.makeText(TimesheetEditActivity.this, error, Toast.LENGTH_LONG).show();
                    timesheet.status = Timesheet.DRAFT;
                    return;
                }
                Toast.makeText(TimesheetEditActivity.this, submit ? "Timesheet submitted" : "Draft saved", Toast.LENGTH_SHORT).show();
                finish();
            }
        }.execute();
    }

    private void askRejectReason() {
        final EditText input = new EditText(this);
        input.setId(R.id.et_reject_reason);
        input.setHint("Reason");
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        final AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Reject timesheet")
                .setView(input)
                .setPositiveButton(R.string.action_reject, null)
                .setNegativeButton(R.string.action_cancel, null)
                .create();
        dialog.setOnShowListener(new DialogInterface.OnShowListener() {
            @Override
            public void onShow(DialogInterface d) {
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        String reason = input.getText().toString().trim();
                        if (reason.length() == 0) {
                            input.setError("A reason is required");
                            return;
                        }
                        dialog.dismiss();
                        decide(Timesheet.REJECTED, reason);
                    }
                });
            }
        });
        dialog.show();
    }

    private void decide(final String status, final String reason) {
        new BackgroundTask<Void>() {
            @Override
            protected Void doInBackground() {
                dao.decide(timesheet, status, session.getEmail(), reason);
                return null;
            }

            @Override
            protected void onPostExecute(Void result) {
                Toast.makeText(TimesheetEditActivity.this,
                        Timesheet.APPROVED.equals(status) ? "Timesheet approved" : "Timesheet rejected",
                        Toast.LENGTH_SHORT).show();
                finish();
            }
        }.execute();
    }
}
