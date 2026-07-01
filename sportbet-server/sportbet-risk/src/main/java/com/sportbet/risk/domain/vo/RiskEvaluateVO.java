package com.sportbet.risk.domain.vo;

import lombok.Data;

import java.util.List;

@Data
public class RiskEvaluateVO {
    private String recordNo;
    private Integer riskScore;
    private String decision;
    private String decisionLabel;
    private List<String> hitRules;
    private String message;
}
