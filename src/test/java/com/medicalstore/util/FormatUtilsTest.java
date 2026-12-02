package com.medicalstore.util;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

public class FormatUtilsTest {

    @Test
    public void testFormatCurrency() {
        assertEquals("$0.00", FormatUtils.formatCurrency(null));
        assertEquals("$0.00", FormatUtils.formatCurrency(BigDecimal.ZERO));
        assertEquals("$12.50", FormatUtils.formatCurrency(new BigDecimal("12.50")));
        assertEquals("$1,234.56", FormatUtils.formatCurrency(new BigDecimal("1234.56")));
        assertEquals("$9.99", FormatUtils.formatCurrency(new BigDecimal("9.988"))); // Half-up rounding
    }

    @Test
    public void testFormatDate() {
        assertEquals("N/A", FormatUtils.formatDate(null));
        Date date = Date.valueOf(LocalDate.of(2026, 12, 31));
        assertEquals("2026-12-31", FormatUtils.formatDate(date));
    }

    @Test
    public void testParseDateValid() {
        assertNull(FormatUtils.parseDate(null));
        assertNull(FormatUtils.parseDate("   "));
        Date parsed = FormatUtils.parseDate("2026-10-25");
        assertNotNull(parsed);
        assertEquals("2026-10-25", parsed.toString());
    }

    @Test
    public void testParseDateInvalidThrowsException() {
        assertThrows(IllegalArgumentException.class, () -> FormatUtils.parseDate("not-a-date"));
        assertThrows(IllegalArgumentException.class, () -> FormatUtils.parseDate("25-10-2026"));
    }

    @Test
    public void testCalculateSubtotal() {
        BigDecimal price = new BigDecimal("15.75");
        int qty = 4;
        BigDecimal expected = new BigDecimal("63.00");
        assertEquals(expected, FormatUtils.calculateSubtotal(price, qty));

        assertEquals(new BigDecimal("0.00"), FormatUtils.calculateSubtotal(null, 5));
        assertEquals(new BigDecimal("0.00"), FormatUtils.calculateSubtotal(price, 0));
        assertEquals(new BigDecimal("0.00"), FormatUtils.calculateSubtotal(price, -2));
    }
}
