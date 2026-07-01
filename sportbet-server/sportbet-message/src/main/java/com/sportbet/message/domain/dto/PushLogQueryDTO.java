package com.sportbet.message.domain.dto;

import lombok.Data;

@Data
public class PushLogQueryDTO {
    private Long messageId;
    private Long userId;
    private String channel;
    private String pushStatus;
    private Integer page = 1;
    private Integer pageSize = 20;
}
