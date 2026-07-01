package com.sportbet.report.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class ThirdPartyGameReportVO {
    private String gamePlatform;
    private String gamePlatformLabel;
    private String gameCategory;
    private String gameCategoryLabel;
    private String gameName;
    private String orderNo;
    private BigDecimal betAmount;
    private BigDecimal validBetAmount;
    private BigDecimal winLossAmount;
    private BigDecimal rebateAmount;
    private String orderStatus;
    private String orderStatusLabel;
    private LocalDateTime gameTime;
}
