package com.sportbet.vip.domain.dto;

import lombok.Data;

@Data
public class VipRiskQueryDTO {
    private Integer page = 1;
    private Integer pageSize = 20;
    private Long userId;
    private String riskType;
    private String status;
}
