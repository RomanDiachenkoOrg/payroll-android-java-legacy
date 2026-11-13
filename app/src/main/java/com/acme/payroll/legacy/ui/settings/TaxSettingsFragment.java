package com.acme.payroll.legacy.ui.settings;

import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.acme.payroll.legacy.R;
import com.acme.payroll.legacy.calc.TaxBand;
import com.acme.payroll.legacy.db.SettingsDao;
import com.acme.payroll.legacy.util.BackgroundTask;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class TaxSettingsFragment extends Fragment {

    private LinearLayout llBands;
    private EditText etSocial, etPension;
    private SettingsDao dao;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_tax_settings, container, false);
        dao = new SettingsDao(getActivity());
        llBands = (LinearLayout) v.findViewById(R.id.ll_tax_bands);
        etSocial = (EditText) v.findViewById(R.id.et_social_percent);
        etPension = (EditText) v.findViewById(R.id.et_pension_percent);

        v.findViewById(R.id.btn_add_band).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                String lastTo = "";
                if (llBands.getChildCount() > 0) {
                    LinearLayout last = (LinearLayout) llBands.getChildAt(llBands.getChildCount() - 1);
                    lastTo = ((EditText) last.getChildAt(1)).getText().toString();
                }
                addBandRow(lastTo, "", "");
            }
        });
        v.findViewById(R.id.btn_remove_band).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (llBands.getChildCount() > 1) llBands.removeViewAt(llBands.getChildCount() - 1);
            }
        });
        v.findViewById(R.id.btn_save_tax).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                save();
            }
        });
        load();
        return v;
    }

    private void load() {
        new BackgroundTask<List<TaxBand>>() {
            String social, pension;

            @Override
            protected List<TaxBand> doInBackground() {
                social = dao.get(SettingsDao.SOCIAL, "5");
                pension = dao.get(SettingsDao.PENSION, "3");
                return dao.taxBands();
            }

            @Override
            protected void onPostExecute(List<TaxBand> bands) {
                if (!isAdded()) return;
                llBands.removeAllViews();
                for (TaxBand b : bands) {
                    addBandRow(b.from.toPlainString(), b.upTo == null ? "" : b.upTo.toPlainString(), b.ratePercent.toPlainString());
                }
                etSocial.setText(social);
                etPension.setText(pension);
            }
        }.execute();
    }

    private EditText numberField(String value, String hint) {
        EditText et = new EditText(getActivity());
        et.setText(value);
        et.setHint(hint);
        et.setContentDescription(hint);
        et.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        et.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        return et;
    }

    private void addBandRow(String from, String to, String rate) {
        int index = llBands.getChildCount();
        LinearLayout row = new LinearLayout(getActivity());
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setTag("band_" + index);
        row.addView(numberField(from, "From"));
        row.addView(numberField(to, "Up to"));
        row.addView(numberField(rate, "Rate %"));
        llBands.addView(row);
    }

    private void save() {
        final List<TaxBand> bands = new ArrayList<TaxBand>();
        try {
            for (int i = 0; i < llBands.getChildCount(); i++) {
                LinearLayout row = (LinearLayout) llBands.getChildAt(i);
                String from = ((EditText) row.getChildAt(0)).getText().toString().trim();
                String to = ((EditText) row.getChildAt(1)).getText().toString().trim();
                String rate = ((EditText) row.getChildAt(2)).getText().toString().trim();
                bands.add(new TaxBand(from, to, rate));
            }
        } catch (NumberFormatException e) {
            toast("Every band needs numeric values");
            return;
        }
        String error = validate(bands);
        if (error != null) {
            toast(error);
            return;
        }
        final String social = etSocial.getText().toString().trim();
        final String pension = etPension.getText().toString().trim();
        if (!isPercent(social) || !isPercent(pension)) {
            toast("Rates must be between 0 and 100");
            return;
        }
        new BackgroundTask<Void>() {
            @Override
            protected Void doInBackground() {
                dao.save(bands, social, pension);
                return null;
            }

            @Override
            protected void onPostExecute(Void result) {
                toast("Tax settings saved");
            }
        }.execute();
    }

    private static boolean isPercent(String s) {
        try {
            BigDecimal v = new BigDecimal(s);
            return v.signum() >= 0 && v.compareTo(new BigDecimal(100)) <= 0;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    static String validate(List<TaxBand> bands) {
        if (bands.isEmpty()) return "At least one band is required";
        if (bands.get(0).from.signum() != 0) return "The first band must start at 0";
        for (int i = 0; i < bands.size() - 1; i++) {
            TaxBand a = bands.get(i);
            if (a.upTo == null || a.upTo.compareTo(bands.get(i + 1).from) != 0) return "Bands must be contiguous";
        }
        if (bands.get(bands.size() - 1).upTo != null) return "Leave the upper bound of the last band empty";
        return null;
    }

    private void toast(String msg) {
        if (getActivity() != null) Toast.makeText(getActivity(), msg, Toast.LENGTH_SHORT).show();
    }
}
