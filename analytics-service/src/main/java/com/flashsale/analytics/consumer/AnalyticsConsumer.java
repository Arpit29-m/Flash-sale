package com.flashsale.analytics.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.flashsale.analytics.dto.SupplierAlert;
import com.flashsale.analytics.service.SupplierAlertService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class AnalyticsConsumer {
    private static final Logger log= LoggerFactory.getLogger(AnalyticsConsumer.class);
    private final SupplierAlertService supplierAlertService;
    private final ObjectMapper objectMapper=new ObjectMapper().registerModule(new JavaTimeModule());

    private final Map<Long, AtomicInteger> productSalesCounter = new ConcurrentHashMap<>();
    private final Map<Long, Integer> estimatedStockTracker = new ConcurrentHashMap<>();
    public AnalyticsConsumer(SupplierAlertService supplierAlertService){
        this.supplierAlertService=supplierAlertService;
        estimatedStockTracker.put(1L,100);
    }
    @KafkaListener(topics = "flashsale-orders", groupId = "analytics-group")
    public void consumerOrderAnalytics(String eventJson){
        try {
            Map<?, ?> event = objectMapper.readValue(eventJson, Map.class);
            Long productId = Long.valueOf(event.get("productId").toString());
            Integer quantity = Integer.valueOf(event.get("quantity").toString());
            productSalesCounter.computeIfAbsent(productId, k -> new AtomicInteger(0)).addAndGet(quantity);
            int totalSold = productSalesCounter.get(productId).get();
            int currentStock = Math.max(0, estimatedStockTracker.getOrDefault(productId, 100) - quantity);
            estimatedStockTracker.put(productId, currentStock);
            log.info("[Analytics Engine] Product ID: {} | Total Sold: {} | Estimated Remaining RAM Stock: {}",
                    productId, totalSold, currentStock);
            if (currentStock < 50) {
                double simulatedVelocity = totalSold / 2.5;
                supplierAlertService.generateSupplierAlert(productId, currentStock, simulatedVelocity);
            }
        } catch (Exception e) {
            log.error("Analytics Consumer failed to process event: {}", eventJson, e);
        }
    }
}
