package com.sportbet.outbox.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("event_outbox")
public class EventOutboxEntity {
    @TableId
    private Long id;
    private String aggregateType;
    private String aggregateId;
    private String eventType;
    private String payloadJson;
    private String traceId;
    private String status;
    private Integer retryCount;
    private LocalDateTime publishedAt;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
