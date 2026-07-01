package com.sportbet.agent.mq;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class AgentMessage {

    private String messageId;
    private String commissionNo;
    private Long agentId;
    private Long matchId;
    private String sourceOrderNo;
    private BigDecimal commissionAmount;
}
