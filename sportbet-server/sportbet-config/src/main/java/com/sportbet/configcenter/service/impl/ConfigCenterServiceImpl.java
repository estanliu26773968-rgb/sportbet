package com.sportbet.configcenter.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.configcenter.domain.dto.ConfigSaveDTO;
import com.sportbet.configcenter.domain.entity.ConfigCenterEntity;
import com.sportbet.configcenter.domain.vo.ConfigVO;
import com.sportbet.configcenter.mapper.ConfigCenterMapper;
import com.sportbet.configcenter.service.ConfigCenterService;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Service
public class ConfigCenterServiceImpl implements ConfigCenterService {

    private static final String REDIS_KEY = "config:center:all";

    private final ConfigCenterMapper configMapper;
    private final StringRedisTemplate redisTemplate;
    private final SnowflakeIdGenerator snowflakeIdGenerator;
    private final Map<String, String> localCache = new ConcurrentHashMap<>();

    @Value("${spring.profiles.active:prod}")
    private String activeEnv;

    public ConfigCenterServiceImpl(ConfigCenterMapper configMapper, StringRedisTemplate redisTemplate,
                                   SnowflakeIdGenerator snowflakeIdGenerator) {
        this.configMapper = configMapper;
        this.redisTemplate = redisTemplate;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
    }

    @PostConstruct
    public void init() {
        refreshCache();
    }

    @Scheduled(fixedRate = 60000)
    public void scheduledRefresh() {
        refreshCache();
    }

    @Override
    public String getString(String key, String defaultValue) {
        return localCache.getOrDefault(key, defaultValue);
    }

    @Override
    public int getInt(String key, int defaultValue) {
        String v = getString(key, null);
        if (v == null) return defaultValue;
        try {
            return Integer.parseInt(v);
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    @Override
    public boolean getBoolean(String key, boolean defaultValue) {
        String v = getString(key, null);
        if (v == null) return defaultValue;
        return "true".equalsIgnoreCase(v) || "1".equals(v);
    }

    @Override
    public Map<String, String> getGroup(String group) {
        Map<String, String> result = new HashMap<>();
        localCache.forEach((k, v) -> {
            ConfigCenterEntity e = configMapper.selectOne(new LambdaQueryWrapper<ConfigCenterEntity>()
                    .eq(ConfigCenterEntity::getConfigKey, k).last("LIMIT 1"));
            if (e != null && group.equals(e.getConfigGroup())) {
                result.put(k, v);
            }
        });
        return result;
    }

    @Override
    public List<ConfigVO> listAll(String env) {
        String targetEnv = env != null ? env : activeEnv;
        return configMapper.selectList(new LambdaQueryWrapper<ConfigCenterEntity>()
                        .eq(ConfigCenterEntity::getEnv, targetEnv)
                        .orderByAsc(ConfigCenterEntity::getConfigGroup))
                .stream().map(this::toVO).collect(Collectors.toList());
    }

    @Override
    public void save(ConfigSaveDTO dto) {
        ConfigCenterEntity entity;
        if (dto.getId() != null) {
            entity = configMapper.selectById(dto.getId());
        } else {
            entity = configMapper.selectOne(new LambdaQueryWrapper<ConfigCenterEntity>()
                    .eq(ConfigCenterEntity::getConfigKey, dto.getConfigKey())
                    .eq(ConfigCenterEntity::getEnv, dto.getEnv() != null ? dto.getEnv() : activeEnv)
                    .last("LIMIT 1"));
        }
        boolean isNew = entity == null;
        if (isNew) {
            entity = new ConfigCenterEntity();
            entity.setId(snowflakeIdGenerator.nextId());
            entity.setCreateTime(LocalDateTime.now());
            entity.setVersion(1);
        } else {
            entity.setVersion(entity.getVersion() + 1);
        }
        entity.setConfigKey(dto.getConfigKey());
        entity.setConfigValue(dto.getConfigValue());
        entity.setConfigGroup(dto.getConfigGroup() != null ? dto.getConfigGroup() : "default");
        entity.setEnv(dto.getEnv() != null ? dto.getEnv() : activeEnv);
        entity.setValueType(dto.getValueType() != null ? dto.getValueType() : "STRING");
        entity.setGrayEnabled(dto.getGrayEnabled() != null ? dto.getGrayEnabled() : 0);
        entity.setGrayValue(dto.getGrayValue());
        entity.setStatus(1);
        entity.setRemark(dto.getRemark() != null ? dto.getRemark() : "");
        entity.setUpdateTime(LocalDateTime.now());
        if (isNew) {
            configMapper.insert(entity);
        } else {
            configMapper.updateById(entity);
        }
        refreshCache();
    }

    @Override
    public void refreshCache() {
        List<ConfigCenterEntity> list = configMapper.selectList(new LambdaQueryWrapper<ConfigCenterEntity>()
                .eq(ConfigCenterEntity::getEnv, activeEnv)
                .eq(ConfigCenterEntity::getStatus, 1));
        localCache.clear();
        for (ConfigCenterEntity e : list) {
            localCache.put(e.getConfigKey(), e.getConfigValue());
        }
        redisTemplate.opsForValue().set(REDIS_KEY + ":" + activeEnv, String.valueOf(localCache.size()),
                Duration.ofHours(1));
    }

    private ConfigVO toVO(ConfigCenterEntity e) {
        ConfigVO vo = new ConfigVO();
        vo.setId(e.getId());
        vo.setConfigKey(e.getConfigKey());
        vo.setConfigValue(e.getConfigValue());
        vo.setConfigGroup(e.getConfigGroup());
        vo.setEnv(e.getEnv());
        vo.setValueType(e.getValueType());
        vo.setGrayEnabled(e.getGrayEnabled());
        vo.setGrayValue(e.getGrayValue());
        vo.setVersion(e.getVersion());
        vo.setRemark(e.getRemark());
        vo.setUpdateTime(e.getUpdateTime());
        return vo;
    }
}
