package com.flashsale.inventory_service.controller;

import com.flashsale.inventory_service.model.Product;
import com.flashsale.inventory_service.repository.ProductRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/inventory")
public class ProductController {
    private final ProductRepository productRepository;
    private ProductController(ProductRepository productRepository){
        this.productRepository=productRepository;
    }
    @GetMapping
    public List<Product>getAllProducts(){
        return productRepository.findAll();
    }
    @GetMapping("/{id}")
    public Product getProductsById(@PathVariable Long id){
        return productRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Product not found with id: " + id));
    }
}
