package com.sportbet.platform.tenant.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sportbet.platform.tenant.domain.entity.SysTenantEntity;
import com.sportbet.platform.tenant.mapper.SysTenantMapper;
import com.sportbet.platform.tenant.service.TenantService;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
public class TenantServiceImpl implements TenantService {

    private final SysTenantMapper tenantMapper;
    private final StringRedisTemplate redisTemplate;

    public TenantServiceImpl(SysTenantMapper tenantMapper, StringRedisTemplate redisTemplate) {
        this.tenantMapper = tenantMapper;
        this.redisTemplate = redisTemplate;
    }

    @Override
    public SysTenantEntity getById(Long tenantId) {
        if (tenantId == null) return null;
        return tenantMapper.selectById(tenantId);
    }

    @Override
    public SysTenantEntity getByCode(String tenantCode) {
        return tenantMapper.selectOne(new LambdaQueryWrapper<SysTenantEntity>()
                .eq(SysTenantEntity::getTenantCode, tenantCode)
                .eq(SysTenantEntity::getStatus, 1));
    }

    @Override
    public List<SysTenantEntity> listActive() {
        return tenantMapper.selectList(new LambdaQueryWrapper<SysTenantEntity>()
                .eq(SysTenantEntity::getStatus, 1));
    }

    @Override
    public boolean isActive(Long tenantId) {
        String cacheKey = "tenant:active:" + tenantId;
        String cached = redisTemplate.opsForValue().get(cacheKey);
        if ("1".equals(cached)) return true;
        if ("0".equals(cached)) return false;
        SysTenantEntity tenant = getById(tenantId);
        boolean active = tenant != null && tenant.getStatus() != null && tenant.getStatus() == 1;
        redisTemplate.opsForValue().set(cacheKey, active ? "1" : "0", 5, TimeUnit.MINUTES);
        return active;
    }
}
