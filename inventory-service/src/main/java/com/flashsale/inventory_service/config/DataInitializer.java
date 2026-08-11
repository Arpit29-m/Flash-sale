package com.flashsale.inventory_service.config;

import com.flashsale.inventory_service.model.Product;
import com.flashsale.inventory_service.repository.ProductRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DataInitializer {

    @Bean
    public CommandLineRunner initDatabase(ProductRepository repository) {
        return args -> {
            if (repository.count() == 0) {
                Product product = new Product();
                product.setName("iPhone Flash Sale Edition");
                product.setPrice(999.00);
                product.setStock(100);

                Product savedProduct = repository.save(product);
                System.out.println("✅ Database Seeded! Created Product with ID: " + savedProduct.getId());
            }
        };
    }
}
