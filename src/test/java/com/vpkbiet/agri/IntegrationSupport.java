package com.vpkbiet.agri;

import com.vpkbiet.agri.config.AppConfig;
import com.vpkbiet.agri.db.Db;
import com.vpkbiet.agri.db.SchemaInitializer;

import java.util.Map;

/**
 * Shared setup for integration tests.
 *
 * <p>Integration tests never run by default with {@code mvn test}; they are
 * executed by Failsafe during {@code mvn verify} only when IT_DB_* environment
 * variables point to a newly created, isolated MySQL development database:
 *
 * <pre>
 *   IT_DB_URL=jdbc:mysql://127.0.0.1:13306/agri_it_dev?allowPublicKeyRetrieval=true
 *   IT_DB_USER=agri_it
 *   IT_DB_PASSWORD=...
 *   IT_DB_RESET=true   # explicit opt-in to reset the isolated test database
 * </pre>
 *
 * <p>The database name must contain one of {@code it}, {@code test} or
 * {@code verify} as an extra guard against resetting a real database.
 */
public final class IntegrationSupport {

    public static final String[] REQUIRED_ENV = {"IT_DB_URL", "IT_DB_USER", "IT_DB_PASSWORD"};

    private IntegrationSupport() {
    }

    public static boolean configured() {
        for (String key : REQUIRED_ENV) {
            String v = System.getenv(key);
            if (v == null || v.isBlank()) {
                return false;
            }
        }
        return true;
    }

    public static AppConfig config() {
        if (!configured()) {
            throw new IllegalStateException("Set " + String.join(", ", REQUIRED_ENV)
                    + " to run integration tests against an isolated MySQL database.");
        }
        String url = System.getenv("IT_DB_URL");
        String dbName = url.substring(url.lastIndexOf('/') + 1);
        int q = dbName.indexOf('?');
        if (q >= 0) {
            dbName = dbName.substring(0, q);
        }
        String lower = dbName.toLowerCase();
        if (!lower.contains("it") && !lower.contains("test") && !lower.contains("verify")) {
            throw new IllegalStateException(
                    "Refusing to run integration tests against database '" + dbName
                            + "': name must contain 'it', 'test' or 'verify'.");
        }
        return AppConfig.load(Map.of(
                "DB_URL", url,
                "DB_USER", System.getenv("IT_DB_USER"),
                "DB_PASSWORD", System.getenv("IT_DB_PASSWORD"),
                "SERVER_HOST", "127.0.0.1",
                "SERVER_PORT", "18080"));
    }

    /** Initialises the pool and prepares an isolated database for a test class. */
    public static SchemaInitializer prepare() {
        AppConfig config = config();
        Db.init(config);
        SchemaInitializer initializer = new SchemaInitializer(config);
        if ("true".equalsIgnoreCase(System.getenv("IT_DB_RESET"))) {
            initializer.reset();
        } else {
            initializer.initializeIfFresh();
        }
        return initializer;
    }
}
