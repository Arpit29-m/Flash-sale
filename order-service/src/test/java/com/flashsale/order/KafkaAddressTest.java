package com.flashsale.order;

import org.apache.kafka.clients.CommonClientConfigs;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.ProducerFactory;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(properties = "spring.kafka.bootstrap-servers=localhost:19092")
class KafkaAddressTest {

    @Autowired private ProducerFactory<String, String> producerFactory;
    @Autowired private ConsumerFactory<String, String> consumerFactory;

    @Test
    void kafkaAddressComesFromConfiguration() {
        String key = CommonClientConfigs.BOOTSTRAP_SERVERS_CONFIG;

        assertEquals("localhost:19092", producerFactory.getConfigurationProperties().get(key));
        assertEquals("localhost:19092", consumerFactory.getConfigurationProperties().get(key));
    }
}