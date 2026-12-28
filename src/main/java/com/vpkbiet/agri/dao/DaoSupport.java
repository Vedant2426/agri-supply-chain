package com.vpkbiet.agri.dao;

import com.vpkbiet.agri.db.Db;
import com.vpkbiet.agri.db.SqlErrors;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/** Shared helpers used by more than one DAO. */
final class DaoSupport {

    private DaoSupport() {
    }

    static int count(String table) {
        Connection c = null;
        try {
            c = Db.get();
            try (PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM " + table);
                 ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw SqlErrors.translate(e);
        } finally {
            Db.release(c);
        }
    }
}
