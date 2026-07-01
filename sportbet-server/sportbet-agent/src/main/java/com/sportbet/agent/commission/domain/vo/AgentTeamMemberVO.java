package com.sportbet.agent.commission.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class AgentTeamMemberVO {

    private Long userId;
    private String username;
    private Integer level;
    private String levelDesc;
    private BigDecimal validBet;
    private BigDecimal winLoss;
    private LocalDateTime bindAt;
}
