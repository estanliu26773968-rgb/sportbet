package com.sportbet.risk.device.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("user_device_log")
public class UserDeviceLogEntity {
    @TableId
    private Long id;
    private Long tenantId;
    private Long userId;
    private String deviceId;
    private String clientIp;
    private LocalDateTime lastSeen;
    private LocalDateTime createdAt;
}
