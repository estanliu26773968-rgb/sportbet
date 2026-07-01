package com.sportbet.agent.commission.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("agent_level")
public class AgentLevelConfig {

    @TableId
    private Long id;
    private String levelCode;
    private String levelName;
    private Integer levelRank;
    private BigDecimal sportsRate;
    private BigDecimal lotteryRate;
    private BigDecimal liveRate;
    private BigDecimal slotRate;
    private BigDecimal chessRate;
    private String status;
    private Integer sortOrder;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
