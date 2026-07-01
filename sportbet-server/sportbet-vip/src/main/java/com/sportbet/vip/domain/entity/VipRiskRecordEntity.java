package com.sportbet.vip.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("vip_risk_record")
public class VipRiskRecordEntity {
    @TableId
    private Long id;
    private Long userId;
    private String username;
    private String riskType;
    private String riskReason;
    private Integer relatedCount;
    private String status;
    private Long auditorId;
    private String auditorName;
    private LocalDateTime reviewTime;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
