package com.sportbet.sportsbook.parlay.support;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.common.tenant.TenantContext;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Component
public class ParlayCartStore {

    private static final String CART_PREFIX = "sportsbook:parlay:cart:";
    private static final long TTL_MINUTES = 120;

    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;

    public ParlayCartStore(StringRedisTemplate stringRedisTemplate, ObjectMapper objectMapper) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.objectMapper = objectMapper;
    }

    public List<ParlayCartLeg> getCart(Long userId) {
        String json = stringRedisTemplate.opsForValue().get(cartKey(userId));
        if (json == null || json.isBlank()) {
            return new ArrayList<>();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<>() {
            });
        } catch (Exception ex) {
            return new ArrayList<>();
        }
    }

    public void saveCart(Long userId, List<ParlayCartLeg> legs) {
        try {
            stringRedisTemplate.opsForValue().set(
                    cartKey(userId),
                    objectMapper.writeValueAsString(legs),
                    TTL_MINUTES,
                    TimeUnit.MINUTES);
        } catch (Exception ignored) {
            // ignore cache failure
        }
    }

    public void clearCart(Long userId) {
        stringRedisTemplate.delete(cartKey(userId));
    }

    private String cartKey(Long userId) {
        return CART_PREFIX + TenantContext.getTenantId() + ":" + userId;
    }
}
