package com.flashsale.order;

import com.sun.net.httpserver.HttpServer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

@SpringBootTest
@AutoConfigureMockMvc
public abstract class AbstractOrderIT {

    protected static final AtomicReference<String> RECEIVED_ADMIN_KEY = new AtomicReference<>();
    private static final HttpServer INVENTORY_STUB = startStub();
    protected static final AtomicInteger RESERVE_CALLS = new AtomicInteger();

    @Autowired protected MockMvc mockMvc;
    @MockitoBean protected KafkaTemplate<String, String> kafkaTemplate;

    @DynamicPropertySource
    static void inventoryUrl(DynamicPropertyRegistry registry) {
        registry.add("inventory.base-url",
                () -> "http://localhost:" + INVENTORY_STUB.getAddress().getPort());
    }

    private static HttpServer startStub() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
            server.createContext("/api/inventory/reserve", exchange -> {
                RESERVE_CALLS.incrementAndGet();
                RECEIVED_ADMIN_KEY.set(exchange.getRequestHeaders().getFirst("X-Admin-Key"));
                byte[] body = "Stock successfully reserved".getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(200, body.length);
                exchange.getResponseBody().write(body);
                exchange.close();
            });
            server.createContext("/api/inventory/", exchange -> {
                boolean found = exchange.getRequestURI().getPath().equals("/api/inventory/1");
                byte[] body = (found ? "{\"id\":1,\"name\":\"stub\",\"price\":9999.99,\"stock\":10}" : "{}")
                        .getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(found ? 200 : 404, body.length);
                exchange.getResponseBody().write(body);
                exchange.close();
            });
            server.start();
            return server;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}