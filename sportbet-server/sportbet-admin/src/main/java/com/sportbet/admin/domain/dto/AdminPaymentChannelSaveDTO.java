package com.sportbet.admin.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class AdminPaymentChannelSaveDTO {

    private Long channelId;

    @NotBlank(message = "渠道编码不能为空")
    private String channelCode;

    @NotBlank(message = "渠道名称不能为空")
    private String channelName;

    @NotBlank(message = "渠道类型不能为空")
    private String channelType;

    @NotBlank(message = "方向不能为空")
    private String direction;

    private String merchantId;

    private String apiKey;

    private String callbackUrl;

    @NotBlank(message = "结算类型不能为空")
    private String settlementType;

    private BigDecimal feeRate;

    private BigDecimal minAmount;

    private BigDecimal maxAmount;

    @NotNull(message = "状态不能为空")
    private Integer status;

    private String configJson;
}
