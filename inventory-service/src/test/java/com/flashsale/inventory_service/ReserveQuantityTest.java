package com.flashsale.inventory_service;

import com.flashsale.inventory_service.model.Product;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ReserveQuantityTest extends AbstractInventoryIT {

    @ParameterizedTest
    @ValueSource(ints = {0, -5})
    void nonPositiveQuantityIsRejected(int quantity) throws Exception {
        Product product = newProduct(10);

        mockMvc.perform(post("/api/inventory/reserve")
                        .param("productId", product.getId().toString())
                        .param("quantity", String.valueOf(quantity)))
                .andExpect(status().isBadRequest());

        assertEquals(10, redisStock(product.getId()));
    }

    @Test
    void positiveQuantityReducesStock() throws Exception {
        Product product = newProduct(10);

        mockMvc.perform(post("/api/inventory/reserve")
                        .param("productId", product.getId().toString())
                        .param("quantity", "1"))
                .andExpect(status().isOk());

        assertEquals(9, redisStock(product.getId()));
    }
}