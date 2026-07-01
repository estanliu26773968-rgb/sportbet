package com.sportbet.crypto.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "充提历史查询")
public class CryptoHistoryQueryDTO {

    private String chainType;
    private Integer pageNum = 1;
    private Integer pageSize = 20;
}
