package com.flashsale.inventory_service;

import com.flashsale.inventory_service.model.Product;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.annotation.DirtiesContext;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@EmbeddedKafka(partitions = 3, topics = {"flashsale-orders", "flashsale-orders.inventory.DLT"},
        bootstrapServersProperty = "spring.kafka.bootstrap-servers")
@DirtiesContext
class StockWriteBackTest extends AbstractInventoryIT {

    @Value("${spring.kafka.bootstrap-servers}") private String brokers;

    private static String event(Long productId, int quantity) {
        return """
                {"orderId":"%s","productId":%d,"quantity":%d,"totalPrice":10.00,
                 "timestamp":"2027-01-01T10:15:30"}""".formatted(UUID.randomUUID(), productId, quantity);
    }

    private void publish(Long productId, String... values) throws Exception {
        Map<String, Object> config = Map.of(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, brokers);
        try (KafkaProducer<String, String> producer =
                     new KafkaProducer<>(config, new StringSerializer(), new StringSerializer())) {
            for (String value : values) {
                // Same key, same partition: processed in send order
                producer.send(new ProducerRecord<>("flashsale-orders", productId.toString(), value)).get();
            }
        }
    }

    private int databaseStock(Long productId) {
        return productRepository.findById(productId).orElseThrow().getStock();
    }

    @Test
    void duplicateEventReducesDatabaseStockOnce() throws Exception {
        Product product = newProduct(10);
        String first = event(product.getId(), 3);

        publish(product.getId(), first, first, event(product.getId(), 1));

        long deadline = System.nanoTime() + Duration.ofSeconds(15).toNanos();
        while (databaseStock(product.getId()) != 6 && System.nanoTime() < deadline) {
            Thread.sleep(200);
        }
        assertEquals(6, databaseStock(product.getId()));
    }

    @Test
    void eventExceedingStockIsDeadLettered() throws Exception {
        Product product = newProduct(10);
        String tooMany = event(product.getId(), 20);

        publish(product.getId(), tooMany);

        Map<String, Object> config = Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, brokers,
                ConsumerConfig.GROUP_ID_CONFIG, "dlt-" + UUID.randomUUID(),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        boolean deadLettered = false;
        try (KafkaConsumer<String, String> consumer =
                     new KafkaConsumer<>(config, new StringDeserializer(), new StringDeserializer())) {
            consumer.subscribe(List.of("flashsale-orders.inventory.DLT"));
            long deadline = System.nanoTime() + Duration.ofSeconds(15).toNanos();
            while (!deadLettered && System.nanoTime() < deadline) {
                for (ConsumerRecord<String, String> record : consumer.poll(Duration.ofMillis(200))) {
                    deadLettered |= tooMany.equals(record.value());
                }
            }
        }
        assertTrue(deadLettered);
        assertEquals(10, databaseStock(product.getId()));
    }
}