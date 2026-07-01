package com.sportbet.casino.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class CasinoTableVO {

    private Long tableId;
    private String tableCode;
    private String tableName;
    private String gameType;
    private BigDecimal minBet;
    private BigDecimal maxBet;
    private String dealerName;
    private String currentRoundNo;
    private Integer onlinePlayers;
    private String streamUrl;
    private Integer status;
    private String statusDesc;
    private String roundStatus;
}
