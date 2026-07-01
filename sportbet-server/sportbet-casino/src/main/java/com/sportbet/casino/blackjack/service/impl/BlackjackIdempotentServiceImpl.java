package com.sportbet.casino.blackjack.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.casino.blackjack.domain.vo.BjGameStateVO;
import com.sportbet.casino.blackjack.service.BlackjackIdempotentService;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
public class BlackjackIdempotentServiceImpl implements BlackjackIdempotentService {

    private static final String START_PREFIX = "blackjack:start:idempotent:";
    private static final String ACTION_PREFIX = "blackjack:action:idempotent:";

    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;

    public BlackjackIdempotentServiceImpl(StringRedisTemplate stringRedisTemplate, ObjectMapper objectMapper) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public BjGameStateVO getCachedStart(Long userId, String idempotentKey) {
        return readCache(startKey(userId, idempotentKey));
    }

    @Override
    public void cacheStart(Long userId, String idempotentKey, BjGameStateVO result) {
        writeCache(startKey(userId, idempotentKey), result);
    }

    @Override
    public BjGameStateVO getCachedAction(Long userId, String orderNo, String idempotentKey) {
        return readCache(actionKey(userId, orderNo, idempotentKey));
    }

    @Override
    public void cacheAction(Long userId, String orderNo, String idempotentKey, BjGameStateVO result) {
        writeCache(actionKey(userId, orderNo, idempotentKey), result);
    }

    private BjGameStateVO readCache(String key) {
        String json = stringRedisTemplate.opsForValue().get(key);
        if (json == null) {
            return null;
        }
        try {
            return objectMapper.readValue(json, BjGameStateVO.class);
        } catch (JsonProcessingException ex) {
            return null;
        }
    }

    private void writeCache(String key, BjGameStateVO result) {
        try {
            stringRedisTemplate.opsForValue().set(key, objectMapper.writeValueAsString(result), 30, TimeUnit.MINUTES);
        } catch (JsonProcessingException ignored) {
            // ignore cache failure
        }
    }

    private String startKey(Long userId, String idempotentKey) {
        return START_PREFIX + userId + ":" + idempotentKey;
    }

    private String actionKey(Long userId, String orderNo, String idempotentKey) {
        return ACTION_PREFIX + userId + ":" + orderNo + ":" + idempotentKey;
    }
}
