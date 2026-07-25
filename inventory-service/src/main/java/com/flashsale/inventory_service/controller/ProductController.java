package com.flashsale.inventory_service.controller;

import com.flashsale.inventory_service.model.Product;
import com.flashsale.inventory_service.service.ProductService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/inventory")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }
    @GetMapping("/{productId}")
    public Product getProduct(@PathVariable Long productId) {
        return productService.getProductById(productId);
    }
    @PostMapping("/check")
    public String checkStock() {
        return "Awaiting Phase 2 Redis RAM Stock Verification";
    }
    @PostMapping("/reserve")
    public String reserveStock() {
        return "Awaiting Phase 2 Redisson Distributed Lock Allocation";
    }
}
