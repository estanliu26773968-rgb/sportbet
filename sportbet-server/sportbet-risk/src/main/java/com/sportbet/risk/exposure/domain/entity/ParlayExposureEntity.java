package com.sportbet.risk.exposure.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("parlay_exposure")
public class ParlayExposureEntity {
    @TableId
    private Long id;
    private Long tenantId;
    private String orderNo;
    private Long userId;
    private String reservationNo;
    private BigDecimal totalLiability;
    private Integer legCount;
    private String legAllocationsJson;
    private String state;
    private String idempotentKey;
    private Integer version;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
