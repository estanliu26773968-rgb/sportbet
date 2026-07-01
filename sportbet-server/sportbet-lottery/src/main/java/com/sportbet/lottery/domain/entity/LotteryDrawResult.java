package com.sportbet.lottery.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("lottery_result")
public class LotteryDrawResult {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String lotteryType;

    private String period;

    private String drawNumbers;

    private LocalDateTime drawTime;

    private String source;

    private String callbackId;

    private Integer signVerified;

    private String rawPayload;

    private Integer status;

    private LocalDateTime confirmedAt;

    private LocalDateTime createdAt;
}
