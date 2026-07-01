package com.sportbet.vip.domain.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class VipGrowthConfigVO {
    private Long id;
    private String sourceType;
    private String sourceName;
    private BigDecimal amountPerUnit;
    private BigDecimal growthPerUnit;
    private String status;
    private String statusLabel;
    private Integer sortOrder;
    private String remark;
    private String ruleDesc;
}
