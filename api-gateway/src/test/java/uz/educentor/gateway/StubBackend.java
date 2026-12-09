package uz.educentor.gateway;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

/**
 * Tiny HTTP server that plays a downstream service: answers 200 and echoes the path and Authorization header.
 */
final class StubBackend {

    private final HttpServer server;

    StubBackend() {
        this("default");
    }

    StubBackend(String name) {
        try {
            server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
        server.createContext("/", exchange -> {
            String auth = exchange.getRequestHeaders().getFirst("Authorization");
            String correlation = exchange.getRequestHeaders().getFirst("X-Correlation-Id");
            byte[] body = ("{\"path\":\"" + exchange.getRequestURI().getPath() + "\",\"auth\":"
                    + (auth == null ? "null" : "\"present\"") + ",\"correlation\":"
                    + (correlation == null ? "null" : "\"present\"") + ",\"backend\":\"" + name + "\"}")
                    .getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(body);
            }
        });
        server.start();
    }

    String url() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }
}
