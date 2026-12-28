package com.vpkbiet.agri.web;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Routing and validation checks that do not require a live database. */
class ApiRouterTest {

    private final ApiRouter router = new ApiRouter();

    @Test
    void rejectsUnknownEndpointsAndMethods() {
        assertEquals(404, assertThrows(ApiException.class,
                () -> router.handle("GET", "/api/nonexistent", Map.of(), Map.of())).status());
        assertEquals(405, assertThrows(ApiException.class,
                () -> router.handle("POST", "/api/health", Map.of(), Map.of())).status());
        assertEquals(405, assertThrows(ApiException.class,
                () -> router.handle("DELETE", "/api/reports", Map.of(), Map.of())).status());
        assertEquals(405, assertThrows(ApiException.class,
                () -> router.handle("POST", "/api/farmers/3", Map.of(), Map.of())).status());
    }

    @Test
    void validatesIdsBeforeReachingTheDatabase() {
        assertEquals(400, assertThrows(ApiException.class,
                () -> router.handle("GET", "/api/farmers/abc", Map.of(), Map.of())).status());
        assertEquals(400, assertThrows(ApiException.class,
                () -> router.handle("GET", "/api/orders/0", Map.of(), Map.of())).status());
        assertEquals(404, assertThrows(ApiException.class,
                () -> router.handle("GET", "/api/farmers/1/extra", Map.of(), Map.of())).status());
    }

    @Test
    void rejectsInvalidFormsWithBadRequest() {
        assertEquals(400, assertThrows(ApiException.class,
                () -> router.handle("POST", "/api/farmers", Map.of(), Map.of(
                        "name", "Test", "phone", "123", "address", "A", "village", "V"))).status());
        assertEquals(400, assertThrows(ApiException.class,
                () -> router.handle("POST", "/api/production", Map.of(), Map.of(
                        "farmerId", "1", "cropId", "1", "quantity", "1.234",
                        "productionDate", "2026-07-15"))).status());
        assertEquals(400, assertThrows(ApiException.class,
                () -> router.handle("POST", "/api/orders", Map.of(), Map.of(
                        "buyerId", "1", "farmerId", "1", "cropId", "1", "quantity", "10",
                        "orderDate", "2099-01-01", "status", "Pending"))).status());
        assertEquals(400, assertThrows(ApiException.class,
                () -> router.handle("POST", "/api/orders", Map.of(), Map.of(
                        "buyerId", "1", "farmerId", "1", "cropId", "1", "quantity", "10",
                        "orderDate", "2026-07-15", "status", "Bogus"))).status());
    }

    @Test
    void healthEndpointRequiresNoDatabase() {
        @SuppressWarnings("unchecked")
        Map<String, Object> result = (Map<String, Object>) router.handle(
                "GET", "/api/health", Map.of(), Map.of());
        assertEquals("ok", result.get("status"));
        assertEquals("agri-supply-chain", result.get("service"));
    }
}
