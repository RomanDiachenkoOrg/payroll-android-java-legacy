package com.acme.payroll.legacy.model;

public class Payslip {
    public long id;
    public long payRunId;
    public long employeeId;
    public String employeeName;
    public String employeeEmail;
    public String jobTitle;
    public String periodStart;
    public String periodEnd;
    public String payDate;
    public double regularHours;
    public double overtimeHours;
    public long grossCents;
    public long taxCents;
    public long socialCents;
    public long pensionCents;
    public long otherCents;
    public long netCents;
}
