package com.sportbet.lottery.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("lottery_chase")
public class LotteryChase {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String chaseNo;

    private Long userId;

    private String lotteryType;

    private String betNumbers;

    private Integer betCount;

    private Integer multiple;

    private BigDecimal amountPerPeriod;

    private Integer totalPeriods;

    private Integer remainingPeriods;

    private Integer stopOnWin;

    private Integer status;

    private String startIssueNo;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
