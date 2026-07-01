package com.sportbet.vip.domain.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class VipInfoVO {
    private String levelCode;
    private String levelName;
    private Integer levelRank;
    private Long currentGrowth;
    private String nextLevelCode;
    private String nextLevelName;
    private Long nextLevelRequiredGrowth;
    private Long growthToNext;
    private Integer progressPercent;
    private BigDecimal todayBet;
    private BigDecimal totalBet;
    private BigDecimal validTurnover;
    private BigDecimal totalRebate;
    private BigDecimal rebateRate;
    private String rebateRatePercent;
    private BigDecimal upgradeBonus;
    private Boolean dedicatedCs;
    private Integer withdrawCountDaily;
    private BigDecimal withdrawAmountLimit;
    private Long retentionRequiredTurnover;
    private List<VipClaimableRewardVO> claimableRewards;
}
