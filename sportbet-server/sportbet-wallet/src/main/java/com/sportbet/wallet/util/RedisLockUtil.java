package com.sportbet.wallet.util;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Component
public class RedisLockUtil {

    private static final String LOCK_PREFIX = "wallet:lock:";

    private final StringRedisTemplate stringRedisTemplate;

    public RedisLockUtil(StringRedisTemplate stringRedisTemplate) {
        this.stringRedisTemplate = stringRedisTemplate;
    }

    public String tryLock(String key, long expireSeconds) {
        String lockKey = LOCK_PREFIX + key;
        String token = UUID.randomUUID().toString();
        Boolean acquired = stringRedisTemplate.opsForValue()
                .setIfAbsent(lockKey, token, Duration.ofSeconds(expireSeconds));
        return Boolean.TRUE.equals(acquired) ? token : null;
    }

    /**
     * Retry lock acquisition with 50–100ms jitter between attempts.
     */
    public String tryLockWithRetry(String key, long expireSeconds, int maxRetries) {
        for (int attempt = 0; attempt <= maxRetries; attempt++) {
            String token = tryLock(key, expireSeconds);
            if (token != null) {
                return token;
            }
            if (attempt < maxRetries) {
                sleepJitter();
            }
        }
        return null;
    }

    public void unlock(String key, String token) {
        String lockKey = LOCK_PREFIX + key;
        String current = stringRedisTemplate.opsForValue().get(lockKey);
        if (token != null && token.equals(current)) {
            stringRedisTemplate.delete(lockKey);
        }
    }

    private static void sleepJitter() {
        try {
            Thread.sleep(50L + ThreadLocalRandom.current().nextInt(51));
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }
}
