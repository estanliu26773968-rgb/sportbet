package com.sportbet.message.domain.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
public class MessageSendDTO {
    private Long templateId;
    private String templateCode;
    private String messageType;
    private String title;
    private String content;
    private String bizType;
    private String bizOrderNo;
    private String targetType;
    private String targetTag;
    private List<Long> userIds;
    private Map<String, String> variables;
    private LocalDateTime scheduledAt;
    private Integer priority;
}
