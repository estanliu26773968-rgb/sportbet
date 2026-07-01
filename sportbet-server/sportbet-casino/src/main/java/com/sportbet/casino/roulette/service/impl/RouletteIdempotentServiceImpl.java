package com.sportbet.casino.roulette.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.casino.roulette.domain.vo.RlSpinResultVO;
import com.sportbet.casino.roulette.service.RouletteIdempotentService;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
public class RouletteIdempotentServiceImpl implements RouletteIdempotentService {

    private static final String PLACE_PREFIX = "roulette:place:idempotent:";

    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;

    public RouletteIdempotentServiceImpl(StringRedisTemplate stringRedisTemplate, ObjectMapper objectMapper) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public RlSpinResultVO getCached(Long userId, String idempotentKey) {
        if (idempotentKey == null || idempotentKey.isBlank()) {
            return null;
        }
        String json = stringRedisTemplate.opsForValue().get(placeKey(userId, idempotentKey));
        if (json == null) {
            return null;
        }
        try {
            return objectMapper.readValue(json, RlSpinResultVO.class);
        } catch (JsonProcessingException ex) {
            return null;
        }
    }

    @Override
    public void cache(Long userId, String idempotentKey, RlSpinResultVO result) {
        if (idempotentKey == null || idempotentKey.isBlank()) {
            return;
        }
        try {
            stringRedisTemplate.opsForValue().set(
                    placeKey(userId, idempotentKey),
                    objectMapper.writeValueAsString(result),
                    30,
                    TimeUnit.MINUTES);
        } catch (JsonProcessingException ignored) {
            // ignore cache failure
        }
    }

    private String placeKey(Long userId, String idempotentKey) {
        return PLACE_PREFIX + userId + ":" + idempotentKey;
    }
}
