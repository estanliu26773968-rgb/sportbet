package com.sportbet.message.support;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class MessageRedisCache {

    public static final String KEY_UNREAD_PREFIX = "message:unread:";

    private final StringRedisTemplate redisTemplate;

    public MessageRedisCache(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public void setUnreadCount(Long userId, int count) {
        redisTemplate.opsForValue().set(KEY_UNREAD_PREFIX + userId, String.valueOf(count), Duration.ofHours(24));
    }

    public int getUnreadCount(Long userId) {
        String v = redisTemplate.opsForValue().get(KEY_UNREAD_PREFIX + userId);
        return v != null ? Integer.parseInt(v) : -1;
    }

    public void incrementUnread(Long userId) {
        String key = KEY_UNREAD_PREFIX + userId;
        if (Boolean.TRUE.equals(redisTemplate.hasKey(key))) {
            redisTemplate.opsForValue().increment(key);
        }
    }

    public void decrementUnread(Long userId) {
        String key = KEY_UNREAD_PREFIX + userId;
        if (Boolean.TRUE.equals(redisTemplate.hasKey(key))) {
            Long val = redisTemplate.opsForValue().decrement(key);
            if (val != null && val < 0) {
                redisTemplate.opsForValue().set(key, "0", Duration.ofHours(24));
            }
        }
    }

    public void clearUnreadCache(Long userId) {
        redisTemplate.delete(KEY_UNREAD_PREFIX + userId);
    }
}
