package com.sportbet.agent.util;

import com.sportbet.agent.domain.entity.AgentInfo;
import com.sportbet.agent.domain.enums.AgentLevel;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

public final class CommissionCalculator {

    private CommissionCalculator() {
    }

    @Data
    @Builder
    public static class CommissionItem {
        private Long agentId;
        private BigDecimal rate;
        private BigDecimal amount;
    }

    public static List<CommissionItem> calculate(AgentInfo directAgent, AgentInfo parentAgent,
                                                 BigDecimal betAmount) {
        List<CommissionItem> items = new ArrayList<>();
        if (directAgent == null || betAmount == null) {
            return items;
        }
        if (directAgent.getLevel() != null && directAgent.getLevel() == AgentLevel.AGENT_L2.getCode()) {
            addItem(items, item(directAgent.getId(), directAgent.getCommissionRate(), betAmount));
            if (parentAgent != null && parentAgent.getLevel() == AgentLevel.AGENT_L1.getCode()) {
                addItem(items, item(parentAgent.getId(), parentAgent.getCommissionRate(), betAmount));
            }
        } else if (directAgent.getLevel() != null && directAgent.getLevel() == AgentLevel.AGENT_L1.getCode()) {
            addItem(items, item(directAgent.getId(), directAgent.getCommissionRate(), betAmount));
        }
        return items;
    }

    private static void addItem(List<CommissionItem> items, CommissionItem item) {
        if (item != null) {
            items.add(item);
        }
    }

    private static CommissionItem item(Long agentId, BigDecimal rate, BigDecimal betAmount) {
        BigDecimal safeRate = rate == null ? BigDecimal.ZERO : rate;
        BigDecimal amount = betAmount.multiply(safeRate).setScale(4, RoundingMode.HALF_UP);
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            return null;
        }
        return CommissionItem.builder().agentId(agentId).rate(safeRate).amount(amount).build();
    }
}
