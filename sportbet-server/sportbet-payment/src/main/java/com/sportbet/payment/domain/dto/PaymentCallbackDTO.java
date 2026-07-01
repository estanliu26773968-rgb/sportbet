package com.sportbet.payment.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(description = "第三方支付回调请求")
public class PaymentCallbackDTO {

    @NotBlank
    @Schema(description = "商户号")
    private String merchantNo;

    @NotBlank
    @Schema(description = "平台订单号")
    private String orderNo;

    @NotBlank
    @Schema(description = "第三方订单号")
    private String thirdOrderNo;

    @NotNull
    @Schema(description = "支付金额")
    private BigDecimal amount;

    @NotBlank
    @Schema(description = "支付状态 SUCCESS/FAIL")
    private String status;

    @NotBlank
    @Schema(description = "时间戳")
    private String timestamp;

    @NotBlank
    @Schema(description = "签名")
    private String sign;
}
