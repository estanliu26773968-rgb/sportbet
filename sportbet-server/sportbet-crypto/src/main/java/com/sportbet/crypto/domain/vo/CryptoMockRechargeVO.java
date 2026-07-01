package com.sportbet.crypto.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
@Schema(description = "开发环境模拟 USDT 充值结果")
public class CryptoMockRechargeVO {

    private String rechargeNo;
    private String chainType;
    private String txHash;
    private BigDecimal amount;
    private Integer status;
    private String statusDesc;
    private Long ledgerId;
}
