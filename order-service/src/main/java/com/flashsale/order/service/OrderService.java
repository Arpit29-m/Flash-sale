package com.flashsale.order.service;

import com.flashsale.order.model.Order;
import com.flashsale.order.repository.OrderRepository;
import org.springframework.stereotype.Service;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    public OrderService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }
    public Order placeOrder(Long productId, Integer quantity) {
        throw new UnsupportedOperationException("Synchronous RestClient removed. Awaiting Phase 3 Asynchronous Kafka Ingestion.");
    }
}
