package com.sportbet.dashboard.support;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.dashboard.domain.vo.DashboardCockpitVO;
import com.sportbet.dashboard.domain.vo.DashboardFeedItemVO;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Component
public class DashboardRedisCache {

    public static final String KEY_REALTIME = "dashboard:realtime";
    public static final String KEY_FEED = "dashboard:feed";
    public static final String KEY_ONLINE = "dashboard:online";

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public DashboardRedisCache(StringRedisTemplate redisTemplate, ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    public void cacheRealtime(DashboardCockpitVO cockpit) {
        try {
            redisTemplate.opsForValue().set(KEY_REALTIME, objectMapper.writeValueAsString(cockpit), Duration.ofMinutes(10));
        } catch (Exception ignored) {
        }
    }

    public DashboardCockpitVO getRealtime() {
        try {
            String json = redisTemplate.opsForValue().get(KEY_REALTIME);
            if (json == null) return null;
            return objectMapper.readValue(json, DashboardCockpitVO.class);
        } catch (Exception e) {
            return null;
        }
    }

    public void pushFeed(DashboardFeedItemVO item) {
        try {
            String json = objectMapper.writeValueAsString(item);
            redisTemplate.opsForList().leftPush(KEY_FEED, json);
            redisTemplate.opsForList().trim(KEY_FEED, 0, 99);
            redisTemplate.expire(KEY_FEED, Duration.ofHours(24));
        } catch (Exception ignored) {
        }
    }

    public List<DashboardFeedItemVO> getFeed(int limit) {
        try {
            List<String> items = redisTemplate.opsForList().range(KEY_FEED, 0, limit - 1);
            if (items == null) return Collections.emptyList();
            List<DashboardFeedItemVO> result = new ArrayList<>();
            for (String json : items) {
                result.add(objectMapper.readValue(json, DashboardFeedItemVO.class));
            }
            return result;
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    public void setOnlineUsers(int count) {
        redisTemplate.opsForValue().set(KEY_ONLINE, String.valueOf(count), Duration.ofMinutes(5));
    }

    public int getOnlineUsers() {
        String v = redisTemplate.opsForValue().get(KEY_ONLINE);
        return v != null ? Integer.parseInt(v) : 0;
    }
}
