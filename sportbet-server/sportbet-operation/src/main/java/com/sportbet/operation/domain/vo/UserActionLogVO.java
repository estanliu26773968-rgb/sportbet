package com.sportbet.operation.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class UserActionLogVO {

    private LocalDateTime createdAt;
    private String username;
    private Long userId;
    private String ip;
    private String device;
    private String actionType;
    private String actionTypeLabel;
    private String actionDetail;
}
