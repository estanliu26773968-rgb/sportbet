package com.sportbet.payment.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
@Schema(description = "创建充值响应")
public class RechargeCreateVO {

    @Schema(description = "订单号")
    private String orderNo;

    @Schema(description = "支付链接（模拟）")
    private String payUrl;

    @Schema(description = "过期时间")
    private LocalDateTime expireAt;
}
