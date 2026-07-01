package com.sportbet.platform.tenant.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("sys_tenant")
public class SysTenantEntity {
    private Long id;
    private String tenantCode;
    private String tenantName;
    private String brandCode;
    private Integer status;
    private String timezone;
    private String defaultLocale;
    private String defaultCurrency;
    private String contactEmail;
    private LocalDateTime expireTime;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
