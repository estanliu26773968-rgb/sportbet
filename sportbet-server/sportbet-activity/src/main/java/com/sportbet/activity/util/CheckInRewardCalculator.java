package com.sportbet.activity.util;

import com.sportbet.activity.domain.model.ActivityRules;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;

public final class CheckInRewardCalculator {

    private CheckInRewardCalculator() {
    }

    public static BigDecimal resolveReward(List<ActivityRules.CheckInRewardRule> rewards, int streakDay) {
        if (rewards == null || rewards.isEmpty()) {
            return BigDecimal.ZERO;
        }
        return rewards.stream()
                .filter(rule -> rule.getDay() != null && rule.getDay() <= streakDay)
                .max(Comparator.comparing(ActivityRules.CheckInRewardRule::getDay))
                .map(ActivityRules.CheckInRewardRule::getAmount)
                .orElse(BigDecimal.ZERO);
    }
}
