package com.acme.payroll.legacy.ui.login;

import com.acme.payroll.legacy.R;
import com.acme.payroll.legacy.db.AuditDao;
import com.acme.payroll.legacy.db.UserDao;
import com.acme.payroll.legacy.model.User;
import com.acme.payroll.legacy.util.BackgroundTask;
import com.acme.payroll.legacy.util.SessionManager;
import com.acme.payroll.legacy.util.Validation;

public class LoginPresenter implements LoginContract.Presenter {

    private LoginContract.View view;
    private final UserDao userDao;
    private final AuditDao auditDao;
    private final SessionManager session;
    private BackgroundTask<User> task;

    public LoginPresenter(LoginContract.View view, UserDao userDao, AuditDao auditDao, SessionManager session) {
        this.view = view;
        this.userDao = userDao;
        this.auditDao = auditDao;
        this.session = session;
    }

    @Override
    public void onLoginClicked(String email, String password) {
        view.clearErrors();
        final String trimmed = email == null ? "" : email.trim();
        boolean ok = true;
        if (Validation.isEmpty(trimmed)) {
            view.showEmailError(R.string.error_email_required);
            ok = false;
        } else if (!Validation.isEmail(trimmed)) {
            view.showEmailError(R.string.error_email_invalid);
            ok = false;
        }
        if (password == null || password.length() == 0) {
            view.showPasswordError(R.string.error_password_required);
            ok = false;
        }
        if (!ok) return;

        final String pwd = password;
        view.setLoading(true);
        task = new BackgroundTask<User>() {
            @Override
            protected User doInBackground() {
                User user = userDao.authenticate(trimmed, pwd);
                if (user == null) {
                    auditDao.logAs(trimmed, "LOGIN_FAILED", "User", "Failed sign-in");
                } else {
                    auditDao.logAs(user.email, "LOGIN", "User", "Signed in");
                }
                return user;
            }

            @Override
            protected void onPostExecute(User user) {
                if (view == null) return;
                view.setLoading(false);
                if (user == null) {
                    view.showLoginFailed(R.string.error_bad_credentials);
                } else {
                    session.login(user);
                    view.openDashboard();
                }
            }

            @Override
            protected void onError(Exception e) {
                super.onError(e);
                if (view == null) return;
                view.setLoading(false);
                view.showLoginFailed(R.string.error_bad_credentials);
            }
        }.execute();
    }

    @Override
    public void onDestroy() {
        if (task != null) task.cancel();
        view = null;
    }
}
