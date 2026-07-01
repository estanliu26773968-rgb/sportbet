package com.sportbet.admin.service;

import com.sportbet.activity.domain.vo.RewardVO;
import com.sportbet.admin.domain.dto.AdminAuditLogQueryDTO;
import com.sportbet.admin.domain.dto.AdminFundOverviewQueryDTO;
import com.sportbet.admin.domain.dto.AdminFundReconcileQueryDTO;
import com.sportbet.admin.domain.dto.AdminLedgerQueryDTO;
import com.sportbet.admin.domain.dto.AdminActivityQueryDTO;
import com.sportbet.admin.domain.dto.AdminActivityUpdateDTO;
import com.sportbet.admin.domain.dto.AdminFreezeQueryDTO;
import com.sportbet.admin.domain.dto.AdminMatchQueryDTO;
import com.sportbet.admin.domain.dto.AdminMatchStatusUpdateDTO;
import com.sportbet.admin.domain.dto.AdminOddsQueryDTO;
import com.sportbet.admin.domain.dto.AdminOddsUpdateDTO;
import com.sportbet.admin.domain.dto.AdminOrderQueryDTO;
import com.sportbet.admin.domain.dto.AdminPaymentChannelSaveDTO;
import com.sportbet.admin.domain.dto.AdminResettleDTO;
import com.sportbet.admin.domain.dto.AdminSystemConfigSaveDTO;
import com.sportbet.admin.domain.dto.AdminRewardReissueDTO;
import com.sportbet.admin.domain.dto.AdminRiskQueryDTO;
import com.sportbet.admin.domain.dto.AdminUserActionDTO;
import com.sportbet.admin.domain.dto.AdminUserQueryDTO;
import com.sportbet.admin.domain.dto.AdminWalletAdjustDTO;
import com.sportbet.admin.domain.dto.AdminWalletQueryDTO;
import com.sportbet.admin.domain.dto.AdminWithdrawAuditDTO;
import com.sportbet.admin.domain.vo.AdminActivityDetailVO;
import com.sportbet.admin.domain.vo.AdminActivityRecordVO;
import com.sportbet.admin.domain.vo.AdminCheckInRecordVO;
import com.sportbet.admin.domain.vo.AdminActionResultVO;
import com.sportbet.admin.domain.vo.AdminAgentReportVO;
import com.sportbet.admin.domain.vo.AdminAgentTeamNodeVO;
import com.sportbet.admin.domain.vo.AdminAgentVO;
import com.sportbet.admin.domain.vo.AdminAgentWithdrawVO;
import com.sportbet.admin.domain.vo.AdminCallbackLogVO;
import com.sportbet.admin.domain.vo.AdminDashboardVO;
import com.sportbet.admin.domain.vo.AdminFundChainTraceVO;
import com.sportbet.admin.domain.vo.AdminFundOverviewVO;
import com.sportbet.admin.domain.vo.AdminAuditRecordVO;
import com.sportbet.admin.domain.vo.AdminLoginLogVO;
import com.sportbet.admin.domain.vo.AdminMarketSummaryVO;
import com.sportbet.admin.domain.vo.AdminOperationLogVO;
import com.sportbet.admin.domain.vo.AdminOddsPushStatusVO;
import com.sportbet.admin.domain.vo.AdminOddsVO;
import com.sportbet.admin.domain.vo.AdminOrderSummaryVO;
import com.sportbet.admin.domain.vo.AdminPaymentChannelStatsVO;
import com.sportbet.admin.domain.vo.AdminPaymentChannelVO;
import com.sportbet.admin.domain.vo.AdminPaymentDetailVO;
import com.sportbet.admin.domain.vo.AdminRechargeReportVO;
import com.sportbet.admin.domain.vo.AdminRiskUserVO;
import com.sportbet.admin.domain.vo.AdminSystemConfigVO;
import com.sportbet.admin.domain.vo.AdminUserVO;
import com.sportbet.admin.domain.vo.AdminWalletAuditVO;
import com.sportbet.admin.domain.vo.AdminWalletDetailVO;
import com.sportbet.admin.domain.vo.AdminWalletFreezeVO;
import com.sportbet.admin.domain.vo.AdminWalletVO;
import com.sportbet.admin.domain.vo.AdminWithdrawDetailVO;
import com.sportbet.admin.domain.vo.AdminWithdrawVO;
import com.sportbet.common.result.PageResult;
import com.sportbet.payment.domain.entity.RechargeOrder;
import com.sportbet.sportsbook.domain.vo.MatchVO;
import com.sportbet.wallet.domain.vo.LedgerVO;

import java.util.List;
import java.util.Map;

public interface AdminService {

    PageResult<AdminUserVO> listUsers(AdminUserQueryDTO query);

    AdminUserVO getUserDetail(Long userId);

    AdminActionResultVO freezeUser(AdminUserActionDTO request);

    AdminActionResultVO unfreezeUser(AdminUserActionDTO request);

    PageResult<AdminWalletVO> listWallets(AdminWalletQueryDTO query);

    PageResult<LedgerVO> listLedgers(AdminLedgerQueryDTO query);

    AdminWalletDetailVO getWalletDetail(Long userId);

    PageResult<RechargeOrder> listRechargeOrders(AdminOrderQueryDTO query);

    AdminPaymentDetailVO getPaymentDetail(String orderNo);

    AdminActionResultVO resendPaymentCallback(String orderNo);

    List<AdminPaymentChannelStatsVO> listPaymentChannelStats(AdminOrderQueryDTO query);

    PageResult<AdminRechargeReportVO> listRechargeReport(AdminOrderQueryDTO query);

