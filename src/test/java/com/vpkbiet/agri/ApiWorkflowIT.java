package com.vpkbiet.agri;

import com.vpkbiet.agri.dao.TransportDao;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.TestMethodOrder;

import java.net.http.HttpResponse;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Full six-entity CRUD workflow over real HTTP against an isolated MySQL 8 database. */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ApiWorkflowIT {

    private static final String TODAY = "2026-07-15";

    private HttpTestHarness http;
    private int farmerId;
    private int cropId;
    private int buyerId;
    private int productionId;
    private int orderId;
    private int transportId;

    @BeforeAll
    void setup() throws Exception {
        Assumptions.assumeTrue(IntegrationSupport.configured(),
                "IT_DB_* environment variables not set; integration tests skipped.");
        IntegrationSupport.prepare();
        http = new HttpTestHarness(IntegrationSupport.config(), 18080);
    }

    @AfterAll
    void tearDown() throws Exception {
        if (http != null) {
            http.close();
        }
    }

    @Test
    @Order(1)
    void createFarmerCropAndBuyer() throws Exception {
        HttpResponse<String> r = http.post("/api/farmers", Map.of(
                "name", "Integration Farmer", "phone", "+91 98220-14501",
                "address", "Baramati Main Road", "village", "Nira"));
        assertEquals(200, r.statusCode(), r.body());
        assertTrue(r.body().contains("\"success\":true"));
        farmerId = HttpTestHarness.idOf(r);

        r = http.post("/api/crops", Map.of(
                "cropName", "Integration Onion", "category", "Vegetable", "season", "Rabi"));
        assertEquals(200, r.statusCode(), r.body());
        cropId = HttpTestHarness.idOf(r);

        r = http.post("/api/buyers", Map.of(
                "buyerName", "Integration Buyer", "phone", "9890012001",
                "address", "Pune Market Yard"));
        assertEquals(200, r.statusCode(), r.body());
        buyerId = HttpTestHarness.idOf(r);
    }

    @Test
    @Order(2)
    void readListSearchAndUpdateFirstThreeEntities() throws Exception {
        assertTrue(http.get("/api/farmers/" + farmerId).body().contains("Integration Farmer"));
        assertTrue(http.get("/api/farmers?search=Integration%20Farmer").body()
                .contains("\"farmerId\":" + farmerId));
        assertTrue(http.get("/api/crops/" + cropId).body().contains("Integration Onion"));
        assertTrue(http.get("/api/buyers?search=Integration").body()
                .contains("\"buyerId\":" + buyerId));

        assertEquals(200, http.put("/api/farmers/" + farmerId, Map.of(
                "name", "Integration Farmer Updated", "phone", "9822014599",
                "address", "Baramati", "village", "Nira")).statusCode());
        assertEquals(200, http.put("/api/crops/" + cropId, Map.of(
                "cropName", "Integration Onion Updated", "category", "Vegetable",
                "season", "Kharif")).statusCode());
        assertEquals(200, http.put("/api/buyers/" + buyerId, Map.of(
                "buyerName", "Integration Buyer Updated", "phone", "9890012099",
                "address", "Pune")).statusCode());

        assertTrue(http.get("/api/farmers/" + farmerId).body().contains("Integration Farmer Updated"));
        assertTrue(http.get("/api/crops/" + cropId).body().contains("Integration Onion Updated"));
        assertTrue(http.get("/api/buyers/" + buyerId).body().contains("Integration Buyer Updated"));
    }

    @Test
    @Order(3)
    void createReadAndUpdateProductionAndOrder() throws Exception {
        HttpResponse<String> r = http.post("/api/production", Map.of(
                "farmerId", String.valueOf(farmerId), "cropId", String.valueOf(cropId),
                "quantity", "1250.500", "productionDate", TODAY));
        assertEquals(200, r.statusCode(), r.body());
        productionId = HttpTestHarness.idOf(r);
        assertTrue(http.get("/api/production?search=Integration").body()
                .contains("\"productionId\":" + productionId));

        assertEquals(200, http.put("/api/production/" + productionId, Map.of(
                "farmerId", String.valueOf(farmerId), "cropId", String.valueOf(cropId),
                "quantity", "1200.00", "productionDate", TODAY)).statusCode());

        r = http.post("/api/orders", Map.of(
                "buyerId", String.valueOf(buyerId), "farmerId", String.valueOf(farmerId),
                "cropId", String.valueOf(cropId), "quantity", "500",
                "orderDate", TODAY, "status", "Confirmed"));
        assertEquals(200, r.statusCode(), r.body());
        orderId = HttpTestHarness.idOf(r);
        assertTrue(http.get("/api/orders/" + orderId).body().contains("Confirmed"));
        assertTrue(http.get("/api/orders?status=Confirmed").body()
                .contains("\"orderId\":" + orderId));

        assertEquals(200, http.put("/api/orders/" + orderId, Map.of(
                "buyerId", String.valueOf(buyerId), "farmerId", String.valueOf(farmerId),
                "cropId", String.valueOf(cropId), "quantity", "450.25",
                "orderDate", TODAY, "status", "Shipped")).statusCode());
        assertTrue(http.get("/api/orders/" + orderId).body().contains("Shipped"));
    }

    @Test
    @Order(4)
    void transportDuplicateIsPreventedAndEditingWorksWithFixedSql() throws Exception {
        HttpResponse<String> r = http.post("/api/transport", Map.of(
                "orderId", String.valueOf(orderId), "vehicleNo", "MH12IT0001",
                "driverName", "Test Driver", "source", "Baramati",
                "destination", "Pune", "transportDate", TODAY,
                "deliveryStatus", "In Transit"));
        assertEquals(200, r.statusCode(), r.body());
        transportId = HttpTestHarness.idOf(r);
        assertTrue(http.get("/api/transport/" + transportId).body().contains("MH12IT0001"));

        // Second transport for the same order must be rejected (409 Conflict).
        HttpResponse<String> duplicate = http.post("/api/transport", Map.of(
                "orderId", String.valueOf(orderId), "vehicleNo", "MH12IT0002",
                "driverName", "Other Driver", "source", "Baramati",
                "destination", "Pune", "transportDate", TODAY,
                "deliveryStatus", "Pending"));
        assertEquals(409, duplicate.statusCode(), duplicate.body());
        assertTrue(duplicate.body().contains("only one delivery"));

        // Editing the transport while keeping its own order must succeed, and
        // findOrdersWithoutTransport(includeOrderId) must add ONLY this order
        // (the parentheses fix prevents OR from returning all transported orders).
        TransportDao transportDao = new TransportDao();
        int freeCount = transportDao.findOrdersWithoutTransport(null).size();
        var withIncluded = transportDao.findOrdersWithoutTransport(orderId);
        assertEquals(freeCount + 1, withIncluded.size(),
                "Only the edited order should be added to the free-order list");
        assertTrue(withIncluded.stream().anyMatch(o -> o.orderId() == orderId));

        assertEquals(200, http.put("/api/transport/" + transportId, Map.of(
                "orderId", String.valueOf(orderId), "vehicleNo", "MH12IT0003",
                "driverName", "Test Driver Updated", "source", "Baramati",
                "destination", "Pune", "transportDate", TODAY,
                "deliveryStatus", "Delivered")).statusCode());
        assertTrue(http.get("/api/transport/" + transportId).body().contains("MH12IT0003"));
    }

    @Test
    @Order(5)
    void apiRejectsInvalidInputAndForeignKeyViolations() throws Exception {
        assertEquals(400, http.post("/api/farmers", Map.of(
                "name", "Bad Phone", "phone", "12345-----",
                "address", "A", "village", "V")).statusCode());
        assertEquals(400, http.post("/api/production", Map.of(
                "farmerId", String.valueOf(farmerId), "cropId", String.valueOf(cropId),
                "quantity", "1.234", "productionDate", TODAY)).statusCode());
        assertEquals(400, http.post("/api/production", Map.of(
                "farmerId", String.valueOf(farmerId), "cropId", String.valueOf(cropId),
                "quantity", "-5", "productionDate", TODAY)).statusCode());
        assertEquals(400, http.post("/api/orders", Map.of(
                "buyerId", String.valueOf(buyerId), "farmerId", String.valueOf(farmerId),
                "cropId", String.valueOf(cropId), "quantity", "10",
                "orderDate", "2099-01-01", "status", "Pending")).statusCode());
        assertEquals(400, http.post("/api/orders", Map.of(
                "buyerId", String.valueOf(buyerId), "farmerId", String.valueOf(farmerId),
                "cropId", String.valueOf(cropId), "quantity", "10",
                "orderDate", TODAY, "status", "Bogus")).statusCode());
        // FK violation -> translated to 400, not a raw MySQL stack trace.
        HttpResponse<String> fk = http.post("/api/production", Map.of(
                "farmerId", "999999", "cropId", String.valueOf(cropId),
                "quantity", "10", "productionDate", TODAY));
        assertEquals(400, fk.statusCode(), fk.body());
        assertTrue(fk.body().contains("related record"));
        assertFalse(fk.body().contains("SQLException"));
    }

    @Test
    @Order(6)
    void deleteAllSixCreatedRecordsInDependencyOrder() throws Exception {
        assertEquals(200, http.delete("/api/transport/" + transportId).statusCode());
        assertEquals(200, http.delete("/api/orders/" + orderId).statusCode());
        assertEquals(200, http.delete("/api/production/" + productionId).statusCode());
        assertEquals(200, http.delete("/api/buyers/" + buyerId).statusCode());
        assertEquals(200, http.delete("/api/crops/" + cropId).statusCode());
        assertEquals(200, http.delete("/api/farmers/" + farmerId).statusCode());

        assertEquals(404, http.get("/api/farmers/" + farmerId).statusCode());
        assertEquals(404, http.delete("/api/farmers/" + farmerId).statusCode());
    }
}
