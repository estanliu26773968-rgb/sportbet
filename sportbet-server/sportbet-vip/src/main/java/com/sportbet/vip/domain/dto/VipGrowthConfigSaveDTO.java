package com.sportbet.vip.domain.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class VipGrowthConfigSaveDTO {
    private Long id;
    private String sourceType;
    private String sourceName;
    private BigDecimal amountPerUnit;
    private BigDecimal growthPerUnit;
    private String status;
    private Integer sortOrder;
    private String remark;
}
