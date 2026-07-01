package com.sportbet.gateway.support;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.util.Collections;

@Component
public class TokenBucketRateLimiter {

    private static final String KEY_PREFIX = "gateway:ratelimit:";

    private final StringRedisTemplate redisTemplate;

    private static final String LUA_SCRIPT = """
            local key = KEYS[1]
            local limit = tonumber(ARGV[1])
            local window = tonumber(ARGV[2])
            local current = redis.call('GET', key)
            if current and tonumber(current) >= limit then
                return 0
            end
            if current then
                redis.call('INCR', key)
            else
                redis.call('SET', key, 1, 'EX', window)
            end
            return 1
            """;

    public TokenBucketRateLimiter(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public boolean tryAcquire(String bucket, int limit, int windowSeconds) {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>(LUA_SCRIPT, Long.class);
        Long result = redisTemplate.execute(script,
                Collections.singletonList(KEY_PREFIX + bucket),
                String.valueOf(limit), String.valueOf(windowSeconds));
        return result != null && result == 1;
    }
}
