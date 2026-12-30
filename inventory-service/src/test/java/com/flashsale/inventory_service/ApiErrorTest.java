package com.flashsale.inventory_service;

import com.flashsale.inventory_service.model.Product;
import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ApiErrorTest extends AbstractInventoryIT {

    @Test
    void outOfStockExplainsTheConflict() throws Exception {
        Product product = newProduct(1);

        mockMvc.perform(adminPost("/api/inventory/reserve")
                        .param("productId", product.getId().toString())
                        .param("quantity", "2"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Insufficient stock for product " + product.getId()));
    }

    @Test
    void missingProductExplainsTheError() throws Exception {
        mockMvc.perform(get("/api/inventory/{id}", 999_999_999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("No product found"));
    }

    @Test
    void checkIsARead() throws Exception {
        Product product = newProduct(5);

        mockMvc.perform(get("/api/inventory/check").param("productId", product.getId().toString()))
                .andExpect(status().isOk());
    }
}