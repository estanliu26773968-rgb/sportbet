package com.sportbet.slot.reel.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class SlotOrderVO {

    private String orderNo;
    private String gameCode;
    private BigDecimal betAmount;
    private BigDecimal winAmount;
    private BigDecimal totalMultiplier;
    private String status;
    private String statusDesc;
    private String settleStatus;
    private String settleStatusDesc;
    private List<List<String>> reelGrid;
    private List<PaylineHitVO> paylineHits;
    private Integer scatterCount;
    private Integer wildCount;
    private LocalDateTime createdAt;
    private LocalDateTime settledAt;
}
