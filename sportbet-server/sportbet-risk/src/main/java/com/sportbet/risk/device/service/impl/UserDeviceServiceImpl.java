package com.sportbet.risk.device.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sportbet.common.tenant.TenantContext;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.risk.device.domain.entity.UserDeviceLogEntity;
import com.sportbet.risk.device.mapper.UserDeviceLogMapper;
import com.sportbet.risk.device.service.UserDeviceService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

@Service
public class UserDeviceServiceImpl implements UserDeviceService {

    private final UserDeviceLogMapper userDeviceLogMapper;
    private final SnowflakeIdGenerator snowflakeIdGenerator;

    public UserDeviceServiceImpl(UserDeviceLogMapper userDeviceLogMapper,
                                 SnowflakeIdGenerator snowflakeIdGenerator) {
        this.userDeviceLogMapper = userDeviceLogMapper;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
    }

    @Override
    public void upsertDeviceLog(Long userId, String deviceId, String clientIp) {
        if (userId == null || !StringUtils.hasText(deviceId)) {
            return;
        }
        long tenantId = TenantContext.getTenantId();
        LocalDateTime now = LocalDateTime.now();

        UserDeviceLogEntity existing = userDeviceLogMapper.selectOne(
                new LambdaQueryWrapper<UserDeviceLogEntity>()
                        .eq(UserDeviceLogEntity::getTenantId, tenantId)
                        .eq(UserDeviceLogEntity::getUserId, userId)
                        .eq(UserDeviceLogEntity::getDeviceId, deviceId.trim())
                        .last("LIMIT 1"));

        if (existing != null) {
            existing.setLastSeen(now);
            if (StringUtils.hasText(clientIp)) {
                existing.setClientIp(clientIp);
            }
            userDeviceLogMapper.updateById(existing);
            return;
        }

        UserDeviceLogEntity entity = new UserDeviceLogEntity();
        entity.setId(snowflakeIdGenerator.nextId());
        entity.setTenantId(tenantId);
        entity.setUserId(userId);
        entity.setDeviceId(deviceId.trim());
        entity.setClientIp(clientIp != null ? clientIp : "");
        entity.setLastSeen(now);
        entity.setCreatedAt(now);
        userDeviceLogMapper.insert(entity);
    }
}
