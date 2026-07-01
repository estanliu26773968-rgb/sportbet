package com.sportbet.message.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("message_user_status")
public class MessageUserStatusEntity {
    @TableId
    private Long id;
    private Long messageId;
    private Long userId;
    private String username;
    private String messageType;
    private String title;
    private Integer readStatus;
    private Integer deleted;
    private LocalDateTime readAt;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
