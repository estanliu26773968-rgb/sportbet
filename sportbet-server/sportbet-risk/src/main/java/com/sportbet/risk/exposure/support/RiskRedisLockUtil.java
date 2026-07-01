package com.sportbet.risk.exposure.support;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.UUID;

@Component
public class RiskRedisLockUtil {

    private static final String LOCK_PREFIX = "risk:lock:";

    private final StringRedisTemplate stringRedisTemplate;

    public RiskRedisLockUtil(StringRedisTemplate stringRedisTemplate) {
        this.stringRedisTemplate = stringRedisTemplate;
    }

    public String tryLock(String key, long expireSeconds) {
        String lockKey = LOCK_PREFIX + key;
        String token = UUID.randomUUID().toString();
        Boolean acquired = stringRedisTemplate.opsForValue()
                .setIfAbsent(lockKey, token, Duration.ofSeconds(expireSeconds));
        return Boolean.TRUE.equals(acquired) ? token : null;
    }

    public void unlock(String key, String token) {
        if (token == null) {
            return;
        }
        String lockKey = LOCK_PREFIX + key;
        String current = stringRedisTemplate.opsForValue().get(lockKey);
        if (token.equals(current)) {
            stringRedisTemplate.delete(lockKey);
        }
    }
}
