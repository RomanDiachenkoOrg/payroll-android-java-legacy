package com.acme.payroll.legacy.model;

public class Employee {
    public static final String PAY_SALARIED = "SALARIED";
    public static final String PAY_HOURLY = "HOURLY";

    public long id;
    public String firstName;
    public String lastName;
    public String email;
    public String phone;
    public String jobTitle;
    public long departmentId;
    public String departmentName;
    public String payType = PAY_SALARIED;
    public long annualSalaryCents;
    public long hourlyRateCents;
    public String hireDate;
    public boolean active = true;
    public boolean pensionOptIn;
    public long otherDeductionCents;

    public String getFullName() {
        return firstName + " " + lastName;
    }

    public boolean isHourly() {
        return PAY_HOURLY.equals(payType);
    }
}
