package com.sportbet.crypto.domain.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;

@Data
@Schema(description = "提现链上回调")
public class CryptoWithdrawCallbackDTO {

    @Schema(description = "链上地址（兼容字段；提现场景可与 toAddress 二选一）")
    private String address;

    @Schema(description = "提现目标地址（验签与订单匹配优先使用）")
    private String toAddress;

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

    @Schema(description = "提现单号")
    private String withdrawNo;

    @JsonIgnore
    public String resolveCallbackAddress() {
        if (StringUtils.hasText(toAddress)) {
            return toAddress;
        }
        return address;
    }

    @JsonIgnore
    public boolean hasCallbackAddress() {
        return StringUtils.hasText(resolveCallbackAddress());
    }
}
