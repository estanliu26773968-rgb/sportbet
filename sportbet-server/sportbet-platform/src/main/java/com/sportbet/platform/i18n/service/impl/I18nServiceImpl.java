package com.sportbet.platform.i18n.service.impl;

import com.sportbet.common.tenant.TenantContext;
import com.sportbet.platform.i18n.service.I18nService;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Service
public class I18nServiceImpl implements I18nService {

    private final JdbcTemplate jdbcTemplate;
    private final StringRedisTemplate redisTemplate;

    public I18nServiceImpl(JdbcTemplate jdbcTemplate, StringRedisTemplate redisTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        this.redisTemplate = redisTemplate;
    }

    @Override
    public String getMessage(String key, String locale) {
        String loc = locale != null ? locale : TenantContext.getLocale();
        String cacheKey = "i18n:" + loc + ":" + key;
        String cached = redisTemplate.opsForValue().get(cacheKey);
        if (cached != null) {
            return cached;
        }
        List<String> values = jdbcTemplate.query("""
                SELECT message_value FROM i18n_message
                WHERE message_key = ? AND locale = ?
                AND tenant_id IN (0, ?)
                ORDER BY tenant_id DESC LIMIT 1
                """, (rs, rowNum) -> rs.getString(1), key, loc, TenantContext.getTenantId());
        String value = values.isEmpty() ? key : values.get(0);
        redisTemplate.opsForValue().set(cacheKey, value, 10, TimeUnit.MINUTES);
        return value;
    }

    @Override
    public String getMessage(String key) {
        return getMessage(key, TenantContext.getLocale());
    }

    @Override
    public Map<String, String> getModuleMessages(String module, String locale) {
        String loc = locale != null ? locale : TenantContext.getLocale();
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                SELECT message_key, message_value FROM i18n_message
                WHERE module = ? AND locale = ? AND tenant_id IN (0, ?)
                """, module, loc, TenantContext.getTenantId());
        Map<String, String> result = new LinkedHashMap<>();
        for (Map<String, Object> row : rows) {
            result.put(String.valueOf(row.get("message_key")), String.valueOf(row.get("message_value")));
        }
        return result;
    }
}
