package com.sportbet.agent.commission.service;

import com.sportbet.agent.commission.domain.dto.AgentCommissionAuditQueryDTO;
import com.sportbet.agent.commission.domain.dto.AgentCommissionConfigSaveDTO;
import com.sportbet.agent.commission.domain.dto.AgentLevelSaveDTO;
import com.sportbet.agent.commission.domain.vo.AgentCommissionAuditVO;
import com.sportbet.agent.commission.domain.vo.AgentCommissionConfigVO;
import com.sportbet.agent.commission.domain.vo.AgentCommissionRiskVO;
import com.sportbet.agent.commission.domain.vo.AgentLevelVO;
import com.sportbet.agent.commission.domain.vo.AgentTeamReportVO;
import com.sportbet.common.result.PageResult;

import java.util.List;

public interface AgentCommissionService {

    List<AgentLevelVO> listLevels();

    AgentLevelVO saveLevel(AgentLevelSaveDTO dto);

    void deleteLevel(Long id);

    AgentCommissionConfigVO getActiveConfig();

    AgentCommissionConfigVO saveConfig(AgentCommissionConfigSaveDTO dto);

    AgentTeamReportVO getTeamReport(Long userId);

    void refreshTeamStatistics(Long agentId);

    int runPeriodSettlement(String settleCycle);

    PageResult<AgentCommissionAuditVO> listAudits(AgentCommissionAuditQueryDTO query);

    void approveAudit(Long id, Long operatorId, String operatorName);

    void rejectAudit(Long id, Long operatorId, String operatorName, String remark);

    int batchIssue(List<Long> ids, Long operatorId, String operatorName);

    int autoIssuePending();

    PageResult<AgentCommissionRiskVO> listRisks(AgentCommissionAuditQueryDTO query);

    void approveRisk(Long id, Long operatorId, String operatorName);

    void rejectRisk(Long id, Long operatorId, String operatorName, String remark);

    void blacklistRisk(Long id, Long operatorId, String operatorName, String remark);
}
