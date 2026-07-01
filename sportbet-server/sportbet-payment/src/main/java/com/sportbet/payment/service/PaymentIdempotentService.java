package com.sportbet.payment.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.payment.domain.vo.RechargeCreateVO;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
public class PaymentIdempotentService {

    private static final String RECHARGE_PREFIX = "payment:recharge:idempotent:";

    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;

    public PaymentIdempotentService(StringRedisTemplate stringRedisTemplate, ObjectMapper objectMapper) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.objectMapper = objectMapper;
    }

    public RechargeCreateVO getCachedRecharge(Long userId, String idempotentKey) {
        if (idempotentKey == null || idempotentKey.isBlank()) {
            return null;
        }
        String json = stringRedisTemplate.opsForValue().get(rechargeKey(userId, idempotentKey));
        if (json == null) {
            return null;
        }
        try {
            return objectMapper.readValue(json, RechargeCreateVO.class);
        } catch (JsonProcessingException ex) {
            return null;
        }
    }

    public void cacheRecharge(Long userId, String idempotentKey, RechargeCreateVO result) {
        if (idempotentKey == null || idempotentKey.isBlank()) {
            return;
        }
        try {
            stringRedisTemplate.opsForValue().set(
                    rechargeKey(userId, idempotentKey),
                    objectMapper.writeValueAsString(result),
                    30,
                    TimeUnit.MINUTES);
        } catch (JsonProcessingException ignored) {
            // ignore cache failure
        }
    }

    private String rechargeKey(Long userId, String idempotentKey) {
        return RECHARGE_PREFIX + userId + ":" + idempotentKey;
    }
}
