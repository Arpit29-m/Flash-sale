package com.flashsale.inventory_service.config;

import com.flashsale.inventory_service.model.Product;
import com.flashsale.inventory_service.repository.ProductRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DataSetup implements CommandLineRunner {
    private final ProductRepository productRepository;
    public DataSetup(ProductRepository productRepository){
        this.productRepository=productRepository;
    }
    @Override
    public void run(String... args) throws Exception{
        if (productRepository.count() == 0) {
            System.out.println("Database is empty! Seeding dummy products for the flash sale");

            productRepository.save(new Product("iPhone 15 Pro (Flash Sale Edition)", 9999.99, 10));
            productRepository.save(new Product("Gaming Laptop", 64999.00, 5));
            productRepository.save(new Product("Wireless Earbuds", 449.99, 50));

            System.out.println("Dummy products saved to PostgreSQL! ");
        } else {
            System.out.println(" Database already has data. Skipping seeding.");
        }
    }
}
