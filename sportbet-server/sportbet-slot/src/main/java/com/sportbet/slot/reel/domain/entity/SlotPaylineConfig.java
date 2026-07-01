package com.sportbet.slot.reel.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("slot_payline_config")
public class SlotPaylineConfig {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String gameCode;
    private Integer lineIndex;
    private String positionsJson;
    private Integer enabled;
}
