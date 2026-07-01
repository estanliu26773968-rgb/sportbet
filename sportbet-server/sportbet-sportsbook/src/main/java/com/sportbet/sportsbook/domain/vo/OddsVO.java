package com.sportbet.sportsbook.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class OddsVO {

    private Long oddsId;
    private Long matchId;
    private String marketType;
    private String marketTypeDesc;
    private String betType;
    private String selection;
    private String selectionDesc;
    private BigDecimal handicap;
    private BigDecimal odds;
    private Integer status;
    private Integer version;
}
