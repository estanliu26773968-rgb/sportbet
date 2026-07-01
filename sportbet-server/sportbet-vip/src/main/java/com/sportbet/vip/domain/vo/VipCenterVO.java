package com.sportbet.vip.domain.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class VipCenterVO {
    private String levelCode;
    private String levelName;
    private Integer levelRank;
    private Long totalGrowth;
    private String nextLevelCode;
    private String nextLevelName;
    private Long nextLevelGrowth;
    private Long growthToNext;
    private Integer progressPercent;
    private BigDecimal upgradeBonus;
    private Boolean dedicatedCs;
    private BigDecimal rebateBonusRate;
    private Integer withdrawCountDaily;
    private BigDecimal withdrawAmountLimit;
    private List<VipClaimableRewardVO> claimableRewards;
    private List<VipLevelBriefVO> allLevels;
    private List<VipRewardRecordVO> recentRecords;
}
