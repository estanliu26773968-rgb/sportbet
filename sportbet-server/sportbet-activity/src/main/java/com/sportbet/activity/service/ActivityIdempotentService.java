package com.sportbet.activity.service;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
public class ActivityIdempotentService {

    private static final String REWARD_PREFIX = "activity:reward:";
    private static final String TURNOVER_PREFIX = "activity:turnover:";
    private static final String PAYMENT_PREFIX = "activity:payment:";

    private final StringRedisTemplate stringRedisTemplate;

    public ActivityIdempotentService(StringRedisTemplate stringRedisTemplate) {
        this.stringRedisTemplate = stringRedisTemplate;
    }

    public boolean isRewardProcessed(String rewardNo) {
        return Boolean.TRUE.equals(stringRedisTemplate.hasKey(REWARD_PREFIX + rewardNo));
    }

    public void markRewardProcessed(String rewardNo) {
        stringRedisTemplate.opsForValue().set(REWARD_PREFIX + rewardNo, "1", 7, TimeUnit.DAYS);
    }

    public boolean isTurnoverProcessed(String bizRef) {
        return Boolean.TRUE.equals(stringRedisTemplate.hasKey(TURNOVER_PREFIX + bizRef));
    }

    public void markTurnoverProcessed(String bizRef) {
        stringRedisTemplate.opsForValue().set(TURNOVER_PREFIX + bizRef, "1", 3, TimeUnit.DAYS);
    }

    public boolean isPaymentProcessed(String orderNo) {
        return Boolean.TRUE.equals(stringRedisTemplate.hasKey(PAYMENT_PREFIX + orderNo));
    }

    public void markPaymentProcessed(String orderNo) {
        stringRedisTemplate.opsForValue().set(PAYMENT_PREFIX + orderNo, "1", 7, TimeUnit.DAYS);
    }
}
