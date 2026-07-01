package com.sportbet.rbac.domain.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class DataScopeVO {
    private Long id;
    private Long roleId;
    private String roleCode;
    private String roleName;
    private String resourceType;
    private String scopeType;
    private String scopeTypeLabel;
    private String scopeValue;
    private Integer status;
    private LocalDateTime updateTime;
}
