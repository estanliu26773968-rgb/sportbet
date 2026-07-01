package com.sportbet.rbac.datascope;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class DataScopeSqlBuilder {

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public DataScopeSqlBuilder(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    public String build(DataScopeContext.ScopeParam param) {
        if (param == null || param.isSkip() || !param.isEnabled()) {
            return "";
        }
        String scopeType = param.getScopeType();
        if (scopeType == null || "ALL".equalsIgnoreCase(scopeType)) {
            return "";
        }
        String userCol = StringUtils.hasText(param.getUserAlias()) ? param.getUserAlias() + ".user_id" : "user_id";
        String agentCol = StringUtils.hasText(param.getAgentAlias()) ? param.getAgentAlias() + ".agent_path" : "agent_path";

        return switch (scopeType.toUpperCase()) {
            case "SELF" -> userCol + " = " + param.getUserId();
            case "DEPT" -> buildDeptScope(userCol, param);
            case "AGENT_LINE" -> buildAgentLineScope(userCol, agentCol, param);
            case "VIP_LEVEL" -> buildVipScope(userCol, param);
            case "CUSTOM" -> buildCustomScope(userCol, param);
            default -> "";
        };
    }

    private String buildDeptScope(String userCol, DataScopeContext.ScopeParam param) {
        List<Long> deptUserIds = jdbcTemplate.queryForList(
                "SELECT user_id FROM agent_relation WHERE agent_id IN (SELECT agent_id FROM agent_info WHERE user_id = ?)",
                Long.class, param.getUserId());
        if (deptUserIds.isEmpty()) {
            return userCol + " = " + param.getUserId();
        }
        return userCol + " IN (" + joinIds(deptUserIds) + ")";
    }

    private String buildAgentLineScope(String userCol, String agentCol, DataScopeContext.ScopeParam param) {
        List<String> paths = jdbcTemplate.queryForList(
                "SELECT agent_path FROM agent_info WHERE user_id = ? AND status = 1 LIMIT 1",
                String.class, param.getUserId());
        if (paths.isEmpty()) {
            return userCol + " = " + param.getUserId();
        }
        String path = paths.get(0).replace("'", "''");
        return "(" + agentCol + " LIKE '" + path + "%' OR " + userCol + " = " + param.getUserId() + ")";
    }

    private String buildVipScope(String userCol, DataScopeContext.ScopeParam param) {
        List<String> levels = parseJsonList(param.getScopeValue());
        if (levels.isEmpty()) {
            return userCol + " = " + param.getUserId();
        }
        String inClause = levels.stream().map(l -> "'" + l.replace("'", "''") + "'").collect(Collectors.joining(","));
        return userCol + " IN (SELECT user_id FROM vip_user WHERE level_code IN (" + inClause + "))";
    }

    private String buildCustomScope(String userCol, DataScopeContext.ScopeParam param) {
        List<Long> ids = parseJsonLongList(param.getScopeValue());
        if (ids.isEmpty()) {
            return userCol + " = " + param.getUserId();
        }
        return userCol + " IN (" + joinIds(ids) + ")";
    }

    private List<String> parseJsonList(String json) {
        if (!StringUtils.hasText(json)) return Collections.emptyList();
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    private List<Long> parseJsonLongList(String json) {
        if (!StringUtils.hasText(json)) return Collections.emptyList();
        try {
            return objectMapper.readValue(json, new TypeReference<List<Long>>() {});
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    private String joinIds(List<Long> ids) {
        return ids.stream().map(String::valueOf).collect(Collectors.joining(","));
    }
}
