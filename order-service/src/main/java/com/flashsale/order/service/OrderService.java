package com.flashsale.order.service;

import com.flashsale.order.model.Order;
import com.flashsale.order.repository.OrderRepository;
import org.springframework.stereotype.Service;

@Service
public class OrderService {
    private OrderRepository orderRepository;
    public OrderService(OrderRepository orderRepository){
        this.orderRepository=orderRepository;
    }
    public Order placeoOrder(Long productId,Integer quantity){
        double mockPrice=100.00;
        double totalPrice=mockPrice*quantity;
        Order newOrder=new Order(productId,quantity,totalPrice);
        return orderRepository.save(newOrder);
    }
}
