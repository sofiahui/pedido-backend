package cl.duocuc.pedidos360.bff.controller;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class StreamingProxyTest {

    @Test
    void reenviaRutaParametrosCuerpoYToken() throws IOException {
        List<String> received = new ArrayList<>();
        HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/", exchange -> {
            received.add(exchange.getRequestMethod() + " " + exchange.getRequestURI() + " "
                    + exchange.getRequestHeaders().getFirst("Authorization") + " "
                    + new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] body = "{}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        try {
            String url = "http://localhost:" + server.getAddress().getPort();
            StreamingProxyController controller = new StreamingProxyController(url, url, url);

            MockHttpServletRequest audit = new MockHttpServletRequest("GET", "/api/audit/events");
            audit.setQueryString("orderId=1&from=2026-11-28T10%3A00%3A00Z");
            controller.audit(audit, "Bearer abc");

            MockHttpServletRequest patch = new MockHttpServletRequest("PATCH", "/api/kafka/topics/demo/config");
            controller.kafka(patch, "{\"retentionMs\":60000}", "Bearer abc");

            assertThat(received).containsExactly(
                    "GET /api/audit/events?orderId=1&from=2026-11-28T10%3A00%3A00Z Bearer abc ",
                    "PATCH /api/kafka/topics/demo/config Bearer abc {\"retentionMs\":60000}");
        } finally {
            server.stop(0);
        }
    }
}
