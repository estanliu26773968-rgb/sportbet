package com.sportbet.message.support;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Component
public class MessageUserResolver {

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public MessageUserResolver(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    public List<Long> resolveAllActiveUserIds() {
        return jdbcTemplate.queryForList(
                "SELECT id FROM users WHERE deleted = 0 AND status = 1",
                Long.class);
    }

    public List<Long> resolveByTag(String tag) {
        if (tag == null) {
            return Collections.emptyList();
        }
        return switch (tag.toUpperCase()) {
            case "VIP" -> jdbcTemplate.queryForList("SELECT user_id FROM vip_user", Long.class);
            case "AGENT" -> jdbcTemplate.queryForList(
                    "SELECT user_id FROM agent_info WHERE status = 1", Long.class);
            case "RISK" -> {
                List<Long> frozen = jdbcTemplate.queryForList(
                        "SELECT id FROM users WHERE deleted = 0 AND status = 0", Long.class);
                List<Long> risk = jdbcTemplate.queryForList(
                        "SELECT DISTINCT user_id FROM finance_risk_monitor WHERE status IN ('PENDING','CONFIRMED','FROZEN')",
                        Long.class);
                List<Long> merged = new ArrayList<>(frozen);
                for (Long uid : risk) {
                    if (!merged.contains(uid)) {
                        merged.add(uid);
                    }
                }
                yield merged;
            }
            default -> Collections.emptyList();
        };
    }

    public List<Long> parseUserIds(String json) {
        if (json == null || json.isBlank()) {
            return Collections.emptyList();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<Long>>() {});
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    public String usernameOf(Long userId) {
        List<String> names = jdbcTemplate.queryForList(
                "SELECT username FROM users WHERE id = ? AND deleted = 0 LIMIT 1",
                String.class, userId);
        return names.isEmpty() ? "" : names.get(0);
    }
}
