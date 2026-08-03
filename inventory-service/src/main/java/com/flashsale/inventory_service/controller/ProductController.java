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
        Integer stock=productService.checkStock(productId);
        return "Current stock is in redis"+productId+"is"+stock;
    }
    @PostMapping("/reserve")
    public String reserveStock(@RequestParam Long productId,@RequestParam Integer quantity) {
        boolean success= productService.reserveStock(productId,quantity);
        if(success){
            return "Done:"+quantity;
        }
        return "failed to Reserve Stock";
    }
}
