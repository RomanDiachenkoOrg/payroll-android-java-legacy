package com.acme.payroll.legacy.util;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/** Dates are stored as yyyy-MM-dd strings in the database. */
public final class DateUtils {
    private DateUtils() {
    }

    private static SimpleDateFormat iso() {
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        f.setLenient(false);
        return f;
    }

    public static String toIso(Calendar c) {
        return iso().format(c.getTime());
    }

    public static String toIso(int year, int month0, int day) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(year, month0, day);
        return toIso(c);
    }

    public static String today() {
        return toIso(Calendar.getInstance());
    }

    public static Calendar parse(String iso) {
        Calendar c = Calendar.getInstance();
        try {
            Date d = iso().parse(iso);
            c.setTime(d);
        } catch (ParseException e) {
            throw new IllegalArgumentException("Bad date " + iso, e);
        }
        return c;
    }

    public static boolean isValid(String iso) {
        if (iso == null || iso.length() != 10) return false;
        try {
            iso().parse(iso);
            return true;
        } catch (ParseException e) {
            return false;
        }
    }

    public static String display(String iso) {
        if (iso == null || iso.length() == 0) return "-";
        return new SimpleDateFormat("MMM d, yyyy", Locale.US).format(parse(iso).getTime());
    }

    public static String month(String iso) {
        return new SimpleDateFormat("MMMM yyyy", Locale.US).format(parse(iso).getTime());
    }

    public static String dayLabel(String iso) {
        return new SimpleDateFormat("EEE MMM d", Locale.US).format(parse(iso).getTime());
    }

    public static String timestamp(long millis) {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(new Date(millis));
    }

    public static long millis(String iso) {
        return parse(iso).getTimeInMillis();
    }

    public static String addDays(String iso, int days) {
        Calendar c = parse(iso);
        c.add(Calendar.DAY_OF_MONTH, days);
        return toIso(c);
    }

    /** Monday of the week containing the given date. */
    public static String weekStart(String iso) {
        Calendar c = parse(iso);
        int dow = c.get(Calendar.DAY_OF_WEEK); // Sunday = 1
        int back = (dow + 5) % 7;
        c.add(Calendar.DAY_OF_MONTH, -back);
        return toIso(c);
    }

    public static String firstOfMonth(String iso) {
        return iso.substring(0, 8) + "01";
    }

    public static String lastOfMonth(String iso) {
        Calendar c = parse(firstOfMonth(iso));
        c.set(Calendar.DAY_OF_MONTH, c.getActualMaximum(Calendar.DAY_OF_MONTH));
        return toIso(c);
    }

    /** Last weekday of the month. */
    public static String payDate(String iso) {
        Calendar c = parse(lastOfMonth(iso));
        while (c.get(Calendar.DAY_OF_WEEK) == Calendar.SATURDAY || c.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY) {
            c.add(Calendar.DAY_OF_MONTH, -1);
        }
        return toIso(c);
    }

    public static String addMonths(String iso, int months) {
        Calendar c = parse(firstOfMonth(iso));
        c.add(Calendar.MONTH, months);
        return toIso(c);
    }
}
