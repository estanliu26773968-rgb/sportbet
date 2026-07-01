package com.sportbet.casino.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class CasinoSessionVO {

    private Long sessionId;
    private String sessionNo;
    private Long tableId;
    private String tableName;
    private String gameType;
    private String currentRoundNo;
    private String roundStatus;
    private Integer tableStatus;
    private LocalDateTime expiredAt;
}
