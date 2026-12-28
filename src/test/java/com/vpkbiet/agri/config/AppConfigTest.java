package com.vpkbiet.agri.config;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class AppConfigTest {

    private static Map<String, String> validEnv() {
        return Map.of("DB_USER", "agri_app", "DB_PASSWORD", "local-test-password");
    }

    @Test
    void requiresUserAndPassword() {
        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> AppConfig.load(Map.of()));
        assertTrue(ex.getMessage().contains("DB_USER"));
        assertTrue(ex.getMessage().contains("DB_PASSWORD"));
        assertFalse(ex.getMessage().contains("local-test-password"));
    }

    @Test
    void defaultsToLocalhostAndSafeJdbcOptions() {
        AppConfig cfg = AppConfig.load(validEnv());
        assertEquals("127.0.0.1", cfg.serverHost());
        assertEquals(8080, cfg.serverPort());
        assertTrue(cfg.bindsToLocalhost());
        assertTrue(cfg.jdbcUrl().startsWith("jdbc:mysql://localhost:3306/agri_supply_chain?"));
        assertTrue(cfg.jdbcUrl().contains("characterEncoding=UTF-8"));
        assertTrue(cfg.jdbcUrl().contains("connectTimeout=5000"));
        assertFalse(cfg.jdbcUrl().contains("useSSL=false"));
        assertFalse(cfg.jdbcUrl().contains("allowPublicKeyRetrieval=true"));
        assertFalse(cfg.jdbcUrl().contains("serverTimezone="));
    }

    @Test
    void environmentOverridesAreApplied() {
        AppConfig cfg = AppConfig.load(Map.of(
                "DB_URL", "jdbc:mysql://127.0.0.1:3307/agri_it?useSSL=false",
                "DB_USER", "it_user",
                "DB_PASSWORD", "it_pass",
                "SERVER_HOST", "127.0.0.1",
                "SERVER_PORT", "9099"));
        assertEquals("it_user", cfg.dbUser());
        assertEquals("it_pass", cfg.dbPassword());
        assertEquals(9099, cfg.serverPort());
        assertTrue(cfg.jdbcUrl().contains("useSSL=false"), "user-supplied JDBC options must be preserved");
    }

    @Test
    void rejectsInvalidPortAndNonMySqlUrl() {
        assertThrows(IllegalStateException.class, () -> AppConfig.load(Map.of(
                "DB_USER", "u", "DB_PASSWORD", "p", "SERVER_PORT", "70000")));
        assertThrows(IllegalStateException.class, () -> AppConfig.load(Map.of(
                "DB_USER", "u", "DB_PASSWORD", "p", "DB_URL", "jdbc:sqlite:/tmp/db")));
    }

    @Test
    void redactUrlMasksPasswordInQueryAndUserInfo() {
        String url = "jdbc:mysql://user:s3cret@127.0.0.1:3306/agri?password=s3cret&connectTimeout=5000";
        String safe = AppConfig.redactUrl(url);
        assertFalse(safe.contains("s3cret"));
        assertTrue(safe.contains("********"));
    }
}
