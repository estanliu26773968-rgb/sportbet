package com.sportbet.vip.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("vip_growth_record")
public class VipGrowthRecordEntity {
    @TableId
    private Long id;
    private String recordNo;
    private Long userId;
    private String username;
    private String sourceType;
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
