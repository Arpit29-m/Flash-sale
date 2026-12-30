package com.flashsale.order;

import com.flashsale.order.model.Order;
import com.flashsale.order.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class OrderLookupTest extends AbstractOrderIT {

    @Autowired private OrderRepository orderRepository;

    @Test
    void savedOrderCanBeFetched() throws Exception {
        String orderId = UUID.randomUUID().toString();
        Order saved = orderRepository.save(
                new Order(orderId, 1L, 2, new BigDecimal("20.00"), LocalDateTime.now()));
        try {
            mockMvc.perform(get("/api/orders/{id}", orderId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.orderId").value(orderId))
                    .andExpect(jsonPath("$.quantity").value(2));
        } finally {
            orderRepository.delete(saved);
        }
    }

    @Test
    void unknownOrderIsNotFound() throws Exception {
        mockMvc.perform(get("/api/orders/{id}", UUID.randomUUID().toString()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Order not found"));
    }
}