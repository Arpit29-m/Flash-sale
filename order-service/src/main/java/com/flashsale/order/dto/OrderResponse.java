package com.flashsale.order.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record OrderResponse(String orderId, Long productId, Integer quantity,
                            BigDecimal totalPrice, LocalDateTime createdAt) {
}