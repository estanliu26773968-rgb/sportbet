package com.sportbet.platform.campaign.domain.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.Map;

@Data
public class CampaignTriggerDTO {
    private Long userId;
    private String triggerEvent;
    private String bizType;
    private String bizOrderNo;
    private BigDecimal amount;
    private String vipLevel;
    private Long agentId;
    private Map<String, Object> context;
}
