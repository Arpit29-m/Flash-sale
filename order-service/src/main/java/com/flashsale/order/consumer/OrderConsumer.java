package com.flashsale.order.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.flashsale.order.dto.OrderPlacedEvent;
import com.flashsale.order.model.Order;
import com.flashsale.order.repository.OrderRepository;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class OrderConsumer {
    private static final Logger log= LoggerFactory.getLogger(OrderConsumer.class);
    private final OrderRepository orderRepository;
    private final ObjectMapper objectMapper=new ObjectMapper().registerModule(new JavaTimeModule());
    public OrderConsumer(OrderRepository orderRepository){
        this.orderRepository=orderRepository;
    }
    @KafkaListener(topics = "flashsale-orders", groupId = "order-persistence-group")
    @Transactional
    public void consumerOrderEvent(String eventJson){
        try{
            log.info("[Kafka Consumer] Recieved Order Event:{}",eventJson);
            OrderPlacedEvent event= objectMapper.readValue(eventJson, OrderPlacedEvent.class);
            //Idempotency check
            if(orderRepository.existsByOrderId(event.getOrderId())){
                log.warn("Duplcate event detected for Order Id: Skipping Persistence",event.getOrderId());
                return;
            }
            Order order = new Order(
                    event.getOrderId(),
                    event.getProductId(),
                    event.getQuantity(),
                    event.getTotalPrice(),
                    event.getTimestamp()
            );
            orderRepository.save(order);
            log.info("[PostgreSQL] Order persisted successfully! DB ID: {}, Order UUID: {}",
                    order.getId(), order.getOrderId());
        }catch(Exception e){
            log.error("Failed to process:",eventJson,e);
        }
    }
}
