package com.sportbet.slot.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class SlotSessionVO {

    private Long sessionId;
    private String sessionNo;
    private Long gameId;
    private String gameName;
    private Integer freeSpinRemaining;
    private String providerSessionToken;
    private LocalDateTime expiredAt;
}
