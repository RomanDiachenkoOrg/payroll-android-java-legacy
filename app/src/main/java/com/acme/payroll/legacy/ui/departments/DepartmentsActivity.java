package com.acme.payroll.legacy.ui.departments;

import android.content.DialogInterface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;

import com.acme.payroll.legacy.R;
import com.acme.payroll.legacy.db.DepartmentDao;
import com.acme.payroll.legacy.model.Department;
import com.acme.payroll.legacy.ui.BaseActivity;
import com.acme.payroll.legacy.util.BackgroundTask;

import java.util.ArrayList;
import java.util.List;

public class DepartmentsActivity extends BaseActivity {

    private DepartmentDao dao;
    private final List<Department> departments = new ArrayList<Department>();
    private ArrayAdapter<Department> adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) return;
        setContentView(R.layout.activity_departments);
        enableUp();
        dao = new DepartmentDao(this);

        ListView lv = (ListView) findViewById(R.id.lv_departments);
        adapter = new ArrayAdapter<Department>(this, android.R.layout.simple_list_item_2, android.R.id.text1, departments) {
            @NonNull
            @Override
            public View getView(int position, View convertView, @NonNull ViewGroup parent) {
                View v = super.getView(position, convertView, parent);
                Department d = getItem(position);
                ((TextView) v.findViewById(android.R.id.text1)).setText(d.name + " (" + d.code + ")");
                ((TextView) v.findViewById(android.R.id.text2)).setText("Cost center " + d.costCenter + " · "
                        + d.activeCount + " active / " + d.totalCount + " total");
                return v;
            }
        };
        lv.setAdapter(adapter);

        if (session.isAdmin()) {
            lv.setOnItemClickListener(new AdapterView.OnItemClickListener() {
                @Override
                public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                    showActions(departments.get(position));
                }
            });
            findViewById(R.id.fab_add_department).setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showEditDialog(new Department());
                }
            });
        } else {
            findViewById(R.id.fab_add_department).setVisibility(View.GONE);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (dao != null) reload();
    }

    private void reload() {
        new BackgroundTask<List<Department>>() {
            @Override
            protected List<Department> doInBackground() {
                return dao.listWithCounts();
            }

            @Override
            protected void onPostExecute(List<Department> result) {
                departments.clear();
                departments.addAll(result);
                adapter.notifyDataSetChanged();
            }
        }.execute();
    }

    private void showActions(final Department d) {
        new AlertDialog.Builder(this)
                .setTitle(d.name)
                .setItems(new CharSequence[]{getString(R.string.action_edit), getString(R.string.action_delete)},
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                if (which == 0) showEditDialog(d);
                                else confirmDelete(d);
                            }
                        })
                .show();
    }

    private void showEditDialog(final Department d) {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_department, null);
        final EditText etName = (EditText) view.findViewById(R.id.et_dept_name);
        final EditText etCode = (EditText) view.findViewById(R.id.et_dept_code);
        final EditText etCostCenter = (EditText) view.findViewById(R.id.et_dept_cost_center);
        etName.setText(d.name);
        etCode.setText(d.code);
        etCostCenter.setText(d.costCenter);

        final AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(d.id == 0 ? "New department" : "Edit department")
                .setView(view)
                .setPositiveButton(R.string.action_save, null)
                .setNegativeButton(R.string.action_cancel, null)
                .create();
        dialog.setOnShowListener(new DialogInterface.OnShowListener() {
            @Override
            public void onShow(DialogInterface di) {
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        d.name = etName.getText().toString();
                        d.code = etCode.getText().toString();
                        d.costCenter = etCostCenter.getText().toString();
                        new BackgroundTask<String>() {
                            @Override
                            protected String doInBackground() {
                                return dao.save(d);
                            }

                            @Override
                            protected void onPostExecute(String error) {
                                if (error != null) {
                                    etCode.setError(error);
                                    return;
                                }
                                dialog.dismiss();
                                reload();
                            }
                        }.execute();
                    }
                });
            }
        });
        dialog.show();
    }

    private void confirmDelete(final Department d) {
        new AlertDialog.Builder(this)
                .setTitle(d.name)
                .setMessage(R.string.confirm_delete_department)
                .setPositiveButton(R.string.action_delete, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        new BackgroundTask<String>() {
                            @Override
                            protected String doInBackground() {
                                return dao.delete(d);
                            }

                            @Override
                            protected void onPostExecute(String error) {
                                if (error != null) {
                                    new AlertDialog.Builder(DepartmentsActivity.this)
                                            .setTitle("Cannot delete")
                                            .setMessage(error)
                                            .setPositiveButton(android.R.string.ok, null)
                                            .show();
                                } else {
                                    Toast.makeText(DepartmentsActivity.this, "Department deleted", Toast.LENGTH_SHORT).show();
                                    reload();
                                }
                            }
                        }.execute();
                    }
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }
}
