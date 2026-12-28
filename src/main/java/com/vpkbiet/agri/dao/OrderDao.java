package com.vpkbiet.agri.dao;

import com.vpkbiet.agri.db.Db;
import com.vpkbiet.agri.db.SqlErrors;
import com.vpkbiet.agri.model.Order;

import java.math.BigDecimal;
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
 * SQL access for the {@code orders} table.
 *
 * <p>Reads join {@code buyer}, {@code farmer} and {@code crop}, which is the
 * PLACES / FULFILLS / IS_ORDERED_IN part of the ER diagram.
 */
public class OrderDao {

    private static final String SELECT = """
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
            """;

    public List<Order> findAll(String search, String status) {
        boolean hasSearch = search != null && !search.isBlank();
        boolean hasStatus = status != null && !status.isBlank();

        StringBuilder sql = new StringBuilder(SELECT);
        List<String> conditions = new ArrayList<>();
        if (hasSearch) {
            conditions.add("(b.Buyer_Name LIKE ? OR f.Name LIKE ? OR c.Crop_Name LIKE ?)");
        }
        if (hasStatus) {
            conditions.add("o.Status = ?");
        }
        if (!conditions.isEmpty()) {
            sql.append(" WHERE ").append(String.join(" AND ", conditions));
        }
        sql.append(" ORDER BY o.Order_Date DESC, o.Order_ID DESC");

        List<Order> out = new ArrayList<>();
        Connection conn = null;
        try {
            conn = Db.get();
            try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
                int idx = 1;
                if (hasSearch) {
                    String like = "%" + search.trim() + "%";
                    for (int i = 0; i < 3; i++) {
                        ps.setString(idx++, like);
                    }
                }
                if (hasStatus) {
                    ps.setString(idx, status.trim());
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

    public Order findById(int id) {
        Connection conn = null;
        try {
            conn = Db.get();
            try (PreparedStatement ps = conn.prepareStatement(SELECT + " WHERE o.Order_ID = ?")) {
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

    public int insert(int buyerId, int farmerId, int cropId, BigDecimal quantity,
                      LocalDate orderDate, String status) {
        String sql = "INSERT INTO `orders` (Buyer_ID, Quantity, Farmer_ID, Order_Date, Status, Crop_ID) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        Connection conn = null;
        try {
            conn = Db.get();
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, buyerId);
                ps.setBigDecimal(2, quantity);
                ps.setInt(3, farmerId);
                ps.setDate(4, Date.valueOf(orderDate));
                ps.setString(5, status);
                ps.setInt(6, cropId);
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

    public boolean update(int id, int buyerId, int farmerId, int cropId, BigDecimal quantity,
                          LocalDate orderDate, String status) {
        String sql = "UPDATE `orders` SET Buyer_ID = ?, Farmer_ID = ?, Crop_ID = ?, Quantity = ?, "
                + "Order_Date = ?, Status = ? WHERE Order_ID = ?";
        Connection conn = null;
        try {
            conn = Db.get();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, buyerId);
                ps.setInt(2, farmerId);
                ps.setInt(3, cropId);
                ps.setBigDecimal(4, quantity);
                ps.setDate(5, Date.valueOf(orderDate));
                ps.setString(6, status);
                ps.setInt(7, id);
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
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM `orders` WHERE Order_ID = ?")) {
                ps.setInt(1, id);
                return ps.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            throw SqlErrors.translate(e);
        } finally {
            Db.release(conn);
        }
    }

    public int count() {
        return DaoSupport.count("`orders`");
    }

    private static Order map(ResultSet rs) throws SQLException {
        return new Order(
                rs.getInt("Order_ID"),
                rs.getInt("Buyer_ID"),
                rs.getString("Buyer_Name"),
                rs.getInt("Farmer_ID"),
                rs.getString("Farmer_Name"),
                rs.getInt("Crop_ID"),
                rs.getString("Crop_Name"),
                rs.getBigDecimal("Quantity"),
                rs.getDate("Order_Date").toLocalDate(),
                rs.getString("Status"));
    }
}
