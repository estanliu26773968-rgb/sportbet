package com.sportbet.agent.service;

import com.sportbet.agent.domain.dto.CommissionQueryDTO;
import com.sportbet.agent.domain.dto.InviteDTO;
import com.sportbet.agent.domain.vo.AgentInfoVO;
import com.sportbet.agent.domain.vo.AgentReportVO;
import com.sportbet.agent.domain.vo.CommissionVO;
import com.sportbet.agent.domain.vo.InviteVO;
import com.sportbet.agent.domain.vo.PromotionTeamVO;
import com.sportbet.agent.domain.vo.TeamMemberVO;
import com.sportbet.common.result.PageResult;

import java.util.List;

public interface AgentService {

    AgentInfoVO getAgentInfo(Long userId);

    List<TeamMemberVO> getTeam(Long userId);

    AgentReportVO getReport(Long userId);

    PageResult<CommissionVO> listCommission(Long userId, CommissionQueryDTO query);

    InviteVO invite(Long userId, InviteDTO request);

    PromotionTeamVO getPromotionTeam(Long userId);

    void bindOnRegister(Long userId, String inviteCode);

    void processSportsbookSettlement(Long matchId);

    void settleCommission(String commissionNo);
}
