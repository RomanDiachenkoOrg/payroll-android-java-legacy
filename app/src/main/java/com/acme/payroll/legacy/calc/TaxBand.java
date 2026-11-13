package com.acme.payroll.legacy.calc;

import java.math.BigDecimal;

/** Progressive monthly income tax band. upTo == null means "and above". */
public class TaxBand {
    public final BigDecimal from;
    public final BigDecimal upTo;
    public final BigDecimal ratePercent;

    public TaxBand(BigDecimal from, BigDecimal upTo, BigDecimal ratePercent) {
        this.from = from;
        this.upTo = upTo;
        this.ratePercent = ratePercent;
    }

    public TaxBand(String from, String upTo, String ratePercent) {
        this(new BigDecimal(from), upTo == null || upTo.length() == 0 ? null : new BigDecimal(upTo), new BigDecimal(ratePercent));
    }
}
