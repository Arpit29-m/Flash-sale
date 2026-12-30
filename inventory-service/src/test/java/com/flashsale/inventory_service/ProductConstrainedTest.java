package com.flashsale.inventory_service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ProductConstraintTest extends AbstractInventoryIT {

    @Autowired private JdbcTemplate jdbc;

    private int createStatus(String price, String stock) throws Exception {
        String name = "con-" + UUID.randomUUID();
        int code = mockMvc.perform(adminPost("/api/inventory/create")
                        .param("name", name).param("price", price).param("stock", stock))
                .andReturn().getResponse().getStatus();
        trackByName(name);
        return code;
    }

    private String column(String name) {
        return jdbc.queryForObject("""
                select data_type || ':' || is_nullable from information_schema.columns
                where table_schema = 'public' and table_name = 'products' and column_name = ?
                """, String.class, name);
    }

    @Test
    void negativePriceIsRejected() throws Exception {
        assertEquals(400, createStatus("-1", "1"));
    }

    @Test
    void negativeStockIsRejected() throws Exception {
        assertEquals(400, createStatus("10", "-1"));
    }

    @Test
    void priceWithThreeDecimalsIsRejected() throws Exception {
        assertEquals(400, createStatus("10.005", "1"));
    }

    @Test
    void missingProductIsNotFound() throws Exception {
        mockMvc.perform(get("/api/inventory/{id}", 999_999_999L))
                .andExpect(status().isNotFound());
    }

    @Test
    void productColumnsAreExactAndNotNull() {
        assertEquals("numeric:NO", column("price"));
        assertEquals("integer:NO", column("stock"));
        assertEquals("character varying:NO", column("name"));
    }
}