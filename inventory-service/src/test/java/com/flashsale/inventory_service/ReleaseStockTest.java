package com.flashsale.inventory_service;

import com.flashsale.inventory_service.model.Product;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ReleaseStockTest extends AbstractInventoryIT {

    private static MockHttpServletRequestBuilder params(MockHttpServletRequestBuilder request,
                                                        Product product, int quantity) {
        return request.param("productId", product.getId().toString())
                .param("quantity", String.valueOf(quantity));
    }

    @Test
    void releaseRestoresStock() throws Exception {
        Product product = newProduct(10);
        productService.reserveStock(product.getId(), 3);

        mockMvc.perform(params(adminPost("/api/inventory/release"), product, 3))
                .andExpect(status().isOk());

        assertEquals(10, redisStock(product.getId()));
    }

    @Test
    void releaseWithoutKeyIsRejected() throws Exception {
        Product product = newProduct(10);

        mockMvc.perform(params(post("/api/inventory/release"), product, 3))
                .andExpect(status().isUnauthorized());

        assertEquals(10, redisStock(product.getId()));
    }

    @Test
    void nonPositiveReleaseIsRejected() throws Exception {
        Product product = newProduct(10);

        mockMvc.perform(params(adminPost("/api/inventory/release"), product, -5))
                .andExpect(status().isBadRequest());

        assertEquals(10, redisStock(product.getId()));
    }

    @Test
    void releaseOnALostKeyDoesNotInflateStock() throws Exception {
        Product product = newProduct(10);
        redissonClient.getAtomicLong("stock:product:" + product.getId()).delete();

        mockMvc.perform(params(adminPost("/api/inventory/release"), product, 3))
                .andExpect(status().isOk());

        assertEquals(10, redisStock(product.getId()));
    }

    @Test
    void outOfStockReturnsConflict() throws Exception {
        Product product = newProduct(1);

        mockMvc.perform(params(adminPost("/api/inventory/reserve"), product, 2))
                .andExpect(status().isConflict());

        assertEquals(1, redisStock(product.getId()));
    }
}