package com.flashsale.order.consumer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.flashsale.order.dto.OrderPlacedEvent;
import com.flashsale.order.model.Order;
import com.flashsale.order.repository.OrderRepository;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
public class OrderConsumer {
    private static final Logger log = LoggerFactory.getLogger(OrderConsumer.class);
    private final OrderRepository orderRepository;
    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    public OrderConsumer(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @KafkaListener(topics = "flashsale-orders", groupId = "order-persistence-group")
    public void consumerOrderEvent(String eventJson) {
        OrderPlacedEvent event = parse(eventJson);
        if (orderRepository.existsByOrderId(event.getOrderId())) {
            log.warn("Duplicate event for order {}, skipping", event.getOrderId());
            return;
        }
        Order order = new Order(
                event.getOrderId(),
                event.getProductId(),
                event.getQuantity(),
                event.getTotalPrice(),
                event.getTimestamp()
        );
        try {
            orderRepository.save(order);
        } catch (DataIntegrityViolationException e) {
            if (!orderRepository.existsByOrderId(event.getOrderId())) {
                throw e;
            }
            log.warn("Duplicate event for order {}, skipping", event.getOrderId());
            return;
        }
        log.info("Order persisted: id {}, orderId {}", order.getId(), order.getOrderId());
    }

    /** IllegalArgumentException is not retried: a bad event never becomes good. */
    private OrderPlacedEvent parse(String eventJson) {
        OrderPlacedEvent event;
        try {
            event = objectMapper.readValue(eventJson, OrderPlacedEvent.class);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Malformed order event", e);
        }
        if (event == null || event.getOrderId() == null || event.getProductId() == null
                || event.getQuantity() == null || event.getQuantity() <= 0
                || event.getTotalPrice() == null || event.getTimestamp() == null) {
            throw new IllegalArgumentException("Invalid order event");
        }
        return event;
    }
}