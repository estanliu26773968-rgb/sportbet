package com.sportbet.message.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("message_push_log")
public class MessagePushLogEntity {
    @TableId
    private Long id;
    private Long messageId;
    private Long userId;
    private String channel;
    private String pushStatus;
    private String errorMsg;
    private LocalDateTime pushedAt;
    private LocalDateTime createTime;
}
