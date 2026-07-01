package com.sportbet.message.domain.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class MessagePushLogVO {
    private Long id;
    private Long messageId;
    private String messageNo;
    private Long userId;
    private String username;
    private String channel;
    private String pushStatus;
    private String pushStatusLabel;
    private String errorMsg;
    private LocalDateTime pushedAt;
    private LocalDateTime createTime;
}
