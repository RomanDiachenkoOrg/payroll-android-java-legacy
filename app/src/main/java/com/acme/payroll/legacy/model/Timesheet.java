package com.acme.payroll.legacy.model;

public class Timesheet {
    public static final String DRAFT = "DRAFT";
    public static final String SUBMITTED = "SUBMITTED";
    public static final String APPROVED = "APPROVED";
    public static final String REJECTED = "REJECTED";

    public long id;
    public long employeeId;
    public String employeeName;
    public long departmentId;
    public String weekStart;
    public String status = DRAFT;
    public String notes = "";
    public String rejectReason;
    public String decidedBy;
    /** Hours Monday..Sunday. */
    public double[] hours = new double[7];

    public double getTotalHours() {
        double total = 0;
        for (double h : hours) {
            total += h;
        }
        return total;
    }

    public boolean isEditable() {
        return DRAFT.equals(status) || REJECTED.equals(status);
    }
}
