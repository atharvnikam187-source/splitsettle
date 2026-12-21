package com.splitsettle.core;

import java.math.BigDecimal;

/**
 * Money is stored as whole paise in a {@code long}. Rupee strings from the API are
 * converted exactly here, so no floating-point rounding ever touches an amount.
 */
public final class Money {

    /** Largest single amount accepted: Rs 1,00,00,000 (one crore). */
    public static final long MAX_PAISE = 1_000_000_000L;

    private Money() {
    }

    /**
     * Parses a rupee amount such as "1250", "1250.5" or "1250.50" into paise.
     *
     * @throws IllegalArgumentException if the text is not a positive amount with at most 2 decimals
     */
    public static long parseRupees(String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Amount is required");
        }
        BigDecimal rupees;
        try {
            rupees = new BigDecimal(text.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Amount must be a number, for example 1250.50");
        }
        if (rupees.scale() > 2 && rupees.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("Amount can have at most 2 decimal places");
        }
        long paise;
        try {
            paise = rupees.movePointRight(2).setScale(0).longValueExact();
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException("Amount is too large");
        }
        if (paise <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero");
        }
        if (paise > MAX_PAISE) {
            throw new IllegalArgumentException("Amount cannot exceed Rs 1,00,00,000");
        }
        return paise;
    }

    /** Formats paise as a plain rupee string, for example 125050 becomes "1250.50". */
    public static String format(long paise) {
        return BigDecimal.valueOf(paise, 2).toPlainString();
    }
}
