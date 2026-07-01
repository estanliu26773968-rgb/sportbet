package com.sportbet.vip.domain.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class VipLevelVO {
    private Long id;
    private String levelCode;
    private String levelName;
    private Integer levelRank;
    private Long requiredGrowth;
    private BigDecimal upgradeBonus;
    private BigDecimal weeklyBonus;
    private BigDecimal monthlyBonus;
    private BigDecimal birthdayBonus;
    private BigDecimal rescueBonus;
    private String status;
    private String statusLabel;
    private Integer sortOrder;
    private String remark;
    private Integer withdrawCountDaily;
    private BigDecimal withdrawAmountLimit;
    private Integer dedicatedCs;
    private Boolean dedicatedCsEnabled;
    private Integer activityEligible;
    private Boolean activityEligibleEnabled;
    private BigDecimal rebateBonusRate;
    private String privilegeDesc;
}
