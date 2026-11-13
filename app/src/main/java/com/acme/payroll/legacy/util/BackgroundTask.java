package com.acme.payroll.legacy.util;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Small replacement for AsyncTask: runs {@link #doInBackground()} on a shared single thread
 * executor and posts the result back to the UI thread.
 */
public abstract class BackgroundTask<T> {
    private static final String TAG = "BackgroundTask";
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private volatile boolean cancelled;

    protected abstract T doInBackground() throws Exception;

    protected void onPostExecute(T result) {
    }

    protected void onError(Exception e) {
        Log.e(TAG, "Background task failed", e);
    }

    public final BackgroundTask<T> execute() {
        EXECUTOR.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    final T result = doInBackground();
                    MAIN.post(new Runnable() {
                        @Override
                        public void run() {
                            if (!cancelled) onPostExecute(result);
                        }
                    });
                } catch (final Exception e) {
                    MAIN.post(new Runnable() {
                        @Override
                        public void run() {
                            if (!cancelled) onError(e);
                        }
                    });
                }
            }
        });
        return this;
    }

    public void cancel() {
        cancelled = true;
    }
}
