package com.vpkbiet.agri.web;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Map;

/**
 * Validation helpers for submitted form data.
 *
 * <p>Every rule that rejects input throws {@link ApiException} with status
 * 400, so the browser receives a readable message instead of a stack trace.
 * Quantity rules match the database column {@code DECIMAL(10,2)}: positive,
 * at most two decimal places, maximum {@value #MAX_QUANTITY}.
 */
public final class Forms {

    public static final int MAX_QUANTITY_SCALE = 2;
    public static final BigDecimal MAX_QUANTITY = new BigDecimal("99999999.99");
    private static final int MIN_PHONE_DIGITS = 10;
    private static final int MAX_PHONE_DIGITS = 15;

    private Forms() {
    }

    /** Required text field, trimmed. */
    public static String text(Map<String, String> form, String key, String label) {
        String v = form.get(key);
        if (v == null || v.isBlank()) {
            throw ApiException.badRequest(label + " is required.");
        }
        v = v.trim();
        if (v.length() > 255) {
            throw ApiException.badRequest(label + " must be 255 characters or fewer.");
        }
        return v;
    }

    /** Required text field with an explicit maximum length. */
    public static String text(Map<String, String> form, String key, String label, int max) {
        String v = text(form, key, label);
        if (v.length() > max) {
            throw ApiException.badRequest(label + " must be " + max + " characters or fewer.");
        }
        return v;
    }

    /** Required whole number (used for foreign keys). */
    public static int integer(Map<String, String> form, String key, String label) {
        String v = text(form, key, label);
        try {
            int n = Integer.parseInt(v);
            if (n <= 0) {
                throw ApiException.badRequest(label + " must be a positive number.");
            }
            return n;
        } catch (NumberFormatException e) {
            throw ApiException.badRequest(label + " must be a whole number.");
        }
    }

    /**
     * Required positive quantity compatible with {@code DECIMAL(10,2)}:
     * at most two significant decimal places (trailing zeros are normalised),
     * not exceeding {@value #MAX_QUANTITY}.
     */
    public static BigDecimal quantity(Map<String, String> form, String key, String label) {
        String v = text(form, key, label);
        BigDecimal q;
        try {
            q = new BigDecimal(v);
        } catch (NumberFormatException e) {
            throw ApiException.badRequest(label + " must be a number.");
        }
        if (q.signum() <= 0) {
            throw ApiException.badRequest(label + " must be greater than zero.");
        }
        if (q.stripTrailingZeros().scale() > MAX_QUANTITY_SCALE) {
            throw ApiException.badRequest(label + " may have at most two decimal places.");
        }
        if (q.compareTo(MAX_QUANTITY) > 0) {
            throw ApiException.badRequest(label + " is too large.");
        }
        return q.setScale(MAX_QUANTITY_SCALE, RoundingMode.UNNECESSARY);
    }

    /** Required ISO date, {@code yyyy-MM-dd}. */
    public static LocalDate date(Map<String, String> form, String key, String label) {
        String v = text(form, key, label, 10);
        try {
            return LocalDate.parse(v);
        } catch (DateTimeParseException e) {
            throw ApiException.badRequest(label + " must be a valid date (yyyy-MM-dd).");
        }
    }

    /** Required value restricted to a fixed list of choices. */
    public static String choice(Map<String, String> form, String key, String label, String... allowed) {
        String v = text(form, key, label, 20);
        for (String a : allowed) {
            if (a.equalsIgnoreCase(v)) {
                return a;
            }
        }
        throw ApiException.badRequest(label + " must be one of: " + String.join(", ", allowed) + ".");
    }

    /**
     * Phone number with 10 to 15 actual digits; spaces and hyphens are allowed
     * as separators and an optional leading '+' is accepted. The same rule is
     * enforced by the database CHECK constraints on farmer and buyer.
     */
    public static String phone(Map<String, String> form, String key, String label) {
        String v = text(form, key, label, 20);
        if (!v.matches("\\+?[0-9][0-9 \\-]*")) {
            throw ApiException.badRequest(
                    label + " may contain only digits, spaces, hyphens and an optional leading '+'.");
        }
        String digits = v.replaceAll("[ \\-]", "").replaceFirst("^\\+", "");
        if (digits.length() < MIN_PHONE_DIGITS || digits.length() > MAX_PHONE_DIGITS) {
            throw ApiException.badRequest(
                    label + " must contain " + MIN_PHONE_DIGITS + " to " + MAX_PHONE_DIGITS + " digits.");
        }
        return v;
    }
}
