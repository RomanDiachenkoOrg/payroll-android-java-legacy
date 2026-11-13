package com.acme.payroll.legacy.ui.payruns;

import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import com.acme.payroll.legacy.R;
import com.acme.payroll.legacy.calc.MoneyUtils;
import com.acme.payroll.legacy.db.PayRunDao;
import com.acme.payroll.legacy.model.PayRun;
import com.acme.payroll.legacy.model.Payslip;
import com.acme.payroll.legacy.ui.BaseActivity;
import com.acme.payroll.legacy.util.BackgroundTask;
import com.acme.payroll.legacy.util.DateUtils;

import java.util.ArrayList;
import java.util.List;

public class PayRunDetailActivity extends BaseActivity {
    public static final String EXTRA_RUN_ID = "run_id";

    private long runId;
    private PayRun run;
    private PayRunDao dao;
    private TextView tvTitle, tvStatus, tvPayDate, tvTotals, tvLocked;
    private Button btnCalculate, btnApprove, btnMarkPaid;
    private ArrayAdapter<Payslip> adapter;
    private final List<Payslip> lines = new ArrayList<Payslip>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) return;
        setContentView(R.layout.activity_payrun_detail);
        enableUp();
        runId = getIntent().getLongExtra(EXTRA_RUN_ID, 0);
        dao = new PayRunDao(this);

        tvTitle = (TextView) findViewById(R.id.tv_run_title);
        tvStatus = (TextView) findViewById(R.id.tv_run_detail_status);
        tvPayDate = (TextView) findViewById(R.id.tv_run_pay_date);
        tvTotals = (TextView) findViewById(R.id.tv_run_totals);
        tvLocked = (TextView) findViewById(R.id.tv_run_locked);
        btnCalculate = (Button) findViewById(R.id.btn_calculate);
        btnApprove = (Button) findViewById(R.id.btn_approve_run);
        btnMarkPaid = (Button) findViewById(R.id.btn_mark_paid);

        ListView lv = (ListView) findViewById(R.id.lv_payslips);
        adapter = new ArrayAdapter<Payslip>(this, android.R.layout.simple_list_item_2, android.R.id.text1, lines) {
            @NonNull
            @Override
            public View getView(int position, View convertView, @NonNull ViewGroup parent) {
                View v = super.getView(position, convertView, parent);
                Payslip p = getItem(position);
                ((TextView) v.findViewById(android.R.id.text1)).setText(p.employeeName + "   " + MoneyUtils.format(p.netCents));
                ((TextView) v.findViewById(android.R.id.text2)).setText("Gross " + MoneyUtils.format(p.grossCents)
                        + " · Tax " + MoneyUtils.format(p.taxCents));
                return v;
            }
        };
        lv.setAdapter(adapter);
        lv.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                Intent i = new Intent(PayRunDetailActivity.this, PayslipActivity.class);
                i.putExtra(PayslipActivity.EXTRA_PAYSLIP_ID, lines.get(position).id);
                startActivity(i);
            }
        });

        btnCalculate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                runAction("calculate");
            }
        });
        btnApprove.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                runAction("approve");
            }
        });
        btnMarkPaid.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new AlertDialog.Builder(PayRunDetailActivity.this)
                        .setTitle(R.string.action_mark_paid)
                        .setMessage(R.string.confirm_mark_paid)
                        .setPositiveButton(R.string.action_mark_paid, new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                runAction("pay");
                            }
                        })
                        .setNegativeButton(R.string.action_cancel, null)
                        .show();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (dao != null) load();
    }

    private void load() {
        new BackgroundTask<Object[]>() {
            @Override
            protected Object[] doInBackground() {
                return new Object[]{dao.get(runId), dao.payslipsForRun(runId)};
            }

            @SuppressWarnings("unchecked")
            @Override
            protected void onPostExecute(Object[] result) {
                run = (PayRun) result[0];
                if (run == null) {
                    finish();
                    return;
                }
                lines.clear();
                lines.addAll((List<Payslip>) result[1]);
                adapter.notifyDataSetChanged();
                bind();
            }
        }.execute();
    }

    private void bind() {
        setTitle(DateUtils.month(run.periodStart));
        tvTitle.setText(DateUtils.display(run.periodStart) + " - " + DateUtils.display(run.periodEnd));
        tvStatus.setText(run.status);
        tvStatus.setTextColor(ContextCompat.getColor(this, PayRunAdapter.statusColor(run.status)));
        tvPayDate.setText("Pay date: " + DateUtils.display(run.payDate)
                + (run.approvedBy != null ? "   Approved by " + run.approvedBy : ""));
        long gross = 0, tax = 0, net = 0;
        for (Payslip p : lines) {
            gross += p.grossCents;
            tax += p.taxCents;
            net += p.netCents;
        }
        tvTotals.setText(lines.size() + " payslips\nGross " + MoneyUtils.format(gross)
                + "\nIncome tax " + MoneyUtils.format(tax) + "\nNet " + MoneyUtils.format(net));

        boolean locked = run.isLocked();
        tvLocked.setVisibility(locked ? View.VISIBLE : View.GONE);
        findViewById(R.id.ll_run_actions).setVisibility(locked ? View.GONE : View.VISIBLE);
        btnCalculate.setEnabled(PayRun.DRAFT.equals(run.status) || PayRun.CALCULATED.equals(run.status));
        btnCalculate.setText(PayRun.CALCULATED.equals(run.status) ? "Recalculate" : getString(R.string.action_calculate));
        btnApprove.setEnabled(PayRun.CALCULATED.equals(run.status) && !lines.isEmpty());
        btnMarkPaid.setEnabled(PayRun.APPROVED.equals(run.status));
    }

    private void runAction(final String action) {
        new BackgroundTask<Void>() {
            @Override
            protected Void doInBackground() {
                if ("calculate".equals(action)) dao.calculate(run);
                else if ("approve".equals(action)) dao.approve(run, session.getEmail());
                else dao.markPaid(run);
                return null;
            }

            @Override
            protected void onPostExecute(Void result) {
                load();
            }

            @Override
            protected void onError(Exception e) {
                super.onError(e);
                Toast.makeText(PayRunDetailActivity.this, e.getMessage(), Toast.LENGTH_LONG).show();
            }
        }.execute();
    }
}
