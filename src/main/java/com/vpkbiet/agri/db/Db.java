package com.vpkbiet.agri.db;

import com.vpkbiet.agri.config.AppConfig;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * A deliberately small, bounded JDBC connection pool.
 *
 * <p>The project uses plain JDBC (no ORM and no framework), so this class is
 * the only plumbing needed: it keeps a handful of open {@link Connection}s
 * and hands them out for the duration of a request. Idle connections are
 * validated before reuse, closed connections are discarded, and the total
 * number of open connections is capped even under burst load.
 */
public final class Db {

    private static final int POOL_SIZE = 8;
    private static final int MAX_TOTAL_CONNECTIONS = 16;
    private static final long POLL_SLICE_MILLIS = 100;
    private static final long BORROW_TIMEOUT_NANOS = TimeUnit.SECONDS.toNanos(5);
    private static final int VALIDATION_TIMEOUT_SECONDS = 2;

    private static volatile BlockingQueue<Connection> idle;
    private static final AtomicInteger openConnections = new AtomicInteger();
    private static String url;
    private static String user;
    private static String password;

    private Db() {
    }

    public static synchronized void init(AppConfig config) {
        if (idle != null) {
            return;
        }
        url = config.jdbcUrl();
        user = config.dbUser();
        password = config.dbPassword();
        BlockingQueue<Connection> pool = new ArrayBlockingQueue<>(POOL_SIZE);

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            for (int i = 0; i < POOL_SIZE; i++) {
                pool.add(newConnection());
                openConnections.incrementAndGet();
            }
            idle = pool;
            System.out.println("  Pool     : " + POOL_SIZE + " MySQL connections opened");
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("MySQL JDBC driver not found on the classpath.", e);
        } catch (SQLException e) {
            closeQuietly(pool);
            openConnections.set(0);
            throw new IllegalStateException(
                    "Could not connect to MySQL.\n"
                            + "  URL  : " + AppConfig.redactUrl(url) + "\n"
                            + "  User : " + user + "\n"
                            + "  Hint : check that MySQL is running and that DB_USER / DB_PASSWORD "
                            + "(or a local db.properties) are correct.", e);
        }
    }

    private static Connection newConnection() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    /** Opens a replacement connection if the total cap allows it. */
    private static Connection borrowFresh() throws SQLException {
        if (openConnections.incrementAndGet() > MAX_TOTAL_CONNECTIONS) {
            openConnections.decrementAndGet();
            return null;
        }
        try {
            return newConnection();
        } catch (SQLException e) {
            openConnections.decrementAndGet();
            throw e;
        }
    }

    /** Borrows a connection, replacing stale ones or opening a bounded extra connection if needed. */
    public static Connection get() throws SQLException {
        BlockingQueue<Connection> pool = idle;
        if (pool == null) {
            throw new SQLException("Database connection pool is not initialised.");
        }
        Connection c = pollIdle(pool, POLL_SLICE_MILLIS, TimeUnit.MILLISECONDS);
        if (isUsable(c)) {
            return c;
        }
        if (c != null) {
            discard(c);
        }

        long deadline = System.nanoTime() + BORROW_TIMEOUT_NANOS;
        while (true) {
            c = borrowFresh();
            if (c != null) {
                return c;               // quick path: pool empty, capacity available
            }
            long remaining = deadline - System.nanoTime();
            if (remaining <= 0) {
                throw new SQLException("Connection pool exhausted (max "
                        + MAX_TOTAL_CONNECTIONS + " connections).");
            }
            c = pollIdle(pool, Math.min(remaining, TimeUnit.MILLISECONDS.toNanos(POLL_SLICE_MILLIS)),
                    TimeUnit.NANOSECONDS);
            if (isUsable(c)) {
                return c;
            }
            if (c != null) {
                discard(c);
            }
        }
    }

    private static Connection pollIdle(BlockingQueue<Connection> pool, long timeout, TimeUnit unit)
            throws SQLException {
        try {
            return pool.poll(timeout, unit);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new SQLException("Interrupted while waiting for a database connection", e);
        }
    }

    private static boolean isUsable(Connection c) {
        if (c == null) {
            return false;
        }
        try {
            return !c.isClosed() && c.isValid(VALIDATION_TIMEOUT_SECONDS);
        } catch (SQLException e) {
            return false;
        }
    }

    /** Returns a connection to the pool, or closes it if the pool is full / shut down. */
    public static void release(Connection c) {
        if (c == null) {
            return;
        }
        BlockingQueue<Connection> pool = idle;
        try {
            if (c.isClosed()) {
                decrement();
                return;                 // pool refills lazily on demand
            }
            if (!c.getAutoCommit()) {
                c.setAutoCommit(true);
            }
            if (pool == null || !pool.offer(c)) {
                discard(c);
            }
        } catch (SQLException e) {
            discard(c);
        }
    }

    /** Closes every pooled connection. */
    public static synchronized void closePool() {
        BlockingQueue<Connection> pool = idle;
        idle = null;
        closeQuietly(pool);
        openConnections.set(0);
    }

    private static void discard(Connection c) {
        closeQuietly(c);
        decrement();
    }

    private static void decrement() {
        openConnections.updateAndGet(n -> n > 0 ? n - 1 : 0);
    }

    private static void closeQuietly(BlockingQueue<Connection> pool) {
        if (pool == null) {
            return;
        }
        Connection c;
        while ((c = pool.poll()) != null) {
            closeQuietly(c);
        }
    }

    private static void closeQuietly(Connection c) {
        try {
            if (c != null && !c.isClosed()) {
                c.close();
            }
        } catch (SQLException ignored) {
            // shutting down or discarding a stale connection
        }
    }

    /** Number of currently open connections (idle + borrowed), for diagnostics/tests. */
    public static int openConnectionCount() {
        return openConnections.get();
    }
}
