package com.sportbet.message.domain.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class MessageBroadcastTaskVO {
    private Long id;
    private String taskNo;
    private Long messageId;
    private String messageNo;
    private String title;
    private String targetType;
    private String targetTag;
    private Integer totalCount;
    private Integer sentCount;
    private Integer failedCount;
    private String status;
    private String statusLabel;
    private LocalDateTime scheduledAt;
    private LocalDateTime startedAt;
    private LocalDateTime finishedAt;
    private LocalDateTime createTime;
}
