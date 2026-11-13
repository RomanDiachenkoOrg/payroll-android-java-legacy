package com.acme.payroll.legacy.util;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;

public final class ShareHelper {
    private ShareHelper() {
    }

    public static void shareCsv(Activity activity, String fileName, String csv, String subject) {
        File dir = new File(activity.getCacheDir(), "exports");
        if (!dir.exists() && !dir.mkdirs()) {
            Toast.makeText(activity, "Could not create export folder", Toast.LENGTH_LONG).show();
            return;
        }
        File file = new File(dir, fileName);
        Writer w = null;
        try {
            w = new OutputStreamWriter(new FileOutputStream(file), "UTF-8");
            w.write(csv);
        } catch (IOException e) {
            Toast.makeText(activity, "Export failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
            return;
        } finally {
            if (w != null) {
                try {
                    w.close();
                } catch (IOException ignored) {
                    // nothing to do
                }
            }
        }
        Uri uri = FileProvider.getUriForFile(activity, activity.getPackageName() + ".fileprovider", file);
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/csv");
        send.putExtra(Intent.EXTRA_STREAM, uri);
        send.putExtra(Intent.EXTRA_SUBJECT, subject);
        send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        activity.startActivity(Intent.createChooser(send, "Share " + fileName));
    }
}
