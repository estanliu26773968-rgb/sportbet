package com.sportbet.admin.domain.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
public class AdminAuditLogQueryDTO extends AdminPageQueryDTO {

    private Long operatorId;
    private String operatorName;
    private String username;
    private Long userId;
    private String module;
    private String action;
    private String bizType;
    private String bizOrderNo;
    private String ip;
    private Integer loginStatus;
    private String auditResult;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
}
