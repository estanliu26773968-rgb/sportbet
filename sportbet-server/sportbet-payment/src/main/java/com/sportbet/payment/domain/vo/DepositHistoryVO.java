package com.sportbet.payment.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@Schema(description = "充值记录")
public class DepositHistoryVO {

    private String orderNo;
    private BigDecimal amount;
    private String channel;
    private String status;
    private LocalDateTime createdAt;
}
