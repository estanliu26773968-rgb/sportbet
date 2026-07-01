package com.sportbet.admin.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class AdminOperationLogVO {

    private Long id;
    private Long operatorId;
    private String operatorName;
    private String module;
    private String moduleDesc;
    private String action;
    private String actionDesc;
    private String targetType;
    private String targetId;
    private String requestMethod;
    private String requestUrl;
    private String requestParams;
    private Integer responseCode;
    private String ip;
    private Integer durationMs;
    private LocalDateTime createdAt;
}
