package com.sportbet.operation.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class AccountChangeLogVO {

    private LocalDateTime createdAt;
    private String username;
    private Long userId;
    private String changeNo;
    private String changeType;
    private String changeTypeLabel;
    private String changeStatus;
    private String changeStatusLabel;
    private BigDecimal beforeBalance;
    private BigDecimal amount;
    private BigDecimal afterBalance;
    private String currency;
    private String sourceModule;
    private String relatedOrderNo;
    private String operatorName;
    private String remark;
}
