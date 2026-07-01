package com.sportbet.wallet.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.wallet.domain.vo.LedgerResult;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
public class LedgerIdempotentService {

    private static final String IDEMPOTENT_PREFIX = "wallet:idempotent:";
    private static final Duration CACHE_TTL = Duration.ofDays(7);

    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;

    public LedgerIdempotentService(StringRedisTemplate stringRedisTemplate, ObjectMapper objectMapper) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.objectMapper = objectMapper;
    }

    public LedgerResult getCached(String idempotentKey) {
        String json = stringRedisTemplate.opsForValue().get(cacheKey(idempotentKey));
        if (json == null) {
            return null;
        }
        try {
            return objectMapper.readValue(json, LedgerResult.class);
        } catch (JsonProcessingException e) {
            return null;
        }
    }

    public void cache(String idempotentKey, LedgerResult result) {
        try {
            stringRedisTemplate.opsForValue().set(
                    cacheKey(idempotentKey),
                    objectMapper.writeValueAsString(result),
                    CACHE_TTL
            );
        } catch (JsonProcessingException ignored) {
            // Redis cache is auxiliary; DB is source of truth
        }
    }

    public boolean markProcessing(String idempotentKey) {
        return Boolean.TRUE.equals(stringRedisTemplate.opsForValue()
                .setIfAbsent(processingKey(idempotentKey), "1", Duration.ofMinutes(5)));
    }

    public void clearProcessing(String idempotentKey) {
        stringRedisTemplate.delete(processingKey(idempotentKey));
    }

    private String cacheKey(String idempotentKey) {
        return IDEMPOTENT_PREFIX + idempotentKey;
    }

    private String processingKey(String idempotentKey) {
        return IDEMPOTENT_PREFIX + "processing:" + idempotentKey;
    }
}
