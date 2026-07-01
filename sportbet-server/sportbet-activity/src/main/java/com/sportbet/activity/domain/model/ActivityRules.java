package com.sportbet.activity.domain.model;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class ActivityRules {

    private BigDecimal minDeposit;
    private BigDecimal bonusAmount;
    private Integer turnoverMultiple;
    private List<CheckInRewardRule> rewards;
    private List<DepositCashbackTier> cashbackTiers;
    private List<String> gameTypes;
    private Integer periodDays;
    private List<TurnoverTier> turnoverTiers;

    @Data
    public static class CheckInRewardRule {
        private Integer day;
        private BigDecimal amount;
    }

    @Data
    public static class DepositCashbackTier {
        private BigDecimal minDeposit;
        private BigDecimal rate;
    }

    @Data
    public static class TurnoverTier {
        private BigDecimal minTurnover;
        private BigDecimal reward;
    }
}
