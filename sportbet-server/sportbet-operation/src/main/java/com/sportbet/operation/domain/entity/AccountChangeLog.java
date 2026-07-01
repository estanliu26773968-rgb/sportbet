package com.sportbet.operation.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("account_change_log")
public class AccountChangeLog {

    @TableId
    private Long id;
    private String changeNo;
    private Long userId;
    private String username;
    private String changeType;
    private String changeStatus;
    private BigDecimal amount;
    private BigDecimal beforeBalance;
    private BigDecimal afterBalance;
    private String currency;
    private String sourceModule;
    private String relatedOrderNo;
    private Long operatorId;
    private String operatorName;
    private String remark;
    private LocalDateTime createdAt;
}
