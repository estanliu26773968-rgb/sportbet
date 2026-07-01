package com.sportbet.casino.blackjack.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("blackjack_hand")
public class BlackjackHand {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long orderId;
    private String orderNo;
    private Integer handIndex;
    private String role;
    private String cardsJson;
    private Integer handValue;
    private Integer isBlackjack;
    private Integer isBust;
    private Integer isStood;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
