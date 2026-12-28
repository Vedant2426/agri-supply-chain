package com.vpkbiet.agri.db;

import com.vpkbiet.agri.web.ApiException;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;

class SqlErrorsTest {

    @Test
    void translatesKnownMySqlErrorCodes() {
        assertEquals(409, SqlErrors.translate(
                new SQLException("Duplicate entry 'Onion' for key 'crop.uq_crop_name'", "23000", 1062)).status());
        assertEquals(409, SqlErrors.translate(new SQLException("Cannot delete", "23000", 1451)).status());
        assertEquals(400, SqlErrors.translate(new SQLException("Unknown column", "23000", 1452)).status());
        assertEquals(400, SqlErrors.translate(new SQLException("Column cannot be null", "23000", 1048)).status());
        assertEquals(400, SqlErrors.translate(new SQLException("Out of range", "22003", 1264)).status());
        assertEquals(400, SqlErrors.translate(new SQLException("CONSTRAINT `chk_order_qty` failed", "23000", 3819)).status());
        assertEquals(400, SqlErrors.translate(new SQLException("Data too long", "22001", 1406)).status());
    }

    @Test
    void unknownErrorReturnsGenericMessageWithoutSqlInternals() {
        ApiException ex = SqlErrors.translate(
                new SQLException("Table 'agri_prod.accounts' doesn't exist", "42S02", 1146));
        assertEquals(500, ex.status());
        assertEquals("Database error. Check the server logs for details.", ex.getMessage());
        assertFalse(ex.getMessage().contains("agri_prod"));
    }
}
