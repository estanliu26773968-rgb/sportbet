package com.sportbet.operation.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class ThirdGameBetOrderVO {

    private String username;
    private Long userId;
    private String gamePlatform;
    private String gamePlatformLabel;
    private String gameName;
    private String orderNo;
    private BigDecimal betAmount;
    private BigDecimal validBetAmount;
    private BigDecimal winLossAmount;
    private BigDecimal rebateAmount;
    private String orderStatus;
    private LocalDateTime betTime;
    private LocalDateTime settleTime;
}
