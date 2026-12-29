package com.flashsale.order;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class OrderAdminKeyTest extends AbstractOrderIT {

    @Test
    void reservationCallCarriesTheAdminKey() throws Exception {
        mockMvc.perform(post("/api/orders/place").param("productId", "1").param("quantity", "1"))
                .andExpect(status().isOk());

        assertEquals("test-admin-key-0123456789", RECEIVED_ADMIN_KEY.get());
    }
}