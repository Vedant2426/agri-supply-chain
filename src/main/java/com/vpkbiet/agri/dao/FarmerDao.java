package com.vpkbiet.agri.dao;

import com.vpkbiet.agri.db.Db;
import com.vpkbiet.agri.db.SqlErrors;
import com.vpkbiet.agri.model.Farmer;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** SQL access for the {@code farmer} table. */
public class FarmerDao {

    private static final String SELECT =
            "SELECT Farmer_ID, Name, Phone, Address, Village FROM farmer ";

    public List<Farmer> findAll(String search) {
        boolean hasSearch = search != null && !search.isBlank();
        String sql = SELECT
                + (hasSearch
                    ? "WHERE Name LIKE ? OR Village LIKE ? OR Phone LIKE ? OR Address LIKE ? "
                    : "")
                + "ORDER BY Farmer_ID";

        List<Farmer> out = new ArrayList<>();
        Connection c = null;
        try {
            c = Db.get();
            try (PreparedStatement ps = c.prepareStatement(sql)) {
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
            Db.release(c);
        }
    }

    public Farmer findById(int id) {
        Connection c = null;
        try {
            c = Db.get();
            try (PreparedStatement ps = c.prepareStatement(SELECT + "WHERE Farmer_ID = ?")) {
                ps.setInt(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? map(rs) : null;
                }
            }
        } catch (SQLException e) {
            throw SqlErrors.translate(e);
        } finally {
            Db.release(c);
        }
    }

    /** @return the generated Farmer_ID. */
    public int insert(String name, String phone, String address, String village) {
        String sql = "INSERT INTO farmer (Name, Phone, Address, Village) VALUES (?, ?, ?, ?)";
        Connection c = null;
        try {
            c = Db.get();
            try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, name);
                ps.setString(2, phone);
                ps.setString(3, address);
                ps.setString(4, village);
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    return keys.next() ? keys.getInt(1) : -1;
                }
            }
        } catch (SQLException e) {
            throw SqlErrors.translate(e);
        } finally {
            Db.release(c);
        }
    }

    public boolean update(int id, String name, String phone, String address, String village) {
        String sql = "UPDATE farmer SET Name = ?, Phone = ?, Address = ?, Village = ? WHERE Farmer_ID = ?";
        Connection c = null;
        try {
            c = Db.get();
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setString(1, name);
                ps.setString(2, phone);
                ps.setString(3, address);
                ps.setString(4, village);
                ps.setInt(5, id);
                return ps.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            throw SqlErrors.translate(e);
        } finally {
            Db.release(c);
        }
    }

    public boolean delete(int id) {
        Connection c = null;
        try {
            c = Db.get();
            try (PreparedStatement ps = c.prepareStatement("DELETE FROM farmer WHERE Farmer_ID = ?")) {
                ps.setInt(1, id);
                return ps.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            throw SqlErrors.translate(e);
        } finally {
            Db.release(c);
        }
    }

    public int count() {
        return DaoSupport.count("farmer");
    }

    private static Farmer map(ResultSet rs) throws SQLException {
        return new Farmer(
                rs.getInt("Farmer_ID"),
                rs.getString("Name"),
                rs.getString("Phone"),
                rs.getString("Address"),
                rs.getString("Village"));
    }
}
