package com.acme.payroll.legacy.calc;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;

public class PayrollCalculatorTest {

    private final PayrollCalculator calc = PayrollCalculator.withDefaults();

    private static BigDecimal bd(String s) {
        return new BigDecimal(s);
    }

    @Test
    public void monthlySalaryIsAnnualDividedByTwelve() {
        assertEquals(bd("5000.00"), calc.monthlySalary(bd("60000")));
        assertEquals(bd("7708.33"), calc.monthlySalary(bd("92500")));
    }

    @Test
    public void incomeTaxIsProgressive() {
        assertEquals(bd("0.00"), calc.incomeTax(bd("800.00")));
        assertEquals(bd("0.00"), calc.incomeTax(bd("1000.00")));
        assertEquals(bd("75.00"), calc.incomeTax(bd("1500.00")));
        assertEquals(bd("450.00"), calc.incomeTax(bd("4000.00")));
        assertEquals(bd("1450.00"), calc.incomeTax(bd("8000.00")));
    }

    @Test
    public void salariedWithPensionAndOtherDeductions() {
        PayResult r = calc.salaried(bd("60000"), true, bd("120"));
        assertEquals(bd("5000.00"), r.gross);
        assertEquals(bd("700.00"), r.tax);
        assertEquals(bd("250.00"), r.social);
        assertEquals(bd("150.00"), r.pension);
        assertEquals(bd("120.00"), r.other);
        assertEquals(bd("3780.00"), r.net);
    }

    @Test
    public void hourlyOvertimeAboveFortyHours() {
        PayResult r = calc.hourly(bd("20"), Arrays.asList(bd("45"), bd("40"), bd("38")), false, BigDecimal.ZERO);
        assertEquals(0, bd("118").compareTo(r.regularHours));
        assertEquals(0, bd("5").compareTo(r.overtimeHours));
        assertEquals(bd("2510.00"), r.gross);
        assertEquals(bd("226.50"), r.tax);
        assertEquals(bd("125.50"), r.social);
        assertEquals(bd("0.00"), r.pension);
        assertEquals(bd("2158.00"), r.net);
    }

    @Test
    public void noTimesheetsMeansNoPay() {
        PayResult r = calc.hourly(bd("25"), Collections.<BigDecimal>emptyList(), false, null);
        assertEquals(bd("0.00"), r.gross);
        assertEquals(bd("0.00"), r.net);
    }

    @Test
    public void roundsHalfUpToCents() {
        assertEquals(bd("0.13"), calc.percent(bd("2.50"), bd("5")));
        assertEquals(bd("1.01"), MoneyUtils.round(bd("1.005")));
    }
}
