package com.acme.payroll.legacy.ui.settings;

import android.os.Bundle;

import androidx.fragment.app.Fragment;

import com.acme.payroll.legacy.R;
import com.acme.payroll.legacy.ui.BaseActivity;
import com.google.android.material.tabs.TabLayout;

/** Admin settings: tax configuration, users and audit log, one fragment per tab. */
public class SettingsActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) return;
        if (!session.isAdmin()) {
            finish();
            return;
        }
        setContentView(R.layout.activity_settings);
        enableUp();

        TabLayout tabs = (TabLayout) findViewById(R.id.tabs_settings);
        tabs.addTab(tabs.newTab().setText("Tax & rates"));
        tabs.addTab(tabs.newTab().setText("Users"));
        tabs.addTab(tabs.newTab().setText("Audit log"));
        tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                show(tab.getPosition());
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });
        if (savedInstanceState == null) show(0);
    }

    private void show(int position) {
        Fragment f;
        if (position == 1) f = new UsersFragment();
        else if (position == 2) f = new AuditLogFragment();
        else f = new TaxSettingsFragment();
        getSupportFragmentManager().beginTransaction().replace(R.id.settings_container, f).commit();
    }
}
