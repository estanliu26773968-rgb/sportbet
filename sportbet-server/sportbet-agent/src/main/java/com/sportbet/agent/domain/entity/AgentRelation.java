package com.sportbet.agent.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("agent_relation")
public class AgentRelation {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long userId;

    private Long agentId;

    private Long parentAgentId;

    private String agentPath;

    private Integer level;

    private String bindSource;

    private Integer status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
