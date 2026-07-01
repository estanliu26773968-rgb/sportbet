package com.sportbet.lottery.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.lottery.domain.vo.BetCreateVO;
import com.sportbet.lottery.domain.vo.ChaseCreateVO;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
public class LotteryIdempotentService {

    private static final String BET_PREFIX = "lottery:bet:idempotent:";
    private static final String CHASE_PREFIX = "lottery:chase:idempotent:";
    private static final String CALLBACK_PREFIX = "lottery:callback:";

    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;

    public LotteryIdempotentService(StringRedisTemplate stringRedisTemplate, ObjectMapper objectMapper) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.objectMapper = objectMapper;
    }

    public BetCreateVO getCachedBet(Long userId, String idempotentKey) {
        return readCache(betKey(userId, idempotentKey), BetCreateVO.class);
    }

    public void cacheBet(Long userId, String idempotentKey, BetCreateVO result) {
        writeCache(betKey(userId, idempotentKey), result);
    }

    public ChaseCreateVO getCachedChase(Long userId, String idempotentKey) {
        return readCache(chaseKey(userId, idempotentKey), ChaseCreateVO.class);
    }

    public void cacheChase(Long userId, String idempotentKey, ChaseCreateVO result) {
        writeCache(chaseKey(userId, idempotentKey), result);
    }

    public boolean isCallbackProcessed(String callbackId) {
        Boolean exists = stringRedisTemplate.hasKey(CALLBACK_PREFIX + callbackId);
        return Boolean.TRUE.equals(exists);
    }

    public void markCallbackProcessed(String callbackId) {
        stringRedisTemplate.opsForValue().set(CALLBACK_PREFIX + callbackId, "1", 7, TimeUnit.DAYS);
    }

    private <T> T readCache(String key, Class<T> type) {
        String json = stringRedisTemplate.opsForValue().get(key);
        if (json == null) {
            return null;
        }
        try {
            return objectMapper.readValue(json, type);
        } catch (JsonProcessingException ex) {
            return null;
        }
    }

    private void writeCache(String key, Object value) {
        try {
            stringRedisTemplate.opsForValue().set(key, objectMapper.writeValueAsString(value), 30, TimeUnit.MINUTES);
        } catch (JsonProcessingException ignored) {
            // ignore cache failure
        }
    }

    private String betKey(Long userId, String idempotentKey) {
        return BET_PREFIX + userId + ":" + idempotentKey;
    }

    private String chaseKey(Long userId, String idempotentKey) {
        return CHASE_PREFIX + userId + ":" + idempotentKey;
    }
}
