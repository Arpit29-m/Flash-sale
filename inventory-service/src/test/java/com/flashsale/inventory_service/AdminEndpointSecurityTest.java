package com.flashsale.inventory_service;

import com.flashsale.inventory_service.model.Product;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AdminEndpointSecurityTest extends AbstractInventoryIT {

    private static MockHttpServletRequestBuilder reserve(MockHttpServletRequestBuilder request, Long id) {
        return request.param("productId", id.toString()).param("quantity", "1");
    }

    @Test
    void reserveWithoutKeyIsRejected() throws Exception {
        Product product = newProduct(10);

        mockMvc.perform(reserve(post("/api/inventory/reserve"), product.getId()))
                .andExpect(status().isUnauthorized());

        assertEquals(10, redisStock(product.getId()));
    }

    @Test
    void reserveWithWrongKeyIsRejected() throws Exception {
        Product product = newProduct(10);

        mockMvc.perform(reserve(post("/api/inventory/reserve"), product.getId())
                        .header("X-Admin-Key", "wrong-key"))
                .andExpect(status().isUnauthorized());

        assertEquals(10, redisStock(product.getId()));
    }

    @Test
    void createWithoutKeyIsRejected() throws Exception {
        String name = "sec-" + UUID.randomUUID();

        int code = mockMvc.perform(post("/api/inventory/create")
                        .param("name", name).param("price", "10").param("stock", "1"))
                .andReturn().getResponse().getStatus();
        trackByName(name);

        assertEquals(401, code);
    }

    @Test
    void createWithKeyWorks() throws Exception {
        String name = "sec-" + UUID.randomUUID();

        int code = mockMvc.perform(adminPost("/api/inventory/create")
                        .param("name", name).param("price", "10").param("stock", "1"))
                .andReturn().getResponse().getStatus();
        trackByName(name);

        assertEquals(200, code);
    }

    @Test
    void readingAProductNeedsNoKey() throws Exception {
        Product product = newProduct(10);

        mockMvc.perform(get("/api/inventory/{id}", product.getId()))
                .andExpect(status().isOk());
    }
}