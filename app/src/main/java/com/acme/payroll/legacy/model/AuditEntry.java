package com.acme.payroll.legacy.model;

public class AuditEntry {
    public long id;
    public long timestamp;
    public String userEmail;
    public String action;
    public String entity;
    public String details;
}
