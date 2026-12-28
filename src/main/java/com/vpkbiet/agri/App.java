package com.vpkbiet.agri;

import com.vpkbiet.agri.config.AppConfig;
import com.vpkbiet.agri.db.SchemaInitializer;
import com.vpkbiet.agri.web.Server;

/**
 * Entry point of the Agriculture Supply Chain Management System.
 *
 * <p>Run with:
 * <pre>
 *   mvn package
 *   java -jar target/agri-supply-chain.jar
 * </pre>
 *
 * <p>Normal startup only creates the schema when the database is empty.
 * To drop, recreate and re-seed an isolated development database, pass
 * both {@code --reset-db} and {@code --confirm-reset}.
 */
public final class App {

    public static void main(String[] args) throws Exception {
        boolean resetDb = false;
        boolean confirmReset = "true".equalsIgnoreCase(System.getenv("ALLOW_DB_RESET"));
        Integer portOverride = null;

        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--reset-db" -> resetDb = true;
                case "--confirm-reset" -> confirmReset = true;
                case "--port" -> {
                    if (i + 1 >= args.length) {
                        throw new IllegalArgumentException("--port requires a port number.");
                    }
                    portOverride = Integer.parseInt(args[++i]);
                    if (portOverride < 1 || portOverride > 65535) {
                        throw new IllegalArgumentException("Port must be between 1 and 65535.");
                    }
                }
                default -> System.err.println("Unknown argument: " + args[i]);
            }
        }

        if (resetDb && !confirmReset) {
            throw new IllegalArgumentException(
                    "Refusing to reset the database. Pass --reset-db together with --confirm-reset "
                            + "only against an isolated development database.");
        }

        AppConfig config = AppConfig.load();
        System.out.println();
        System.out.println("  Agriculture Supply Chain Management System");
        System.out.println("  ------------------------------------------");
        System.out.println("  Database : " + config.safeJdbcUrl());
        System.out.println("  User     : " + config.dbUser());
        System.out.println("  Bind     : " + config.serverHost() + ":" + portOrDefault(config, portOverride));
        if (!config.bindsToLocalhost()) {
            System.out.println("  WARNING  : server is configured to bind beyond localhost; "
                    + "this application has no authentication.");
        }

        SchemaInitializer initializer = new SchemaInitializer(config);
        if (resetDb) {
            System.out.println("  Action   : DESTRUCTIVE RESET requested (--reset-db --confirm-reset)...");
            initializer.reset();
        } else {
            initializer.initializeIfFresh();
        }
        initializer.reportCounts();

        int port = portOverride != null ? portOverride : config.serverPort();
        Server server = new Server(config, port);
        int actual = server.start();

        System.out.println();
        System.out.println("  Server   : http://" + config.serverHost() + ":" + actual);
        System.out.println("  Stop     : press Ctrl+C");
        System.out.println();
    }

    private static int portOrDefault(AppConfig config, Integer portOverride) {
        return portOverride != null ? portOverride : config.serverPort();
    }

    private App() {
    }
}
