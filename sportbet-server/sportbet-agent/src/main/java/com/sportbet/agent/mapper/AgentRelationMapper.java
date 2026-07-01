package com.sportbet.agent.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.agent.domain.entity.AgentRelation;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface AgentRelationMapper extends BaseMapper<AgentRelation> {

    AgentRelation selectByUserId(@Param("userId") Long userId);

    List<AgentRelation> selectByAgentId(@Param("agentId") Long agentId);

    List<AgentRelation> selectByAgentPathPrefix(@Param("pathPrefix") String pathPrefix);
}
