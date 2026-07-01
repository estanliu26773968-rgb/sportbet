package com.sportbet.operation.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("third_game_bet_order")
public class ThirdGameBetOrder {

    @TableId
    private Long id;
    private String orderNo;
    private Long userId;
    private String username;
    private String gamePlatform;
    private String gameCategory;
    private String gameName;
    private BigDecimal betAmount;
    private BigDecimal validBetAmount;
    private BigDecimal winLossAmount;
    private BigDecimal rebateAmount;
    private String orderStatus;
    private LocalDateTime betTime;
    private LocalDateTime settleTime;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
