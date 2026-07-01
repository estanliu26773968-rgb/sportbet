package com.sportbet.agent.mapper;

import com.sportbet.agent.domain.model.SettledBetRow;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface AgentBetOrderMapper {

    List<SettledBetRow> selectSettledByMatchId(@Param("matchId") Long matchId);
}
