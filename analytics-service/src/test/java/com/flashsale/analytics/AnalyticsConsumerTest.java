package com.flashsale.analytics;

import com.flashsale.analytics.consumer.AnalyticsConsumer;
import com.flashsale.analytics.service.SupplierAlertService;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class AnalyticsConsumerTest {

    private final SupplierAlertService alerts = mock(SupplierAlertService.class);
    private final AnalyticsConsumer consumer = new AnalyticsConsumer(alerts);

    private static String event(int quantity) {
        return """
                {"orderId":"o-1","productId":1,"quantity":%d,"totalPrice":10.00,
                 "timestamp":[2027,1,1,10,15,30]}""".formatted(quantity);
    }

    @Test
    void saleReducesEstimatedStock() {
        consumer.consumerOrderAnalytics(event(60));

        verify(alerts).generateSupplierAlert(eq(1L), eq(40), anyDouble());
    }

    @Test
    void negativeQuantityIsIgnored() {
        consumer.consumerOrderAnalytics(event(-60));
        consumer.consumerOrderAnalytics(event(60));

        verify(alerts).generateSupplierAlert(eq(1L), eq(40), anyDouble());
    }

    @Test
    void concurrentSalesAreAllCounted() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(16);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<?>> results = new ArrayList<>();
        try {
            for (int i = 0; i < 99; i++) {
                results.add(pool.submit(() -> {
                    start.await();
                    consumer.consumerOrderAnalytics(event(1));
                    return null;
                }));
            }
            start.countDown();
            for (Future<?> result : results) {
                result.get(30, TimeUnit.SECONDS);
            }
        } finally {
            pool.shutdownNow();
        }

        consumer.consumerOrderAnalytics(event(1));

        verify(alerts).generateSupplierAlert(eq(1L), eq(0), anyDouble());
    }
}