package com.flashsale.order;

import com.flashsale.order.consumer.OrderConsumer;
import com.flashsale.order.model.Order;
import com.flashsale.order.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OrderTimestampTest extends AbstractOrderIT {

    @Autowired private OrderConsumer orderConsumer;
    @Autowired private OrderRepository orderRepository;

    @Test
    void savedOrderKeepsTheEventTimestamp() {
        String orderId = UUID.randomUUID().toString();

        orderConsumer.consumerOrderEvent("""
                {"orderId":"%s","productId":1,"quantity":1,"totalPrice":10.00,
                 "timestamp":"2027-01-01T10:15:30"}""".formatted(orderId));

        Order saved = orderRepository.findByOrderId(orderId).orElseThrow();
        orderRepository.delete(saved);
        assertEquals(LocalDateTime.of(2027, 1, 1, 10, 15, 30), saved.getCreatedAt());
    }
}