package com.sportbet.casino.dragontiger.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.casino.dragontiger.domain.vo.DtDealResultVO;
import com.sportbet.casino.dragontiger.service.DragonTigerIdempotentService;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
public class DragonTigerIdempotentServiceImpl implements DragonTigerIdempotentService {

    private static final String PLACE_PREFIX = "dragontiger:place:idempotent:";

    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;

    public DragonTigerIdempotentServiceImpl(StringRedisTemplate stringRedisTemplate, ObjectMapper objectMapper) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public DtDealResultVO getCached(Long userId, String idempotentKey) {
        if (idempotentKey == null || idempotentKey.isBlank()) {
            return null;
        }
        String json = stringRedisTemplate.opsForValue().get(placeKey(userId, idempotentKey));
        if (json == null) {
            return null;
        }
        try {
            return objectMapper.readValue(json, DtDealResultVO.class);
        } catch (JsonProcessingException ex) {
            return null;
        }
    }

    @Override
    public void cache(Long userId, String idempotentKey, DtDealResultVO result) {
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
