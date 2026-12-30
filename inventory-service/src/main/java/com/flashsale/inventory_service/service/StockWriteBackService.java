package com.flashsale.inventory_service.service;

import com.flashsale.inventory_service.repository.ProcessedOrderRepository;
import com.flashsale.inventory_service.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StockWriteBackService {
    private final ProcessedOrderRepository processedOrders;
    private final ProductRepository products;

    public StockWriteBackService(ProcessedOrderRepository processedOrders, ProductRepository products) {
        this.processedOrders = processedOrders;
        this.products = products;
    }

    @Transactional
    public void apply(String orderId, Long productId, int quantity) {
        if (processedOrders.claim(orderId) == 0) {
            return;
        }
        if (products.decrementStock(productId, quantity) == 0) {
            throw new IllegalArgumentException("Missing product or insufficient stock: " + productId);
        }
    }
}