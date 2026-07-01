package com.sportbet.finance.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("finance_recharge_audit")
public class FinanceRechargeAuditEntity {
    @TableId
    private Long id;
    private String auditNo;
    private String orderNo;
    private Long userId;
    private String username;
    private BigDecimal amount;
    private BigDecimal actualAmount;
    private String payMethod;
    private String channelName;
    private String arrivalStatus;
    private String auditStatus;
    private Integer riskFlag;
    private LocalDateTime submitTime;
    private LocalDateTime auditTime;
    private Long auditorId;
    private String auditorName;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
