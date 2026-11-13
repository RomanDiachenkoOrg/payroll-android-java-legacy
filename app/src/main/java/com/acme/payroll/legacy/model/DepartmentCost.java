package com.acme.payroll.legacy.model;

public class DepartmentCost {
    public String department;
    public int headcount;
    public long grossCents;
    public long taxCents;
    public long socialCents;
    public long pensionCents;
    public long netCents;

    public long getEmployerCostCents() {
        return grossCents + socialCents;
    }
}
