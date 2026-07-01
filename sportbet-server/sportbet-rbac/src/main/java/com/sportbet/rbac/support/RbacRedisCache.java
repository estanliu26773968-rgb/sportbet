package com.sportbet.rbac.support;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.rbac.domain.vo.RbacContextVO;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Collections;
import java.util.List;

@Component
public class RbacRedisCache {

    public static final String KEY_CONTEXT = "rbac:context:";
    public static final String KEY_PERMS = "rbac:perms:";

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public RbacRedisCache(StringRedisTemplate redisTemplate, ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    public void cacheContext(Long userId, RbacContextVO context) {
        try {
            redisTemplate.opsForValue().set(KEY_CONTEXT + userId,
                    objectMapper.writeValueAsString(context), Duration.ofHours(12));
            redisTemplate.opsForValue().set(KEY_PERMS + userId,
                    objectMapper.writeValueAsString(context.getPermissions()), Duration.ofHours(12));
        } catch (Exception ignored) {
        }
    }

    public RbacContextVO getContext(Long userId) {
        try {
            String json = redisTemplate.opsForValue().get(KEY_CONTEXT + userId);
            if (json == null) return null;
            return objectMapper.readValue(json, RbacContextVO.class);
        } catch (Exception e) {
            return null;
        }
    }

    public List<String> getPermissions(Long userId) {
        try {
            String json = redisTemplate.opsForValue().get(KEY_PERMS + userId);
            if (json == null) return Collections.emptyList();
            return objectMapper.readValue(json, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    public void evict(Long userId) {
        redisTemplate.delete(KEY_CONTEXT + userId);
        redisTemplate.delete(KEY_PERMS + userId);
    }
}
