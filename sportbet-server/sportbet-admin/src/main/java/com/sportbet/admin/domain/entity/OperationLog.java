package com.sportbet.admin.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("operation_log")
public class OperationLog {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long operatorId;

    private String operatorName;

    private String module;

    private String action;

    private String targetType;

    private String targetId;

    private String requestMethod;

    private String requestUrl;

    private String requestParams;

    private Integer responseCode;

    private String ip;

    private String userAgent;

    private Integer durationMs;

    private LocalDateTime createdAt;
}
