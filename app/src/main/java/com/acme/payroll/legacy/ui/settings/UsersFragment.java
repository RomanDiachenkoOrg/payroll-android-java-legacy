package com.acme.payroll.legacy.ui.settings;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.acme.payroll.legacy.R;
import com.acme.payroll.legacy.db.UserDao;
import com.acme.payroll.legacy.model.User;
import com.acme.payroll.legacy.util.BackgroundTask;

import java.util.List;

public class UsersFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        final ListView lv = (ListView) inflater.inflate(R.layout.fragment_users, container, false);
        new BackgroundTask<List<User>>() {
            @Override
            protected List<User> doInBackground() {
                return new UserDao(lv.getContext()).list();
            }

            @Override
            protected void onPostExecute(final List<User> users) {
                if (!isAdded()) return;
                lv.setAdapter(new ArrayAdapter<User>(getActivity(), android.R.layout.simple_list_item_2, android.R.id.text1, users) {
                    @NonNull
                    @Override
                    public View getView(int position, View convertView, @NonNull ViewGroup parent) {
                        View v = super.getView(position, convertView, parent);
                        User u = users.get(position);
                        ((TextView) v.findViewById(android.R.id.text1)).setText(u.displayName + "  [" + u.role + "]");
                        ((TextView) v.findViewById(android.R.id.text2)).setText(u.email);
                        return v;
                    }
                });
            }
        }.execute();
        return lv;
    }
}
