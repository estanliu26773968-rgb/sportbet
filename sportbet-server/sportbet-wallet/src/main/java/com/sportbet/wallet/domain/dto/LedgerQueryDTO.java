package com.sportbet.wallet.domain.dto;

import com.sportbet.wallet.domain.enums.LedgerBizType;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class LedgerQueryDTO {

    private Long userId;

    private LedgerBizType bizType;

    private String bizOrderNo;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    private Integer page = 1;

    private Integer size = 20;
}
