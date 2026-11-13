package com.acme.payroll.legacy.ui.payruns;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.DatePicker;
import android.widget.Toast;

import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.acme.payroll.legacy.R;
import com.acme.payroll.legacy.db.PayRunDao;
import com.acme.payroll.legacy.model.PayRun;
import com.acme.payroll.legacy.ui.BaseActivity;
import com.acme.payroll.legacy.util.BackgroundTask;
import com.acme.payroll.legacy.util.DateUtils;

import java.util.Calendar;
import java.util.List;

public class PayRunListActivity extends BaseActivity implements PayRunAdapter.Listener {

    private PayRunDao dao;
    private PayRunAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) return;
        if (!session.isAdmin()) {
            finish();
            return;
        }
        setContentView(R.layout.activity_payrun_list);
        enableUp();
        dao = new PayRunDao(this);

        RecyclerView rv = (RecyclerView) findViewById(R.id.rv_payruns);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.addItemDecoration(new DividerItemDecoration(this, DividerItemDecoration.VERTICAL));
        adapter = new PayRunAdapter(this);
        rv.setAdapter(adapter);

        findViewById(R.id.fab_new_payrun).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickMonth();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (dao != null) reload();
    }

    private void reload() {
        new BackgroundTask<List<PayRun>>() {
            @Override
            protected List<PayRun> doInBackground() {
                return dao.list();
            }

            @Override
            protected void onPostExecute(List<PayRun> result) {
                adapter.setRuns(result);
            }
        }.execute();
    }

    /** Any day of the chosen month selects that month. */
    private void pickMonth() {
        Calendar c = Calendar.getInstance();
        c.add(Calendar.MONTH, 1);
        DatePickerDialog dialog = new DatePickerDialog(this, new DatePickerDialog.OnDateSetListener() {
            @Override
            public void onDateSet(DatePicker view, int year, int month, int day) {
                create(DateUtils.toIso(year, month, 1));
            }
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), 1);
        dialog.setTitle("Pay run month");
        dialog.show();
    }

    private void create(final String firstOfMonth) {
        new BackgroundTask<Long>() {
            @Override
            protected Long doInBackground() {
                return dao.create(firstOfMonth);
            }

            @Override
            protected void onPostExecute(Long id) {
                if (id < 0) {
                    Toast.makeText(PayRunListActivity.this,
                            "A pay run for " + DateUtils.month(firstOfMonth) + " already exists", Toast.LENGTH_LONG).show();
                    return;
                }
                Intent i = new Intent(PayRunListActivity.this, PayRunDetailActivity.class);
                i.putExtra(PayRunDetailActivity.EXTRA_RUN_ID, id.longValue());
                startActivity(i);
            }
        }.execute();
    }

    @Override
    public void onPayRunClicked(PayRun run) {
        Intent i = new Intent(this, PayRunDetailActivity.class);
        i.putExtra(PayRunDetailActivity.EXTRA_RUN_ID, run.id);
        startActivity(i);
    }
}
