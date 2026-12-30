package com.flashsale.order;

import com.flashsale.order.consumer.OrderConsumer;
import com.flashsale.order.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderDuplicateRaceTest extends AbstractOrderIT {

    @Autowired private OrderConsumer orderConsumer;
    @Autowired private OrderRepository orderRepository;

    @Test
    void concurrentDuplicatesAreSavedOnceWithoutErrors() throws Exception {
        String orderId = UUID.randomUUID().toString();
        String event = """
                {"orderId":"%s","productId":1,"quantity":1,"totalPrice":10.00,
                 "timestamp":"2027-01-01T10:15:30"}""".formatted(orderId);
        ExecutorService pool = Executors.newFixedThreadPool(10);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<?>> results = new ArrayList<>();
        try {
            for (int i = 0; i < 10; i++) {
                results.add(pool.submit(() -> {
                    start.await();
                    orderConsumer.consumerOrderEvent(event);
                    return null;
                }));
            }
            start.countDown();
            for (Future<?> result : results) {
                result.get(30, TimeUnit.SECONDS);
            }
            assertTrue(orderRepository.findByOrderId(orderId).isPresent());
        } finally {
            pool.shutdownNow();
            pool.awaitTermination(10, TimeUnit.SECONDS);
            orderRepository.findByOrderId(orderId).ifPresent(orderRepository::delete);
        }
    }
}