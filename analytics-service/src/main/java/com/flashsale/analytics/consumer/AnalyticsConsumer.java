package com.flashsale.analytics.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flashsale.analytics.dto.OrderEvent;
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
    private final ObjectMapper objectMapper=new ObjectMapper();

    private final Map<Long, AtomicInteger> productSalesCounter = new ConcurrentHashMap<>();
    private final Map<Long, Integer> estimatedStockTracker = new ConcurrentHashMap<>();
    public AnalyticsConsumer(SupplierAlertService supplierAlertService){
        this.supplierAlertService=supplierAlertService;
        estimatedStockTracker.put(1L,100);
    }
    @KafkaListener(topics = "flashsale-orders", groupId = "analytics-group")
    public void consumerOrderAnalytics(String eventJson){
        try {
            OrderEvent event = objectMapper.readValue(eventJson, OrderEvent.class);
            Long productId = event.productId();
            Integer quantity = event.quantity();
            if (productId == null || quantity == null || quantity <= 0) {
                log.warn("Ignoring invalid order event: {}", eventJson);
                return;
            }
            int totalSold = productSalesCounter
                    .computeIfAbsent(productId, k -> new AtomicInteger()).addAndGet(quantity);
            int currentStock = estimatedStockTracker.compute(productId,
                    (id, stock) -> Math.max(0, (stock == null ? 100 : stock) - quantity));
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
