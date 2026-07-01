package com.sportbet.configcenter.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.configcenter.domain.dto.GrayRuleSaveDTO;
import com.sportbet.configcenter.domain.entity.GrayReleaseRuleEntity;
import com.sportbet.configcenter.domain.vo.GrayRuleVO;
import com.sportbet.configcenter.mapper.GrayReleaseRuleMapper;
import com.sportbet.configcenter.service.GrayReleaseService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class GrayReleaseServiceImpl implements GrayReleaseService {

    private final GrayReleaseRuleMapper ruleMapper;
    private final ObjectMapper objectMapper;
    private final SnowflakeIdGenerator snowflakeIdGenerator;

    public GrayReleaseServiceImpl(GrayReleaseRuleMapper ruleMapper, ObjectMapper objectMapper,
                                  SnowflakeIdGenerator snowflakeIdGenerator) {
        this.ruleMapper = ruleMapper;
        this.objectMapper = objectMapper;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
    }

    @Override
    public boolean isFeatureEnabled(String featureKey, Long userId, String vipLevel, Long agentId) {
        List<GrayReleaseRuleEntity> rules = ruleMapper.selectList(new LambdaQueryWrapper<GrayReleaseRuleEntity>()
                .eq(GrayReleaseRuleEntity::getFeatureKey, featureKey)
                .eq(GrayReleaseRuleEntity::getEnabled, 1)
                .orderByDesc(GrayReleaseRuleEntity::getPriority));
        if (rules.isEmpty()) {
            return true;
        }
        for (GrayReleaseRuleEntity rule : rules) {
            if (matchRule(rule, userId, vipLevel, agentId)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public List<GrayRuleVO> listRules() {
        return ruleMapper.selectList(new LambdaQueryWrapper<GrayReleaseRuleEntity>()
                        .orderByDesc(GrayReleaseRuleEntity::getPriority))
                .stream().map(this::toVO).collect(Collectors.toList());
    }

    @Override
    public void saveRule(GrayRuleSaveDTO dto) {
        GrayReleaseRuleEntity entity;
        if (dto.getId() != null) {
            entity = ruleMapper.selectById(dto.getId());
        } else {
            entity = new GrayReleaseRuleEntity();
            entity.setId(snowflakeIdGenerator.nextId());
            entity.setCreateTime(LocalDateTime.now());
        }
        entity.setRuleCode(dto.getRuleCode());
        entity.setRuleName(dto.getRuleName());
        entity.setFeatureKey(dto.getFeatureKey());
        entity.setStrategyType(dto.getStrategyType());
        entity.setStrategyValue(dto.getStrategyValue());
        entity.setEnabled(dto.getEnabled() != null ? dto.getEnabled() : 1);
        entity.setPriority(dto.getPriority() != null ? dto.getPriority() : 0);
        entity.setRollbackOnError(dto.getRollbackOnError() != null ? dto.getRollbackOnError() : 1);
        entity.setUpdateTime(LocalDateTime.now());
        if (dto.getId() != null) {
            ruleMapper.updateById(entity);
        } else {
            ruleMapper.insert(entity);
        }
    }

    private boolean matchRule(GrayReleaseRuleEntity rule, Long userId, String vipLevel, Long agentId) {
        try {
            JsonNode node = objectMapper.readTree(rule.getStrategyValue());
            return switch (rule.getStrategyType()) {
                case "USER_ID" -> node.has("userIds") && containsId(node.get("userIds"), userId);
                case "VIP_LEVEL" -> node.has("levels") && containsString(node.get("levels"), vipLevel);
                case "AGENT_LINE" -> node.has("agentIds") && containsId(node.get("agentIds"), agentId);
                case "PERCENT" -> userId != null && (userId % 100) < node.path("percent").asInt(10);
                default -> false;
            };
        } catch (Exception e) {
            return false;
        }
    }

    private boolean containsId(JsonNode arr, Long id) {
        if (id == null) return false;
        for (JsonNode n : arr) {
            if (n.asLong() == id) return true;
        }
        return false;
    }

    private boolean containsString(JsonNode arr, String val) {
        if (val == null) return false;
        for (JsonNode n : arr) {
            if (val.equals(n.asText())) return true;
        }
        return false;
    }

    private GrayRuleVO toVO(GrayReleaseRuleEntity e) {
        GrayRuleVO vo = new GrayRuleVO();
        vo.setId(e.getId());
        vo.setRuleCode(e.getRuleCode());
        vo.setRuleName(e.getRuleName());
        vo.setFeatureKey(e.getFeatureKey());
        vo.setStrategyType(e.getStrategyType());
        vo.setStrategyValue(e.getStrategyValue());
        vo.setEnabled(e.getEnabled());
        vo.setPriority(e.getPriority());
        vo.setUpdateTime(e.getUpdateTime());
        return vo;
    }
}
