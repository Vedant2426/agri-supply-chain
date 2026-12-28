package com.vpkbiet.agri;

import com.vpkbiet.agri.db.SchemaInitializer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.TestMethodOrder;

import java.net.http.HttpResponse;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.*;

/** Reports, dashboard, static frontend and API error handling over real HTTP. */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ApiReportsAndErrorsIT {

    private static final String[] REPORT_KEYS = {
            "production-by-crop", "production-by-farmer", "production-by-season",
            "order-status", "delivery-status", "top-buyers",
            "orders-without-transport", "farmer-fulfilment", "crop-demand", "order-detail"
    };

    private HttpTestHarness http;

    @BeforeAll
    void setup() throws Exception {
        Assumptions.assumeTrue(IntegrationSupport.configured(),
                "IT_DB_* environment variables not set; integration tests skipped.");
        IntegrationSupport.prepare();
        http = new HttpTestHarness(IntegrationSupport.config(), 18090);
    }

    @AfterAll
    void tearDown() {
        if (http != null) {
            http.close();
        }
    }

    @Test
    @Order(1)
    void healthDashboardAndOptionsRespond() throws Exception {
        assertEquals(200, http.get("/api/health").statusCode());
        assertTrue(http.get("/api/dashboard").body().contains("\"farmers\":"));
        assertTrue(http.get("/api/options").body().contains("\"ordersWithoutTransport\":"));
    }

    @Test
    @Order(2)
    void allTenWhitelistedReportsGenerateRows() throws Exception {
        String catalogue = http.get("/api/reports").body();
        for (String key : REPORT_KEYS) {
            assertTrue(catalogue.contains("\"key\":\"" + key + "\""), "Missing report: " + key);
            HttpResponse<String> response = http.get("/api/reports/" + key);
            assertEquals(200, response.statusCode(), key + ": " + response.body());
            assertTrue(response.body().startsWith("[{") && response.body().length() > 10,
                    key + " should return non-empty rows: " + response.body());
        }
        assertEquals(404, http.get("/api/reports/not-a-report").statusCode());
    }

    @Test
    @Order(3)
    void staticFrontendPagesAndCsvExportAssetAreServed() throws Exception {
        HttpResponse<String> index = http.get("/");
        assertEquals(200, index.statusCode());
        assertTrue(index.headers().firstValue("Content-Type").orElse("").contains("text/html"));
        assertTrue(index.body().contains("Agri Supply Chain") || index.body().contains("agri"));

        HttpResponse<String> css = http.get("/css/app.css");
        assertEquals(200, css.statusCode());
        assertTrue(css.headers().firstValue("Content-Type").orElse("").contains("text/css"));

        HttpResponse<String> js = http.get("/js/app.js");
        assertEquals(200, js.statusCode());
        assertTrue(js.headers().firstValue("Content-Type").orElse("").contains("javascript"));

        HttpResponse<String> svg = http.get("/favicon.svg");
        assertEquals(200, svg.statusCode());
        assertTrue(svg.headers().firstValue("Content-Type").orElse("").contains("image/svg+xml"));

        HttpResponse<String> reports = http.get("/reports.html");
        assertEquals(200, reports.statusCode());
        assertTrue(reports.body().contains("Export CSV"));
        assertTrue(reports.body().contains("escapeCsv"), "Client-side CSV export logic missing");
        assertTrue(reports.body().contains("\\ufeff"), "UTF-8 BOM for CSV export missing");

        HttpResponse<String> missing = http.get("/does-not-exist.html");
        assertEquals(404, missing.statusCode());
        assertTrue(missing.headers().firstValue("Content-Type").orElse("").contains("text/html"));

        HttpResponse<String> traversal = http.get("/..%2F..%2Fdb.properties");
        assertTrue(traversal.statusCode() == 400 || traversal.statusCode() == 404);
        assertFalse(traversal.body().contains("db.password"));
    }

    @Test
    @Order(4)
    void apiErrorStatusCodesAndMessagesAreAppropriate() throws Exception {
        assertEquals(404, http.get("/api/unknown").statusCode());
        assertEquals(400, http.get("/api/farmers/abc").statusCode());
        assertEquals(400, http.get("/api/orders/0").statusCode());
        assertEquals(404, http.get("/api/transport/999999").statusCode());
        assertEquals(405, http.post("/api/health", java.util.Map.of()).statusCode());
        assertEquals(405, http.delete("/api/reports").statusCode());
        assertEquals(405, http.post("/api/farmers/1", java.util.Map.of()).statusCode());
    }

    @Test
    @Order(5)
    void unhandledDatabaseErrorReturnsGenericMessage() throws Exception {
        var config = IntegrationSupport.config();
        // Deliberately break one table on this isolated test database to prove
        // that raw SQL errors are never returned to the client.
        try (Connection c = DriverManager.getConnection(
                config.jdbcUrl(), config.dbUser(), config.dbPassword());
             Statement st = c.createStatement()) {
            st.execute("DROP TABLE transport");
        } catch (SQLException e) {
            fail("Could not drop test table: " + e.getMessage());
        }
        HttpResponse<String> response = http.get("/api/transport");
        assertEquals(500, response.statusCode());
        assertTrue(response.body().contains("\"success\":false"));
        assertTrue(response.body().contains("Check the server logs for details"));
        assertFalse(response.body().contains("transport"));
        assertFalse(response.body().contains("Table"));
        assertFalse(response.body().contains("1146"));
        // Restore the isolated test database.
        new SchemaInitializer(config).reset();
    }
}
