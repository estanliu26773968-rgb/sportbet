package com.sportbet.vip.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("vip_level")
public class VipLevelEntity {
    @TableId
    private Long id;
    private String levelCode;
    private String levelName;
    private Integer levelRank;
    private Long requiredGrowth;
    private BigDecimal upgradeBonus;
    private BigDecimal weeklyBonus;
    private BigDecimal monthlyBonus;
    private BigDecimal birthdayBonus;
    private BigDecimal rescueBonus;
    private String status;
    private Integer sortOrder;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
