package com.vpkbiet.agri.dao;

import com.vpkbiet.agri.db.Db;
import com.vpkbiet.agri.db.SqlErrors;
import com.vpkbiet.agri.model.Crop;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** SQL access for the {@code crop} table. */
public class CropDao {

    private static final String SELECT =
            "SELECT Crop_ID, Crop_Name, Category, Season FROM crop ";

    public List<Crop> findAll(String search) {
        boolean hasSearch = search != null && !search.isBlank();
        String sql = SELECT
                + (hasSearch ? "WHERE Crop_Name LIKE ? OR Category LIKE ? OR Season LIKE ? " : "")
                + "ORDER BY Crop_Name";

        List<Crop> out = new ArrayList<>();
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

    public Crop findById(int id) {
        Connection c = null;
        try {
            c = Db.get();
            try (PreparedStatement ps = c.prepareStatement(SELECT + "WHERE Crop_ID = ?")) {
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

    public int insert(String name, String category, String season) {
        String sql = "INSERT INTO crop (Crop_Name, Category, Season) VALUES (?, ?, ?)";
        Connection c = null;
        try {
            c = Db.get();
            try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, name);
                ps.setString(2, category);
                ps.setString(3, season);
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

    public boolean update(int id, String name, String category, String season) {
        String sql = "UPDATE crop SET Crop_Name = ?, Category = ?, Season = ? WHERE Crop_ID = ?";
        Connection c = null;
        try {
            c = Db.get();
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setString(1, name);
                ps.setString(2, category);
                ps.setString(3, season);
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
            try (PreparedStatement ps = c.prepareStatement("DELETE FROM crop WHERE Crop_ID = ?")) {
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
        return DaoSupport.count("crop");
    }

    private static Crop map(ResultSet rs) throws SQLException {
        return new Crop(
                rs.getInt("Crop_ID"),
                rs.getString("Crop_Name"),
                rs.getString("Category"),
                rs.getString("Season"));
    }
}
