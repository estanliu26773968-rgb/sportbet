package com.sportbet.lottery.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("lottery_issue")
public class LotteryIssue {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String issueNo;

    private String lotteryType;

    private LocalDateTime saleStart;

    private LocalDateTime saleEnd;

    private LocalDateTime drawTime;

    private String drawNumbers;

    private Integer status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
