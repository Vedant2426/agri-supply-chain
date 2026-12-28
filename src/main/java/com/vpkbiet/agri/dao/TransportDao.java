package com.vpkbiet.agri.dao;

import com.vpkbiet.agri.db.Db;
import com.vpkbiet.agri.db.SqlErrors;
import com.vpkbiet.agri.model.Order;
import com.vpkbiet.agri.model.Transport;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * SQL access for the {@code transport} table.
 *
 * <p>The UNIQUE constraint on {@code Order_ID} is what makes ORDER to
 * TRANSPORT a 1:1 relationship, so {@link #findOrdersWithoutTransport()}
 * is used to offer only orders that do not already have a delivery record.
 */
public class TransportDao {

    private static final String SELECT = """
            SELECT t.Transport_ID,
                   t.Order_ID,
                   b.Buyer_Name,
                   c.Crop_Name,
                   t.Vehicle_No,
                   t.Driver_Name,
                   t.Source,
                   t.Destination,
                   t.Transport_Date,
                   t.Delivery_Status
              FROM transport t
              JOIN `orders` o ON o.Order_ID = t.Order_ID
              JOIN buyer    b ON b.Buyer_ID = o.Buyer_ID
              JOIN crop     c ON c.Crop_ID  = o.Crop_ID
            """;

    public List<Transport> findAll(String search) {
        boolean hasSearch = search != null && !search.isBlank();
        String sql = SELECT
                + (hasSearch
                    ? " WHERE t.Vehicle_No LIKE ? OR t.Driver_Name LIKE ? "
                      + "OR t.Destination LIKE ? OR b.Buyer_Name LIKE ? "
                    : "")
                + " ORDER BY t.Transport_Date DESC, t.Transport_ID DESC";

        List<Transport> out = new ArrayList<>();
        Connection conn = null;
        try {
            conn = Db.get();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                if (hasSearch) {
                    String like = "%" + search.trim() + "%";
                    for (int i = 1; i <= 4; i++) {
                        ps.setString(i, like);
                    }
                }
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        out.add(map(rs));
                    }
                }
            }
            return out;
        } catch (SQLException e) {
            throw SqlErrors.translate(e);
        } finally {
            Db.release(conn);
        }
    }

    public Transport findById(int id) {
        Connection conn = null;
        try {
            conn = Db.get();
            try (PreparedStatement ps = conn.prepareStatement(SELECT + " WHERE t.Transport_ID = ?")) {
                ps.setInt(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? map(rs) : null;
                }
            }
        } catch (SQLException e) {
            throw SqlErrors.translate(e);
        } finally {
            Db.release(conn);
        }
    }

    /** The single transport record belonging to an order, or {@code null}. */
    public Transport findByOrderId(int orderId) {
        Connection conn = null;
        try {
            conn = Db.get();
            try (PreparedStatement ps = conn.prepareStatement(SELECT + " WHERE t.Order_ID = ?")) {
                ps.setInt(1, orderId);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? map(rs) : null;
                }
            }
        } catch (SQLException e) {
            throw SqlErrors.translate(e);
        } finally {
            Db.release(conn);
        }
    }

    public int insert(int orderId, String vehicleNo, String driverName, String source,
                      String destination, LocalDate transportDate, String deliveryStatus) {
        String sql = "INSERT INTO transport (Order_ID, Vehicle_No, Driver_Name, Source, Destination, "
                + "Transport_Date, Delivery_Status) VALUES (?, ?, ?, ?, ?, ?, ?)";
        Connection conn = null;
        try {
            conn = Db.get();
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, orderId);
                ps.setString(2, vehicleNo);
                ps.setString(3, driverName);
                ps.setString(4, source);
                ps.setString(5, destination);
                ps.setDate(6, Date.valueOf(transportDate));
                ps.setString(7, deliveryStatus);
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    return keys.next() ? keys.getInt(1) : -1;
                }
            }
        } catch (SQLException e) {
            throw SqlErrors.translate(e);
        } finally {
            Db.release(conn);
        }
    }

    public boolean update(int id, int orderId, String vehicleNo, String driverName, String source,
                          String destination, LocalDate transportDate, String deliveryStatus) {
        String sql = "UPDATE transport SET Order_ID = ?, Vehicle_No = ?, Driver_Name = ?, Source = ?, "
                + "Destination = ?, Transport_Date = ?, Delivery_Status = ? WHERE Transport_ID = ?";
        Connection conn = null;
        try {
            conn = Db.get();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, orderId);
                ps.setString(2, vehicleNo);
                ps.setString(3, driverName);
                ps.setString(4, source);
                ps.setString(5, destination);
                ps.setDate(6, Date.valueOf(transportDate));
                ps.setString(7, deliveryStatus);
                ps.setInt(8, id);
                return ps.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            throw SqlErrors.translate(e);
        } finally {
            Db.release(conn);
        }
    }

    public boolean delete(int id) {
        Connection conn = null;
        try {
            conn = Db.get();
            try (PreparedStatement ps = conn.prepareStatement(
                    "DELETE FROM transport WHERE Transport_ID = ?")) {
                ps.setInt(1, id);
                return ps.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            throw SqlErrors.translate(e);
        } finally {
            Db.release(conn);
        }
    }

    /**
     * Orders that do not have a transport record yet, plus the order being
     * edited (so an existing record can keep its own order selected).
     */
    public List<Order> findOrdersWithoutTransport(Integer includeOrderId) {
        String sql = ordersWithoutTransportSql(includeOrderId);

        List<Order> out = new ArrayList<>();
        Connection conn = null;
        try {
            conn = Db.get();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                if (includeOrderId != null) {
                    ps.setInt(1, includeOrderId);
                }
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        out.add(new Order(
                                rs.getInt("Order_ID"),
                                rs.getInt("Buyer_ID"),
                                rs.getString("Buyer_Name"),
                                rs.getInt("Farmer_ID"),
                                rs.getString("Farmer_Name"),
                                rs.getInt("Crop_ID"),
                                rs.getString("Crop_Name"),
                                rs.getBigDecimal("Quantity"),
                                rs.getDate("Order_Date").toLocalDate(),
                                rs.getString("Status")));
                    }
                }
            }
            return out;
        } catch (SQLException e) {
            throw SqlErrors.translate(e);
        } finally {
            Db.release(conn);
        }
    }

    /**
     * Builds the query for orders without a delivery record. When
     * {@code includeOrderId} is supplied (editing a transport record), the
     * parentheses are essential: without them {@code OR} would return every
     * order, including ones that already have a transport record.
     */
    static String ordersWithoutTransportSql(Integer includeOrderId) {
        return """
                SELECT o.Order_ID,
                       o.Buyer_ID,
                       b.Buyer_Name,
                       o.Farmer_ID,
                       f.Name      AS Farmer_Name,
                       o.Crop_ID,
                       c.Crop_Name AS Crop_Name,
                       o.Quantity,
                       o.Order_Date,
                       o.Status
                  FROM `orders` o
                  JOIN buyer  b ON b.Buyer_ID  = o.Buyer_ID
                  JOIN farmer f ON f.Farmer_ID = o.Farmer_ID
                  JOIN crop   c ON c.Crop_ID   = o.Crop_ID
                 WHERE (o.Order_ID NOT IN (SELECT Order_ID FROM transport)
                    %s)
                 ORDER BY o.Order_Date DESC
                """.formatted(includeOrderId != null ? "OR o.Order_ID = ?" : "");
    }

    public int count() {
        return DaoSupport.count("transport");
    }

    private static Transport map(ResultSet rs) throws SQLException {
        return new Transport(
                rs.getInt("Transport_ID"),
                rs.getInt("Order_ID"),
                rs.getString("Buyer_Name"),
                rs.getString("Crop_Name"),
                rs.getString("Vehicle_No"),
                rs.getString("Driver_Name"),
                rs.getString("Source"),
                rs.getString("Destination"),
                rs.getDate("Transport_Date").toLocalDate(),
                rs.getString("Delivery_Status"));
    }
}
