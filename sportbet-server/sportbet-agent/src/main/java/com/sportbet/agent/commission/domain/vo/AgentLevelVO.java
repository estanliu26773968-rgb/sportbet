package com.sportbet.agent.commission.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class AgentLevelVO {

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
    private String statusLabel;
    private Integer sortOrder;
    private String remark;
}
