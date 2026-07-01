package com.sportbet.slot.reel.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.slot.reel.domain.vo.ReelSpinResultVO;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
public class ReelSlotIdempotentService {

    private static final String PREFIX = "slot:reel:spin:idempotent:";

    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;

    public ReelSlotIdempotentService(StringRedisTemplate stringRedisTemplate, ObjectMapper objectMapper) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.objectMapper = objectMapper;
    }

    public ReelSpinResultVO getCached(Long userId, String idempotentKey) {
        if (idempotentKey == null || idempotentKey.isBlank()) {
            return null;
        }
        String json = stringRedisTemplate.opsForValue().get(key(userId, idempotentKey));
        if (json == null) {
            return null;
        }
        try {
            return objectMapper.readValue(json, ReelSpinResultVO.class);
        } catch (JsonProcessingException ex) {
            return null;
        }
    }

    public void cache(Long userId, String idempotentKey, ReelSpinResultVO result) {
        if (idempotentKey == null || idempotentKey.isBlank()) {
            return;
        }
        try {
            stringRedisTemplate.opsForValue().set(
                    key(userId, idempotentKey),
                    objectMapper.writeValueAsString(result),
                    30,
                    TimeUnit.MINUTES);
        } catch (JsonProcessingException ignored) {
            // ignore cache failure
        }
    }

    private String key(Long userId, String idempotentKey) {
        return PREFIX + userId + ":" + idempotentKey;
    }
}
