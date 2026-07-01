package com.sportbet.admin.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class AdminLoginLogVO {

    private Long id;
    private Long userId;
    private String username;
    private String role;
    private String roleDesc;
    private String loginIp;
    private String deviceType;
    private Integer loginStatus;
    private String loginStatusDesc;
    private String failReason;
    private LocalDateTime loginAt;
}
