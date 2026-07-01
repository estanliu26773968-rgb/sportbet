package com.sportbet.payment.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(description = "创建充值订单请求")
public class RechargeCreateDTO {

    @NotBlank(message = "渠道编码不能为空")
    @Schema(description = "渠道编码", example = "ALIPAY")
    private String channelCode;

    @NotNull(message = "充值金额不能为空")
    @DecimalMin(value = "0.0001", message = "充值金额必须大于0")
    @Schema(description = "充值金额", example = "100.0000")
    private BigDecimal amount;

    @Schema(description = "幂等键（防重复提交）")
    private String idempotentKey;
}
