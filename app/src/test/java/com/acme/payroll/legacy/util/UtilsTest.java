package com.acme.payroll.legacy.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.acme.payroll.legacy.calc.MoneyUtils;

import org.junit.Test;

import java.math.BigDecimal;

public class UtilsTest {

    @Test
    public void emailValidation() {
        assertTrue(Validation.isEmail("admin@acme.test"));
        assertTrue(Validation.isEmail(" jane.doe+hr@example.com "));
        assertFalse(Validation.isEmail("admin@"));
        assertFalse(Validation.isEmail("no-at-sign.com"));
        assertFalse(Validation.isEmail(null));
    }

    @Test
    public void futureDates() {
        assertTrue(Validation.isFuture("2026-03-17", "2026-03-16"));
        assertFalse(Validation.isFuture("2026-03-16", "2026-03-16"));
        assertFalse(Validation.isFuture("2025-12-31", "2026-03-16"));
    }

    @Test
    public void hoursRange() {
        assertTrue(Validation.isValidHours(0));
        assertTrue(Validation.isValidHours(24));
        assertFalse(Validation.isValidHours(24.5));
        assertFalse(Validation.isValidHours(-1));
    }

    @Test
    public void weekStartIsMonday() {
        assertEquals("2026-03-16", DateUtils.weekStart("2026-03-16"));
        assertEquals("2026-03-16", DateUtils.weekStart("2026-03-22"));
        assertEquals("2026-03-23", DateUtils.weekStart("2026-03-23"));
    }

    @Test
    public void payDateIsLastWeekday() {
        assertEquals("2026-01-30", DateUtils.payDate("2026-01-01"));
        assertEquals("2026-02-27", DateUtils.payDate("2026-02-10"));
        assertEquals("2026-03-31", DateUtils.payDate("2026-03-01"));
    }

    @Test
    public void moneyParsing() {
        assertEquals(new BigDecimal("1234.50"), MoneyUtils.parse("$1,234.50"));
        assertNull(MoneyUtils.parse("abc"));
        assertNull(MoneyUtils.parse(" "));
        assertEquals(123450L, MoneyUtils.toCents(new BigDecimal("1234.5")));
        assertEquals("1234.50", MoneyUtils.plain(123450L));
    }

    @Test
    public void csvEscaping() {
        String csv = new CsvWriter().row("Name", "Note").row("Doe, Jane", "said \"hi\"").toString();
        assertEquals("Name,Note\r\n\"Doe, Jane\",\"said \"\"hi\"\"\"\r\n", csv);
    }

    @Test
    public void passwordHashIsSaltedAndStable() {
        String a = PasswordUtils.hash("Passw0rd!", "s1");
        assertEquals(a, PasswordUtils.hash("Passw0rd!", "s1"));
        assertFalse(a.equals(PasswordUtils.hash("Passw0rd!", "s2")));
        assertTrue(PasswordUtils.matches("Passw0rd!", "s1", a));
    }
}
