package com.sportbet.activity.util;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.activity.domain.enums.ActivityType;
import com.sportbet.activity.domain.model.ActivityRules;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

@Component
public class ActivityRulesParser {

    private final ObjectMapper objectMapper;

    public ActivityRulesParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public ActivityRules parse(String rulesJson, ActivityType activityType) {
        try {
            JsonNode root = objectMapper.readTree(rulesJson);
            ActivityRules rules = new ActivityRules();
            if (root.has("minDeposit")) {
                rules.setMinDeposit(root.get("minDeposit").decimalValue());
            }
            if (root.has("bonusAmount")) {
                rules.setBonusAmount(root.get("bonusAmount").decimalValue());
            }
            if (root.has("turnoverMultiple")) {
                rules.setTurnoverMultiple(root.get("turnoverMultiple").asInt());
            }
            if (root.has("periodDays")) {
                rules.setPeriodDays(root.get("periodDays").asInt());
            }
            if (root.has("gameTypes")) {
                List<String> gameTypes = new ArrayList<>();
                root.get("gameTypes").forEach(node -> gameTypes.add(node.asText()));
                rules.setGameTypes(gameTypes);
            }
            if (root.has("rewards")) {
                List<ActivityRules.CheckInRewardRule> rewardRules = new ArrayList<>();
                for (JsonNode node : root.get("rewards")) {
                    ActivityRules.CheckInRewardRule rule = new ActivityRules.CheckInRewardRule();
                    rule.setDay(node.get("day").asInt());
                    rule.setAmount(node.get("amount").decimalValue());
                    rewardRules.add(rule);
                }
                rules.setRewards(rewardRules);
            }
            if (root.has("tiers")) {
                if (activityType == ActivityType.DEPOSIT_CASHBACK) {
                    List<ActivityRules.DepositCashbackTier> tiers = new ArrayList<>();
                    for (JsonNode node : root.get("tiers")) {
                        ActivityRules.DepositCashbackTier tier = new ActivityRules.DepositCashbackTier();
                        tier.setMinDeposit(node.get("minDeposit").decimalValue());
                        tier.setRate(node.get("rate").decimalValue());
                        tiers.add(tier);
                    }
                    rules.setCashbackTiers(tiers);
                } else if (activityType == ActivityType.TURNOVER_BONUS) {
                    List<ActivityRules.TurnoverTier> tiers = new ArrayList<>();
                    for (JsonNode node : root.get("tiers")) {
                        ActivityRules.TurnoverTier tier = new ActivityRules.TurnoverTier();
                        tier.setMinTurnover(node.get("minTurnover").decimalValue());
                        tier.setReward(node.get("reward").decimalValue());
                        tiers.add(tier);
                    }
                    rules.setTurnoverTiers(tiers);
                }
            }
            return rules;
        } catch (Exception ex) {
            throw new IllegalArgumentException("活动规则解析失败", ex);
        }
    }
}
