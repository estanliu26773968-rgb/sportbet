package com.sportbet.finance.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("finance_manual_adjust")
public class FinanceManualAdjustEntity {
    @TableId
    private Long id;
    private String adjustNo;
    private Long userId;
    private String username;
    private String direction;
    private BigDecimal amount;
    private BigDecimal beforeBalance;
    private BigDecimal afterBalance;
    private String currency;
    private String reason;
    private String status;
    private Long operatorId;
    private String operatorName;
    private Long approverId;
    private String approverName;
    private LocalDateTime approveTime;
    private LocalDateTime executeTime;
    private String relatedLedgerNo;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
