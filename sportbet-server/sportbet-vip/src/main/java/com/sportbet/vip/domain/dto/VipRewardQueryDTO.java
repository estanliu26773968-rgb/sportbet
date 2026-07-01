package com.sportbet.vip.domain.dto;

import lombok.Data;

@Data
public class VipRewardQueryDTO {
    private Integer page = 1;
    private Integer pageSize = 20;
    private Long userId;
    private String username;
    private String rewardType;
    private String status;
}
