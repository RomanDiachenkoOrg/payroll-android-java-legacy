package com.acme.payroll.legacy.calc;

import java.math.BigDecimal;

public class PayResult {
    public BigDecimal regularHours = BigDecimal.ZERO;
    public BigDecimal overtimeHours = BigDecimal.ZERO;
    public BigDecimal gross;
    public BigDecimal tax;
    public BigDecimal social;
    public BigDecimal pension;
    public BigDecimal other;
    public BigDecimal net;
}
