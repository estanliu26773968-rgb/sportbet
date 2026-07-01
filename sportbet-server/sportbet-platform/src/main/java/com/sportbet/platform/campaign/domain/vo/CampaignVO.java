package com.sportbet.platform.campaign.domain.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CampaignVO {
    private Long id;
    private String campaignCode;
    private String campaignName;
    private String campaignType;
    private String conditionJson;
    private String actionJson;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer status;
}