    PageResult<AdminOrderSummaryVO> listCryptoRecharge(AdminOrderQueryDTO query);

    PageResult<AdminOrderSummaryVO> listCryptoWithdraw(AdminOrderQueryDTO query);

    PageResult<AdminWithdrawVO> listFiatWithdraw(AdminOrderQueryDTO query);

    AdminWithdrawDetailVO getFiatWithdrawDetail(String orderNo);

    List<AdminWithdrawVO> listPendingWithdrawAudits(AdminOrderQueryDTO query);

    AdminActionResultVO auditWithdraw(AdminWithdrawAuditDTO request, Long operatorId);

    AdminActionResultVO resendCryptoCallback(String rechargeNo);

    PageResult<AdminOrderSummaryVO> listSportsbookOrders(AdminOrderQueryDTO query);

    Map<String, Object> getSportsbookDetail(String orderNo);

    AdminActionResultVO resettleSportsbook(AdminResettleDTO request);

    PageResult<MatchVO> listAdminMatches(AdminMatchQueryDTO query);

    MatchVO getAdminMatchDetail(Long matchId);

    PageResult<AdminOddsVO> listAdminOdds(AdminOddsQueryDTO query);

    List<AdminMarketSummaryVO> listAdminMarkets(AdminOddsQueryDTO query);

    AdminActionResultVO updateAdminMatchStatus(AdminMatchStatusUpdateDTO request);

    AdminActionResultVO updateAdminOdds(AdminOddsUpdateDTO request);

    AdminOddsPushStatusVO getOddsPushStatus();

    PageResult<AdminOrderSummaryVO> listCasinoOrders(AdminOrderQueryDTO query);

    AdminActionResultVO resettleCasino(AdminResettleDTO request);

    PageResult<AdminOrderSummaryVO> listSlotOrders(AdminOrderQueryDTO query);

    AdminActionResultVO resettleSlot(AdminResettleDTO request);

    PageResult<AdminOrderSummaryVO> listLotteryOrders(AdminOrderQueryDTO query);

    PageResult<AdminOrderSummaryVO> listLotteryChase(AdminOrderQueryDTO query);

    AdminActionResultVO resettleLottery(AdminResettleDTO request);

    PageResult<AdminAgentVO> listAgents(AdminOrderQueryDTO query);

    PageResult<AdminAgentReportVO> listAgentReports(AdminOrderQueryDTO query);

    PageResult<AdminOrderSummaryVO> listAgentCommissions(AdminOrderQueryDTO query);

    List<AdminAgentTeamNodeVO> getAgentTeamTree(AdminOrderQueryDTO query);

    List<AdminAgentWithdrawVO> listAgentWithdrawAudits(AdminOrderQueryDTO query);

    List<Map<String, Object>> listActivities();

    PageResult<RewardVO> listActivityRewards(AdminOrderQueryDTO query);

    AdminActionResultVO reissueActivityReward(AdminRewardReissueDTO request);

    AdminActivityDetailVO getAdminActivityByType(String activityType);

    AdminActionResultVO updateAdminActivity(AdminActivityUpdateDTO request);

    PageResult<AdminActivityRecordVO> listAdminActivityRecords(AdminActivityQueryDTO query);

    PageResult<AdminCheckInRecordVO> listAdminCheckInRecords(AdminActivityQueryDTO query);

    PageResult<AdminRiskUserVO> listRiskUsers(AdminRiskQueryDTO query);

    AdminActionResultVO riskFreeze(AdminUserActionDTO request);

    AdminActionResultVO riskUnfreeze(AdminUserActionDTO request);

    AdminDashboardVO getDashboard();

    AdminActionResultVO manualAdjust(AdminWalletAdjustDTO request, Long operatorId);

    PageResult<AdminWalletFreezeVO> listFreezeRecords(AdminFreezeQueryDTO query);

    PageResult<AdminWalletFreezeVO> listUnfreezeRecords(AdminFreezeQueryDTO query);

    PageResult<AdminWalletAuditVO> listWalletAudit(AdminWalletQueryDTO query);

    PageResult<AdminFundOverviewVO> listFundOverview(AdminFundOverviewQueryDTO query);

    PageResult<LedgerVO> listFundAuditLedgers(AdminLedgerQueryDTO query);

    AdminFundChainTraceVO traceFundChain(String orderNo);

    PageResult<AdminWalletAuditVO> listFundReconcile(AdminFundReconcileQueryDTO query);

    byte[] exportFundAudit(String exportType, String format, AdminLedgerQueryDTO ledgerQuery,
                           AdminFundOverviewQueryDTO overviewQuery,
                           AdminFundReconcileQueryDTO reconcileQuery);

    String resolveFundAuditExportFilename(String exportType, String format);

    List<AdminPaymentChannelVO> listAdminPaymentChannels();

    AdminActionResultVO saveAdminPaymentChannel(AdminPaymentChannelSaveDTO request);

    AdminSystemConfigVO getAdminSystemConfig(String configKey);

    AdminActionResultVO saveAdminSystemConfig(AdminSystemConfigSaveDTO request);

    PageResult<AdminLoginLogVO> listAdminLoginLogs(AdminAuditLogQueryDTO query);

    PageResult<AdminOperationLogVO> listOperationLogs(AdminAuditLogQueryDTO query);

    PageResult<AdminAuditRecordVO> listAuditRecords(AdminAuditLogQueryDTO query);

    byte[] exportAuditLogs(String logType, AdminAuditLogQueryDTO query);

    String resolveAuditExportFilename(String logType);
}
