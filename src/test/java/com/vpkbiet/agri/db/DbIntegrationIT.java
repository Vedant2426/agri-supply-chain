package com.vpkbiet.agri.db;

import com.vpkbiet.agri.IntegrationSupport;
import com.vpkbiet.agri.config.AppConfig;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.*;

/** Live MySQL 8 integration tests for connection handling and schema constraints. */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class DbIntegrationIT {

    private static AppConfig config;

    @BeforeAll
    static void setup() {
        Assumptions.assumeTrue(IntegrationSupport.configured(),
                "IT_DB_* environment variables not set; integration tests skipped.");
        config = IntegrationSupport.config();
        IntegrationSupport.prepare();
    }

    @Test
    @Order(1)
    void freshDatabaseIsInitializedWithSixSeededTables() throws SQLException {
        Connection conn = null;
        try {
            conn = Db.get();
            try (Statement st = conn.createStatement()) {
                String[] tables = {"farmer", "crop", "buyer", "production", "`orders`", "transport"};
                for (String t : tables) {
                    try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM " + t)) {
                        assertTrue(rs.next());
                        assertTrue(rs.getInt(1) > 0, "Expected seeded rows in " + t);
                    }
                }
            }
        } finally {
            Db.release(conn);
        }
    }

    @Test
    @Order(2)
    void poolBorrowsReleasesAndReplacesClosedConnections() throws SQLException {
        for (int i = 0; i < 12; i++) {
            Connection c = Db.get();
            assertTrue(c.isValid(2));
            c.close();                       // simulate a stale/closed connection
            Db.release(c);                   // must not throw or poison the pool
        }
        Connection fresh = Db.get();
        try (Statement st = fresh.createStatement(); ResultSet rs = st.executeQuery("SELECT 1")) {
            assertTrue(rs.next());
            assertEquals(1, rs.getInt(1));
        } finally {
            Db.release(fresh);
        }
        assertTrue(Db.openConnectionCount() <= 16,
                "Open connections must stay bounded: " + Db.openConnectionCount());
    }

    @Test
    @Order(3)
    void poolHandlesConcurrentBorrowersWithoutLeaking() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(16);
        try {
            List<Callable<Boolean>> tasks = new ArrayList<>();
            for (int i = 0; i < 32; i++) {
                tasks.add(() -> {
                    Connection c = Db.get();
                    try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery("SELECT 1")) {
                        return rs.next() && rs.getInt(1) == 1;
                    } finally {
                        Db.release(c);
                    }
                });
            }
            List<Future<Boolean>> futures = pool.invokeAll(tasks);
            for (Future<Boolean> f : futures) {
                assertTrue(f.get());
            }
            // All 8 pool slots must still be available (no leaks under concurrency).
            List<Connection> borrowed = new ArrayList<>();
            try {
                for (int i = 0; i < 8; i++) {
                    borrowed.add(Db.get());
                }
            } finally {
                for (Connection c : borrowed) {
                    Db.release(c);
                }
            }
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    @Order(4)
    void closePoolAndReinitialise() throws SQLException {
        Db.closePool();
        assertThrows(SQLException.class, Db::get);
        IntegrationSupport.prepare();
        Connection c = Db.get();
        try {
            assertTrue(c.isValid(2));
        } finally {
            Db.release(c);
        }
    }

    @Test
    @Order(5)
    void foreignKeysUniqueAndCheckConstraintsAreEnforced() throws SQLException {
        try (Connection c = DriverManager.getConnection(
                config.jdbcUrl(), config.dbUser(), config.dbPassword())) {
            assertErrorCode(c, 1452,
                    "INSERT INTO `orders` (Buyer_ID, Farmer_ID, Crop_ID, Quantity, Order_Date, Status) "
                            + "VALUES (999999, 1, 1, 10.00, '2026-07-01', 'Pending')");
            assertErrorCode(c, 1451, "DELETE FROM farmer WHERE Farmer_ID = 1");
            assertErrorCode(c, 3819,
                    "INSERT INTO farmer (Name, Phone, Address, Village) "
                            + "VALUES ('Bad Phone', '12345-----', 'A', 'B')");
            assertErrorCode(c, 3819,
                    "INSERT INTO `orders` (Buyer_ID, Farmer_ID, Crop_ID, Quantity, Order_Date, Status) "
                            + "VALUES (1, 1, 1, -5.00, '2026-07-01', 'Pending')");
            assertErrorCode(c, 3819,
                    "INSERT INTO `orders` (Buyer_ID, Farmer_ID, Crop_ID, Quantity, Order_Date, Status) "
                            + "VALUES (1, 1, 1, 5.00, '2026-07-01', 'Bogus')");

            // uq_transport_order enforces the 1:1 relationship even outside the API.
            int firstOrderWithTransport = -1;
            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery("SELECT Order_ID FROM transport LIMIT 1")) {
                if (rs.next()) {
                    firstOrderWithTransport = rs.getInt(1);
                }
            }
            assertTrue(firstOrderWithTransport > 0);
            assertErrorCode(c, 1062,
                    "INSERT INTO transport (Order_ID, Vehicle_No, Driver_Name, Source, Destination, "
                            + "Transport_Date, Delivery_Status) VALUES ("
                            + firstOrderWithTransport
                            + ", 'MH12XX0000', 'Test Driver', 'Baramati', 'Pune', '2026-07-02', 'Pending')");
        }
    }

    private static void assertErrorCode(Connection c, int expected, String sql) {
        SQLException ex = assertThrows(SQLException.class, () -> {
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.executeUpdate();
            }
        }, "Expected MySQL error " + expected + " for: " + sql);
        assertEquals(expected, ex.getErrorCode(), "Unexpected SQL error: " + ex.getMessage());
    }
}
