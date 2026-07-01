package com.sportbet.crypto.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@Schema(description = "提现记录")
public class CryptoWithdrawVO {

    private String withdrawNo;
    private String chainType;
    private String toAddress;
    private BigDecimal amount;
    private BigDecimal fee;
    private BigDecimal actualAmount;
    private String txHash;
    private Integer status;
    private String statusDesc;
    private String failReason;
    private LocalDateTime createdAt;
}
