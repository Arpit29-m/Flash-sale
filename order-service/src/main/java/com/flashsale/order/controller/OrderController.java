package com.flashsale.order.controller;

import com.flashsale.order.model.Order;
import com.flashsale.order.service.OrderService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private final OrderService orderService;
    public OrderController(OrderService orderService){
        this.orderService=orderService;
    }
    @GetMapping("/place")
    public Order createOrder(@RequestParam Long productId,@RequestParam Integer quantity){
        return orderService.placeoOrder(productId,quantity);
    }
}
