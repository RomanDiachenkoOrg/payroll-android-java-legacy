package com.acme.payroll.legacy.calc;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.Locale;

public final class MoneyUtils {
    private static final BigDecimal HUNDRED = new BigDecimal(100);

    private MoneyUtils() {
    }

    public static BigDecimal round(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal fromCents(long cents) {
        return new BigDecimal(cents).divide(HUNDRED, 2, RoundingMode.UNNECESSARY);
    }

    public static long toCents(BigDecimal amount) {
        return round(amount).multiply(HUNDRED).longValueExact();
    }

    /** Parses user input like "1,234.50" or "$99". Returns null if not a number. */
    public static BigDecimal parse(String text) {
        if (text == null) return null;
        String cleaned = text.trim().replace(",", "").replace("$", "");
        if (cleaned.length() == 0) return null;
        try {
            return new BigDecimal(cleaned);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static String format(long cents) {
        return NumberFormat.getCurrencyInstance(Locale.US).format(fromCents(cents));
    }

    public static String plain(long cents) {
        return fromCents(cents).toPlainString();
    }
}
