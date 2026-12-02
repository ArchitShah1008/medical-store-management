package com.medicalstore.util;

import java.math.BigDecimal;

/**
 * Validation utilities for user input and business entity fields.
 */
public final class ValidationUtils {

    private ValidationUtils() {
    }

    public static void requireNonBlank(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + " is required and cannot be blank.");
        }
    }

    public static BigDecimal parsePositiveOrZeroDecimal(String text, String fieldName) {
        requireNonBlank(text, fieldName);
        try {
            BigDecimal val = new BigDecimal(text.trim());
            if (val.signum() < 0) {
                throw new IllegalArgumentException(fieldName + " cannot be negative.");
            }
            return val;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(fieldName + " must be a valid non-negative number.");
        }
    }

    public static int parsePositiveInt(String text, String fieldName) {
        requireNonBlank(text, fieldName);
        try {
            int val = Integer.parseInt(text.trim());
            if (val <= 0) {
                throw new IllegalArgumentException(fieldName + " must be greater than zero.");
            }
            return val;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(fieldName + " must be a valid positive integer.");
        }
    }

    public static int parseNonNegativeInt(String text, String fieldName) {
        requireNonBlank(text, fieldName);
        try {
            int val = Integer.parseInt(text.trim());
            if (val < 0) {
                throw new IllegalArgumentException(fieldName + " cannot be negative.");
            }
            return val;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(fieldName + " must be a valid non-negative integer.");
        }
    }
}
