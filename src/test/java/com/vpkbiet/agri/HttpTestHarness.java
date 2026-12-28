package com.vpkbiet.agri;

import com.vpkbiet.agri.config.AppConfig;
import com.vpkbiet.agri.web.Server;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.stream.Collectors;

/** Starts a real HTTP server in-process for end-to-end API integration tests. */
final class HttpTestHarness implements AutoCloseable {

    private final Server server;
    private final String baseUrl;
    private final HttpClient client = HttpClient.newHttpClient();

    HttpTestHarness(AppConfig config, int requestedPort) throws IOException {
        this.server = new Server(config, requestedPort);
        int port = server.start();
        this.baseUrl = "http://" + config.serverHost() + ":" + port;
    }

    String url(String path) {
        return baseUrl + path;
    }

    HttpResponse<String> get(String path) throws Exception {
        return client.send(HttpRequest.newBuilder(URI.create(url(path))).GET().build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    HttpResponse<String> delete(String path) throws Exception {
        return client.send(HttpRequest.newBuilder(URI.create(url(path)))
                        .DELETE().build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    HttpResponse<String> post(String path, Map<String, String> form) throws Exception {
        return sendForm("POST", path, form);
    }

    HttpResponse<String> put(String path, Map<String, String> form) throws Exception {
        return sendForm("PUT", path, form);
    }

    private HttpResponse<String> sendForm(String method, String path, Map<String, String> form)
            throws Exception {
        String body = form.entrySet().stream()
                .map(e -> URLEncoder.encode(e.getKey(), StandardCharsets.UTF_8)
                        + "=" + URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8))
                .collect(Collectors.joining("&"));
        HttpRequest request = HttpRequest.newBuilder(URI.create(url(path)))
                .header("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                .method(method, HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    /** Extracts the integer "id" field from a JSON create response. */
    static int idOf(HttpResponse<String> response) {
        String body = response.body();
        int idx = body.indexOf("\"id\":");
        if (idx < 0) {
            throw new AssertionError("No id in response: " + body);
        }
        int start = idx + "\"id\":".length();
        int end = start;
        while (end < body.length() && Character.isDigit(body.charAt(end))) {
            end++;
        }
        return Integer.parseInt(body.substring(start, end));
    }

    @Override
    public void close() {
        // The harness is scoped to one JVM test run; a shutdown hook closes the pool.
    }
}
