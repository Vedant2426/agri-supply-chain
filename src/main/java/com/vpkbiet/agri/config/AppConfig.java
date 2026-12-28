package com.vpkbiet.agri.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.regex.Pattern;

/**
 * Reads application settings from environment variables, falling back to an
 * optional local {@code db.properties} on the classpath.
 *
 * <p>No database credentials are bundled with the source. Configure them with:
 * <pre>
 *   DB_URL        -> db.url        (default: jdbc:mysql://localhost:3306/agri_supply_chain)
 *   DB_USER       -> db.user       (required)
 *   DB_PASSWORD   -> db.password   (required)
 *   SERVER_HOST   -> server.host   (default: 127.0.0.1)
 *   SERVER_PORT   -> server.port   (default: 8080)
 * </pre>
 *
 * <p>For local development you may instead copy {@code db.properties.example}
 * to {@code src/main/resources/db.properties} (git-ignored). Environment
 * variables always take precedence over the properties file.
 */
public final class AppConfig {

    private static final String DEFAULT_URL = "jdbc:mysql://localhost:3306/agri_supply_chain";
    private static final String DEFAULT_HOST = "127.0.0.1";
    private static final int DEFAULT_PORT = 8080;

    private static final Pattern PASSWORD_QUERY = Pattern.compile("(?i)([?&]password=)[^&]*");

    private final String jdbcUrl;
    private final String dbUser;
    private final String dbPassword;
    private final String serverHost;
    private final int serverPort;

    private AppConfig(String jdbcUrl, String dbUser, String dbPassword, String serverHost, int serverPort) {
        this.jdbcUrl = jdbcUrl;
        this.dbUser = dbUser;
        this.dbPassword = dbPassword;
        this.serverHost = serverHost;
        this.serverPort = serverPort;
    }

    public static AppConfig load() {
        return load(System.getenv());
    }

    /** Entry point that accepts an explicit environment map (for testing). */
    public static AppConfig load(java.util.Map<String, String> env) {
        Properties props = loadLocalProperties();

        List<String> missing = new ArrayList<>();
        String user = setting(env, props, "DB_USER", "db.user");
        String pass = setting(env, props, "DB_PASSWORD", "db.password");
        if (user == null) {
            missing.add("DB_USER (or db.user in a local db.properties)");
        }
        if (pass == null) {
            missing.add("DB_PASSWORD (or db.password in a local db.properties)");
        }
        if (!missing.isEmpty()) {
            throw new IllegalStateException(
                    "Missing required database configuration: " + String.join(", ", missing)
                            + ". See db.properties.example.");
        }

        String rawUrl = setting(env, props, "DB_URL", "db.url");
        String url = normaliseUrl(rawUrl != null ? rawUrl : DEFAULT_URL);
        if (!url.startsWith("jdbc:mysql://")) {
            throw new IllegalStateException("DB_URL must be a MySQL JDBC URL starting with 'jdbc:mysql://'.");
        }

        String host = setting(env, props, "SERVER_HOST", "server.host");
        if (host == null) {
            host = DEFAULT_HOST;
        }
        String rawPort = setting(env, props, "SERVER_PORT", "server.port");
        int port;
        try {
            port = rawPort == null ? DEFAULT_PORT : Integer.parseInt(rawPort);
        } catch (NumberFormatException e) {
            throw new IllegalStateException("SERVER_PORT must be a number between 1 and 65535.");
        }
        if (port < 1 || port > 65535) {
            throw new IllegalStateException("SERVER_PORT must be between 1 and 65535.");
        }

        return new AppConfig(url, user, pass, host, port);
    }

    private static Properties loadLocalProperties() {
        Properties props = new Properties();
        try (InputStream in = AppConfig.class.getClassLoader().getResourceAsStream("db.properties")) {
            if (in != null) {
                props.load(in);
            }
        } catch (IOException e) {
            System.err.println("Warning: could not read local db.properties (" + e.getMessage() + ")");
        }
        return props;
    }

    private static String setting(java.util.Map<String, String> env, Properties props,
                                  String envKey, String propKey) {
        String fromEnv = env.get(envKey);
        if (fromEnv != null && !fromEnv.isBlank()) {
            return fromEnv.trim();
        }
        String fromProps = props.getProperty(propKey);
        return (fromProps == null || fromProps.isBlank()) ? null : fromProps.trim();
    }

    /**
     * Adds only safe, non-security-weakening defaults to the JDBC URL:
     * UTF-8 text and bounded connect/socket timeouts. TLS, public key
     * retrieval and time zone are left to the driver and the user's URL.
     */
    static String normaliseUrl(String url) {
        StringBuilder sb = new StringBuilder(url);
        String[] defaults = {
                "characterEncoding=UTF-8",
                "connectTimeout=5000",
                "socketTimeout=30000",
        };
        for (String option : defaults) {
            String key = option.substring(0, option.indexOf('='));
            if (!url.contains(key + "=")) {
                sb.append(sb.indexOf("?") >= 0 ? '&' : '?').append(option);
            }
        }
        return sb.toString();
    }

    /** Returns a version of the JDBC URL safe to print in logs. */
    public static String redactUrl(String url) {
        if (url == null) {
            return "";
        }
        String redacted = PASSWORD_QUERY.matcher(url).replaceAll("$1********");
        int at = redacted.indexOf('@');
        int scheme = redacted.indexOf("jdbc:mysql://");
        if (scheme >= 0 && at > scheme + "jdbc:mysql://".length()) {
            int colon = redacted.indexOf(':', scheme + "jdbc:mysql://".length());
            if (colon >= 0 && colon < at) {
                redacted = redacted.substring(0, colon + 1) + "********" + redacted.substring(at);
            }
        }
        return redacted;
    }

    public String jdbcUrl() {
        return jdbcUrl;
    }

    public String safeJdbcUrl() {
        return redactUrl(jdbcUrl);
    }

    public String dbUser() {
        return dbUser;
    }

    public String dbPassword() {
        return dbPassword;
    }

    public String serverHost() {
        return serverHost;
    }

    public int serverPort() {
        return serverPort;
    }

    public boolean bindsToLocalhost() {
        return "127.0.0.1".equals(serverHost) || "localhost".equals(serverHost) || "::1".equals(serverHost);
    }
}
