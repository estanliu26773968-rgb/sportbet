package com.sportbet.agent.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.agent.domain.entity.AgentReport;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;

public interface AgentReportMapper extends BaseMapper<AgentReport> {

    AgentReport selectByAgentAndDate(@Param("agentId") Long agentId,
                                     @Param("reportDate") LocalDate reportDate);

    AgentReport selectByAgentAndDateForUpdate(@Param("agentId") Long agentId,
                                              @Param("reportDate") LocalDate reportDate);
}
