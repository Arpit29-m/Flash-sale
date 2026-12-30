package com.flashsale.inventory_service.repository;

import com.flashsale.inventory_service.model.ProcessedOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProcessedOrderRepository extends JpaRepository<ProcessedOrder, String> {

    @Modifying
    @Query(value = "insert into processed_orders (order_id) values (:orderId) on conflict do nothing",
            nativeQuery = true)
    int claim(@Param("orderId") String orderId);
}