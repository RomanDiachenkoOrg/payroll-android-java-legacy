package com.acme.payroll.legacy.ui.payruns;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.acme.payroll.legacy.R;
import com.acme.payroll.legacy.calc.MoneyUtils;
import com.acme.payroll.legacy.model.PayRun;
import com.acme.payroll.legacy.util.DateUtils;

import java.util.ArrayList;
import java.util.List;

public class PayRunAdapter extends RecyclerView.Adapter<PayRunAdapter.Holder> {

    public interface Listener {
        void onPayRunClicked(PayRun run);
    }

    private final List<PayRun> runs = new ArrayList<PayRun>();
    private final Listener listener;

    public PayRunAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setRuns(List<PayRun> list) {
        runs.clear();
        runs.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_payrun, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        final PayRun r = runs.get(position);
        h.period.setText(DateUtils.month(r.periodStart));
        h.summary.setText("Pay date " + DateUtils.display(r.payDate) + " · " + r.payslipCount
                + " payslips · " + MoneyUtils.format(r.grossCents));
        h.status.setText(r.status);
        h.status.setTextColor(ContextCompat.getColor(h.itemView.getContext(), statusColor(r.status)));
        h.itemView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                listener.onPayRunClicked(r);
            }
        });
    }

    static int statusColor(String status) {
        if (PayRun.PAID.equals(status)) return R.color.status_paid;
        if (PayRun.APPROVED.equals(status)) return R.color.status_approved;
        if (PayRun.CALCULATED.equals(status)) return R.color.status_pending;
        return R.color.status_draft;
    }

    @Override
    public int getItemCount() {
        return runs.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView period, summary, status;

        Holder(View v) {
            super(v);
            period = (TextView) v.findViewById(R.id.tv_run_period);
            summary = (TextView) v.findViewById(R.id.tv_run_summary);
            status = (TextView) v.findViewById(R.id.tv_run_status);
        }
    }
}
