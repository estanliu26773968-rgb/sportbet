package com.sportbet.finance.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("finance_transfer_record")
public class FinanceTransferRecordEntity {
    @TableId
    private Long id;
    private String transferNo;
    private Long userId;
    private String username;
    private String platform;
    private String direction;
    private BigDecimal amount;
    private String status;
    private String relatedOrderNo;
    private LocalDateTime transferTime;
    private String remark;
    private LocalDateTime createTime;
}
