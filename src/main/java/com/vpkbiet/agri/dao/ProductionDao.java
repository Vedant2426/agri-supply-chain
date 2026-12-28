package com.vpkbiet.agri.dao;

import com.vpkbiet.agri.db.Db;
import com.vpkbiet.agri.db.SqlErrors;
import com.vpkbiet.agri.model.Production;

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
 * SQL access for the {@code production} table.
 *
 * <p>Reads join {@code farmer} and {@code crop} so the UI can show names
 * instead of raw foreign keys. The joins also exercise the PRODUCES and
 * IS_USED_IN relationships from the ER diagram.
 */
public class ProductionDao {

    private static final String SELECT = """
            SELECT p.Production_ID,
                   p.Farmer_ID,
                   f.Name      AS Farmer_Name,
                   p.Crop_ID,
                   c.Crop_Name AS Crop_Name,
                   p.Quantity,
                   p.Production_Date
              FROM production p
              JOIN farmer f ON f.Farmer_ID = p.Farmer_ID
              JOIN crop   c ON c.Crop_ID   = p.Crop_ID
            """;

    public List<Production> findAll(String search) {
        boolean hasSearch = search != null && !search.isBlank();
        String sql = SELECT
                + (hasSearch
                    ? " WHERE f.Name LIKE ? OR c.Crop_Name LIKE ? OR f.Village LIKE ? "
                    : "")
                + " ORDER BY p.Production_Date DESC, p.Production_ID DESC";

        List<Production> out = new ArrayList<>();
        Connection conn = null;
        try {
            conn = Db.get();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                if (hasSearch) {
                    String like = "%" + search.trim() + "%";
                    for (int i = 1; i <= 3; i++) {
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

    public Production findById(int id) {
        Connection conn = null;
        try {
            conn = Db.get();
            try (PreparedStatement ps = conn.prepareStatement(SELECT + " WHERE p.Production_ID = ?")) {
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

    public int insert(int farmerId, int cropId, BigDecimal quantity, LocalDate date) {
        String sql = "INSERT INTO production (Farmer_ID, Crop_ID, Quantity, Production_Date) VALUES (?, ?, ?, ?)";
        Connection conn = null;
        try {
            conn = Db.get();
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, farmerId);
                ps.setInt(2, cropId);
                ps.setBigDecimal(3, quantity);
                ps.setDate(4, Date.valueOf(date));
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

    public boolean update(int id, int farmerId, int cropId, BigDecimal quantity, LocalDate date) {
        String sql = "UPDATE production SET Farmer_ID = ?, Crop_ID = ?, Quantity = ?, Production_Date = ? "
                + "WHERE Production_ID = ?";
        Connection conn = null;
        try {
            conn = Db.get();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, farmerId);
                ps.setInt(2, cropId);
                ps.setBigDecimal(3, quantity);
                ps.setDate(4, Date.valueOf(date));
                ps.setInt(5, id);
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
                    "DELETE FROM production WHERE Production_ID = ?")) {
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
        return DaoSupport.count("production");
    }

    private static Production map(ResultSet rs) throws SQLException {
        return new Production(
                rs.getInt("Production_ID"),
                rs.getInt("Farmer_ID"),
                rs.getString("Farmer_Name"),
                rs.getInt("Crop_ID"),
                rs.getString("Crop_Name"),
                rs.getBigDecimal("Quantity"),
                rs.getDate("Production_Date").toLocalDate());
    }
}
