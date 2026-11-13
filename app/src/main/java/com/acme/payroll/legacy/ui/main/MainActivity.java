package com.acme.payroll.legacy.ui.main;

import android.os.Bundle;

import com.acme.payroll.legacy.R;
import com.acme.payroll.legacy.ui.BaseActivity;

public class MainActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) return;
        setContentView(R.layout.activity_main);
        if (savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.fragment_container, new DashboardFragment(), DashboardFragment.TAG)
                    .commit();
        }
    }
}
