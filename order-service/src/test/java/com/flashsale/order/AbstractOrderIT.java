package com.flashsale.order;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.BeforeEach;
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
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@SpringBootTest
@AutoConfigureMockMvc
public abstract class AbstractOrderIT {

    protected static final AtomicReference<String> RECEIVED_ADMIN_KEY = new AtomicReference<>();
    protected static final AtomicInteger RESERVE_CALLS = new AtomicInteger();
    protected static final AtomicInteger RELEASE_CALLS = new AtomicInteger();
    protected static volatile int reserveStatus = 200;
    protected static volatile long reserveDelayMillis = 0;
    private static final HttpServer INVENTORY_STUB = startStub();

    @Autowired protected MockMvc mockMvc;
    @MockitoBean protected KafkaTemplate<String, String> kafkaTemplate;

    @DynamicPropertySource
    static void inventoryProperties(DynamicPropertyRegistry registry) {
        registry.add("inventory.base-url",
                () -> "http://localhost:" + INVENTORY_STUB.getAddress().getPort());
        registry.add("inventory.timeout", () -> "500ms");
    }

    @BeforeEach
    void resetStubs() {
        RESERVE_CALLS.set(0);
        RELEASE_CALLS.set(0);
        reserveStatus = 200;
        reserveDelayMillis = 0;
        when(kafkaTemplate.send(anyString(), anyString(), anyString()))
                .thenReturn(CompletableFuture.completedFuture(null));
    }

    private static HttpServer startStub() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
            server.setExecutor(Executors.newCachedThreadPool(task -> {
                Thread thread = new Thread(task);
                thread.setDaemon(true);
                return thread;
            }));
            server.createContext("/api/inventory/reserve", exchange -> {
                RESERVE_CALLS.incrementAndGet();
                RECEIVED_ADMIN_KEY.set(exchange.getRequestHeaders().getFirst("X-Admin-Key"));
                try {
                    Thread.sleep(reserveDelayMillis);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                respond(exchange, reserveStatus, "Stock successfully reserved");
            });
            server.createContext("/api/inventory/release", exchange -> {
                RELEASE_CALLS.incrementAndGet();
                respond(exchange, 200, "Released");
            });
            server.createContext("/api/inventory/", exchange -> {
                boolean found = exchange.getRequestURI().getPath().equals("/api/inventory/1");
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                respond(exchange, found ? 200 : 404,
                        found ? "{\"id\":1,\"name\":\"stub\",\"price\":9999.99,\"stock\":10}" : "{}");
            });
            server.start();
            return server;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void respond(HttpExchange exchange, int status, String text) throws IOException {
        byte[] body = text.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, body.length);
        exchange.getResponseBody().write(body);
        exchange.close();
    }
}