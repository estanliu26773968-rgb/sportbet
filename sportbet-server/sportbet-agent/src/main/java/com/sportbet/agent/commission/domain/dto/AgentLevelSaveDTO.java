package com.sportbet.agent.commission.domain.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class AgentLevelSaveDTO {

    private Long id;
    private String levelCode;
    private String levelName;
    private Integer levelRank;
    private BigDecimal sportsRate;
    private BigDecimal lotteryRate;
    private BigDecimal liveRate;
    private BigDecimal slotRate;
    private BigDecimal chessRate;
    private String status;
    private Integer sortOrder;
    private String remark;
}
