package com.acme.payroll.legacy.model;

public class Department {
    public long id;
    public String name;
    public String code;
    public String costCenter;
    public int activeCount;
    public int totalCount;

    public Department() {
    }

    public Department(long id, String name, String code, String costCenter) {
        this.id = id;
        this.name = name;
        this.code = code;
        this.costCenter = costCenter;
    }

    @Override
    public String toString() {
        // Used directly by ArrayAdapter in spinners
        return name;
    }
}
