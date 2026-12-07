package com.autoheal.runner;

import com.autoheal.config.AutoHealProperties;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * Lightweight embedded HTTP server for serving the static sample-app
 * (original-version and modified-version) during standalone test runs.
 */
public class SampleAppServer {

    private static final Logger log = LoggerFactory.getLogger(SampleAppServer.class);

    private static final Map<String, String> MIME_TYPES = Map.of(
            ".html", "text/html; charset=utf-8",
            ".css", "text/css; charset=utf-8",
            ".js", "application/javascript; charset=utf-8",
            ".json", "application/json; charset=utf-8",
            ".png", "image/png"
    );

    private HttpServer server;
    private int port;

    public synchronized void startIfNeeded() throws IOException {
        if (server != null) {
            return;
        }
        Path sampleAppRoot = AutoHealProperties.resolveDirectory("", "sample-app");
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/sample-app/original", exchange -> serveFile(exchange, sampleAppRoot.resolve("original-version"), "/sample-app/original"));
        server.createContext("/sample-app/modified", exchange -> serveFile(exchange, sampleAppRoot.resolve("modified-version"), "/sample-app/modified"));
        server.setExecutor(null);
        server.start();
        this.port = server.getAddress().getPort();
        log.info("Started embedded SampleAppServer on http://127.0.0.1:{}", port);
    }

    public String getBaseUrl(String appVersion) {
        String versionPath = "modified".equalsIgnoreCase(appVersion) ? "modified" : "original";
        return "http://127.0.0.1:" + port + "/sample-app/" + versionPath;
    }

    public synchronized void stop() {
        if (server != null) {
            server.stop(0);
            server = null;
            log.info("Stopped embedded SampleAppServer");
        }
    }

    private void serveFile(HttpExchange exchange, Path baseDir, String prefix) throws IOException {
        String rawPath = exchange.getRequestURI().getPath();
        String relPath = rawPath.substring(prefix.length());
        if (relPath.isEmpty() || relPath.equals("/")) {
            relPath = "/index.html";
        }
        if (relPath.startsWith("/")) {
            relPath = relPath.substring(1);
        }
        Path target = baseDir.resolve(relPath).normalize();
        if (!target.startsWith(baseDir) || !Files.exists(target) || Files.isDirectory(target)) {
            byte[] notFound = "Not Found".getBytes();
            exchange.sendResponseHeaders(404, notFound.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(notFound);
            }
            return;
        }

        String contentType = MIME_TYPES.entrySet().stream()
                .filter(e -> target.getFileName().toString().endsWith(e.getKey()))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElse("application/octet-stream");

        byte[] bytes = Files.readAllBytes(target);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
