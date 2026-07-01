package com.sportbet.message.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("message_broadcast_task")
public class MessageBroadcastTaskEntity {
    @TableId
    private Long id;
    private String taskNo;
    private Long messageId;
    private String targetType;
    private String targetTag;
    private String targetIdsJson;
    private Integer totalCount;
    private Integer sentCount;
    private Integer failedCount;
    private Integer cursorOffset;
    private LocalDateTime scheduledAt;
    private LocalDateTime startedAt;
    private LocalDateTime finishedAt;
    private String status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
