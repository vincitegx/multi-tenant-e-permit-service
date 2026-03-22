import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;

import java.io.*;
import java.net.InetSocketAddress;
import java.time.Instant;
import java.util.Random;
import java.util.logging.Logger;

public class MockApplication {

    private static final Logger log = Logger.getLogger(MockApplication.class.getName());
    private static final Random random = new Random();

    public static void main(String[] args) throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);

        server.createContext("/health", exchange -> {
            sendJson(exchange, 200, "{\"status\":\"UP\"}");
        });

        server.createContext("/pay", exchange -> {
            String tenant = exchange.getRequestHeaders().getFirst("X-Tenant-ID");
            String method = exchange.getRequestMethod();

            log.info(String.format("[MOCK] /pay called — tenant='%s', method=%s, time=%s", tenant, method, Instant.now()));

            if (!"POST".equals(method)) {
                log.warning(String.format("[MOCK] /pay rejected — wrong method '%s' for tenant='%s'", method, tenant));
                sendJson(exchange, 405, "{\"error\":\"Method Not Allowed\"}");
                return;
            }

            if (tenant == null || tenant.isBlank()) {
                log.warning("[MOCK] /pay called without X-Tenant-ID header");
                sendJson(exchange, 400, "{\"error\":\"X-Tenant-ID header is required\"}");
                return;
            }

            try { Thread.sleep(3000); } catch (InterruptedException ie) { Thread.currentThread().interrupt(); }

            if (random.nextDouble() < 0.3) {
                log.warning(String.format("[MOCK] /pay simulating gateway failure for tenant='%s'", tenant));
                sendJson(exchange, 503, "{\"error\":\"Payment Gateway Unavailable\"}");
                return;
            }

            String txId = "TX-" + (100000 + random.nextInt(900000));
            log.info(String.format("[MOCK] /pay success — tenant='%s', transactionId='%s'", tenant, txId));
            sendJson(exchange, 200, "{\"status\":\"SUCCESS\",\"transactionId\":\"" + txId + "\"}");
        });

        server.start();
        log.info("[MOCK] Payment server started on port 8080");
    }

    private static void sendJson(HttpExchange exchange, int status, String body) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        byte[] bytes = body.getBytes();
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
