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
    public String checkStock(@RequestParam Long productId) {
        Integer stock = productService.checkStock(productId);
        return "Current stock in Redis RAM for product " + productId + " is: " + stock;
    }
    @GetMapping("/products")
    public java.util.List<Product> getAllProducts() {
        return productService.getAllProducts();
    }

    @PostMapping("/reserve")
    public String reserveStock(@RequestParam Long productId, @RequestParam Integer quantity) {
        boolean success = productService.reserveStock(productId, quantity);
        if (success) {
            return "Stock successfully reserved in RAM! Quantity decremented by " + quantity;
        }
        return "Failed to reserve stock.";
    }

    // Foolproof creation endpoint using Query Parameters (No JSON body required)
    @PostMapping("/create")
    public Product createProduct(
            @RequestParam String name,
            @RequestParam java.math.BigDecimal price,
            @RequestParam Integer stock) {
        Product product = new Product();
        product.setName(name);
        product.setPrice(price);
        product.setStock(stock);
        return productService.createProduct(product);
    }
    @PostMapping("/release")
    public String releaseStock(@RequestParam Long productId, @RequestParam Integer quantity) {
        productService.releaseStock(productId, quantity);
        return "Stock released";
    }
}