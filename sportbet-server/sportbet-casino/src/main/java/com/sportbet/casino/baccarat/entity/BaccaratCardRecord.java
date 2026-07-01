package com.sportbet.casino.baccarat.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("baccarat_card_record")
public class BaccaratCardRecord {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long tenantId;

    private Long roundId;

    private Long tableId;

    private String roundNo;

    private String side;

    private Integer cardIndex;

    private String suit;

    @TableField("`rank`")
    private String rank;

    private Integer pointValue;

    private LocalDateTime createdAt;
}
