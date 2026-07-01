package com.sportbet.platform.campaign.domain.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CampaignSaveDTO {
    private Long id;
    private Long tenantId;
    private String campaignCode;
    private String campaignName;
    private String campaignType;
    private String conditionJson;
    private String actionJson;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer status;
    private Integer priority;
}
