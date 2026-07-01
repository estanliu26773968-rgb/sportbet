package com.sportbet.crypto.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@Schema(description = "充值记录")
public class CryptoRechargeVO {

    private String rechargeNo;
    private String chainType;
    private String txHash;
    private BigDecimal amount;
    private Integer confirmations;
    private Integer requiredConfirmations;
    private Integer status;
    private String statusDesc;
    private Long ledgerId;
    private LocalDateTime confirmedAt;
    private LocalDateTime createdAt;
}
