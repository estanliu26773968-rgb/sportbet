package com.sportbet.casino.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.casino.domain.vo.CasinoBetCreateVO;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
public class CasinoIdempotentService {

    private static final String BET_PREFIX = "casino:bet:idempotent:";

    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;

    public CasinoIdempotentService(StringRedisTemplate stringRedisTemplate, ObjectMapper objectMapper) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.objectMapper = objectMapper;
    }

    public CasinoBetCreateVO getCachedBet(Long userId, String idempotentKey) {
        if (idempotentKey == null || idempotentKey.isBlank()) {
            return null;
        }
        String json = stringRedisTemplate.opsForValue().get(betKey(userId, idempotentKey));
        if (json == null) {
            return null;
        }
        try {
            return objectMapper.readValue(json, CasinoBetCreateVO.class);
        } catch (JsonProcessingException ex) {
            return null;
        }
    }

    public void cacheBet(Long userId, String idempotentKey, CasinoBetCreateVO result) {
        if (idempotentKey == null || idempotentKey.isBlank()) {
            return;
        }
        try {
            stringRedisTemplate.opsForValue().set(
                    betKey(userId, idempotentKey),
                    objectMapper.writeValueAsString(result),
                    30,
                    TimeUnit.MINUTES);
        } catch (JsonProcessingException ignored) {
            // ignore cache failure
        }
    }

    private String betKey(Long userId, String idempotentKey) {
        return BET_PREFIX + userId + ":" + idempotentKey;
    }
}
