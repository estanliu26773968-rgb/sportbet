package com.sportbet.message.domain.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class InboxMessageVO {
    private Long id;
    private Long messageId;
    private String messageType;
    private String messageTypeLabel;
    private String title;
    private String content;
    private Integer readStatus;
    private String readStatusLabel;
    private LocalDateTime readAt;
    private LocalDateTime createTime;
}
