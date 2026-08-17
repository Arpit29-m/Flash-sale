package com.flashsale.analytics.dto;

public record SupplierAlert (
    String productId,
    int currentStock,
    double ordersPerSecond,
    String urgencyLevel,
    String recommendedReorderQuantity,
    String generatedAlertMessage
){}
