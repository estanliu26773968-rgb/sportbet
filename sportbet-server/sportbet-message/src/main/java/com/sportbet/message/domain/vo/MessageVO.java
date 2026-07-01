package com.sportbet.message.domain.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class MessageVO {
    private Long id;
    private String messageNo;
    private Long templateId;
    private String messageType;
    private String messageTypeLabel;
    private String title;
    private String content;
    private String bizType;
    private String bizOrderNo;
    private String senderType;
    private String targetType;
    private String targetTag;
    private Integer priority;
    private String status;
    private String statusLabel;
    private LocalDateTime scheduledAt;
    private LocalDateTime sentAt;
    private LocalDateTime createTime;
}
