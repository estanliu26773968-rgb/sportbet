package com.sportbet.admin.domain.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
public class AdminLedgerQueryDTO extends AdminPageQueryDTO {

    private Long userId;
    private String bizType;
    /** 账变分类：RECHARGE/WITHDRAW/SPORT/LOTTERY/CASINO/SLOT/PAYOUT/ACTIVITY/AGENT */
    private String bizCategory;
    private String bizOrderNo;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
}
