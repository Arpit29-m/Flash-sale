package com.flashsale.inventory_service;

import com.flashsale.inventory_service.config.DataSetup;
import com.flashsale.inventory_service.exception.OutOfStockException;
import com.flashsale.inventory_service.model.Product;
import com.flashsale.inventory_service.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.doAnswer;

class StockInitialisationTest extends AbstractInventoryIT {

    @Autowired private ApplicationContext context;
    @Autowired private DataSetup dataSetup;
    @MockitoSpyBean private ProductRepository spyRepository;

    private void dropKey(Long id) {
        redissonClient.getAtomicLong("stock:product:" + id).delete();
    }

    @Test
    void onlyOneSeederIsRegistered() {
        assertEquals(1, context.getBeansOfType(CommandLineRunner.class).size());
    }

    @Test
    void startupLoadsStockForExistingProducts() throws Exception {
        Product product = newProduct(10);
        dropKey(product.getId());

        dataSetup.run();

        assertEquals(10, redisStock(product.getId()));
    }

    @Test
    void startupKeepsLiveStock() throws Exception {
        Product product = newProduct(10);
        redissonClient.getAtomicLong("stock:product:" + product.getId()).set(3);

        dataSetup.run();

        assertEquals(3, redisStock(product.getId()));
    }

    @Test
    void lazyLoadDoesNotOverwriteAConcurrentSale() {
        Product product = newProduct(10);
        dropKey(product.getId());
        // Another request loads the key and sells one while this one is reading the database
        doAnswer(invocation -> {
            redissonClient.getAtomicLong("stock:product:" + product.getId()).set(9);
            return Optional.of(product);
        }).when(spyRepository).findById(product.getId());

        assertEquals(9, productService.checkStock(product.getId()));
        assertEquals(9, redisStock(product.getId()));
    }

    @Test
    void concurrentReservationsOnAColdKeyNeverOversell() throws Exception {
        Product product = newProduct(10);
        dropKey(product.getId());

        ExecutorService pool = Executors.newFixedThreadPool(20);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Boolean>> results = new ArrayList<>();
        try {
            for (int i = 0; i < 20; i++) {
                results.add(pool.submit(() -> {
                    start.await();
                    try {
                        return productService.reserveStock(product.getId(), 1);
                    } catch (OutOfStockException expected) {
                        return false;
                    }
                }));
            }
            start.countDown();

            int sold = 0;
            for (Future<Boolean> result : results) {
                if (result.get(30, TimeUnit.SECONDS)) {
                    sold++;
                }
            }
            assertEquals(10, sold);
            assertEquals(0, redisStock(product.getId()));
        } finally {
            pool.shutdownNow();
        }
    }
}