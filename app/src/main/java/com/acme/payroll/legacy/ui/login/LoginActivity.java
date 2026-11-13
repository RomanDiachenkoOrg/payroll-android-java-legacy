package com.acme.payroll.legacy.ui.login;

import android.content.Intent;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.acme.payroll.legacy.R;
import com.acme.payroll.legacy.db.AuditDao;
import com.acme.payroll.legacy.db.UserDao;
import com.acme.payroll.legacy.ui.main.MainActivity;
import com.acme.payroll.legacy.util.SessionManager;
import com.google.android.material.textfield.TextInputLayout;

public class LoginActivity extends AppCompatActivity implements LoginContract.View {

    private TextInputLayout tilEmail;
    private TextInputLayout tilPassword;
    private EditText etEmail;
    private EditText etPassword;
    private TextView tvError;
    private Button btnLogin;
    private ProgressBar progress;
    private LoginContract.Presenter presenter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SessionManager session = SessionManager.get(this);
        if (session.isLoggedIn()) {
            openDashboard();
            return;
        }
        setContentView(R.layout.activity_login);

        tilEmail = (TextInputLayout) findViewById(R.id.til_email);
        tilPassword = (TextInputLayout) findViewById(R.id.til_password);
        etEmail = (EditText) findViewById(R.id.et_email);
        etPassword = (EditText) findViewById(R.id.et_password);
        tvError = (TextView) findViewById(R.id.tv_login_error);
        btnLogin = (Button) findViewById(R.id.btn_login);
        progress = (ProgressBar) findViewById(R.id.progress_login);

        etEmail.setText(session.getLastEmail());
        presenter = new LoginPresenter(this, new UserDao(this), new AuditDao(this), session);

        btnLogin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                submit();
            }
        });
        etPassword.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
                if (actionId == EditorInfo.IME_ACTION_DONE) {
                    submit();
                    return true;
                }
                return false;
            }
        });
    }

    private void submit() {
        presenter.onLoginClicked(etEmail.getText().toString(), etPassword.getText().toString());
    }

    @Override
    protected void onDestroy() {
        if (presenter != null) presenter.onDestroy();
        super.onDestroy();
    }

    @Override
    public void showEmailError(int messageRes) {
        tilEmail.setError(getString(messageRes));
    }

    @Override
    public void showPasswordError(int messageRes) {
        tilPassword.setError(getString(messageRes));
    }

    @Override
    public void clearErrors() {
        tilEmail.setError(null);
        tilPassword.setError(null);
        tvError.setVisibility(View.GONE);
    }

    @Override
    public void showLoginFailed(int messageRes) {
        tvError.setText(messageRes);
        tvError.setVisibility(View.VISIBLE);
        etPassword.setText("");
    }

    @Override
    public void setLoading(boolean loading) {
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnLogin.setEnabled(!loading);
    }

    @Override
    public void openDashboard() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}
