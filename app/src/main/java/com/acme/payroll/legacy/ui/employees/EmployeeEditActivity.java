package com.acme.payroll.legacy.ui.employees;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.acme.payroll.legacy.R;
import com.acme.payroll.legacy.calc.MoneyUtils;
import com.acme.payroll.legacy.db.DepartmentDao;
import com.acme.payroll.legacy.db.EmployeeDao;
import com.acme.payroll.legacy.model.Department;
import com.acme.payroll.legacy.model.Employee;
import com.acme.payroll.legacy.ui.BaseActivity;
import com.acme.payroll.legacy.util.DateUtils;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class EmployeeEditActivity extends BaseActivity implements EmployeeEditView {
    public static final String EXTRA_EMPLOYEE_ID = "employee_id";

    private EditText etFirstName, etLastName, etEmail, etPhone, etJobTitle, etAmount, etHireDate, etOtherDeduction;
    private Spinner spinnerDepartment;
    private RadioGroup rgPayType;
    private TextView tvAmountLabel;
    private CheckBox cbPension;
    private final List<Department> departments = new ArrayList<Department>();
    private EmployeeEditPresenter presenter;
    private long pendingDepartmentId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) return;
        if (!session.isAdmin()) {
            finish();
            return;
        }
        setContentView(R.layout.activity_employee_edit);
        enableUp();

        long id = getIntent().getLongExtra(EXTRA_EMPLOYEE_ID, 0);
        setTitle(id > 0 ? R.string.title_edit_employee : R.string.title_new_employee);

        etFirstName = (EditText) findViewById(R.id.et_first_name);
        etLastName = (EditText) findViewById(R.id.et_last_name);
        etEmail = (EditText) findViewById(R.id.et_email_edit);
        etPhone = (EditText) findViewById(R.id.et_phone);
        etJobTitle = (EditText) findViewById(R.id.et_job_title);
        etAmount = (EditText) findViewById(R.id.et_amount);
        etHireDate = (EditText) findViewById(R.id.et_hire_date);
        etOtherDeduction = (EditText) findViewById(R.id.et_other_deduction);
        spinnerDepartment = (Spinner) findViewById(R.id.spinner_edit_department);
        rgPayType = (RadioGroup) findViewById(R.id.rg_pay_type);
        tvAmountLabel = (TextView) findViewById(R.id.tv_amount_label);
        cbPension = (CheckBox) findViewById(R.id.cb_pension);

        etHireDate.setText(DateUtils.today());
        etOtherDeduction.setText("0");
        rgPayType.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup group, int checkedId) {
                tvAmountLabel.setText(checkedId == R.id.rb_hourly ? R.string.label_hourly_rate : R.string.label_annual_salary);
            }
        });
        etHireDate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickHireDate();
            }
        });
        findViewById(R.id.btn_save_employee).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                presenter.save(readForm());
            }
        });

        presenter = new EmployeeEditPresenter(this, new EmployeeDao(this), new DepartmentDao(this), id);
        presenter.load();
    }

    @Override
    protected void onDestroy() {
        if (presenter != null) presenter.detach();
        super.onDestroy();
    }

    private void pickHireDate() {
        Calendar c = DateUtils.isValid(etHireDate.getText().toString())
                ? DateUtils.parse(etHireDate.getText().toString()) : Calendar.getInstance();
        new DatePickerDialog(this, new DatePickerDialog.OnDateSetListener() {
            @Override
            public void onDateSet(DatePicker view, int year, int month, int day) {
                etHireDate.setText(DateUtils.toIso(year, month, day));
                etHireDate.setError(null);
            }
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
    }

    private EmployeeEditPresenter.Form readForm() {
        EmployeeEditPresenter.Form f = new EmployeeEditPresenter.Form();
        f.firstName = etFirstName.getText().toString();
        f.lastName = etLastName.getText().toString();
        f.email = etEmail.getText().toString();
        f.phone = etPhone.getText().toString();
        f.jobTitle = etJobTitle.getText().toString();
        int pos = spinnerDepartment.getSelectedItemPosition();
        f.departmentId = pos >= 0 && pos < departments.size() ? departments.get(pos).id : 0;
        f.hourly = rgPayType.getCheckedRadioButtonId() == R.id.rb_hourly;
        f.amount = etAmount.getText().toString();
        f.hireDate = etHireDate.getText().toString();
        f.pension = cbPension.isChecked();
        f.otherDeduction = etOtherDeduction.getText().toString();
        return f;
    }

    @Override
    public void showDepartments(List<Department> list) {
        departments.clear();
        departments.addAll(list);
        ArrayAdapter<Department> adapter = new ArrayAdapter<Department>(this, android.R.layout.simple_spinner_item, departments);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerDepartment.setAdapter(adapter);
        selectDepartment(pendingDepartmentId);
    }

    private void selectDepartment(long id) {
        for (int i = 0; i < departments.size(); i++) {
            if (departments.get(i).id == id) spinnerDepartment.setSelection(i);
        }
    }

    @Override
    public void showEmployee(Employee e) {
        etFirstName.setText(e.firstName);
        etLastName.setText(e.lastName);
        etEmail.setText(e.email);
        etPhone.setText(e.phone);
        etJobTitle.setText(e.jobTitle);
        rgPayType.check(e.isHourly() ? R.id.rb_hourly : R.id.rb_salaried);
        etAmount.setText(MoneyUtils.fromCents(e.isHourly() ? e.hourlyRateCents : e.annualSalaryCents).toPlainString());
        etHireDate.setText(e.hireDate);
        cbPension.setChecked(e.pensionOptIn);
        etOtherDeduction.setText(MoneyUtils.fromCents(e.otherDeductionCents).toPlainString());
        pendingDepartmentId = e.departmentId;
        selectDepartment(e.departmentId);
    }

    @Override
    public void showFieldError(int fieldId, String message) {
        ((EditText) findViewById(fieldId)).setError(message);
    }

    @Override
    public void clearErrors() {
        etFirstName.setError(null);
        etLastName.setError(null);
        etEmail.setError(null);
        etAmount.setError(null);
        etHireDate.setError(null);
        etOtherDeduction.setError(null);
    }

    @Override
    public void showMessage(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    @Override
    public void close() {
        finish();
    }
}
