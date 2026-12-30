package com.flashsale.order.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class OrderPlacedEvent {
    private String orderId;
    private Long productId;
    private Integer quantity;
    private BigDecimal totalPrice;
    private LocalDateTime timestamp;
    public  OrderPlacedEvent(){}
    public OrderPlacedEvent(String orderId, Long productId, Integer quantity, BigDecimal totalPrice) {
        this.orderId = orderId;
        this.productId = productId;
        this.quantity = quantity;
        this.totalPrice = totalPrice;
        this.timestamp = LocalDateTime.now();
    }

    public String getOrderId() { return orderId; }
    public Long getProductId() { return productId; }
    public Integer getQuantity() { return quantity; }
    public BigDecimal getTotalPrice() { return totalPrice; }
    public LocalDateTime getTimestamp() { return timestamp; }
}
