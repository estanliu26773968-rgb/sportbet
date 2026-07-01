package com.sportbet.message.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("message")
public class MessageEntity {
    @TableId
    private Long id;
    private String messageNo;
    private Long templateId;
    private String messageType;
    private String title;
    private String content;
    private String bizType;
    private String bizOrderNo;
    private String senderType;
    private Long senderId;
    private String targetType;
    private String targetTag;
    private String targetUserIds;
    private Integer priority;
    private String extraJson;
    private LocalDateTime scheduledAt;
    private String status;
    private LocalDateTime sentAt;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
