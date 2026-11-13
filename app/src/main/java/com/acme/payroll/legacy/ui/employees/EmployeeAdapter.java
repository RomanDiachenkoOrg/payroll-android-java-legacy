package com.acme.payroll.legacy.ui.employees;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import com.acme.payroll.legacy.R;
import com.acme.payroll.legacy.model.Employee;

import java.util.ArrayList;
import java.util.List;

public class EmployeeAdapter extends BaseAdapter {
    private final LayoutInflater inflater;
    private final List<Employee> items = new ArrayList<Employee>();

    public EmployeeAdapter(Context context) {
        inflater = LayoutInflater.from(context);
    }

    public void setItems(List<Employee> employees) {
        items.clear();
        items.addAll(employees);
        notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return items.size();
    }

    @Override
    public Employee getItem(int position) {
        return items.get(position);
    }

    @Override
    public long getItemId(int position) {
        return items.get(position).id;
    }

    @Override
    public boolean hasStableIds() {
        return true;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.item_employee, parent, false);
            holder = new ViewHolder();
            holder.name = (TextView) convertView.findViewById(R.id.tv_employee_name);
            holder.subtitle = (TextView) convertView.findViewById(R.id.tv_employee_subtitle);
            holder.status = (TextView) convertView.findViewById(R.id.tv_employee_status);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }
        Employee e = getItem(position);
        holder.name.setText(e.getFullName());
        holder.subtitle.setText(e.jobTitle + " · " + e.departmentName);
        holder.status.setText(e.active ? "" : "Inactive");
        return convertView;
    }

    static class ViewHolder {
        TextView name;
        TextView subtitle;
        TextView status;
    }
}
