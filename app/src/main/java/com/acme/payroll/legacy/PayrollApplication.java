package com.acme.payroll.legacy;

import android.app.Application;

import com.acme.payroll.legacy.db.PayrollDbHelper;
import com.acme.payroll.legacy.util.BackgroundTask;

public class PayrollApplication extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        // Open (and on first launch create + seed) the database off the main thread.
        new BackgroundTask<Void>() {
            @Override
            protected Void doInBackground() {
                PayrollDbHelper.getInstance(PayrollApplication.this).getWritableDatabase();
                return null;
            }
        }.execute();
    }
}
