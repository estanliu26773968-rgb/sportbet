package com.sportbet.casino.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("casino_settlement")
public class CasinoSettlement {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String settlementNo;

    private String orderNo;

    private String roundNo;

    private String providerRoundId;

    private String gameResult;

    private BigDecimal winAmount;

    private BigDecimal lossAmount;

    private BigDecimal netAmount;

    private String resultType;

    private String callbackId;

    private Integer status;

    private Long settleLedgerId;

    private String rawCallback;

    private LocalDateTime settledAt;

    private LocalDateTime createdAt;
}
