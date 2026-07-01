package com.sportbet.vip.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("vip_privilege")
public class VipPrivilegeEntity {
    @TableId
    private Long id;
    private Long levelId;
    private String levelCode;
    private Integer withdrawCountDaily;
    private BigDecimal withdrawAmountLimit;
    private Integer dedicatedCs;
    private Integer activityEligible;
    private BigDecimal rebateBonusRate;
    private String iconUrl;
    private String privilegeDesc;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
