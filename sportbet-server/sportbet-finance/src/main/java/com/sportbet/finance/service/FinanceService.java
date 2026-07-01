package com.sportbet.finance.service;

import com.sportbet.common.result.PageResult;
import com.sportbet.finance.domain.dto.FinanceAuditActionDTO;
import com.sportbet.finance.domain.dto.FinanceManualAdjustDTO;
import com.sportbet.finance.domain.dto.FinanceQueryDTO;
import com.sportbet.finance.domain.vo.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface FinanceService {

    FinanceDashboardVO getDashboard();

    PageResult<FinanceRechargeAuditVO> listRechargeAudits(FinanceQueryDTO query);

    void auditRecharge(Long id, FinanceAuditActionDTO action, Long operatorId, String operatorName);

    PageResult<FinanceWithdrawAuditVO> listWithdrawAudits(FinanceQueryDTO query);

    void auditWithdraw(Long id, FinanceAuditActionDTO action, Long operatorId, String operatorName);

    PageResult<FinanceManualAdjustVO> listManualAdjusts(FinanceQueryDTO query);

    FinanceManualAdjustVO applyManualAdjust(FinanceManualAdjustDTO dto, Long operatorId, String operatorName);

    void approveManualAdjust(Long id, boolean approved, Long approverId, String approverName, String remark);

    PageResult<FinanceTransferVO> listTransfers(FinanceQueryDTO query);

    PageResult<Map<String, Object>> listLedgerSummary(FinanceQueryDTO query);

    PageResult<FinanceDailyReportVO> listDailyReports(FinanceQueryDTO query);

    PageResult<FinanceMonthlyReportVO> listMonthlyReports(FinanceQueryDTO query);

    PageResult<FinanceRiskMonitorVO> listRiskMonitors(FinanceQueryDTO query);

    void handleRisk(Long id, FinanceAuditActionDTO action, Long handlerId, String handlerName);

    int syncRechargeAudits();

    int syncWithdrawAudits();

    int generateDailyReport(LocalDate date);

    int generateMonthlyReport(String month);

    int scanLargeTransactions();

    int scanRiskFunds();
}
