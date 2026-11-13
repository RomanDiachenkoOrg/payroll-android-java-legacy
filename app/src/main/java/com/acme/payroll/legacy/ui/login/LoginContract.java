package com.acme.payroll.legacy.ui.login;

public interface LoginContract {

    interface View {
        void showEmailError(int messageRes);

        void showPasswordError(int messageRes);

        void clearErrors();

        void showLoginFailed(int messageRes);

        void setLoading(boolean loading);

        void openDashboard();
    }

    interface Presenter {
        void onLoginClicked(String email, String password);

        void onDestroy();
    }
}
