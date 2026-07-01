package com.sportbet.common.cache;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;

@Service
public class UnifiedCacheService {

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public UnifiedCacheService(StringRedisTemplate redisTemplate, ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    public <T> T getOrLoad(String key, long ttlSeconds, Class<T> type, Supplier<T> loader) {
        try {
            String cached = redisTemplate.opsForValue().get(key);
            if (cached != null) {
                return objectMapper.readValue(cached, type);
            }
        } catch (Exception ignored) {
        }
        String lockKey = key + ":lock";
        Boolean locked = redisTemplate.opsForValue().setIfAbsent(lockKey, "1", Duration.ofSeconds(10));
        if (Boolean.TRUE.equals(locked)) {
            try {
                T value = loader.get();
                if (value != null) {
                    long jitter = ThreadLocalRandom.current().nextInt(60);
                    redisTemplate.opsForValue().set(key, objectMapper.writeValueAsString(value),
                            Duration.ofSeconds(ttlSeconds + jitter));
                }
                return value;
            } catch (Exception e) {
                return null;
            } finally {
                redisTemplate.delete(lockKey);
            }
        }
        try {
            Thread.sleep(50);
            String retry = redisTemplate.opsForValue().get(key);
            if (retry != null) {
                return objectMapper.readValue(retry, type);
            }
        } catch (Exception ignored) {
        }
        return loader.get();
    }

    public void evict(String key) {
        redisTemplate.delete(key);
    }
}
