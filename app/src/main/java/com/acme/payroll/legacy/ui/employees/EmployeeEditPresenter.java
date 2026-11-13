package com.acme.payroll.legacy.ui.employees;

import com.acme.payroll.legacy.R;
import com.acme.payroll.legacy.calc.MoneyUtils;
import com.acme.payroll.legacy.db.DepartmentDao;
import com.acme.payroll.legacy.db.EmployeeDao;
import com.acme.payroll.legacy.model.Department;
import com.acme.payroll.legacy.model.Employee;
import com.acme.payroll.legacy.util.BackgroundTask;
import com.acme.payroll.legacy.util.DateUtils;
import com.acme.payroll.legacy.util.Validation;

import java.math.BigDecimal;
import java.util.List;

public class EmployeeEditPresenter {

    /** Raw form values as typed by the user. */
    public static class Form {
        public String firstName;
        public String lastName;
        public String email;
        public String phone;
        public String jobTitle;
        public long departmentId;
        public boolean hourly;
        public String amount;
        public String hireDate;
        public boolean pension;
        public String otherDeduction;
    }

    private EmployeeEditView view;
    private final EmployeeDao employeeDao;
    private final DepartmentDao departmentDao;
    private final long employeeId;
    private Employee original;

    public EmployeeEditPresenter(EmployeeEditView view, EmployeeDao employeeDao, DepartmentDao departmentDao, long employeeId) {
        this.view = view;
        this.employeeDao = employeeDao;
        this.departmentDao = departmentDao;
        this.employeeId = employeeId;
    }

    public void load() {
        new BackgroundTask<Object[]>() {
            @Override
            protected Object[] doInBackground() {
                List<Department> depts = departmentDao.list();
                Employee e = employeeId > 0 ? employeeDao.get(employeeId) : null;
                return new Object[]{depts, e};
            }

            @SuppressWarnings("unchecked")
            @Override
            protected void onPostExecute(Object[] result) {
                if (view == null) return;
                view.showDepartments((List<Department>) result[0]);
                original = (Employee) result[1];
                if (original != null) view.showEmployee(original);
            }
        }.execute();
    }

    public void save(final Form form) {
        view.clearErrors();
        boolean ok = true;
        if (Validation.isEmpty(form.firstName)) {
            view.showFieldError(R.id.et_first_name, "First name is required");
            ok = false;
        }
        if (Validation.isEmpty(form.lastName)) {
            view.showFieldError(R.id.et_last_name, "Last name is required");
            ok = false;
        }
        if (Validation.isEmpty(form.email)) {
            view.showFieldError(R.id.et_email_edit, "Email is required");
            ok = false;
        } else if (!Validation.isEmail(form.email)) {
            view.showFieldError(R.id.et_email_edit, "Enter a valid email address");
            ok = false;
        }
        final BigDecimal amount = MoneyUtils.parse(form.amount);
        if (amount == null || amount.signum() <= 0) {
            view.showFieldError(R.id.et_amount, form.hourly ? "Hourly rate must be greater than 0" : "Salary must be greater than 0");
            ok = false;
        }
        if (!DateUtils.isValid(form.hireDate)) {
            view.showFieldError(R.id.et_hire_date, "Pick a hire date");
            ok = false;
        } else if (Validation.isFuture(form.hireDate, DateUtils.today())) {
            view.showFieldError(R.id.et_hire_date, "Hire date cannot be in the future");
            ok = false;
        }
        final BigDecimal other = MoneyUtils.parse(Validation.isEmpty(form.otherDeduction) ? "0" : form.otherDeduction);
        if (other == null || other.signum() < 0) {
            view.showFieldError(R.id.et_other_deduction, "Must be 0 or more");
            ok = false;
        }
        if (form.departmentId <= 0) {
            view.showMessage("Select a department");
            ok = false;
        }
        if (!ok) return;

        new BackgroundTask<Boolean>() {
            @Override
            protected Boolean doInBackground() {
                if (employeeDao.emailExists(form.email, employeeId)) {
                    return false;
                }
                Employee e = original != null ? original : new Employee();
                e.firstName = form.firstName.trim();
                e.lastName = form.lastName.trim();
                e.email = form.email.trim().toLowerCase();
                e.phone = form.phone == null ? "" : form.phone.trim();
                e.jobTitle = form.jobTitle == null ? "" : form.jobTitle.trim();
                e.departmentId = form.departmentId;
                e.payType = form.hourly ? Employee.PAY_HOURLY : Employee.PAY_SALARIED;
                long cents = MoneyUtils.toCents(amount);
                e.hourlyRateCents = form.hourly ? cents : 0;
                e.annualSalaryCents = form.hourly ? 0 : cents;
                e.hireDate = form.hireDate;
                e.pensionOptIn = form.pension;
                e.otherDeductionCents = MoneyUtils.toCents(other);
                employeeDao.save(e);
                return true;
            }

            @Override
            protected void onPostExecute(Boolean saved) {
                if (view == null) return;
                if (!saved) {
                    view.showFieldError(R.id.et_email_edit, "Another employee already uses this email");
                } else {
                    view.showMessage("Employee saved");
                    view.close();
                }
            }
        }.execute();
    }

    public void detach() {
        view = null;
    }
}
