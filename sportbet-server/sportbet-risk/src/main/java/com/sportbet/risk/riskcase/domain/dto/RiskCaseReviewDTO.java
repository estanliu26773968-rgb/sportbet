package com.sportbet.risk.riskcase.domain.dto;

import lombok.Data;

@Data
public class RiskCaseReviewDTO {
    private Long caseId;
    private String status;
    private String reviewRemark;
    private Long reviewerId;
    private String reviewerName;
}
