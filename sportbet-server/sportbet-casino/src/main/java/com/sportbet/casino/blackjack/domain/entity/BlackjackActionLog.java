package com.sportbet.casino.blackjack.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("blackjack_action_log")
public class BlackjackActionLog {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long orderId;
    private String orderNo;
    private Integer handIndex;
    private String action;
    private String cardDrawn;
    private Integer handValueAfter;
    private LocalDateTime createdAt;
}
