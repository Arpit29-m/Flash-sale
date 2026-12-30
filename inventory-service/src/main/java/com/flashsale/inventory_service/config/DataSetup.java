package com.flashsale.inventory_service.config;

import com.flashsale.inventory_service.model.Product;
import com.flashsale.inventory_service.repository.ProductRepository;
import com.flashsale.inventory_service.service.ProductService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class DataSetup implements CommandLineRunner {
    private final ProductRepository productRepository;
    private final ProductService productService;

    public DataSetup(ProductRepository productRepository, ProductService productService) {
        this.productRepository = productRepository;
        this.productService = productService;
    }

    @Override
    public void run(String... args) throws Exception {
        if (productRepository.count() == 0) {
            productRepository.save(new Product("iPhone 15 Pro (Flash Sale Edition)", new BigDecimal("9999.99"), 10));
            productRepository.save(new Product("Gaming Laptop", new BigDecimal("64999.00"), 5));
            productRepository.save(new Product("Wireless Earbuds", new BigDecimal("449.99"), 50));
        }
        productRepository.findAll().forEach(productService::initialiseStock);
    }
}