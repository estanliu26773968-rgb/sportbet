package com.sportbet.platform.campaign.domain.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class CampaignExecutionVO {
    private Long campaignId;
    private String campaignCode;
    private BigDecimal rewardAmount;
    private String status;
    private String message;
}
