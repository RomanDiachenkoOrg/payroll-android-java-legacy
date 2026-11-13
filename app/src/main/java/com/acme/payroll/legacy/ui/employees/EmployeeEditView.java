package com.acme.payroll.legacy.ui.employees;

import com.acme.payroll.legacy.model.Department;
import com.acme.payroll.legacy.model.Employee;

import java.util.List;

public interface EmployeeEditView {
    void showDepartments(List<Department> departments);

    void showEmployee(Employee employee);

    void showFieldError(int fieldId, String message);

    void clearErrors();

    void showMessage(String message);

    void close();
}
