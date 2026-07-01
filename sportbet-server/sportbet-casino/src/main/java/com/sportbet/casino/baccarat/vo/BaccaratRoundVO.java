package com.sportbet.casino.baccarat.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
@Builder
public class BaccaratRoundVO {

    private Long roundId;
    private Long tableId;
    private String roundNo;
    private Integer shoeNo;
    private Integer roundIndex;
    private String status;
    private String statusDesc;
    private Integer betSeconds;
    private Integer countdownSeconds;
    private LocalDateTime countdownEndAt;
    private Integer bankerPoint;
    private Integer playerPoint;
    private String result;
    private Boolean bankerPair;
    private Boolean playerPair;
    private Boolean luckySix;
    private Boolean perfectPair;
    private Boolean anyPair;
    private Boolean superSix;
    private Boolean pandaEight;
    private List<Map<String, Object>> cards;
    private BigDecimal totalBetAmount;
    private Integer bettorCount;
    private LocalDateTime startedAt;
}
