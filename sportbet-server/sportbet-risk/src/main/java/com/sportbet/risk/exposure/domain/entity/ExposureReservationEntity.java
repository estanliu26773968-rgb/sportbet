package com.sportbet.risk.exposure.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("exposure_reservation")
public class ExposureReservationEntity {
    @TableId
    private Long id;
    private String reservationNo;
    private Long tenantId;
    private Long userId;
    private String bizType;
    private String bizOrderNo;
    private String idempotentKey;
    private BigDecimal totalLiability;
    private String currency;
    private String state;
    private String legDetailsJson;
    private LocalDateTime expireAt;
    private LocalDateTime commitAt;
    private LocalDateTime releaseAt;
    private String releaseReason;
    private Integer version;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
