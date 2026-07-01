package com.sportbet.casino.baccarat.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.casino.baccarat.vo.BaccaratBetCreateVO;
import com.sportbet.casino.baccarat.service.BaccaratIdempotentService;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
public class BaccaratIdempotentServiceImpl implements BaccaratIdempotentService {

    private static final String BET_PREFIX = "baccarat:bet:idempotent:";

    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;

    public BaccaratIdempotentServiceImpl(StringRedisTemplate stringRedisTemplate, ObjectMapper objectMapper) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public BaccaratBetCreateVO getCachedBet(Long userId, String idempotentKey) {
        if (idempotentKey == null || idempotentKey.isBlank()) {
            return null;
        }
        String json = stringRedisTemplate.opsForValue().get(betKey(userId, idempotentKey));
        if (json == null) {
            return null;
        }
        try {
            return objectMapper.readValue(json, BaccaratBetCreateVO.class);
        } catch (JsonProcessingException ex) {
            return null;
        }
    }

    @Override
    public void cacheBet(Long userId, String idempotentKey, BaccaratBetCreateVO result) {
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
