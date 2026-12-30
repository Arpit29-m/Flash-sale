package com.flashsale.inventory_service.service;

import com.flashsale.inventory_service.exception.OutOfStockException;
import com.flashsale.inventory_service.model.Product;
import com.flashsale.inventory_service.repository.ProductRepository;
import org.redisson.api.RAtomicLong;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.redisson.client.codec.StringCodec;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
public class ProductService {
    private final ProductRepository productRepository;
    private final RedissonClient redissonClient;

    public ProductService(ProductRepository productRepository, RedissonClient redissonClient) {
        this.productRepository = productRepository;
        this.redissonClient = redissonClient;
    }

    public Product getProductById(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No product found"));
    }
    public void initialiseStock(Product product) {
        redissonClient.<String>getBucket(stockKey(product.getId()), StringCodec.INSTANCE)
                .setIfAbsent(String.valueOf(product.getStock()));
    }
    public Integer checkStock(Long productId) {
        RAtomicLong stockCounter = redissonClient.getAtomicLong(stockKey(productId));
        if (!stockCounter.isExists()) {
            initialiseStock(getProductById(productId));
        }
        return (int) stockCounter.get();
    }

    public boolean reserveStock(Long productId, Integer quantity) {
        if (quantity == null || quantity <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Quantity must be positive");
        }
        RLock lock = redissonClient.getLock("lock:product:" + productId);
        try {
            // No explicit lease: Redisson's watchdog renews the lock while this thread holds it
            if (!lock.tryLock(5, TimeUnit.SECONDS)) {
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Product is busy, try again");
            }
            if (checkStock(productId) < quantity) {
                throw new OutOfStockException("Insufficient stock for product " + productId);
            }
            redissonClient.getAtomicLong(stockKey(productId)).addAndGet(-quantity);
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        } finally {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    public Product createProduct(Product product) {
        BigDecimal price = product.getPrice();
        if (price == null || price.signum() < 0 || price.stripTrailingZeros().scale() > 2
                || price.compareTo(new BigDecimal("9999999999.99")) > 0
                || product.getStock() == null || product.getStock() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid price or stock");
        }
        Product savedProduct = productRepository.save(product);
        initialiseStock(savedProduct);
        return savedProduct;
    }

    public List<Product> getAllProducts() {
        return productRepository.findAll();
    }

    private static String stockKey(Long productId) {
        return "stock:product:" + productId;
    }
    public void releaseStock(Long productId, Integer quantity) {
        if (quantity == null || quantity <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Quantity must be positive");
        }
        RAtomicLong stockCounter = redissonClient.getAtomicLong(stockKey(productId));
        if (!stockCounter.isExists()) {
            initialiseStock(getProductById(productId));
            return;
        }
        stockCounter.addAndGet(quantity);
    }
}