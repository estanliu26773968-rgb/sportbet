package com.sportbet.platform.campaign.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("campaign_definition")
public class CampaignDefinitionEntity {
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
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
