package com.sportbet.report.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("active_member_report")
public class ActiveMemberReport {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long userId;
    private LocalDate statDate;
    private Integer newMemberCount;
    private Integer activeMemberCount;
    private Integer firstDepositCount;
    private Integer betMemberCount;
    private Integer depositMemberCount;
    private BigDecimal totalDeposit;
    private BigDecimal totalWithdraw;
    private BigDecimal totalBetAmount;
    private BigDecimal totalWinLoss;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
