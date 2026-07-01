package com.sportbet.message.domain.dto;

import lombok.Data;

@Data
public class MessageTemplateSaveDTO {
    private Long id;
    private String templateCode;
    private String templateName;
    private String messageType;
    private String titleTemplate;
    private String contentTemplate;
    private String defaultChannel;
    private Integer status;
    private String remark;
}
