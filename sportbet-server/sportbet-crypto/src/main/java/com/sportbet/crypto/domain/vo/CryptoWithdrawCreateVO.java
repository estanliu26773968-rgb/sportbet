package com.sportbet.crypto.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
@Schema(description = "提现申请响应")
public class CryptoWithdrawCreateVO {

    private String withdrawNo;
    private String chainType;
    private BigDecimal amount;
    private BigDecimal fee;
    private BigDecimal actualAmount;
    private Integer status;
}
