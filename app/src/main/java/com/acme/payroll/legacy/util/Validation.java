package com.acme.payroll.legacy.util;

import java.util.regex.Pattern;

public final class Validation {
    private static final Pattern EMAIL = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private Validation() {
    }

    public static boolean isEmpty(String s) {
        return s == null || s.trim().length() == 0;
    }

    public static boolean isEmail(String s) {
        return s != null && EMAIL.matcher(s.trim()).matches();
    }

    /** True when isoDate is after todayIso (both yyyy-MM-dd, so string compare works). */
    public static boolean isFuture(String isoDate, String todayIso) {
        return isoDate.compareTo(todayIso) > 0;
    }

    public static boolean isValidHours(double h) {
        return h >= 0 && h <= 24;
    }
}
