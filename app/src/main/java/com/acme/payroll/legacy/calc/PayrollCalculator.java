package com.acme.payroll.legacy.calc;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Monthly payroll rules:
 * - salaried: annual / 12
 * - hourly: rate * regular + rate * 1.5 * overtime, overtime being hours above 40 in a week
 * - progressive income tax, social contribution, optional pension, fixed other deductions
 */
public class PayrollCalculator {

    public static final BigDecimal WEEKLY_THRESHOLD = new BigDecimal(40);
    public static final BigDecimal OVERTIME_FACTOR = new BigDecimal("1.5");
    private static final BigDecimal HUNDRED = new BigDecimal(100);
    private static final BigDecimal MONTHS = new BigDecimal(12);

    private final List<TaxBand> bands;
    private final BigDecimal socialPercent;
    private final BigDecimal pensionPercent;

    public PayrollCalculator(List<TaxBand> bands, BigDecimal socialPercent, BigDecimal pensionPercent) {
        this.bands = new ArrayList<TaxBand>(bands);
        Collections.sort(this.bands, new Comparator<TaxBand>() {
            @Override
            public int compare(TaxBand a, TaxBand b) {
                return a.from.compareTo(b.from);
            }
        });
        this.socialPercent = socialPercent;
        this.pensionPercent = pensionPercent;
    }

    public static List<TaxBand> defaultBands() {
        List<TaxBand> bands = new ArrayList<TaxBand>();
        bands.add(new TaxBand("0", "1000", "0"));
        bands.add(new TaxBand("1000", "4000", "15"));
        bands.add(new TaxBand("4000", null, "25"));
        return bands;
    }

    public static PayrollCalculator withDefaults() {
        return new PayrollCalculator(defaultBands(), new BigDecimal("5"), new BigDecimal("3"));
    }

    public BigDecimal monthlySalary(BigDecimal annual) {
        return annual.divide(MONTHS, 2, RoundingMode.HALF_UP);
    }

    public BigDecimal incomeTax(BigDecimal gross) {
        BigDecimal tax = BigDecimal.ZERO;
        for (TaxBand band : bands) {
            if (gross.compareTo(band.from) <= 0) {
                break;
            }
            BigDecimal top = band.upTo == null ? gross : gross.min(band.upTo);
            BigDecimal taxable = top.subtract(band.from);
            tax = tax.add(taxable.multiply(band.ratePercent).divide(HUNDRED, MathContext.DECIMAL64));
        }
        return MoneyUtils.round(tax);
    }

    public BigDecimal percent(BigDecimal amount, BigDecimal pct) {
        return MoneyUtils.round(amount.multiply(pct).divide(HUNDRED, MathContext.DECIMAL64));
    }

    public PayResult salaried(BigDecimal annualSalary, boolean pension, BigDecimal otherDeductions) {
        PayResult r = new PayResult();
        r.gross = monthlySalary(annualSalary);
        return finish(r, pension, otherDeductions);
    }

    /** @param weeklyHours total hours of each approved week in the period */
    public PayResult hourly(BigDecimal rate, List<BigDecimal> weeklyHours, boolean pension, BigDecimal otherDeductions) {
        PayResult r = new PayResult();
        for (BigDecimal week : weeklyHours) {
            if (week.compareTo(WEEKLY_THRESHOLD) > 0) {
                r.regularHours = r.regularHours.add(WEEKLY_THRESHOLD);
                r.overtimeHours = r.overtimeHours.add(week.subtract(WEEKLY_THRESHOLD));
            } else {
                r.regularHours = r.regularHours.add(week);
            }
        }
        BigDecimal regularPay = rate.multiply(r.regularHours);
        BigDecimal overtimePay = rate.multiply(OVERTIME_FACTOR).multiply(r.overtimeHours);
        r.gross = MoneyUtils.round(regularPay.add(overtimePay));
        return finish(r, pension, otherDeductions);
    }

    private PayResult finish(PayResult r, boolean pension, BigDecimal otherDeductions) {
        r.tax = incomeTax(r.gross);
        r.social = percent(r.gross, socialPercent);
        r.pension = pension ? percent(r.gross, pensionPercent) : MoneyUtils.round(BigDecimal.ZERO);
        r.other = MoneyUtils.round(otherDeductions == null ? BigDecimal.ZERO : otherDeductions);
        r.net = MoneyUtils.round(r.gross.subtract(r.tax).subtract(r.social).subtract(r.pension).subtract(r.other));
        return r;
    }
}
