package com.sportbet.finance.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("finance_withdraw_audit")
public class FinanceWithdrawAuditEntity {
    @TableId
    private Long id;
    private String auditNo;
    private String orderNo;
    private Long userId;
    private String username;
    private BigDecimal amount;
    private BigDecimal fee;
    private BigDecimal actualAmount;
    private String withdrawMethod;
    private String accountInfo;
    private String auditStatus;
    private String riskStatus;
    private LocalDateTime applyTime;
    private LocalDateTime auditTime;
    private Long auditorId;
    private String auditorName;
    private Long payerId;
    private String payerName;
    private LocalDateTime paidTime;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
