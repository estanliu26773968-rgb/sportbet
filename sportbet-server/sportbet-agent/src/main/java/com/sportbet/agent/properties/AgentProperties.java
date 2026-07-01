package com.sportbet.agent.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;

@ConfigurationProperties(prefix = "sportbet.agent")
public class AgentProperties {

    private BigDecimal defaultL1Rate = new BigDecimal("0.0500");
    private BigDecimal defaultL2Rate = new BigDecimal("0.0200");
    private boolean commissionSettleImmediate = true;

    public BigDecimal getDefaultL1Rate() {
        return defaultL1Rate;
    }

    public void setDefaultL1Rate(BigDecimal defaultL1Rate) {
        this.defaultL1Rate = defaultL1Rate;
    }

    public BigDecimal getDefaultL2Rate() {
        return defaultL2Rate;
    }

    public void setDefaultL2Rate(BigDecimal defaultL2Rate) {
        this.defaultL2Rate = defaultL2Rate;
    }

    public boolean isCommissionSettleImmediate() {
        return commissionSettleImmediate;
    }

    public void setCommissionSettleImmediate(boolean commissionSettleImmediate) {
        this.commissionSettleImmediate = commissionSettleImmediate;
    }
}
