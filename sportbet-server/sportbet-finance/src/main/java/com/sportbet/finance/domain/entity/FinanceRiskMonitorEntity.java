package com.sportbet.finance.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("finance_risk_monitor")
public class FinanceRiskMonitorEntity {
    @TableId
    private Long id;
    private Long userId;
    private String username;
    private String riskType;
    private Integer riskScore;
    private String riskReason;
    private BigDecimal relatedAmount;
    private String relatedOrderNo;
    private String status;
    private Long handlerId;
    private String handlerName;
    private LocalDateTime handleTime;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
