package com.sportbet.message.domain.dto;

import lombok.Data;

@Data
public class MessageQueryDTO {
    private String messageType;
    private String targetType;
    private String status;
    private String keyword;
    private Integer page = 1;
    private Integer pageSize = 20;
}
