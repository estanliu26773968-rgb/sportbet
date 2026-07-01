package com.sportbet.lottery.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("lottery_settlement")
public class LotterySettlement {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String settlementNo;

    private String orderNo;

    private String issueNo;

    private String lotteryType;

    private Integer prizeLevel;

    private BigDecimal prizeAmount;

    private BigDecimal netAmount;

    private String callbackId;

    private Integer status;

    private Long settleLedgerId;

    private LocalDateTime settledAt;

    private LocalDateTime createdAt;
}
