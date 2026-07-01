package com.sportbet.vip.domain.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class VipLevelBriefVO {
    private String levelCode;
    private String levelName;
    private Long requiredGrowth;
    private BigDecimal weeklyBonus;
    private BigDecimal monthlyBonus;
    private BigDecimal rebateBonusRate;
    private Boolean dedicatedCs;
    private Boolean current;
    private Boolean achieved;
}
