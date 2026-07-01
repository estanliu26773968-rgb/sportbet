package com.sportbet.report.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("third_party_game_report")
public class ThirdPartyGameReport {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long userId;
    private String gamePlatform;
    private String gameCategory;
    private String gameName;
    private String orderNo;
    private BigDecimal betAmount;
    private BigDecimal validBetAmount;
    private BigDecimal winLossAmount;
    private BigDecimal rebateAmount;
    private String orderStatus;
    private LocalDateTime gameTime;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
