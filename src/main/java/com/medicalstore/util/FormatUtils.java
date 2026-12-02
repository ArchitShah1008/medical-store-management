package com.medicalstore.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Date;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.time.LocalDate;

/**
 * Utility class for consistent formatting of currency, dates, and stock status.
 */
public final class FormatUtils {

    private static final DecimalFormat CURRENCY_FORMAT = new DecimalFormat("$#,##0.00");
    private static final SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("yyyy-MM-dd");

    private FormatUtils() {
    }

    /**
     * Formats a BigDecimal as standard currency ($#,##0.00).
     */
    public static String formatCurrency(BigDecimal amount) {
        if (amount == null) {
            return "$0.00";
        }
        return CURRENCY_FORMAT.format(amount.setScale(2, RoundingMode.HALF_UP));
    }

    /**
     * Formats a java.sql.Date to yyyy-MM-dd string.
     */
    public static String formatDate(Date date) {
        if (date == null) {
            return "N/A";
        }
        return DATE_FORMAT.format(date);
    }

    /**
     * Parses a string in yyyy-MM-dd format to java.sql.Date.
     * Returns null if string is empty or invalid.
     */
    public static Date parseDate(String dateStr) {
        if (dateStr == null || dateStr.isBlank()) {
            return null;
        }
        try {
            LocalDate localDate = LocalDate.parse(dateStr.trim());
            return Date.valueOf(localDate);
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid date format. Expected YYYY-MM-DD (e.g. 2026-12-31).");
        }
    }

    /**
     * Calculates subtotal = price * quantity with 2 decimal places.
     */
    public static BigDecimal calculateSubtotal(BigDecimal unitPrice, int quantity) {
        if (unitPrice == null || quantity <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return unitPrice.multiply(BigDecimal.valueOf(quantity)).setScale(2, RoundingMode.HALF_UP);
    }
}
