package com.sportbet.payment.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("reconciliation_record")
public class ReconciliationRecord {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String reconNo;

    private Long channelId;

    private LocalDate reconDate;

    private BigDecimal channelTotalAmount;

    private BigDecimal platformTotalAmount;

    private BigDecimal diffAmount;

    private Integer channelTotalCount;

    private Integer platformTotalCount;

    private Integer diffCount;

    private Integer status;

    private String diffDetail;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
