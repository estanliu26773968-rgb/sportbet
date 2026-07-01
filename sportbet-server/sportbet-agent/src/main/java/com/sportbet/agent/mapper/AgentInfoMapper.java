package com.sportbet.agent.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.agent.domain.entity.AgentInfo;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface AgentInfoMapper extends BaseMapper<AgentInfo> {

    AgentInfo selectByUserId(@Param("userId") Long userId);

    AgentInfo selectByAgentCode(@Param("agentCode") String agentCode);

    AgentInfo selectByIdForUpdate(@Param("id") Long id);

    List<AgentInfo> selectByParentAgentId(@Param("parentAgentId") Long parentAgentId);
}
