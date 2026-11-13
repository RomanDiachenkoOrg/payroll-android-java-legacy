package com.acme.payroll.legacy.ui.timesheets;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.acme.payroll.legacy.R;
import com.acme.payroll.legacy.model.Timesheet;
import com.acme.payroll.legacy.util.DateUtils;

import java.util.ArrayList;
import java.util.List;

public class TimesheetAdapter extends RecyclerView.Adapter<TimesheetAdapter.Holder> {

    public interface OnTimesheetClick {
        void onClick(Timesheet timesheet);
    }

    private final List<Timesheet> items = new ArrayList<Timesheet>();
    private final OnTimesheetClick listener;

    public TimesheetAdapter(OnTimesheetClick listener) {
        this.listener = listener;
    }

    public void setItems(List<Timesheet> list) {
        items.clear();
        items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_timesheet, parent, false);
        return new Holder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        final Timesheet t = items.get(position);
        h.employee.setText(t.employeeName);
        h.week.setText("Week of " + DateUtils.display(t.weekStart));
        h.hours.setText(String.format(java.util.Locale.US, "%.1f h", t.hours[0]));
        h.status.setText(t.status);
        h.status.setTextColor(ContextCompat.getColor(h.itemView.getContext(), colorFor(t.status)));
        h.itemView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                listener.onClick(t);
            }
        });
    }

    static int colorFor(String status) {
        if (Timesheet.APPROVED.equals(status)) return R.color.status_approved;
        if (Timesheet.REJECTED.equals(status)) return R.color.status_rejected;
        if (Timesheet.SUBMITTED.equals(status)) return R.color.status_pending;
        return R.color.status_draft;
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView employee, week, hours, status;

        Holder(View v) {
            super(v);
            employee = (TextView) v.findViewById(R.id.tv_ts_employee);
            week = (TextView) v.findViewById(R.id.tv_ts_week);
            hours = (TextView) v.findViewById(R.id.tv_ts_hours);
            status = (TextView) v.findViewById(R.id.tv_ts_status);
        }
    }
}
