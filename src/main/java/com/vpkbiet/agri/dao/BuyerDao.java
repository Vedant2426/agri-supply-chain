package com.vpkbiet.agri.dao;

import com.vpkbiet.agri.db.Db;
import com.vpkbiet.agri.db.SqlErrors;
import com.vpkbiet.agri.model.Buyer;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** SQL access for the {@code buyer} table. */
public class BuyerDao {

    private static final String SELECT =
            "SELECT Buyer_ID, Buyer_Name, Phone, Address FROM buyer ";

    public List<Buyer> findAll(String search) {
        boolean hasSearch = search != null && !search.isBlank();
        String sql = SELECT
                + (hasSearch ? "WHERE Buyer_Name LIKE ? OR Address LIKE ? OR Phone LIKE ? " : "")
                + "ORDER BY Buyer_ID";

        List<Buyer> out = new ArrayList<>();
        Connection c = null;
        try {
            c = Db.get();
            try (PreparedStatement ps = c.prepareStatement(sql)) {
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
            Db.release(c);
        }
    }

    public Buyer findById(int id) {
        Connection c = null;
        try {
            c = Db.get();
            try (PreparedStatement ps = c.prepareStatement(SELECT + "WHERE Buyer_ID = ?")) {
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

    public int insert(String name, String phone, String address) {
        String sql = "INSERT INTO buyer (Buyer_Name, Phone, Address) VALUES (?, ?, ?)";
        Connection c = null;
        try {
            c = Db.get();
            try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, name);
                ps.setString(2, phone);
                ps.setString(3, address);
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

    public boolean update(int id, String name, String phone, String address) {
        String sql = "UPDATE buyer SET Buyer_Name = ?, Phone = ?, Address = ? WHERE Buyer_ID = ?";
        Connection c = null;
        try {
            c = Db.get();
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setString(1, name);
                ps.setString(2, phone);
                ps.setString(3, address);
                ps.setInt(4, id);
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
            try (PreparedStatement ps = c.prepareStatement("DELETE FROM buyer WHERE Buyer_ID = ?")) {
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
        return DaoSupport.count("buyer");
    }

    private static Buyer map(ResultSet rs) throws SQLException {
        return new Buyer(
                rs.getInt("Buyer_ID"),
                rs.getString("Buyer_Name"),
                rs.getString("Phone"),
                rs.getString("Address"));
    }
}
