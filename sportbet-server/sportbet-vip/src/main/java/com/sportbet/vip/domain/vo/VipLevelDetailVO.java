package com.sportbet.vip.domain.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class VipLevelDetailVO {
    private String levelCode;
    private String levelName;
    private Integer levelRank;
    private Long requiredGrowth;
    private Long retentionTurnover;
    private BigDecimal upgradeBonus;
    private BigDecimal weeklyBonus;
    private BigDecimal monthlyBonus;
    private BigDecimal birthdayBonus;
    private BigDecimal rescueBonus;
    private BigDecimal rebateRate;
    private String rebateRatePercent;
    private Integer withdrawCountDaily;
    private BigDecimal withdrawAmountLimit;
    private Boolean dedicatedCs;
    private Boolean activityEligible;
    private String privilegeDesc;
}
