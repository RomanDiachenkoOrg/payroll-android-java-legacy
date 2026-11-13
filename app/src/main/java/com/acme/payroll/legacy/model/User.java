package com.acme.payroll.legacy.model;

public class User {
    public static final String ROLE_ADMIN = "ADMIN";
    public static final String ROLE_MANAGER = "MANAGER";
    public static final String ROLE_EMPLOYEE = "EMPLOYEE";

    public long id;
    public String email;
    public String displayName;
    public String passwordHash;
    public String salt;
    public String role;
    public long employeeId;
    public long departmentId;
}
