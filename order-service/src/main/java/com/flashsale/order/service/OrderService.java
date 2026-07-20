package com.flashsale.order.service;

import com.flashsale.order.dto.ProductResponse;
import com.flashsale.order.model.Order;
import com.flashsale.order.repository.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class OrderService {
    private final OrderRepository orderRepository;
    private final RestClient restClient;
    public OrderService(OrderRepository orderRepository){
        this.orderRepository=orderRepository;
        this.restClient=RestClient.builder().baseUrl("http://localhost:8080").build();
    }
    public Order placeoOrder(Long productId,Integer quantity){
        ProductResponse product=restClient.get().uri("/api/inventory/{id}", productId).retrieve().body(ProductResponse.class);
        if(product==null) throw new RuntimeException("No Product left");
        if(product.getStock()<quantity) throw new RuntimeException("sufficient stock isn't left");
        restClient.put()
                .uri("/api/inventory/{id}/reduce?quantity={q}", productId, quantity)
                .retrieve()
                .toBodilessEntity();
        double totalPrice=product.getPrice()*quantity;
        Order newOrder=new Order(productId,quantity,totalPrice);
        return orderRepository.save(newOrder);
    }
}
