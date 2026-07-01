package com.sportbet.agent.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("commission_record")
public class CommissionRecord {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String commissionNo;

    private Long agentId;

    private Long userId;

    private String sourceOrderNo;

    private BigDecimal betAmount;

    private BigDecimal commissionRate;

    private BigDecimal commissionAmount;

    private String settlePeriod;

    private Integer status;

    private Long ledgerId;

    private LocalDateTime createdAt;

    private LocalDateTime settledAt;
}
