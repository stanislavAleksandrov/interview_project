package org.example;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

public final class MockHttpServer implements AutoCloseable {
    private final HttpServer server;
    private final int port;

    private MockHttpServer(HttpServer server, int port) {
        this.server = server;
        this.port = port;
    }

    public static MockHttpServer start() throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        int port = server.getAddress().getPort();
        server.start();
        return new MockHttpServer(server, port);
    }

    public String baseUrl() {
        return "http://localhost:" + port;
    }

    public void stubJson(String path, int statusCode, String jsonBody) {
        server.createContext(path, exchange -> respondJson(exchange, statusCode, jsonBody));
    }
    public void stubJsonWithDelay(String path, int statusCode, String jsonBody, long delayMillis) {
        server.createContext(path, exchange -> {
            if (delayMillis > 0) sleep(delayMillis);
            respondJson(exchange, statusCode, jsonBody);
        });
    }

    private static void sleep(long ms) {
        try { Thread.sleep(ms); }
        catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }


    private static void respondJson(HttpExchange exchange, int statusCode, String jsonBody) throws IOException {
        byte[] bytes = jsonBody.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
        exchange.close();
    }


    @Override
    public void close() {
        server.stop(0);
    }
}
