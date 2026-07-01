package com.sportbet.casino.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
public class CasinoBetCreateVO {

    private String orderNo;
    private String roundNo;
    private BigDecimal totalStake;
    private List<BetAreaVO> betAreas;
    private Integer status;
    private String statusDesc;
}
