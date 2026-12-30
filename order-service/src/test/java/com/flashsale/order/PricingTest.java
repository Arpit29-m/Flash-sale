package com.flashsale.order;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PricingTest extends AbstractOrderIT {

    @Autowired private JdbcTemplate jdbc;

    @BeforeEach
    void resetStub() {
        RESERVE_CALLS.set(0);
    }

    @Test
    void totalUsesTheRealProductPrice() throws Exception {
        mockMvc.perform(post("/api/orders/place").param("productId", "1").param("quantity", "3"))
                .andExpect(status().isOk());

        ArgumentCaptor<String> event = ArgumentCaptor.forClass(String.class);
        verify(kafkaTemplate).send(eq("flashsale-orders"), anyString(), event.capture());
        assertTrue(event.getValue().contains("\"totalPrice\":29999.97"), event.getValue());
    }

    @Test
    void missingProductIsNeitherReservedNorPublished() throws Exception {
        mockMvc.perform(post("/api/orders/place").param("productId", "999").param("quantity", "1"))
                .andExpect(status().isNotFound());

        assertEquals(0, RESERVE_CALLS.get());
        verifyNoInteractions(kafkaTemplate);
    }

    @Test
    void orderTotalColumnIsExactDecimal() {
        assertEquals("numeric", jdbc.queryForObject("""
                select data_type from information_schema.columns
                where table_schema = 'public' and table_name = 'orders' and column_name = 'total_price'
                """, String.class));
    }
}