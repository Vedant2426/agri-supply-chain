package com.vpkbiet.agri.dao;

import com.vpkbiet.agri.db.Db;
import com.vpkbiet.agri.db.SqlErrors;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Aggregated numbers shown on the dashboard. */
public class DashboardDao {

    public Map<String, Object> stats() {
        Map<String, Object> out = new LinkedHashMap<>();
        Connection conn = null;
        try {
            conn = Db.get();

            out.put("farmers", scalar(conn, "SELECT COUNT(*) FROM farmer"));
            out.put("crops", scalar(conn, "SELECT COUNT(*) FROM crop"));
            out.put("buyers", scalar(conn, "SELECT COUNT(*) FROM buyer"));
            out.put("productionRecords", scalar(conn, "SELECT COUNT(*) FROM production"));
            out.put("orders", scalar(conn, "SELECT COUNT(*) FROM `orders`"));
            out.put("transports", scalar(conn, "SELECT COUNT(*) FROM transport"));
            out.put("totalProduced", scalarDouble(conn, "SELECT COALESCE(SUM(Quantity),0) FROM production"));
            out.put("totalOrdered", scalarDouble(conn, "SELECT COALESCE(SUM(Quantity),0) FROM `orders`"));
            out.put("pendingDeliveries",
                    scalar(conn, "SELECT COUNT(*) FROM transport WHERE Delivery_Status <> 'Delivered'"));
            out.put("villages", scalar(conn, "SELECT COUNT(DISTINCT Village) FROM farmer"));

            out.put("ordersByStatus", rows(conn, """
                    SELECT Status AS label, COUNT(*) AS value
                      FROM `orders`
                     GROUP BY Status
                     ORDER BY value DESC
                    """));

            out.put("productionByCrop", rows(conn, """
                    SELECT c.Crop_Name AS label, ROUND(SUM(p.Quantity), 2) AS value
                      FROM production p
                      JOIN crop c ON c.Crop_ID = p.Crop_ID
                     GROUP BY c.Crop_ID, c.Crop_Name
                     ORDER BY value DESC
                     LIMIT 6
                    """));

            out.put("deliveriesByStatus", rows(conn, """
                    SELECT Delivery_Status AS label, COUNT(*) AS value
                      FROM transport
                     GROUP BY Delivery_Status
                     ORDER BY value DESC
                    """));

            out.put("recentOrders", rows(conn, """
                    SELECT o.Order_ID   AS orderId,
                           b.Buyer_Name AS buyer,
                           f.Name       AS farmer,
                           c.Crop_Name  AS crop,
                           o.Quantity   AS quantity,
                           o.Status     AS status
                      FROM `orders` o
                      JOIN buyer  b ON b.Buyer_ID  = o.Buyer_ID
                      JOIN farmer f ON f.Farmer_ID = o.Farmer_ID
                      JOIN crop   c ON c.Crop_ID   = o.Crop_ID
                     ORDER BY o.Order_Date DESC, o.Order_ID DESC
                     LIMIT 6
                    """));

            return out;
        } catch (SQLException e) {
            throw SqlErrors.translate(e);
        } finally {
            Db.release(conn);
        }
    }

    private static int scalar(Connection conn, String sql) throws SQLException {
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private static double scalarDouble(Connection conn, String sql) throws SQLException {
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getDouble(1) : 0d;
        }
    }

    private static List<Map<String, Object>> rows(Connection conn, String sql) throws SQLException {
        List<Map<String, Object>> out = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            java.sql.ResultSetMetaData meta = rs.getMetaData();
            int cols = meta.getColumnCount();
            while (rs.next()) {
                Map<String, Object> m = new LinkedHashMap<>();
                for (int i = 1; i <= cols; i++) {
                    Object value = rs.getObject(i);
                    if (value instanceof java.sql.Date d) {
                        value = d.toLocalDate();
                    }
                    m.put(meta.getColumnLabel(i), value);
                }
                out.add(m);
            }
        }
        return out;
    }
}
