package com.flashsale.inventory_service.service;

import com.flashsale.inventory_service.model.Product;
import com.flashsale.inventory_service.repository.ProductRepository;
import org.springframework.stereotype.Service;

@Service
public class ProductService {
    private final ProductRepository productRepository;
    public ProductService(ProductRepository productRepository){
        this.productRepository=productRepository;
    }
    public Product getProductById(Long id){
        return productRepository.findById(id).orElseThrow(()->new RuntimeException("No product found"));
    }
    public void reduceStock(Long productId,Integer quantity){
        Product product=getProductById(productId);
        if(product.getStock()<quantity) throw new RuntimeException("Not enough stocks"+product.getName());
        product.setStock(product.getStock()-quantity);
        productRepository.save(product);
    }
}
