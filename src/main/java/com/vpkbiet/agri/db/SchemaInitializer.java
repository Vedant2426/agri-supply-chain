package com.vpkbiet.agri.db;

import com.vpkbiet.agri.config.AppConfig;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Creates and seeds the schema on first run, without touching existing data.
 *
 * <p>The SQL scripts packaged inside the jar are the single source of truth:
 * the same files can be executed manually with the MySQL client, or
 * automatically by this class when the application starts against an empty
 * database. Destructive resets are strictly opt-in via {@link #reset()}.
 */
public final class SchemaInitializer {

    private final AppConfig config;

    public SchemaInitializer(AppConfig config) {
        this.config = config;
        Db.init(config);
    }

    /** True when the connected database does not yet contain the FARMER table. */
    public boolean isFreshDatabase() {
        String sql = "SELECT COUNT(*) FROM information_schema.tables "
                + "WHERE table_schema = DATABASE() AND table_name = 'farmer'";
        Connection conn = null;
        try {
            conn = Db.get();
            try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
                return rs.next() && rs.getInt(1) == 0;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not inspect the database schema: " + e.getMessage(), e);
        } finally {
            Db.release(conn);
        }
    }

    /**
     * Non-destructive startup initialization: creates and seeds the schema
     * only when the connected database is empty. Never drops or truncates
     * tables in an existing database.
     */
    public boolean initializeIfFresh() {
        if (isFreshDatabase()) {
            runScript("sql/01_schema.sql");
            runScript("sql/02_seed_data.sql");
            System.out.println("  Schema   : created and seeded (empty database detected)");
            return true;
        }
        System.out.println("  Schema   : existing database detected, no changes made");
        return false;
    }

    /**
     * Destructive reset: drops all six tables, recreates them and reloads the
     * demonstration data. Caller must obtain explicit opt-in first.
     */
    public void reset() {
        runScript("sql/99_reset_database.sql");
        runScript("sql/01_schema.sql");
        runScript("sql/02_seed_data.sql");
        System.out.println("  Schema   : reset and re-seeded");
    }

    private void runScript(String resource) {
        String script = readResource(resource);
        List<String> statements = splitStatements(script);
        Connection conn = null;
        try {
            conn = DriverManager.getConnection(
                    config.jdbcUrl(), config.dbUser(), config.dbPassword());
            try (Statement st = conn.createStatement()) {
                for (String sql : statements) {
                    st.execute(sql);
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed while running " + resource + ": " + e.getMessage(), e);
        } finally {
            if (conn != null) {
                try {
                    conn.close();
                } catch (SQLException ignored) {
                    // ignore
                }
            }
        }
    }

    private static String readResource(String name) {
        try (InputStream in = SchemaInitializer.class.getClassLoader().getResourceAsStream(name)) {
            if (in == null) {
                throw new IllegalStateException("Missing SQL resource on classpath: " + name);
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            in.transferTo(out);
            return out.toString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Could not read " + name, e);
        }
    }

    /**
     * Splits a SQL script into single statements.
     *
     * <p>Understands {@code --} line comments, {@code /* *}{@code /} block
     * comments and single-quoted strings, so a semicolon inside a quoted
     * value never breaks a statement in half.
     */
    static List<String> splitStatements(String script) {
        List<String> out = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inSingle = false;
        boolean inLineComment = false;
        boolean inBlockComment = false;

        for (int i = 0; i < script.length(); i++) {
            char ch = script.charAt(i);
            char next = (i + 1 < script.length()) ? script.charAt(i + 1) : '\0';

            if (inLineComment) {
                if (ch == '\n') {
                    inLineComment = false;
                    current.append('\n');
                }
                continue;
            }
            if (inBlockComment) {
                if (ch == '*' && next == '/') {
                    inBlockComment = false;
                    i++;
                }
                continue;
            }
            if (inSingle) {
                current.append(ch);
                if (ch == '\\') {                 // escaped character inside a string
                    if (next != '\0') {
                        current.append(next);
                        i++;
                    }
                } else if (ch == '\'') {
                    if (next == '\'') {           // doubled quote stays inside the string
                        current.append(next);
                        i++;
                    } else {
                        inSingle = false;
                    }
                }
                continue;
            }

            if (ch == '-' && next == '-') {
                inLineComment = true;
                i++;
                continue;
            }
            if (ch == '/' && next == '*') {
                inBlockComment = true;
                i++;
                continue;
            }
            if (ch == '\'') {
                inSingle = true;
                current.append(ch);
                continue;
            }
            if (ch == ';') {
                addIfMeaningful(out, current);
                current.setLength(0);
                continue;
            }
            current.append(ch);
        }
        addIfMeaningful(out, current);
        return out;
    }

    private static void addIfMeaningful(List<String> out, StringBuilder sb) {
        String s = sb.toString().trim();
        if (!s.isEmpty()) {
            out.add(s);
        }
    }

    /** Prints the row count of every table so startup output proves the data is there. */
    public void reportCounts() {
        String[] tables = {"farmer", "crop", "production", "buyer", "`orders`", "transport"};
        StringBuilder line = new StringBuilder("  Tables   : ");
        Connection conn = null;
        try {
            conn = Db.get();
            try (Statement st = conn.createStatement()) {
                for (String t : tables) {
                    try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM " + t)) {
                        if (rs.next()) {
                            line.append(t.replace("`", "")).append('=').append(rs.getInt(1)).append("  ");
                        }
                    }
                }
            }
            System.out.println(line.toString().trim());
        } catch (SQLException e) {
            System.out.println("  Tables   : (could not read row counts: " + e.getMessage() + ")");
        } finally {
            Db.release(conn);
        }
    }
}
