package com.sportbet.admin.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class AdminAuditRecordVO {

    private Long id;
    private String auditType;
    private String auditTypeDesc;
    private String bizOrderNo;
    private Long targetUserId;
    private Long operatorId;
    private String operatorName;
    private String auditResult;
    private String auditResultDesc;
    private String remark;
    private LocalDateTime auditAt;
}
