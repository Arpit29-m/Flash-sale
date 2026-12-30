package com.flashsale.inventory_service.consumer;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.flashsale.inventory_service.service.StockWriteBackService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Component
public class StockWriteBackConsumer {

    @JsonIgnoreProperties(ignoreUnknown = true)
    record SoldEvent(String orderId, Long productId, Integer quantity) {
    }

    private final JsonMapper jsonMapper = JsonMapper.builder().build();
    private final StockWriteBackService writeBack;

    public StockWriteBackConsumer(StockWriteBackService writeBack) {
        this.writeBack = writeBack;
    }

    @KafkaListener(topics = "flashsale-orders", groupId = "inventory-stock-group")
    public void onOrder(String eventJson) {
        SoldEvent event;
        try {
            event = jsonMapper.readValue(eventJson, SoldEvent.class);
        } catch (JacksonException e) {
            throw new IllegalArgumentException("Malformed order event", e);
        }
        if (event == null || event.orderId() == null || event.productId() == null
                || event.quantity() == null || event.quantity() <= 0) {
            throw new IllegalArgumentException("Invalid order event");
        }
        writeBack.apply(event.orderId(), event.productId(), event.quantity());
    }
}