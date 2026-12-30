package com.flashsale.inventory_service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RedisConfigTest extends AbstractInventoryIT {

    @Test
    void redissonUsesTheSpringRedisAddress() {
        assertEquals("redis://localhost:6379",
                redissonClient.getConfig().useSingleServer().getAddress());
    }
}