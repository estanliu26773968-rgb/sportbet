package com.sportbet.dashboard.domain.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Data
public class DashboardVipVO {
    private Map<String, Integer> levelDistribution;
    private Integer todayUpgradeCount;
    private BigDecimal rewardIssuedAmount;
    private BigDecimal pendingClaimAmount;
    private List<VipLevelItem> levels;

    @Data
    public static class VipLevelItem {
        private String levelCode;
        private Integer count;
    }
}
