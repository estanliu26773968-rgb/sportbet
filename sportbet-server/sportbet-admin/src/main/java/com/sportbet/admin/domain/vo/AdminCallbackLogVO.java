package com.sportbet.admin.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class AdminCallbackLogVO {

    private String callbackId;
    private Integer signValid;
    private Integer processStatus;
    private String errorMsg;
    private BigDecimal parsedAmount;
    private LocalDateTime createdAt;
}
