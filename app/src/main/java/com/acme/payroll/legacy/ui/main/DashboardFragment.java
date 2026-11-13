package com.acme.payroll.legacy.ui.main;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.acme.payroll.legacy.R;
import com.acme.payroll.legacy.calc.MoneyUtils;
import com.acme.payroll.legacy.db.EmployeeDao;
import com.acme.payroll.legacy.db.PayRunDao;
import com.acme.payroll.legacy.db.TimesheetDao;
import com.acme.payroll.legacy.model.PayRun;
import com.acme.payroll.legacy.model.Payslip;
import com.acme.payroll.legacy.ui.employees.EmployeeDetailActivity;
import com.acme.payroll.legacy.ui.employees.EmployeeListActivity;
import com.acme.payroll.legacy.ui.payruns.PayRunListActivity;
import com.acme.payroll.legacy.ui.timesheets.TimesheetListActivity;
import com.acme.payroll.legacy.util.BackgroundTask;
import com.acme.payroll.legacy.util.DateUtils;
import com.acme.payroll.legacy.util.SessionManager;

import java.util.ArrayList;
import java.util.List;

public class DashboardFragment extends Fragment {
    public static final String TAG = "dashboard";

    private TextView tvWelcome, tvRole, tvHeadcount, tvLastPayroll, tvPending, tvNextPayDate;
    private TableLayout tableRuns;
    private BackgroundTask<Stats> task;

    static class Stats {
        int headcount;
        long lastPayrollCents = -1;
        String lastPayrollMonth;
        int pending;
        String nextPayDate;
        List<PayRun> recent = new ArrayList<PayRun>();
        long myLastNet = -1;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_dashboard, container, false);
        tvWelcome = (TextView) v.findViewById(R.id.tv_welcome);
        tvRole = (TextView) v.findViewById(R.id.tv_role);
        tvHeadcount = (TextView) v.findViewById(R.id.tv_headcount);
        tvLastPayroll = (TextView) v.findViewById(R.id.tv_last_payroll);
        tvPending = (TextView) v.findViewById(R.id.tv_pending_timesheets);
        tvNextPayDate = (TextView) v.findViewById(R.id.tv_next_pay_date);
        tableRuns = (TableLayout) v.findViewById(R.id.table_recent_runs);

        final SessionManager session = SessionManager.get(getActivity());
        tvWelcome.setText("Hello, " + session.getDisplayName());
        tvRole.setText(session.getRole().charAt(0) + session.getRole().substring(1).toLowerCase() + " · " + session.getEmail());

        View btnEmployees = v.findViewById(R.id.btn_go_employees);
        View btnPayruns = v.findViewById(R.id.btn_go_payruns);
        btnPayruns.setVisibility(session.isAdmin() ? View.VISIBLE : View.GONE);
        btnEmployees.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (session.isEmployee()) {
                    Intent i = new Intent(getActivity(), EmployeeDetailActivity.class);
                    i.putExtra(EmployeeDetailActivity.EXTRA_EMPLOYEE_ID, session.getEmployeeId());
                    startActivity(i);
                } else {
                    startActivity(new Intent(getActivity(), EmployeeListActivity.class));
                }
            }
        });
        if (session.isEmployee()) ((TextView) btnEmployees).setText(R.string.title_my_profile);
        v.findViewById(R.id.btn_go_timesheets).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                startActivity(new Intent(getActivity(), TimesheetListActivity.class));
            }
        });
        btnPayruns.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                startActivity(new Intent(getActivity(), PayRunListActivity.class));
            }
        });
        return v;
    }

    @Override
    public void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        final Context ctx = getActivity().getApplicationContext();
        final SessionManager session = SessionManager.get(ctx);
        task = new BackgroundTask<Stats>() {
            @Override
            protected Stats doInBackground() {
                Stats s = new Stats();
                long dept = session.isManager() ? session.getDepartmentId() : 0;
                s.headcount = new EmployeeDao(ctx).count(null, dept, EmployeeDao.STATUS_ACTIVE);
                s.pending = new TimesheetDao(ctx).countSubmitted(dept);
                PayRunDao runs = new PayRunDao(ctx);
                PayRun last = runs.lastPaid();
                if (last != null) {
                    s.lastPayrollCents = last.grossCents;
                    s.lastPayrollMonth = DateUtils.month(last.periodStart);
                }
                PayRun next = runs.nextOpen();
                s.nextPayDate = next != null ? next.payDate : DateUtils.payDate(DateUtils.today());
                for (PayRun r : runs.list()) {
                    if (s.recent.size() >= 4) break;
                    s.recent.add(r);
                }
                if (session.isEmployee()) {
                    List<Payslip> mine = runs.payslipsForEmployee(session.getEmployeeId());
                    if (!mine.isEmpty()) s.myLastNet = mine.get(0).netCents;
                }
                return s;
            }

            @Override
            protected void onPostExecute(Stats s) {
                if (!isAdded()) return;
                bind(s, session);
            }
        }.execute();
    }

    private void bind(Stats s, SessionManager session) {
        tvHeadcount.setText(String.valueOf(s.headcount));
        tvPending.setText(String.valueOf(s.pending));
        tvNextPayDate.setText(DateUtils.display(s.nextPayDate));
        if (session.isEmployee()) {
            tvLastPayroll.setText(s.myLastNet >= 0 ? "My last net pay: " + MoneyUtils.format(s.myLastNet) : "-");
        } else {
            tvLastPayroll.setText(s.lastPayrollCents >= 0
                    ? MoneyUtils.format(s.lastPayrollCents) + " (" + s.lastPayrollMonth + ")" : "-");
        }
        tableRuns.removeAllViews();
        if (session.isEmployee()) return;
        for (PayRun r : s.recent) {
            TableRow row = new TableRow(getActivity());
            TextView month = new TextView(getActivity());
            month.setText(DateUtils.month(r.periodStart));
            TextView status = new TextView(getActivity());
            status.setText(r.status);
            status.setPadding(16, 0, 16, 0);
            TextView gross = new TextView(getActivity());
            gross.setText(MoneyUtils.format(r.grossCents));
            row.addView(month);
            row.addView(status);
            row.addView(gross);
            tableRuns.addView(row);
        }
    }

    @Override
    public void onPause() {
        if (task != null) task.cancel();
        super.onPause();
    }
}
