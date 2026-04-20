package org.tds.sdk;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 强类型 SDK 示例测试的公共基座。
 */
abstract class AbstractTypedClientHttpTest {
    protected StubHttpServer server;
    protected TdsTypedSpaceClient client;

    @BeforeEach
    void startServer() throws IOException {
        server = new StubHttpServer();
        client = TdsTypedSpaceClient.builder()
                .managementBaseUrl(server.baseUrl())
                .apiKey("password")
                .build();
    }

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.close();
        }
    }

    protected static final class StubHttpServer implements AutoCloseable {
        private final HttpServer httpServer;
        private final Map<String, StubResponse> routes = new ConcurrentHashMap<>();
        private volatile RecordedRequest lastRequest;

        private StubHttpServer() throws IOException {
            httpServer = HttpServer.create(new InetSocketAddress(0), 0);
            httpServer.createContext("/", this::handle);
            httpServer.start();
        }

        String baseUrl() {
            return "http://127.0.0.1:" + httpServer.getAddress().getPort();
        }

        void stubJson(String method, String path, String responseBody) {
            stub(method, path, 200, responseBody);
        }

        void stub(String method, String path, int statusCode, String responseBody) {
            routes.put(key(method, path), new StubResponse(statusCode, responseBody));
        }

        RecordedRequest lastRequest() {
            return lastRequest;
        }

        private void handle(HttpExchange exchange) throws IOException {
            var bodyBytes = exchange.getRequestBody().readAllBytes();
            lastRequest = new RecordedRequest(
                    exchange.getRequestMethod(),
                    exchange.getRequestURI().getPath(),
                    exchange.getRequestURI().getRawQuery(),
                    new String(bodyBytes, StandardCharsets.UTF_8));

            var response = routes.get(key(exchange.getRequestMethod(), exchange.getRequestURI().getPath()));
            if (response == null) {
                response = new StubResponse(404, "{\"error\":\"no stub\"}");
            }

            var bytes = response.body().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(response.statusCode(), bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        }

        private String key(String method, String path) {
            return method + " " + path;
        }

        @Override
        public void close() {
            httpServer.stop(0);
        }
    }

    protected record StubResponse(int statusCode, String body) {
    }

    protected record RecordedRequest(String method, String path, String query, String body) {
    }
}
