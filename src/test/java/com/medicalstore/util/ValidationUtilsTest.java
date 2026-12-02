package com.medicalstore.util;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

public class ValidationUtilsTest {

    @Test
    public void testRequireNonBlankValid() {
        assertDoesNotThrow(() -> ValidationUtils.requireNonBlank("Aspirin", "Medicine Name"));
    }

    @Test
    public void testRequireNonBlankNullOrEmpty() {
        assertThrows(IllegalArgumentException.class, () -> ValidationUtils.requireNonBlank(null, "Field"));
        assertThrows(IllegalArgumentException.class, () -> ValidationUtils.requireNonBlank("", "Field"));
        assertThrows(IllegalArgumentException.class, () -> ValidationUtils.requireNonBlank("   ", "Field"));
    }

    @Test
    public void testParsePositiveOrZeroDecimal() {
        BigDecimal val = ValidationUtils.parsePositiveOrZeroDecimal("15.99", "Price");
        assertEquals(new BigDecimal("15.99"), val);

        BigDecimal zero = ValidationUtils.parsePositiveOrZeroDecimal("0.00", "Price");
        assertEquals(BigDecimal.ZERO.setScale(2), zero);

        assertThrows(IllegalArgumentException.class, () -> ValidationUtils.parsePositiveOrZeroDecimal("-5.00", "Price"));
        assertThrows(IllegalArgumentException.class, () -> ValidationUtils.parsePositiveOrZeroDecimal("abc", "Price"));
    }

    @Test
    public void testParsePositiveInt() {
        assertEquals(5, ValidationUtils.parsePositiveInt("5", "Quantity"));
        assertThrows(IllegalArgumentException.class, () -> ValidationUtils.parsePositiveInt("0", "Quantity"));
        assertThrows(IllegalArgumentException.class, () -> ValidationUtils.parsePositiveInt("-3", "Quantity"));
        assertThrows(IllegalArgumentException.class, () -> ValidationUtils.parsePositiveInt("xyz", "Quantity"));
    }

    @Test
    public void testParseNonNegativeInt() {
        assertEquals(0, ValidationUtils.parseNonNegativeInt("0", "Stock"));
        assertEquals(10, ValidationUtils.parseNonNegativeInt("10", "Stock"));
        assertThrows(IllegalArgumentException.class, () -> ValidationUtils.parseNonNegativeInt("-1", "Stock"));
    }
}
