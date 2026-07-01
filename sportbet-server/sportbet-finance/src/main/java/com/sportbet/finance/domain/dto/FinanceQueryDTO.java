package com.sportbet.finance.domain.dto;

import lombok.Data;

@Data
public class FinanceQueryDTO {
    private Integer page = 1;
    private Integer pageSize = 20;
    private Long userId;
    private String username;
    private String auditStatus;
    private String payMethod;
    private String withdrawMethod;
    private String riskType;
    private String status;
    private String direction;
    private String reportMonth;
    private String startDate;
    private String endDate;
}
