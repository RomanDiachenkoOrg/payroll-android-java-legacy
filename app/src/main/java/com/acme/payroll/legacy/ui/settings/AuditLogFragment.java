package com.acme.payroll.legacy.ui.settings;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.acme.payroll.legacy.R;
import com.acme.payroll.legacy.db.AuditDao;
import com.acme.payroll.legacy.model.AuditEntry;
import com.acme.payroll.legacy.util.BackgroundTask;
import com.acme.payroll.legacy.util.DateUtils;

import java.util.ArrayList;
import java.util.List;

public class AuditLogFragment extends Fragment {

    private EditText etFilter;
    private Spinner spinnerAction;
    private ListView lv;
    private AuditDao dao;
    private final List<String> actions = new ArrayList<String>();
    private final List<AuditEntry> entries = new ArrayList<AuditEntry>();
    private ArrayAdapter<AuditEntry> adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_audit_log, container, false);
        dao = new AuditDao(getActivity());
        etFilter = (EditText) v.findViewById(R.id.et_audit_filter);
        spinnerAction = (Spinner) v.findViewById(R.id.spinner_audit_action);
        lv = (ListView) v.findViewById(R.id.lv_audit);

        adapter = new ArrayAdapter<AuditEntry>(getActivity(), android.R.layout.simple_list_item_2, android.R.id.text1, entries) {
            @NonNull
            @Override
            public View getView(int position, View convertView, @NonNull ViewGroup parent) {
                View row = super.getView(position, convertView, parent);
                AuditEntry e = entries.get(position);
                ((TextView) row.findViewById(android.R.id.text1)).setText(e.action + " " + e.entity + " - " + e.details);
                ((TextView) row.findViewById(android.R.id.text2)).setText(DateUtils.timestamp(e.timestamp) + " · " + e.userEmail);
                return row;
            }
        };
        lv.setAdapter(adapter);

        etFilter.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                reload();
            }
        });
        spinnerAction.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                reload();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
        loadActions();
        return v;
    }

    private void loadActions() {
        new BackgroundTask<List<String>>() {
            @Override
            protected List<String> doInBackground() {
                return dao.actions();
            }

            @Override
            protected void onPostExecute(List<String> result) {
                if (!isAdded()) return;
                actions.clear();
                actions.add("All actions");
                actions.addAll(result);
                ArrayAdapter<String> a = new ArrayAdapter<String>(getActivity(), android.R.layout.simple_spinner_item, actions);
                a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                spinnerAction.setAdapter(a);
                reload();
            }
        }.execute();
    }

    private void reload() {
        final String filter = etFilter.getText().toString();
        int pos = spinnerAction.getSelectedItemPosition();
        final String action = pos > 0 && pos < actions.size() ? actions.get(pos) : null;
        new BackgroundTask<List<AuditEntry>>() {
            @Override
            protected List<AuditEntry> doInBackground() {
                return dao.list(filter, action);
            }

            @Override
            protected void onPostExecute(List<AuditEntry> result) {
                if (!isAdded()) return;
                entries.clear();
                entries.addAll(result);
                adapter.notifyDataSetChanged();
            }
        }.execute();
    }
}
