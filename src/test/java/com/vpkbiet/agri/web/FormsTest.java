package com.vpkbiet.agri.web;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class FormsTest {

    private static Map<String, String> form(String key, String value) {
        return Map.of(key, value);
    }

    @Test
    void textTrimsAndEnforcesRequiredAndMaxLength() {
        assertEquals("Ramesh", Forms.text(form("name", "  Ramesh  "), "name", "Name"));
        assertEquals("abc", Forms.text(form("name", "abc"), "name", "Name", 3));
        assertThrows(ApiException.class, () -> Forms.text(Map.of(), "name", "Name"));
        assertThrows(ApiException.class, () -> Forms.text(form("name", "  "), "name", "Name"));
        assertThrows(ApiException.class, () -> Forms.text(form("name", "abcd"), "name", "Name", 3));
    }

    @Test
    void integerRequiresPositiveWholeNumber() {
        assertEquals(7, Forms.integer(form("id", "7"), "id", "Farmer"));
        assertThrows(ApiException.class, () -> Forms.integer(form("id", "0"), "id", "Farmer"));
        assertThrows(ApiException.class, () -> Forms.integer(form("id", "-3"), "id", "Farmer"));
        assertThrows(ApiException.class, () -> Forms.integer(form("id", "3.5"), "id", "Farmer"));
    }

    @Test
    void quantityAcceptsDecimal10_2AndRejectsInvalidValues() {
        assertEquals(new BigDecimal("12.50"), Forms.quantity(form("q", "12.5"), "q", "Quantity"));
        assertEquals(new BigDecimal("10.00"), Forms.quantity(form("q", "10.000"), "q", "Quantity"));
        assertEquals(new BigDecimal("99999999.99"),
                Forms.quantity(form("q", "99999999.99"), "q", "Quantity"));

        assertThrows(ApiException.class, () -> Forms.quantity(form("q", "0"), "q", "Quantity"));
        assertThrows(ApiException.class, () -> Forms.quantity(form("q", "-1.5"), "q", "Quantity"));
        assertThrows(ApiException.class, () -> Forms.quantity(form("q", "1.234"), "q", "Quantity"));
        assertThrows(ApiException.class, () -> Forms.quantity(form("q", "100000000.00"), "q", "Quantity"));
        assertThrows(ApiException.class, () -> Forms.quantity(form("q", "abc"), "q", "Quantity"));
    }

    @Test
    void dateRequiresIsoFormat() {
        assertEquals("2026-07-15", Forms.date(form("d", "2026-07-15"), "d", "Date").toString());
        assertThrows(ApiException.class, () -> Forms.date(form("d", "15/07/2026"), "d", "Date"));
        assertThrows(ApiException.class, () -> Forms.date(form("d", "2026-02-30"), "d", "Date"));
        assertThrows(ApiException.class, () -> Forms.date(form("d", "2026-7-5"), "d", "Date"));
    }

    @Test
    void choiceMatchesAllowedStatusCaseInsensitively() {
        assertEquals("Delivered", Forms.choice(form("s", "delivered"), "s", "Status",
                "Pending", "Confirmed", "Delivered"));
        ApiException ex = assertThrows(ApiException.class,
                () -> Forms.choice(form("s", "Unknown"), "s", "Status", "Pending", "Delivered"));
        assertEquals(400, ex.status());
    }

    @Test
    void phoneCountsActualDigitsNotSeparators() {
        assertEquals("9822014501", Forms.phone(form("p", "9822014501"), "p", "Phone"));
        assertEquals("+91 98220-14501", Forms.phone(form("p", "+91 98220-14501"), "p", "Phone"));
        assertEquals("123456789012345", Forms.phone(form("p", "123456789012345"), "p", "Phone"));

        // Punctuation must not mask too few digits (former DB CHECK inconsistency).
        assertThrows(ApiException.class, () -> Forms.phone(form("p", "12345-----"), "p", "Phone"));
        assertThrows(ApiException.class, () -> Forms.phone(form("p", "123456789"), "p", "Phone"));
        assertThrows(ApiException.class, () -> Forms.phone(form("p", "1234567890123456"), "p", "Phone"));
        assertThrows(ApiException.class, () -> Forms.phone(form("p", "98220abc501"), "p", "Phone"));
        assertThrows(ApiException.class,
                () -> Forms.phone(form("p", "+91 98220 14501 extra long"), "p", "Phone"));
    }

    @Test
    void validationFailuresReturnBadRequestStatus() {
        assertEquals(400, assertThrows(ApiException.class,
                () -> Forms.quantity(form("q", "0"), "q", "Quantity")).status());
        assertEquals(400, assertThrows(ApiException.class,
                () -> Forms.phone(form("p", "123"), "p", "Phone")).status());
    }
}
