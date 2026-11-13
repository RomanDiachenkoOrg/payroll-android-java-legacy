package com.acme.payroll.legacy.ui.reports;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TextView;
import android.widget.Toast;

import com.acme.payroll.legacy.R;
import com.acme.payroll.legacy.calc.MoneyUtils;
import com.acme.payroll.legacy.db.PayRunDao;
import com.acme.payroll.legacy.model.DepartmentCost;
import com.acme.payroll.legacy.ui.BaseActivity;
import com.acme.payroll.legacy.util.BackgroundTask;
import com.acme.payroll.legacy.util.CsvWriter;
import com.acme.payroll.legacy.util.DateUtils;
import com.acme.payroll.legacy.util.ShareHelper;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class ReportsActivity extends BaseActivity {

    private String fromMonth;
    private String toMonth;
    private Button btnFrom, btnTo;
    private TableLayout table;
    private TextView tvEmpty, tvTotal;
    private final List<DepartmentCost> rows = new ArrayList<DepartmentCost>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) return;
        if (!session.canApprove()) {
            finish();
            return;
        }
        setContentView(R.layout.activity_reports);
        enableUp();

        btnFrom = (Button) findViewById(R.id.btn_report_from);
        btnTo = (Button) findViewById(R.id.btn_report_to);
        table = (TableLayout) findViewById(R.id.table_report);
        tvEmpty = (TextView) findViewById(R.id.tv_report_empty);
        tvTotal = (TextView) findViewById(R.id.tv_report_total);

        String today = DateUtils.today();
        fromMonth = DateUtils.addMonths(today, -2);
        toMonth = DateUtils.firstOfMonth(today);

        btnFrom.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickMonth(true);
            }
        });
        btnTo.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickMonth(false);
            }
        });
        findViewById(R.id.btn_export_csv).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                export();
            }
        });
        refresh();
    }

    private void pickMonth(final boolean from) {
        Calendar c = DateUtils.parse(from ? fromMonth : toMonth);
        new DatePickerDialog(this, new DatePickerDialog.OnDateSetListener() {
            @Override
            public void onDateSet(DatePicker view, int year, int month, int day) {
                String picked = DateUtils.toIso(year, month, 1);
                if (from) fromMonth = picked;
                else toMonth = picked;
                refresh();
            }
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), 1).show();
    }

    private void refresh() {
        btnFrom.setText("From: " + DateUtils.month(fromMonth));
        btnTo.setText("To: " + DateUtils.month(toMonth));
        if (fromMonth.compareTo(toMonth) > 0) {
            Toast.makeText(this, "Start month must be before end month", Toast.LENGTH_SHORT).show();
            rows.clear();
            render();
            return;
        }
        final String from = fromMonth;
        final String to = DateUtils.lastOfMonth(toMonth);
        new BackgroundTask<List<DepartmentCost>>() {
            @Override
            protected List<DepartmentCost> doInBackground() {
                return new PayRunDao(ReportsActivity.this).costByDepartment(from, to);
            }

            @Override
            protected void onPostExecute(List<DepartmentCost> result) {
                rows.clear();
                rows.addAll(result);
                render();
            }
        }.execute();
    }

    private TextView cell(String text, boolean bold) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setPadding(8, 8, 8, 8);
        if (bold) tv.setTypeface(null, android.graphics.Typeface.BOLD);
        return tv;
    }

    private void render() {
        table.removeAllViews();
        tvEmpty.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
        findViewById(R.id.btn_export_csv).setEnabled(!rows.isEmpty());
        if (rows.isEmpty()) {
            tvTotal.setText("");
            return;
        }
        TableRow header = new TableRow(this);
        header.addView(cell("Department", true));
        header.addView(cell("Staff", true));
        header.addView(cell("Gross", true));
        header.addView(cell("Tax", true));
        header.addView(cell("Net", true));
        table.addView(header);
        long gross = 0, net = 0, employer = 0;
        for (DepartmentCost r : rows) {
            TableRow row = new TableRow(this);
            row.addView(cell(r.department, false));
            row.addView(cell(String.valueOf(r.headcount), false));
            row.addView(cell(MoneyUtils.format(r.grossCents), false));
            row.addView(cell(MoneyUtils.format(r.taxCents), false));
            row.addView(cell(MoneyUtils.format(r.netCents), false));
            table.addView(row);
            gross += r.grossCents;
            net += r.netCents;
            employer += r.getEmployerCostCents();
        }
        tvTotal.setText("Total gross " + MoneyUtils.format(gross) + "\nTotal net " + MoneyUtils.format(net)
                + "\nEmployer cost (gross + social) " + MoneyUtils.format(employer));
    }

    static String toCsv(List<DepartmentCost> rows) {
        CsvWriter csv = new CsvWriter();
        csv.row("Department", "Headcount", "Gross", "Social", "Pension", "Net", "Employer cost");
        for (DepartmentCost r : rows) {
            csv.row(r.department, r.headcount, MoneyUtils.plain(r.grossCents), MoneyUtils.plain(r.socialCents),
                    MoneyUtils.plain(r.pensionCents), MoneyUtils.plain(r.netCents), MoneyUtils.plain(r.getEmployerCostCents()));
        }
        return csv.toString();
    }

    private void export() {
        String name = "payroll_cost_" + fromMonth.substring(0, 7) + "_" + toMonth.substring(0, 7) + ".csv";
        ShareHelper.shareCsv(this, name, toCsv(rows), "Payroll cost by department");
    }
}
