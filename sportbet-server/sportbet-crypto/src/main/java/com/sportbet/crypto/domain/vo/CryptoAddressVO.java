package com.sportbet.crypto.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@Schema(description = "充值地址")
public class CryptoAddressVO {

    private String chainType;
    private String address;
    private Integer requiredConfirmations;
    private String currency;
}
