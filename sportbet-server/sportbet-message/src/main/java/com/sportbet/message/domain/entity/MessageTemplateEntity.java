package com.sportbet.message.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("message_template")
public class MessageTemplateEntity {
    @TableId
    private Long id;
    private String templateCode;
    private String templateName;
    private String messageType;
    private String titleTemplate;
    private String contentTemplate;
    private String defaultChannel;
    private Integer status;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
