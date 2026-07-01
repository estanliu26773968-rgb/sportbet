package com.sportbet.slot.reel.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("slot_result")
public class SlotResult {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long orderId;
    private String orderNo;
    private String reelGridJson;
    private String hitPaylinesJson;
    private Integer scatterCount;
    private Integer wildCount;
    private LocalDateTime createdAt;
}
