package com.sportbet.payment.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@Schema(description = "提现结果")
public class WithdrawResultVO {

    private String orderNo;
    private BigDecimal amount;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime successAt;
}
