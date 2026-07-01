package com.sportbet.admin.domain.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class AdminWalletAdjustDTO {

    @NotNull(message = "用户ID不能为空")
    private Long userId;

    @NotBlank(message = "账户类型不能为空")
    private String accountType;

    private String currency;

    private String chainType;

    @NotBlank(message = "调账方向不能为空")
    private String direction;

    @NotNull(message = "调账金额不能为空")
    @DecimalMin(value = "0.0001", message = "调账金额必须大于0")
    private BigDecimal amount;

    @NotBlank(message = "调账原因不能为空")
    private String reason;
}
