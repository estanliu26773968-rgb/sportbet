package com.sportbet.admin.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class AdminRiskUserVO {

    private Long userId;
    private String username;
    private Integer status;
    private List<String> riskTags;
    private String lastLoginIp;
    private String deviceType;
    private Long recentBetCount;
    private Long recentWithdrawCount;
}
