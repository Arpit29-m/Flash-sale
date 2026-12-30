package com.flashsale.order;

import com.flashsale.order.repository.OrderRepository;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.TransientDataAccessResourceException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@SpringBootTest
@EmbeddedKafka(partitions = 3, topics = {"flashsale-orders", "flashsale-orders.DLT"},
        bootstrapServersProperty = "spring.kafka.bootstrap-servers")
@DirtiesContext
class DeadLetterTest {

    @Autowired private KafkaTemplate<String, String> kafkaTemplate;
    @MockitoSpyBean private OrderRepository orderRepository;
    @Value("${spring.kafka.bootstrap-servers}") private String brokers;

    private static String event(String orderId, int quantity) {
        return """
                {"orderId":"%s","productId":1,"quantity":%d,"totalPrice":10.00,
                 "timestamp":"2027-01-01T10:15:30"}""".formatted(orderId, quantity);
    }

    private void publish(String key, String value) throws Exception {
        kafkaTemplate.send("flashsale-orders", key, value).get();
    }

    private boolean reachesDeadLetterTopic(String value) {
        Map<String, Object> config = Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, brokers,
                ConsumerConfig.GROUP_ID_CONFIG, "dlt-" + UUID.randomUUID(),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        try (KafkaConsumer<String, String> consumer =
                     new KafkaConsumer<>(config, new StringDeserializer(), new StringDeserializer())) {
            consumer.subscribe(List.of("flashsale-orders.DLT"));
            long deadline = System.nanoTime() + Duration.ofSeconds(15).toNanos();
            while (System.nanoTime() < deadline) {
                for (ConsumerRecord<String, String> record : consumer.poll(Duration.ofMillis(200))) {
                    if (value.equals(record.value())) {
                        return true;
                    }
                }
            }
            return false;
        }
    }

    private void deleteIfSaved(String orderId) {
        orderRepository.findByOrderId(orderId).ifPresent(orderRepository::delete);
    }

    @Test
    void malformedEventIsDeadLettered() throws Exception {
        String bad = "not-json-" + UUID.randomUUID();

        publish(bad, bad);

        assertTrue(reachesDeadLetterTopic(bad));
    }

    @Test
    void nonPositiveQuantityIsDeadLetteredAndNotSaved() throws Exception {
        String orderId = UUID.randomUUID().toString();
        String bad = event(orderId, -1);

        publish(orderId, bad);

        boolean deadLettered = reachesDeadLetterTopic(bad);
        boolean saved = orderRepository.findByOrderId(orderId).isPresent();
        deleteIfSaved(orderId);
        assertTrue(deadLettered);
        assertFalse(saved);
    }

    @Test
    void transientFailureIsRetriedUntilSaved() throws Exception {
        String orderId = UUID.randomUUID().toString();
        doThrow(new TransientDataAccessResourceException("db blip")).doReturn(false)
                .when(orderRepository).existsByOrderId(orderId);

        publish(orderId, event(orderId, 1));

        long deadline = System.nanoTime() + Duration.ofSeconds(15).toNanos();
        while (orderRepository.findByOrderId(orderId).isEmpty() && System.nanoTime() < deadline) {
            Thread.sleep(200);
        }
        boolean saved = orderRepository.findByOrderId(orderId).isPresent();
        deleteIfSaved(orderId);
        assertTrue(saved);
    }

    @Test
    void permanentFailureIsDeadLetteredAfterThreeRetries() throws Exception {
        String orderId = UUID.randomUUID().toString();
        String value = event(orderId, 1);
        doThrow(new TransientDataAccessResourceException("db down"))
                .when(orderRepository).existsByOrderId(orderId);

        publish(orderId, value);

        assertTrue(reachesDeadLetterTopic(value));
        verify(orderRepository, times(4)).existsByOrderId(orderId);
    }
}