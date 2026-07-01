package com.sportbet.message.domain.dto;

import lombok.Data;

@Data
public class InboxQueryDTO {
    private String messageType;
    private Integer readStatus;
    private Integer page = 1;
    private Integer pageSize = 20;
}
