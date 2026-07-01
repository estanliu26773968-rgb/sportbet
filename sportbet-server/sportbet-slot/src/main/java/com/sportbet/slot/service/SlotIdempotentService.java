package com.sportbet.slot.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.slot.domain.vo.SpinResultVO;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
public class SlotIdempotentService {

    private static final String SPIN_PREFIX = "slot:spin:idempotent:";

    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;

    public SlotIdempotentService(StringRedisTemplate stringRedisTemplate, ObjectMapper objectMapper) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.objectMapper = objectMapper;
    }

    public SpinResultVO getCachedSpin(Long userId, String idempotentKey) {
        if (idempotentKey == null || idempotentKey.isBlank()) {
            return null;
        }
        String json = stringRedisTemplate.opsForValue().get(spinKey(userId, idempotentKey));
        if (json == null) {
            return null;
        }
        try {
            return objectMapper.readValue(json, SpinResultVO.class);
        } catch (JsonProcessingException ex) {
            return null;
        }
    }

    public void cacheSpin(Long userId, String idempotentKey, SpinResultVO result) {
        if (idempotentKey == null || idempotentKey.isBlank()) {
            return;
        }
        try {
            stringRedisTemplate.opsForValue().set(
                    spinKey(userId, idempotentKey),
                    objectMapper.writeValueAsString(result),
                    30,
                    TimeUnit.MINUTES);
        } catch (JsonProcessingException ignored) {
            // ignore cache failure
        }
    }

    private String spinKey(Long userId, String idempotentKey) {
        return SPIN_PREFIX + userId + ":" + idempotentKey;
    }
}
