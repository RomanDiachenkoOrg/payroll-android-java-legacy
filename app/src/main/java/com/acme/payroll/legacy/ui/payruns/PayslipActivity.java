package com.acme.payroll.legacy.ui.payruns;

import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;

import com.acme.payroll.legacy.R;
import com.acme.payroll.legacy.calc.MoneyUtils;
import com.acme.payroll.legacy.db.PayRunDao;
import com.acme.payroll.legacy.model.Payslip;
import com.acme.payroll.legacy.ui.BaseActivity;
import com.acme.payroll.legacy.util.BackgroundTask;
import com.acme.payroll.legacy.util.CsvWriter;
import com.acme.payroll.legacy.util.DateUtils;
import com.acme.payroll.legacy.util.ShareHelper;

import java.util.Locale;

public class PayslipActivity extends BaseActivity {
    public static final String EXTRA_PAYSLIP_ID = "payslip_id";

    private Payslip payslip;
    private boolean printView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) return;
        setContentView(R.layout.activity_payslip);
        enableUp();
        final long id = getIntent().getLongExtra(EXTRA_PAYSLIP_ID, 0);
        new BackgroundTask<Payslip>() {
            @Override
            protected Payslip doInBackground() {
                return new PayRunDao(PayslipActivity.this).payslip(id);
            }

            @Override
            protected void onPostExecute(Payslip p) {
                if (p == null || (session.isEmployee() && p.employeeId != session.getEmployeeId())) {
                    finish();
                    return;
                }
                payslip = p;
                bind();
                supportInvalidateOptionsMenu();
            }
        }.execute();
    }

    private void bind() {
        Payslip p = payslip;
        ((TextView) findViewById(R.id.tv_ps_employee)).setText(p.employeeName + " · " + p.jobTitle);
        ((TextView) findViewById(R.id.tv_ps_period)).setText(DateUtils.month(p.periodStart) + ", paid " + DateUtils.display(p.payDate));
        TextView hours = (TextView) findViewById(R.id.tv_ps_hours);
        if (p.regularHours > 0 || p.overtimeHours > 0) {
            hours.setText(String.format(Locale.US, "Regular %.1f h · Overtime %.1f h", p.regularHours, p.overtimeHours));
        } else {
            hours.setVisibility(View.GONE);
        }
        ((TextView) findViewById(R.id.tv_ps_gross)).setText(MoneyUtils.format(p.grossCents));
        ((TextView) findViewById(R.id.tv_ps_tax)).setText(MoneyUtils.format(p.taxCents));
        ((TextView) findViewById(R.id.tv_ps_social)).setText(MoneyUtils.format(p.socialCents));
        ((TextView) findViewById(R.id.tv_ps_pension)).setText(MoneyUtils.format(p.pensionCents));
        ((TextView) findViewById(R.id.tv_ps_other)).setText(MoneyUtils.format(p.otherCents));
        ((TextView) findViewById(R.id.tv_ps_net)).setText(MoneyUtils.format(p.netCents));
        ((TextView) findViewById(R.id.tv_ps_print)).setText(printText(p));
    }

    private static String line(String label, long cents) {
        String amount = MoneyUtils.format(cents);
        StringBuilder sb = new StringBuilder(label);
        while (sb.length() + amount.length() < 36) sb.append(' ');
        return sb.append(amount).append('\n').toString();
    }

    static String printText(Payslip p) {
        StringBuilder sb = new StringBuilder();
        sb.append("ACME CORP - PAYSLIP\n====================================\n");
        sb.append("Employee: ").append(p.employeeName).append('\n');
        sb.append("Period:   ").append(p.periodStart).append(" to ").append(p.periodEnd).append('\n');
        sb.append("Pay date: ").append(p.payDate).append('\n');
        sb.append("------------------------------------\n");
        sb.append(line("Gross", p.grossCents));
        sb.append(line("Income tax", -p.taxCents));
        sb.append(line("Social", -p.socialCents));
        sb.append(line("Pension", -p.pensionCents));
        sb.append(line("Other", -p.otherCents));
        sb.append("------------------------------------\n");
        sb.append(line("NET PAY", p.netCents));
        return sb.toString();
    }

    static String toCsv(Payslip p) {
        return new CsvWriter()
                .row("Employee", "Email", "Period start", "Period end", "Pay date", "Regular hours", "Overtime hours",
                        "Gross", "Income tax", "Social", "Pension", "Other", "Net")
                .row(p.employeeName, p.employeeEmail, p.periodStart, p.periodEnd, p.payDate,
                        p.regularHours, p.overtimeHours,
                        MoneyUtils.plain(p.grossCents), MoneyUtils.plain(p.taxCents), MoneyUtils.plain(p.socialCents),
                        MoneyUtils.plain(p.pensionCents), MoneyUtils.plain(p.otherCents), MoneyUtils.plain(p.netCents))
                .toString();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        super.onCreateOptionsMenu(menu);
        if (payslip != null) {
            getMenuInflater().inflate(R.menu.payslip_menu, menu);
            menu.findItem(R.id.menu_print_view).setChecked(printView);
        }
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.menu_share_csv) {
            String name = "payslip_" + payslip.periodStart.substring(0, 7) + "_" + payslip.employeeName.replace(' ', '_').toLowerCase() + ".csv";
            ShareHelper.shareCsv(this, name, toCsv(payslip), "Payslip " + payslip.employeeName);
            return true;
        } else if (item.getItemId() == R.id.menu_print_view) {
            printView = !printView;
            item.setChecked(printView);
            findViewById(R.id.ll_payslip_standard).setVisibility(printView ? View.GONE : View.VISIBLE);
            findViewById(R.id.tv_ps_print).setVisibility(printView ? View.VISIBLE : View.GONE);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
