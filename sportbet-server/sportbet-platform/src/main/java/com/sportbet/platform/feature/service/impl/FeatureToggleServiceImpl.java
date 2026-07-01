package com.sportbet.platform.feature.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.common.tenant.TenantContext;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.configcenter.service.GrayReleaseService;
import com.sportbet.platform.feature.domain.dto.FeatureToggleSaveDTO;
import com.sportbet.platform.feature.domain.entity.FeatureToggleEntity;
import com.sportbet.platform.feature.domain.vo.FeatureToggleVO;
import com.sportbet.platform.feature.mapper.FeatureToggleMapper;
import com.sportbet.platform.feature.service.FeatureToggleService;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
public class FeatureToggleServiceImpl implements FeatureToggleService {

    private final FeatureToggleMapper toggleMapper;
    private final GrayReleaseService grayReleaseService;
    private final ObjectMapper objectMapper;
    private final SnowflakeIdGenerator snowflakeIdGenerator;
    private final StringRedisTemplate redisTemplate;

    public FeatureToggleServiceImpl(FeatureToggleMapper toggleMapper, GrayReleaseService grayReleaseService,
                                    ObjectMapper objectMapper, SnowflakeIdGenerator snowflakeIdGenerator,
                                    StringRedisTemplate redisTemplate) {
        this.toggleMapper = toggleMapper;
        this.grayReleaseService = grayReleaseService;
        this.objectMapper = objectMapper;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
        this.redisTemplate = redisTemplate;
    }

    @Override
    public boolean isEnabled(String featureKey, Long userId, String vipLevel, Long agentId, String region) {
        long tenantId = TenantContext.getTenantId();
        String cacheKey = "feature:" + tenantId + ":" + featureKey + ":" + userId;
        String cached = redisTemplate.opsForValue().get(cacheKey);
        if (cached != null) {
            return "1".equals(cached);
        }
        FeatureToggleEntity toggle = toggleMapper.selectOne(new LambdaQueryWrapper<FeatureToggleEntity>()
                .eq(FeatureToggleEntity::getTenantId, tenantId)
                .eq(FeatureToggleEntity::getFeatureKey, featureKey)
                .eq(FeatureToggleEntity::getEnabled, 1));
        boolean result;
        if (toggle == null) {
            result = grayReleaseService.isFeatureEnabled(featureKey, userId, vipLevel, agentId);
        } else {
            result = matchScope(toggle, userId, vipLevel, agentId, region);
        }
        redisTemplate.opsForValue().set(cacheKey, result ? "1" : "0", 30, TimeUnit.SECONDS);
        return result;
    }

    @Override
    public List<FeatureToggleVO> listByTenant(Long tenantId) {
        return toggleMapper.selectList(new LambdaQueryWrapper<FeatureToggleEntity>()
                        .eq(FeatureToggleEntity::getTenantId, tenantId != null ? tenantId : TenantContext.getTenantId())
                        .orderByDesc(FeatureToggleEntity::getPriority))
                .stream().map(this::toVO).collect(Collectors.toList());
    }

    @Override
    public void save(FeatureToggleSaveDTO dto) {
        FeatureToggleEntity entity;
        if (dto.getId() != null) {
            entity = toggleMapper.selectById(dto.getId());
        } else {
            entity = new FeatureToggleEntity();
            entity.setId(snowflakeIdGenerator.nextId());
            entity.setCreateTime(LocalDateTime.now());
        }
        entity.setTenantId(dto.getTenantId() != null ? dto.getTenantId() : TenantContext.getTenantId());
        entity.setFeatureKey(dto.getFeatureKey());
        entity.setFeatureName(dto.getFeatureName() != null ? dto.getFeatureName() : dto.getFeatureKey());
        entity.setEnabled(dto.getEnabled() != null ? dto.getEnabled() : 1);
        entity.setScopeType(dto.getScopeType() != null ? dto.getScopeType() : "GLOBAL");
        entity.setScopeValue(dto.getScopeValue());
        entity.setDefaultValue(dto.getDefaultValue() != null ? dto.getDefaultValue() : 0);
        entity.setPriority(dto.getPriority() != null ? dto.getPriority() : 0);
        entity.setRemark(dto.getRemark() != null ? dto.getRemark() : "");
        entity.setUpdateTime(LocalDateTime.now());
        if (dto.getId() != null) {
            toggleMapper.updateById(entity);
        } else {
            toggleMapper.insert(entity);
        }
    }

    private boolean matchScope(FeatureToggleEntity toggle, Long userId, String vipLevel, Long agentId, String region) {
        if ("GLOBAL".equals(toggle.getScopeType())) {
            return toggle.getDefaultValue() != null && toggle.getDefaultValue() == 1;
        }
        try {
            JsonNode node = objectMapper.readTree(toggle.getScopeValue() != null ? toggle.getScopeValue() : "{}");
            return switch (toggle.getScopeType()) {
                case "USER" -> containsId(node.get("userIds"), userId);
                case "VIP" -> containsString(node.get("levels"), vipLevel);
                case "AGENT" -> containsId(node.get("agentIds"), agentId);
                case "REGION" -> containsString(node.get("regions"), region);
                case "PERCENT" -> userId != null && (userId % 100) < node.path("percent").asInt(10);
                default -> toggle.getDefaultValue() != null && toggle.getDefaultValue() == 1;
            };
        } catch (Exception e) {
            return toggle.getDefaultValue() != null && toggle.getDefaultValue() == 1;
        }
    }

    private boolean containsId(JsonNode arr, Long id) {
        if (arr == null || id == null) return false;
        for (JsonNode n : arr) {
            if (n.asLong() == id) return true;
        }
        return false;
    }

    private boolean containsString(JsonNode arr, String val) {
        if (arr == null || val == null) return false;
        for (JsonNode n : arr) {
            if (val.equals(n.asText())) return true;
        }
        return false;
    }

    private FeatureToggleVO toVO(FeatureToggleEntity e) {
        FeatureToggleVO vo = new FeatureToggleVO();
        vo.setId(e.getId());
        vo.setTenantId(e.getTenantId());
        vo.setFeatureKey(e.getFeatureKey());
        vo.setFeatureName(e.getFeatureName());
        vo.setEnabled(e.getEnabled());
        vo.setScopeType(e.getScopeType());
        vo.setScopeValue(e.getScopeValue());
        vo.setDefaultValue(e.getDefaultValue());
        vo.setPriority(e.getPriority());
        vo.setUpdateTime(e.getUpdateTime());
        return vo;
    }
}
