package com.flashsale.order;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;


import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class OrderQuantityTest extends AbstractOrderIT {

    @ParameterizedTest
    @ValueSource(ints = {0, -5})
    void nonPositiveQuantityIsRejectedBeforeAnySideEffect(int quantity) throws Exception {
        mockMvc.perform(post("/api/orders/place")
                        .param("productId", "1")
                        .param("quantity", String.valueOf(quantity)))
                .andExpect(status().isBadRequest());

        verify(kafkaTemplate, never()).send(anyString(), anyString(), anyString());;
    }
}