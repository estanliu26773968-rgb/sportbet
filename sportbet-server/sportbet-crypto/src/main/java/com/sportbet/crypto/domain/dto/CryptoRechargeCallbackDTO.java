package com.sportbet.crypto.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(description = "充值链上回调")
public class CryptoRechargeCallbackDTO {

    @NotBlank
    private String address;

    @NotBlank
    private String txHash;

    @NotBlank
    private String chain;

    @NotNull
    private BigDecimal amount;

    @NotNull
    private Integer confirmations;

    @NotBlank
    private String status;

    @NotBlank
    private String timestamp;

    @NotBlank
    private String sign;
}
