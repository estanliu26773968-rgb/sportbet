package com.sportbet.lottery.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("lottery_bet_line")
public class LotteryBetLine {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String orderNo;

    private Integer lineNo;

    private String numbers;

    private Integer status;

    private Integer prizeLevel;

    private BigDecimal prizeAmount;

    private LocalDateTime createdAt;
}
