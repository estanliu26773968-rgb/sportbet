package com.sportbet.agent.service;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
public class AgentIdempotentService {

    private static final String SETTLEMENT_PREFIX = "agent:settlement:match:";
    private static final String COMMISSION_PREFIX = "agent:commission:";

    private final StringRedisTemplate stringRedisTemplate;

    public AgentIdempotentService(StringRedisTemplate stringRedisTemplate) {
        this.stringRedisTemplate = stringRedisTemplate;
    }

    public boolean isMatchProcessed(Long matchId) {
        return Boolean.TRUE.equals(stringRedisTemplate.hasKey(SETTLEMENT_PREFIX + matchId));
    }

    public void markMatchProcessed(Long matchId) {
        stringRedisTemplate.opsForValue().set(SETTLEMENT_PREFIX + matchId, "1", 7, TimeUnit.DAYS);
    }

    public boolean isCommissionProcessed(String commissionNo) {
        return Boolean.TRUE.equals(stringRedisTemplate.hasKey(COMMISSION_PREFIX + commissionNo));
    }

    public void markCommissionProcessed(String commissionNo) {
        stringRedisTemplate.opsForValue().set(COMMISSION_PREFIX + commissionNo, "1", 7, TimeUnit.DAYS);
    }
}
