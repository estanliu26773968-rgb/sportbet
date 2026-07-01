package com.sportbet.vip.domain.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class VipGrowthRecordVO {
    private Long id;
    private String recordNo;
    private String sourceType;
    private String sourceTypeLabel;
    private BigDecimal sourceAmount;
    private Long growthValue;
    private Long beforeGrowth;
    private Long afterGrowth;
    private String beforeLevel;
    private String afterLevel;
    private String relatedOrderNo;
    private LocalDate statDate;
    private String remark;
    private LocalDateTime createTime;
}
