package com.flashsale.order;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class OrderFailureTest extends AbstractOrderIT {

    private ResultActions placeOrder() throws Exception {
        return mockMvc.perform(post("/api/orders/place").param("productId", "1").param("quantity", "2"));
    }

    @Test
    void outOfStockReturnsConflictAndPublishesNothing() throws Exception {
        reserveStatus = 409;

        placeOrder().andExpect(status().isConflict());

        verifyNoInteractions(kafkaTemplate);
    }

    @Test
    void failedPublishReleasesTheStock() throws Exception {
        doReturn(CompletableFuture.failedFuture(new RuntimeException("broker down")))
                .when(kafkaTemplate).send(anyString(), anyString(), anyString());

        placeOrder().andExpect(status().isServiceUnavailable());

        assertEquals(1, RELEASE_CALLS.get());
    }

    @Test
    void sendThatThrowsReleasesTheStock() throws Exception {
        doThrow(new RuntimeException("no metadata"))
                .when(kafkaTemplate).send(anyString(), anyString(), anyString());

        placeOrder().andExpect(status().isServiceUnavailable());

        assertEquals(1, RELEASE_CALLS.get());
    }

    @Test
    void slowInventoryTimesOutWithoutPublishing() throws Exception {
        reserveDelayMillis = 1500;

        placeOrder().andExpect(status().isServiceUnavailable());

        verifyNoInteractions(kafkaTemplate);
    }
}