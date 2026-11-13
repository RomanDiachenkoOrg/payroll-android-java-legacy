package com.acme.payroll.legacy.ui.timesheets;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.acme.payroll.legacy.R;
import com.acme.payroll.legacy.db.TimesheetDao;
import com.acme.payroll.legacy.model.Timesheet;
import com.acme.payroll.legacy.ui.BaseActivity;
import com.acme.payroll.legacy.util.BackgroundTask;

import java.util.List;

public class TimesheetListActivity extends BaseActivity implements TimesheetAdapter.OnTimesheetClick {

    // index 0 = "All"
    private static final String[] STATUS_FILTER = {
            null,
            Timesheet.DRAFT,
            Timesheet.SUBMITTED,
            Timesheet.REJECTED,
            Timesheet.APPROVED,
    };

    private Spinner spinnerStatus;
    private TextView tvEmpty;
    private TimesheetAdapter adapter;
    private TimesheetDao dao;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) return;
        setContentView(R.layout.activity_timesheet_list);
        enableUp();
        setTitle(session.isEmployee() ? "My timesheets" : getString(R.string.title_timesheets));

        dao = new TimesheetDao(this);
        spinnerStatus = (Spinner) findViewById(R.id.spinner_ts_status);
        tvEmpty = (TextView) findViewById(R.id.tv_ts_empty);
        RecyclerView rv = (RecyclerView) findViewById(R.id.rv_timesheets);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.addItemDecoration(new DividerItemDecoration(this, DividerItemDecoration.VERTICAL));
        adapter = new TimesheetAdapter(this);
        rv.setAdapter(adapter);

        spinnerStatus.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                reload();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        View fab = findViewById(R.id.fab_new_timesheet);
        // managers only review; employees and admins can enter hours
        fab.setVisibility(session.isManager() ? View.GONE : View.VISIBLE);
        fab.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(TimesheetListActivity.this, TimesheetEditActivity.class));
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (dao != null) reload();
    }

    private void reload() {
        int pos = spinnerStatus.getSelectedItemPosition();
        final String status = pos > 0 && pos < STATUS_FILTER.length ? STATUS_FILTER[pos] : null;
        final long dept = session.isManager() ? session.getDepartmentId() : 0;
        final long emp = session.isEmployee() ? session.getEmployeeId() : 0;
        new BackgroundTask<List<Timesheet>>() {
            @Override
            protected List<Timesheet> doInBackground() {
                return dao.list(status, dept, emp);
            }

            @Override
            protected void onPostExecute(List<Timesheet> result) {
                adapter.setItems(result);
                tvEmpty.setVisibility(result.isEmpty() ? View.VISIBLE : View.GONE);
            }
        }.execute();
    }

    @Override
    public void onClick(Timesheet timesheet) {
        Intent i = new Intent(this, TimesheetEditActivity.class);
        i.putExtra(TimesheetEditActivity.EXTRA_TIMESHEET_ID, timesheet.id);
        startActivity(i);
    }
}
