package com.sportbet.lottery.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("lottery_order")
public class LotteryOrder {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String orderNo;

    private Long userId;

    private String lotteryType;

    private String period;

    private Integer betMode;

    private String betNumbers;

    private Integer betCount;

    private Integer multiple;

    private BigDecimal amount;

    private Integer isChase;

    private String chaseId;

    private Integer chaseRemaining;

    private Integer status;

    private Integer prizeLevel;

    private BigDecimal prizeAmount;

    @TableField("debit_ledger_id")
    private Long freezeLedgerId;

    private Long prizeLedgerId;

    private String idempotentKey;

    private String clientIp;

    private Integer chaseSeq;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
