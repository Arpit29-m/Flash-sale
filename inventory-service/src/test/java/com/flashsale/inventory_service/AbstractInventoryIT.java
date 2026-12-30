package com.flashsale.inventory_service;

import com.flashsale.inventory_service.model.Product;
import com.flashsale.inventory_service.repository.ProductRepository;
import com.flashsale.inventory_service.service.ProductService;
import org.junit.jupiter.api.AfterEach;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@SpringBootTest
@AutoConfigureMockMvc
public abstract class AbstractInventoryIT {

    @Autowired protected MockMvc mockMvc;
    @Autowired protected ProductService productService;
    @Autowired protected ProductRepository productRepository;
    @Autowired protected RedissonClient redissonClient;

    private final List<Long> createdIds = new ArrayList<>();

    protected Product newProduct(int stock) {
        Product saved = productService.createProduct(new Product("test-product", new BigDecimal("100.00")
                , stock));
        createdIds.add(saved.getId());
        return saved;
    }

    protected long redisStock(Long productId) {
        return redissonClient.getAtomicLong("stock:product:" + productId).get();
    }

    @AfterEach
    void removeTestProducts() {
        for (Long id : createdIds) {
            redissonClient.getAtomicLong("stock:product:" + id).delete();
            productRepository.deleteById(id);
        }
        createdIds.clear();
    }
    protected static final String ADMIN_KEY = "test-admin-key-0123456789";

    protected MockHttpServletRequestBuilder adminPost(String url) {
        return MockMvcRequestBuilders.post(url).header("X-Admin-Key", ADMIN_KEY);
    }

    protected void trackByName(String name) {
        productRepository.findAll().stream()
                .filter(p -> name.equals(p.getName()))
                .forEach(p -> createdIds.add(p.getId()));
    }
}