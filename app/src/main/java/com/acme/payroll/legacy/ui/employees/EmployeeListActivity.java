package com.acme.payroll.legacy.ui.employees;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;

import com.acme.payroll.legacy.R;
import com.acme.payroll.legacy.db.DepartmentDao;
import com.acme.payroll.legacy.db.EmployeeDao;
import com.acme.payroll.legacy.model.Department;
import com.acme.payroll.legacy.model.Employee;
import com.acme.payroll.legacy.ui.BaseActivity;
import com.acme.payroll.legacy.util.BackgroundTask;

import java.util.ArrayList;
import java.util.List;

public class EmployeeListActivity extends BaseActivity {
    private static final int PAGE_SIZE = 10;
    private static final String[] SORT_COLUMNS = {
            "e.last_name, e.first_name",
            "e.hire_date DESC",
            "department_name, e.last_name",
    };

    private EditText etSearch;
    private Spinner spinnerDepartment;
    private Spinner spinnerStatus;
    private Spinner spinnerSort;
    private ListView listView;
    private TextView tvEmpty;
    private TextView tvPage;
    private Button btnPrev;
    private Button btnNext;
    private EmployeeAdapter adapter;

    private EmployeeDao employeeDao;
    private final List<Department> departments = new ArrayList<Department>();
    private int page = 0;
    private int pageCount = 1;
    private BackgroundTask<List<Employee>> loadTask;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) return;
        setContentView(R.layout.activity_employee_list);
        enableUp();

        employeeDao = new EmployeeDao(this);
        etSearch = (EditText) findViewById(R.id.et_search);
        spinnerDepartment = (Spinner) findViewById(R.id.spinner_department);
        spinnerStatus = (Spinner) findViewById(R.id.spinner_status);
        spinnerSort = (Spinner) findViewById(R.id.spinner_sort);
        listView = (ListView) findViewById(R.id.lv_employees);
        tvEmpty = (TextView) findViewById(R.id.tv_empty);
        tvPage = (TextView) findViewById(R.id.tv_page);
        btnPrev = (Button) findViewById(R.id.btn_prev_page);
        btnNext = (Button) findViewById(R.id.btn_next_page);

        adapter = new EmployeeAdapter(this);
        listView.setAdapter(adapter);
        listView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                Intent i = new Intent(EmployeeListActivity.this, EmployeeDetailActivity.class);
                i.putExtra(EmployeeDetailActivity.EXTRA_EMPLOYEE_ID, id);
                startActivity(i);
            }
        });

        spinnerStatus.setSelection(EmployeeDao.STATUS_ACTIVE);
        AdapterView.OnItemSelectedListener filterListener = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                page = 0;
                reload();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        };
        spinnerStatus.setOnItemSelectedListener(filterListener);
        spinnerSort.setOnItemSelectedListener(filterListener);
        spinnerDepartment.setOnItemSelectedListener(filterListener);

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                page = 0;
                reload();
            }
        });

        btnPrev.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (page > 0) {
                    page--;
                    reload();
                }
            }
        });
        btnNext.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (page < pageCount - 1) {
                    page++;
                    reload();
                }
            }
        });

        View fab = findViewById(R.id.fab_add_employee);
        fab.setVisibility(session.isAdmin() ? View.VISIBLE : View.GONE);
        fab.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(EmployeeListActivity.this, EmployeeEditActivity.class));
            }
        });

        loadDepartments();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (employeeDao != null) reload();
    }

    private void loadDepartments() {
        new BackgroundTask<List<Department>>() {
            @Override
            protected List<Department> doInBackground() {
                return new DepartmentDao(EmployeeListActivity.this).list();
            }

            @Override
            protected void onPostExecute(List<Department> result) {
                departments.clear();
                departments.add(new Department(0, "All departments", "", ""));
                departments.addAll(result);
                ArrayAdapter<Department> a = new ArrayAdapter<Department>(EmployeeListActivity.this,
                        android.R.layout.simple_spinner_item, departments);
                a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                spinnerDepartment.setAdapter(a);
            }
        }.execute();
    }

    private long selectedDepartmentId() {
        int pos = spinnerDepartment.getSelectedItemPosition();
        if (pos < 0 || pos >= departments.size()) return 0;
        return departments.get(pos).id;
    }

    private void reload() {
        if (loadTask != null) loadTask.cancel();
        final String search = etSearch.getText().toString();
        final long dept = selectedDepartmentId();
        final int status = spinnerStatus.getSelectedItemPosition();
        final String order = SORT_COLUMNS[Math.max(0, spinnerSort.getSelectedItemPosition())];
        final int requestedPage = page;
        final int[] total = new int[1];
        loadTask = new BackgroundTask<List<Employee>>() {
            @Override
            protected List<Employee> doInBackground() {
                total[0] = employeeDao.count(search, dept, status);
                return employeeDao.list(search, dept, status, order, PAGE_SIZE, requestedPage * PAGE_SIZE);
            }

            @Override
            protected void onPostExecute(List<Employee> result) {
                adapter.setItems(result);
                tvEmpty.setVisibility(result.isEmpty() ? View.VISIBLE : View.GONE);
                updatePager(total[0]);
            }
        }.execute();
    }

    private void updatePager(int total) {
        pageCount = Math.max(1, total / PAGE_SIZE);
        tvPage.setText("Page " + (page + 1) + " of " + pageCount + " (" + total + ")");
        btnPrev.setEnabled(page > 0);
        btnNext.setEnabled(page < pageCount - 1);
    }
}
