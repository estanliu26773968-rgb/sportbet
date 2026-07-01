package com.sportbet.admin.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class AdminUserVO {

    private Long userId;
    private String username;
    private String phone;
    private String inviteCode;
    private Long agentId;
    private Integer status;
    private String statusDesc;
    private Integer kycStatus;
    private LocalDateTime registerTime;
    private LocalDateTime lastLoginAt;
}
