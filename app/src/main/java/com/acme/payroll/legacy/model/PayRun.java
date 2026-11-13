package com.acme.payroll.legacy.model;

public class PayRun {
    public static final String DRAFT = "DRAFT";
    public static final String CALCULATED = "CALCULATED";
    public static final String APPROVED = "APPROVED";
    public static final String PAID = "PAID";

    public long id;
    public String periodStart;
    public String periodEnd;
    public String payDate;
    public String status = DRAFT;
    public String approvedBy;
    public String paidAt;

    // aggregates (list screen)
    public int payslipCount;
    public long grossCents;
    public long netCents;

    public boolean isLocked() {
        return PAID.equals(status);
    }
}
