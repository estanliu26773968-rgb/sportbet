package com.sportbet.crypto.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@Schema(description = "链上回调响应")
public class CryptoCallbackVO {

    private String code;
    private String message;
}
