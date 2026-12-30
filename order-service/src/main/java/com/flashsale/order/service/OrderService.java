package com.flashsale.order.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.flashsale.order.dto.OrderPlacedEvent;
import com.flashsale.order.dto.ProductSnapshot;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
    private final RestClient restClient;

    public OrderService(KafkaTemplate<String, String> kafkaTemplate,
                        @Value("${inventory.base-url}") String inventoryUrl,
                        @Value("${inventory.admin-key}") String adminKey,
                        @Value("${inventory.timeout:2s}") Duration timeout) {
        this.kafkaTemplate = kafkaTemplate;
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(timeout)
                .build());
        requestFactory.setReadTimeout(timeout);
        this.restClient = RestClient.builder()
                .requestFactory(requestFactory)
                .baseUrl(inventoryUrl)
                .defaultHeader("X-Admin-Key", adminKey)
                .build();
    }

    public String placeOrder(Long productId, Integer quantity) {
        if (quantity == null || quantity <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Quantity must be positive");
        }
        ProductSnapshot product = fetchProduct(productId);
        reserve(productId, quantity);

        String orderId = UUID.randomUUID().toString();
        BigDecimal totalPrice = product.price().multiply(BigDecimal.valueOf(quantity));
        try {
            String eventJson = objectMapper.writeValueAsString(
                    new OrderPlacedEvent(orderId, productId, quantity, totalPrice));
            kafkaTemplate.send("flashsale-orders", orderId, eventJson).get(10, TimeUnit.SECONDS);
        } catch (Exception e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            log.error("Publish failed for order {}", orderId, e);
            release(orderId, productId, quantity);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Order could not be queued");
        }
        return "Order placed successfully! Tracking Order ID: " + orderId;
    }

    private ProductSnapshot fetchProduct(Long productId) {
        try {
            return restClient.get()
                    .uri("/api/inventory/{id}", productId)
                    .retrieve()
                    .body(ProductSnapshot.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No product found");
        } catch (RestClientException e) {
            throw unavailable(e);
        }
    }

    private void reserve(Long productId, Integer quantity) {
        try {
            restClient.post()
                    .uri("/api/inventory/reserve?productId={id}&quantity={q}", productId, quantity)
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException.Conflict e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Out of stock");
        } catch (RestClientException e) {
            // Outcome unknown: releasing here could oversell, so the stock stays reserved
            throw unavailable(e);
        }
    }

    private void release(String orderId, Long productId, Integer quantity) {
        try {
            restClient.post()
                    .uri("/api/inventory/release?productId={id}&quantity={q}", productId, quantity)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException e) {
            log.error("Release failed: order {}, product {}, quantity {}", orderId, productId, quantity, e);
        }
    }

    private ResponseStatusException unavailable(RestClientException cause) {
        log.error("Inventory call failed", cause);
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Inventory is unavailable");
    }
}