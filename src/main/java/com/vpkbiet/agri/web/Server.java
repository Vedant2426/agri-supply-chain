package com.vpkbiet.agri.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.vpkbiet.agri.config.AppConfig;
import com.vpkbiet.agri.db.Db;

import java.io.IOException;
import java.io.OutputStream;
import java.net.BindException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Wraps the JDK's built-in HTTP server.
 *
 * <p>No servlet container is required: the application is a single runnable
 * jar whose only external dependency is the MySQL JDBC driver. Requests to
 * {@code /api/...} go to {@link ApiRouter}; everything else is served from
 * the {@code web} folder inside the jar. By default the server binds only to
 * {@code 127.0.0.1} and never exposes authentication.
 */
public final class Server {

    private static final int PORT_ATTEMPTS = 20;
    private static final String GENERIC_ERROR = "Unexpected server error. Check the server logs for details.";

    private final AppConfig config;
    private final int requestedPort;
    private final ApiRouter router = new ApiRouter();
    private final ExecutorService executor = Executors.newFixedThreadPool(16);
    private HttpServer server;
    private int actualPort;

    public Server(AppConfig config, int port) {
        this.config = config;
        this.requestedPort = port;
    }

    public int start() throws IOException {
        BindException last = null;
        for (int p = requestedPort; p < requestedPort + PORT_ATTEMPTS && p <= 65535; p++) {
            try {
                server = HttpServer.create(new InetSocketAddress(config.serverHost(), p), 0);
                actualPort = p;
                break;
            } catch (BindException e) {
                last = e;
            }
        }
        if (server == null) {
            throw new IOException("No free port found on " + config.serverHost() + " between "
                    + requestedPort + " and " + Math.min(65535, requestedPort + PORT_ATTEMPTS - 1), last);
        }

        server.createContext("/api", this::handleApi);
        server.createContext("/", this::handleStatic);
        server.setExecutor(executor);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("\n  Shutting down...");
            server.stop(0);
            executor.shutdownNow();
            Db.closePool();
        }));

        server.start();
        return actualPort;
    }

    public int port() {
        return actualPort;
    }

    // ------------------------------------------------------------------
    //  API
    // ------------------------------------------------------------------

    private void handleApi(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();
        try {
            String path = exchange.getRequestURI().getPath();
            Map<String, String> query = Http.parseForm(exchange.getRequestURI().getRawQuery());
            Map<String, String> form = switch (method) {
                case "POST", "PUT", "PATCH" -> Http.parseForm(Http.readBody(exchange));
                default -> Map.of();
            };

            Object result = router.handle(method, path, query, form);
            Http.sendJson(exchange, 200, result);

        } catch (ApiException e) {
            safeSend(exchange, e.status(), Json.error(e.getMessage()));
        } catch (Exception e) {
            System.err.println("Unhandled error on " + method + " " + exchange.getRequestURI() + ": " + e);
            e.printStackTrace(System.err);
            safeSend(exchange, 500, Json.error(GENERIC_ERROR));
        } finally {
            exchange.close();
        }
    }

    private static void safeSend(HttpExchange exchange, int status, String body) {
        try {
            Http.send(exchange, status, "application/json; charset=utf-8",
                    body.getBytes(StandardCharsets.UTF_8));
        } catch (IOException ignored) {
            // client went away; nothing to do
        }
    }

    // ------------------------------------------------------------------
    //  Static files
    // ------------------------------------------------------------------

    private void handleStatic(HttpExchange exchange) throws IOException {
        try {
            if (!"GET".equals(exchange.getRequestMethod()) && !"HEAD".equals(exchange.getRequestMethod())) {
                safeSend(exchange, 405, Json.error("Only GET is supported for static files."));
                return;
            }

            String path = exchange.getRequestURI().getPath();
            if (path.equals("/") || path.isEmpty()) {
                path = "/index.html";
            }
            if (path.contains("..")) {
                safeSend(exchange, 400, Json.error("Invalid path."));
                return;
            }

            byte[] body = readStatic(path);
            if (body == null) {
                String html = """
                        <!doctype html><html><head><meta charset="utf-8">
                        <title>Not found</title>
                        <link rel="stylesheet" href="/css/app.css"></head>
                        <body class="center-page">
                          <div class="error-card">
                            <h1>404</h1>
                            <p class="muted">No page called <code>%s</code>.</p>
                            <a class="btn btn-primary" href="/">Back to dashboard</a>
                          </div>
                        </body></html>
                        """.formatted(escapeHtml(path));
                Http.send(exchange, 404, "text/html; charset=utf-8", html.getBytes(StandardCharsets.UTF_8));
                return;
            }

            exchange.getResponseHeaders().set("Content-Type", contentType(path));
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(body);
            }
        } finally {
            exchange.close();
        }
    }

    private static byte[] readStatic(String path) {
        String resource = "web" + path;
        try (var in = Server.class.getClassLoader().getResourceAsStream(resource)) {
            return in == null ? null : in.readAllBytes();
        } catch (IOException e) {
            return null;
        }
    }

    private static String contentType(String path) {
        String p = path.toLowerCase();
        if (p.endsWith(".html")) {
            return "text/html; charset=utf-8";
        }
        if (p.endsWith(".css")) {
            return "text/css; charset=utf-8";
        }
        if (p.endsWith(".js")) {
            return "application/javascript; charset=utf-8";
        }
        if (p.endsWith(".json")) {
            return "application/json; charset=utf-8";
        }
        if (p.endsWith(".svg")) {
            return "image/svg+xml";
        }
        if (p.endsWith(".png")) {
            return "image/png";
        }
        if (p.endsWith(".ico")) {
            return "image/x-icon";
        }
        return "application/octet-stream";
    }

    private static String escapeHtml(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
