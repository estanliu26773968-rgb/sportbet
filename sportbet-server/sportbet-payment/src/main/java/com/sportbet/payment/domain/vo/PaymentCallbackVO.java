package com.sportbet.payment.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@Schema(description = "支付回调响应")
public class PaymentCallbackVO {

    @Schema(description = "SUCCESS/FAIL")
    private String code;

    @Schema(description = "消息")
    private String message;
}
