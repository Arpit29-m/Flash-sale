package com.flashsale.order.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.flashsale.order.dto.OrderPlacedEvent;
import com.flashsale.order.dto.ProductSnapshot;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.UUID;

@Service
public class OrderService {

    private final KafkaTemplate<String, String> kafkaTemplate;

    // Register JavaTimeModule so Jackson can serialize LocalDateTime fields
    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
    private final RestClient restClient;

    public OrderService(KafkaTemplate<String, String> kafkaTemplate,
                        @Value("${inventory.base-url}") String inventoryUrl,
                        @Value("${inventory.admin-key}") String adminKey) {
        this.kafkaTemplate = kafkaTemplate;
        this.restClient = RestClient.builder()
                .baseUrl(inventoryUrl)
                .defaultHeader("X-Admin-Key", adminKey)
                .build();
    }

    public String placeOrder(Long productId, Integer quantity) {
        if (quantity == null || quantity <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Quantity must be positive");
        }
        ProductSnapshot product;
        try {
            product = restClient.get()
                    .uri("/api/inventory/{id}", productId)
                    .retrieve()
                    .body(ProductSnapshot.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No product found");
        }
        // 1. FAST PATH: Reserve stock in Redis RAM via inventory-service (< 1ms)
        String reservationResponse = restClient.post()
                .uri("/api/inventory/reserve?productId={id}&quantity={q}", productId, quantity)
                .retrieve()
                .body(String.class);

        if (reservationResponse == null || !reservationResponse.contains("successfully reserved")) {
            throw new RuntimeException("Stock reservation failed in Redis for product ID: " + productId);
        }

        // 2. CONSTRUCT EVENT PAYLOAD
        String orderId = UUID.randomUUID().toString();
        BigDecimal estimatedUnitPrice = BigDecimal.valueOf(999.00);
        BigDecimal totalPrice = product.price().multiply(BigDecimal.valueOf(quantity));

        OrderPlacedEvent event = new OrderPlacedEvent(orderId, productId, quantity, totalPrice);

        try {
            // Convert event DTO to JSON String
            String eventJson = objectMapper.writeValueAsString(event);

            // 3. ASYNCHRONOUS EVENT PUBLISHING TO KAFKA
            kafkaTemplate.send("flashsale-orders", orderId, eventJson);

            // 4. INSTANT USER CONFIRMATION (< 10ms response time)
            return "Order placed successfully! Tracking Order ID: " + orderId + ". Event published to Kafka bus.";

        } catch (Exception e) {
            throw new RuntimeException("Failed to publish order event to Kafka topic", e);
        }
    }
}