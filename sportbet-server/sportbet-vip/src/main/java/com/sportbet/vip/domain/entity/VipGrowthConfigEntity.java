package com.sportbet.vip.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("vip_growth_config")
public class VipGrowthConfigEntity {
    @TableId
    private Long id;
    private String sourceType;
    private String sourceName;
    private BigDecimal amountPerUnit;
    private BigDecimal growthPerUnit;
    private String status;
    private Integer sortOrder;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
