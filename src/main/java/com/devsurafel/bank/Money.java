package com.devsurafel.bank;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

/** Helpers for parsing, validating and formatting money amounts (2 decimal places). */
public final class Money {

    /** Largest amount accepted in a single transaction. */
    public static final BigDecimal MAX_TRANSACTION = new BigDecimal("1000000000.00");

    private Money() {
    }

    /**
     * Parses user input such as {@code "250"}, {@code "99.5"} or {@code "1,200.75"}.
     *
     * @throws IllegalArgumentException if the text is not a valid positive amount
     *                                  with at most two decimal places
     */
    public static BigDecimal parse(String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Please enter an amount.");
        }
        BigDecimal value;
        try {
            value = new BigDecimal(text.trim().replace(",", ""));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("'" + text.trim() + "' is not a valid amount.");
        }
        return validate(value);
    }

    /** Checks that an amount is positive, has at most 2 decimals and is not absurdly large. */
    public static BigDecimal validate(BigDecimal value) {
        if (value == null || value.signum() <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero.");
        }
        if (value.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("Amount can have at most 2 decimal places.");
        }
        if (value.compareTo(MAX_TRANSACTION) > 0) {
            throw new IllegalArgumentException("Amount exceeds the per-transaction limit of "
                    + format(MAX_TRANSACTION) + ".");
        }
        return value.setScale(2, RoundingMode.UNNECESSARY);
    }

    public static String format(BigDecimal value) {
        return String.format(Locale.US, "%,.2f", value);
    }
}
