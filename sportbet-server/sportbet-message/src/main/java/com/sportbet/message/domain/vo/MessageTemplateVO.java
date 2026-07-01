package com.sportbet.message.domain.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class MessageTemplateVO {
    private Long id;
    private String templateCode;
    private String templateName;
    private String messageType;
    private String messageTypeLabel;
    private String titleTemplate;
    private String contentTemplate;
    private String defaultChannel;
    private Integer status;
    private String statusLabel;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
