package com.sportbet.finance.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import com.sportbet.common.result.PageResult;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.crypto.domain.entity.CryptoRecharge;
import com.sportbet.crypto.domain.entity.CryptoWithdraw;
import com.sportbet.crypto.mapper.CryptoRechargeMapper;
import com.sportbet.crypto.mapper.CryptoWithdrawMapper;
import com.sportbet.finance.domain.dto.FinanceAuditActionDTO;
import com.sportbet.finance.domain.dto.FinanceManualAdjustDTO;
import com.sportbet.finance.domain.dto.FinanceQueryDTO;
import com.sportbet.finance.domain.entity.*;
import com.sportbet.finance.domain.enums.*;
import com.sportbet.finance.domain.vo.*;
import com.sportbet.finance.mapper.*;
import com.sportbet.finance.service.FinanceService;
import com.sportbet.finance.support.FinanceChangeSupport;
import com.sportbet.finance.support.FinanceWithdrawSupport;
import com.sportbet.payment.domain.entity.RechargeOrder;
import com.sportbet.payment.domain.entity.WithdrawOrder;
import com.sportbet.payment.domain.enums.RechargeOrderStatus;
import com.sportbet.payment.domain.enums.WithdrawOrderStatus;
import com.sportbet.payment.mapper.RechargeOrderMapper;
import com.sportbet.payment.mapper.WithdrawOrderMapper;
import com.sportbet.user.domain.entity.User;
import com.sportbet.user.mapper.UserMapper;
import com.sportbet.wallet.domain.dto.LedgerCommand;
import com.sportbet.wallet.domain.entity.WalletAccount;
import com.sportbet.wallet.domain.enums.AccountType;
import com.sportbet.wallet.domain.enums.LedgerBizType;
import com.sportbet.wallet.domain.vo.LedgerResult;
import com.sportbet.wallet.mapper.WalletAccountMapper;
import com.sportbet.wallet.service.LedgerService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class FinanceServiceImpl implements FinanceService {

    private static final BigDecimal LARGE_RECHARGE = new BigDecimal("10000");
    private static final BigDecimal LARGE_WITHDRAW = new BigDecimal("5000");
    /** 订单同步回溯天数（充值/提现/三方转账） */
    private static final int SYNC_LOOKBACK_DAYS = 90;
    /** 财务报表回填天数 */
    private static final int BACKFILL_REPORT_DAYS = 90;

    private final FinanceRechargeAuditMapper rechargeAuditMapper;
    private final FinanceWithdrawAuditMapper withdrawAuditMapper;
    private final FinanceManualAdjustMapper manualAdjustMapper;
    private final FinanceTransferRecordMapper transferRecordMapper;
    private final FinanceDailyReportMapper dailyReportMapper;
    private final FinanceMonthlyReportMapper monthlyReportMapper;
    private final FinanceRiskMonitorMapper riskMonitorMapper;
    private final RechargeOrderMapper rechargeOrderMapper;
    private final WithdrawOrderMapper withdrawOrderMapper;
    private final CryptoRechargeMapper cryptoRechargeMapper;
    private final CryptoWithdrawMapper cryptoWithdrawMapper;
    private final WalletAccountMapper walletAccountMapper;
    private final UserMapper userMapper;
    private final LedgerService ledgerService;
    private final FinanceChangeSupport changeSupport;
    private final FinanceWithdrawSupport withdrawSupport;
    private final JdbcTemplate jdbcTemplate;
    private final SnowflakeIdGenerator snowflakeIdGenerator;

    public FinanceServiceImpl(FinanceRechargeAuditMapper rechargeAuditMapper,
                              FinanceWithdrawAuditMapper withdrawAuditMapper,
                              FinanceManualAdjustMapper manualAdjustMapper,
                              FinanceTransferRecordMapper transferRecordMapper,
                              FinanceDailyReportMapper dailyReportMapper,
                              FinanceMonthlyReportMapper monthlyReportMapper,
                              FinanceRiskMonitorMapper riskMonitorMapper,
                              RechargeOrderMapper rechargeOrderMapper,
                              WithdrawOrderMapper withdrawOrderMapper,
                              CryptoRechargeMapper cryptoRechargeMapper,
                              CryptoWithdrawMapper cryptoWithdrawMapper,
                              WalletAccountMapper walletAccountMapper,
                              UserMapper userMapper,
                              LedgerService ledgerService,
                              FinanceChangeSupport changeSupport,
                              FinanceWithdrawSupport withdrawSupport,
                              JdbcTemplate jdbcTemplate,
                              SnowflakeIdGenerator snowflakeIdGenerator) {
        this.rechargeAuditMapper = rechargeAuditMapper;
        this.withdrawAuditMapper = withdrawAuditMapper;
        this.manualAdjustMapper = manualAdjustMapper;
        this.transferRecordMapper = transferRecordMapper;
        this.dailyReportMapper = dailyReportMapper;
        this.monthlyReportMapper = monthlyReportMapper;
        this.riskMonitorMapper = riskMonitorMapper;
        this.rechargeOrderMapper = rechargeOrderMapper;
        this.withdrawOrderMapper = withdrawOrderMapper;
        this.cryptoRechargeMapper = cryptoRechargeMapper;
        this.cryptoWithdrawMapper = cryptoWithdrawMapper;
        this.walletAccountMapper = walletAccountMapper;
        this.userMapper = userMapper;
        this.ledgerService = ledgerService;
        this.changeSupport = changeSupport;
        this.withdrawSupport = withdrawSupport;
        this.jdbcTemplate = jdbcTemplate;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
    }

    @Override
    public FinanceDashboardVO getDashboard() {
        prepareFinanceReads();
        LocalDate today = LocalDate.now();
        LocalDateTime dayStart = today.atStartOfDay();
        LocalDateTime dayEnd = today.plusDays(1).atStartOfDay();
        YearMonth ym = YearMonth.from(today);
        LocalDateTime monthStart = ym.atDay(1).atStartOfDay();
        LocalDateTime monthEnd = ym.plusMonths(1).atDay(1).atStartOfDay();

        FinanceDashboardVO vo = new FinanceDashboardVO();
        vo.setLargeRechargeThreshold(LARGE_RECHARGE);
        vo.setLargeWithdrawThreshold(LARGE_WITHDRAW);
        // 与运营仪表盘一致：实时汇总业务表，不依赖定时报表
        vo.setTodayRecharge(sumRechargeForRange(dayStart, dayEnd));
        vo.setTodayWithdraw(sumWithdrawForRange(dayStart, dayEnd));
        vo.setTodayGgr(sumGgrForRange(dayStart, dayEnd));
        vo.setMonthRecharge(sumRechargeForRange(monthStart, monthEnd));
        vo.setMonthWithdraw(sumWithdrawForRange(monthStart, monthEnd));
        vo.setMonthProfit(sumGgrForRange(monthStart, monthEnd).subtract(sumRewardsForRange(monthStart, monthEnd)));
        vo.setPendingRechargeAudit(countRechargePending());
        vo.setPendingWithdrawAudit(countWithdrawPending());
        vo.setPendingManualAdjust(countByAdjustStatus(FinanceAdjustStatus.PENDING.getCode()));
        vo.setActiveRiskAlerts(countRiskPending());
        return vo;
    }

    @Override
    public PageResult<FinanceRechargeAuditVO> listRechargeAudits(FinanceQueryDTO query) {
        prepareFinanceReads();
        LambdaQueryWrapper<FinanceRechargeAuditEntity> w = buildRechargeWrapper(query);
        Page<FinanceRechargeAuditEntity> page = rechargeAuditMapper.selectPage(
                new Page<>(query.getPage(), query.getPageSize()), w);
        return PageResult.of(page.getTotal(), page.getRecords().stream().map(this::toRechargeVO).collect(Collectors.toList()));
    }

    @Override
    @Transactional
    public void auditRecharge(Long id, FinanceAuditActionDTO action, Long operatorId, String operatorName) {
        FinanceRechargeAuditEntity entity = rechargeAuditMapper.selectById(id);
        if (entity == null) throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND);
        if (!FinanceAuditStatus.PENDING.getCode().equals(entity.getAuditStatus())) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "仅待审核记录可操作");
        }
        String act = action.getAction() != null ? action.getAction().toUpperCase() : "";
        if ("APPROVE".equals(act)) {
            entity.setAuditStatus(FinanceAuditStatus.SUCCESS.getCode());
            entity.setArrivalStatus("ARRIVED");
            if (entity.getAmount().compareTo(LARGE_RECHARGE) >= 0) {
                createRiskIfAbsent(entity.getUserId(), entity.getUsername(), FinanceRiskType.LARGE_RECHARGE,
                        entity.getAmount(), entity.getOrderNo(), "大额充值审核通过");
            }
            changeSupport.writeAccountChange(entity.getUserId(), entity.getUsername(), "RECHARGE",
                    entity.getActualAmount(), BigDecimal.ZERO, entity.getActualAmount(), "CNY",
                    entity.getOrderNo(), operatorId, operatorName, "财务充值审核通过");
        } else if ("REJECT".equals(act)) {
            entity.setAuditStatus(FinanceAuditStatus.REJECTED.getCode());
            entity.setArrivalStatus("FAILED");
        } else {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "无效审核动作");
        }
        entity.setAuditorId(operatorId);
        entity.setAuditorName(operatorName);
        entity.setAuditTime(LocalDateTime.now());
        entity.setRemark(action.getRemark());
        entity.setUpdateTime(LocalDateTime.now());
        rechargeAuditMapper.updateById(entity);
        changeSupport.writeAuditLog(operatorId, operatorName, "RECHARGE_" + act, entity.getOrderNo(), action.getRemark());
    }

    @Override
    public PageResult<FinanceWithdrawAuditVO> listWithdrawAudits(FinanceQueryDTO query) {
        LambdaQueryWrapper<FinanceWithdrawAuditEntity> w = buildWithdrawWrapper(query);
        Page<FinanceWithdrawAuditEntity> page = withdrawAuditMapper.selectPage(
                new Page<>(query.getPage(), query.getPageSize()), w);
        return PageResult.of(page.getTotal(), page.getRecords().stream().map(this::toWithdrawVO).collect(Collectors.toList()));
    }

    @Override
    @Transactional
    public void auditWithdraw(Long id, FinanceAuditActionDTO action, Long operatorId, String operatorName) {
        FinanceWithdrawAuditEntity entity = withdrawAuditMapper.selectById(id);
        if (entity == null) throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND);
        String act = action.getAction() != null ? action.getAction().toUpperCase() : "";
        String orderNo = entity.getOrderNo();
        boolean isUsdt = "USDT".equals(entity.getWithdrawMethod());

        switch (act) {
            case "APPROVE" -> {
                if (!FinanceWithdrawStatus.PENDING.getCode().equals(entity.getAuditStatus())
                        && !FinanceWithdrawStatus.RISK_REVIEW.getCode().equals(entity.getAuditStatus())) {
                    throw new BizException(ResultCodeEnum.PARAM_ERROR, "当前状态不可审核通过");
                }
                if (isUsdt) withdrawSupport.approveCrypto(orderNo, operatorId, action.getRemark());
                else withdrawSupport.approveFiat(orderNo, operatorId, action.getRemark());
                entity.setAuditStatus(FinanceWithdrawStatus.APPROVED.getCode());
                entity.setAuditTime(LocalDateTime.now());
                entity.setAuditorId(operatorId);
                entity.setAuditorName(operatorName);
            }
            case "REJECT" -> {
                if (isUsdt) withdrawSupport.rejectCrypto(orderNo, operatorId, action.getRemark());
                else withdrawSupport.rejectFiat(orderNo, operatorId, action.getRemark());
                entity.setAuditStatus(FinanceWithdrawStatus.REJECTED.getCode());
                entity.setAuditTime(LocalDateTime.now());
                entity.setAuditorId(operatorId);
                entity.setAuditorName(operatorName);
            }
            case "MARK_PAID" -> {
                if (!FinanceWithdrawStatus.APPROVED.getCode().equals(entity.getAuditStatus())) {
                    throw new BizException(ResultCodeEnum.PARAM_ERROR, "仅已通过订单可打款");
                }
                if (isUsdt) withdrawSupport.markPaidCrypto(orderNo, operatorId, action.getRemark());
                else withdrawSupport.markPaidFiat(orderNo, operatorId, action.getRemark());
                entity.setAuditStatus(FinanceWithdrawStatus.PAID.getCode());
                entity.setPaidTime(LocalDateTime.now());
                entity.setPayerId(operatorId);
                entity.setPayerName(operatorName);
                changeSupport.writeAccountChange(entity.getUserId(), entity.getUsername(), "WITHDRAW",
                        entity.getAmount().negate(), BigDecimal.ZERO, BigDecimal.ZERO, "CNY",
                        orderNo, operatorId, operatorName, "财务提现打款");
            }
            default -> throw new BizException(ResultCodeEnum.PARAM_ERROR, "无效审核动作");
        }
        entity.setRemark(action.getRemark());
        entity.setUpdateTime(LocalDateTime.now());
        withdrawAuditMapper.updateById(entity);
        changeSupport.writeAuditLog(operatorId, operatorName, "WITHDRAW_" + act, orderNo, action.getRemark());
    }

    @Override
    public PageResult<FinanceManualAdjustVO> listManualAdjusts(FinanceQueryDTO query) {
        LambdaQueryWrapper<FinanceManualAdjustEntity> w = new LambdaQueryWrapper<>();
        if (query.getUserId() != null) w.eq(FinanceManualAdjustEntity::getUserId, query.getUserId());
        if (StringUtils.hasText(query.getStatus())) w.eq(FinanceManualAdjustEntity::getStatus, query.getStatus());
        if (StringUtils.hasText(query.getDirection())) w.eq(FinanceManualAdjustEntity::getDirection, query.getDirection());
        w.orderByDesc(FinanceManualAdjustEntity::getCreateTime);
        Page<FinanceManualAdjustEntity> page = manualAdjustMapper.selectPage(
                new Page<>(query.getPage(), query.getPageSize()), w);
        return PageResult.of(page.getTotal(), page.getRecords().stream().map(this::toAdjustVO).collect(Collectors.toList()));
    }

    @Override
    @Transactional
    public FinanceManualAdjustVO applyManualAdjust(FinanceManualAdjustDTO dto, Long operatorId, String operatorName) {
        if (dto == null || dto.getUserId() == null || dto.getAmount() == null) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "参数不完整");
        }
        User user = userMapper.selectById(dto.getUserId());
        WalletAccount account = walletAccountMapper.selectOne(new LambdaQueryWrapper<WalletAccount>()
                .eq(WalletAccount::getUserId, dto.getUserId())
                .eq(WalletAccount::getAccountType, AccountType.FIAT.name())
                .last("LIMIT 1"));
        BigDecimal before = account != null ? account.getAvailableBalance() : BigDecimal.ZERO;

        FinanceManualAdjustEntity entity = new FinanceManualAdjustEntity();
        entity.setId(snowflakeIdGenerator.nextId());
        entity.setAdjustNo("FMA" + snowflakeIdGenerator.nextId());
        entity.setUserId(dto.getUserId());
        entity.setUsername(user != null ? user.getUsername() : "");
        entity.setDirection(dto.getDirection().toUpperCase());
        entity.setAmount(dto.getAmount());
        entity.setBeforeBalance(before);
        entity.setAfterBalance("IN".equals(entity.getDirection()) ? before.add(dto.getAmount()) : before.subtract(dto.getAmount()));
        entity.setCurrency(StringUtils.hasText(dto.getCurrency()) ? dto.getCurrency() : "CNY");
        entity.setReason(dto.getReason() != null ? dto.getReason() : "");
        entity.setStatus(FinanceAdjustStatus.PENDING.getCode());
        entity.setOperatorId(operatorId);
        entity.setOperatorName(operatorName);
        entity.setCreateTime(LocalDateTime.now());
        entity.setUpdateTime(LocalDateTime.now());
        manualAdjustMapper.insert(entity);
        changeSupport.writeAuditLog(operatorId, operatorName, "ADJUST_APPLY", entity.getAdjustNo(), dto.getReason());
        return toAdjustVO(entity);
    }

    @Override
    @Transactional
    public void approveManualAdjust(Long id, boolean approved, Long approverId, String approverName, String remark) {
        FinanceManualAdjustEntity entity = manualAdjustMapper.selectById(id);
        if (entity == null) throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND);
        if (!FinanceAdjustStatus.PENDING.getCode().equals(entity.getStatus())) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "仅待审批记录可操作");
        }
        entity.setApproverId(approverId);
        entity.setApproverName(approverName);
        entity.setApproveTime(LocalDateTime.now());
        entity.setRemark(remark);
        entity.setUpdateTime(LocalDateTime.now());

        if (!approved) {
            entity.setStatus(FinanceAdjustStatus.REJECTED.getCode());
            manualAdjustMapper.updateById(entity);
            return;
        }

        entity.setStatus(FinanceAdjustStatus.APPROVED.getCode());
        String orderNo = entity.getAdjustNo();
        LedgerCommand command = new LedgerCommand();
        command.setIdempotentKey("FIN-ADJ-" + orderNo);
        command.setUserId(entity.getUserId());
        command.setAccountType(AccountType.FIAT);
        command.setCurrency(entity.getCurrency());
        command.setBizType(LedgerBizType.MANUAL_ADJUST);
        command.setBizOrderNo(orderNo);
        command.setAmount(entity.getAmount());
        command.setRemark(entity.getReason());
        command.setOperatorId(approverId);

        WalletAccount account = walletAccountMapper.selectOne(new LambdaQueryWrapper<WalletAccount>()
                .eq(WalletAccount::getUserId, entity.getUserId())
                .eq(WalletAccount::getAccountType, AccountType.FIAT.name())
                .last("LIMIT 1"));
        BigDecimal before = account != null ? account.getAvailableBalance() : BigDecimal.ZERO;

        LedgerResult result;
        if ("IN".equals(entity.getDirection())) {
            result = ledgerService.recharge(command);
        } else {
            result = ledgerService.withdraw(command);
        }

        BigDecimal after = result.getAvailableBalance() != null ? result.getAvailableBalance() : entity.getAfterBalance();
        entity.setBeforeBalance(before);
        entity.setAfterBalance(after);
        entity.setRelatedLedgerNo(result.getLedgerNo());
        entity.setStatus(FinanceAdjustStatus.EXECUTED.getCode());
        entity.setExecuteTime(LocalDateTime.now());
        manualAdjustMapper.updateById(entity);

        String changeType = "IN".equals(entity.getDirection()) ? "MANUAL_IN" : "MANUAL_OUT";
        changeSupport.writeAccountChange(entity.getUserId(), entity.getUsername(), changeType,
                entity.getAmount(), before, after, entity.getCurrency(), orderNo, approverId, approverName, entity.getReason());
        changeSupport.writeAuditLog(approverId, approverName, "ADJUST_EXECUTE", orderNo, remark);
    }

    @Override
    public PageResult<FinanceTransferVO> listTransfers(FinanceQueryDTO query) {
        prepareFinanceReads();
        LambdaQueryWrapper<FinanceTransferRecordEntity> w = new LambdaQueryWrapper<>();
        if (query.getUserId() != null) w.eq(FinanceTransferRecordEntity::getUserId, query.getUserId());
        w.orderByDesc(FinanceTransferRecordEntity::getTransferTime);
        Page<FinanceTransferRecordEntity> page = transferRecordMapper.selectPage(
                new Page<>(query.getPage(), query.getPageSize()), w);
        return PageResult.of(page.getTotal(), page.getRecords().stream().map(this::toTransferVO).collect(Collectors.toList()));
    }

    @Override
    public PageResult<Map<String, Object>> listLedgerSummary(FinanceQueryDTO query) {
        StringBuilder sql = new StringBuilder(
                "SELECT ledger_no, user_id, biz_type, biz_order_no, direction, amount, remark, created_at FROM wallet_ledger WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (query.getUserId() != null) {
            sql.append(" AND user_id=?");
            params.add(query.getUserId());
        }
        sql.append(" ORDER BY created_at DESC LIMIT ? OFFSET ?");
        int offset = (query.getPage() - 1) * query.getPageSize();
        params.add(query.getPageSize());
        params.add(offset);
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql.toString(), params.toArray());
        Long total = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM wallet_ledger" + (query.getUserId() != null ? " WHERE user_id=?" : ""),
                Long.class, query.getUserId() != null ? new Object[]{query.getUserId()} : new Object[]{});
        return PageResult.of(total != null ? total : 0, rows);
    }

    @Override
    public PageResult<FinanceDailyReportVO> listDailyReports(FinanceQueryDTO query) {
        prepareFinanceReads();
        LambdaQueryWrapper<FinanceDailyReportEntity> w = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(query.getStartDate())) {
            w.ge(FinanceDailyReportEntity::getReportDate, LocalDate.parse(query.getStartDate()));
        }
        if (StringUtils.hasText(query.getEndDate())) {
            w.le(FinanceDailyReportEntity::getReportDate, LocalDate.parse(query.getEndDate()));
        }
        w.orderByDesc(FinanceDailyReportEntity::getReportDate);
        Page<FinanceDailyReportEntity> page = dailyReportMapper.selectPage(
                new Page<>(query.getPage(), query.getPageSize()), w);
        return PageResult.of(page.getTotal(), page.getRecords().stream().map(this::toDailyVO).collect(Collectors.toList()));
    }

    @Override
    public PageResult<FinanceMonthlyReportVO> listMonthlyReports(FinanceQueryDTO query) {
        prepareFinanceReads();
        LambdaQueryWrapper<FinanceMonthlyReportEntity> w = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(query.getReportMonth())) {
            w.eq(FinanceMonthlyReportEntity::getReportMonth, query.getReportMonth());
        }
        w.orderByDesc(FinanceMonthlyReportEntity::getReportMonth);
        Page<FinanceMonthlyReportEntity> page = monthlyReportMapper.selectPage(
                new Page<>(query.getPage(), query.getPageSize()), w);
        return PageResult.of(page.getTotal(), page.getRecords().stream().map(this::toMonthlyVO).collect(Collectors.toList()));
    }

    @Override
    public PageResult<FinanceRiskMonitorVO> listRiskMonitors(FinanceQueryDTO query) {
        LambdaQueryWrapper<FinanceRiskMonitorEntity> w = new LambdaQueryWrapper<>();
        if (query.getUserId() != null) w.eq(FinanceRiskMonitorEntity::getUserId, query.getUserId());
        if (StringUtils.hasText(query.getRiskType())) w.eq(FinanceRiskMonitorEntity::getRiskType, query.getRiskType());
        if (StringUtils.hasText(query.getStatus())) w.eq(FinanceRiskMonitorEntity::getStatus, query.getStatus());
        w.orderByDesc(FinanceRiskMonitorEntity::getRiskScore);
        Page<FinanceRiskMonitorEntity> page = riskMonitorMapper.selectPage(
                new Page<>(query.getPage(), query.getPageSize()), w);
        return PageResult.of(page.getTotal(), page.getRecords().stream().map(this::toRiskVO).collect(Collectors.toList()));
    }

    @Override
    @Transactional
    public void handleRisk(Long id, FinanceAuditActionDTO action, Long handlerId, String handlerName) {
        FinanceRiskMonitorEntity risk = riskMonitorMapper.selectById(id);
        if (risk == null) throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND);
        boolean confirmed = Boolean.TRUE.equals(action.getApproved());
        risk.setStatus(confirmed ? "CONFIRMED" : "DISMISSED");
        if (Boolean.TRUE.equals(action.getFreezeAccount())) {
            risk.setStatus("FROZEN");
            jdbcTemplate.update("UPDATE users SET status=0 WHERE id=?", risk.getUserId());
        }
        risk.setHandlerId(handlerId);
        risk.setHandlerName(handlerName);
        risk.setHandleTime(LocalDateTime.now());
        risk.setRemark(action.getRemark());
        risk.setUpdateTime(LocalDateTime.now());
        riskMonitorMapper.updateById(risk);
        changeSupport.writeAuditLog(handlerId, handlerName, "RISK_HANDLE", String.valueOf(risk.getUserId()), action.getRemark());
    }

    @Override
    @Transactional
    public int syncRechargeAudits() {
        int count = 0;
        LocalDateTime since = LocalDateTime.now().minusDays(SYNC_LOOKBACK_DAYS);
        List<RechargeOrder> orders = rechargeOrderMapper.selectList(new LambdaQueryWrapper<RechargeOrder>()
                .ge(RechargeOrder::getCreatedAt, since));
        for (RechargeOrder o : orders) {
            if (rechargeAuditMapper.selectCount(new LambdaQueryWrapper<FinanceRechargeAuditEntity>()
                    .eq(FinanceRechargeAuditEntity::getOrderNo, o.getOrderNo())) > 0) continue;
            User user = userMapper.selectById(o.getUserId());
            boolean large = o.getAmount().compareTo(LARGE_RECHARGE) >= 0;
            boolean success = RechargeOrderStatus.SUCCESS.getCode() == o.getStatus();
            FinanceRechargeAuditEntity e = new FinanceRechargeAuditEntity();
            e.setId(snowflakeIdGenerator.nextId());
            e.setAuditNo("FRA" + snowflakeIdGenerator.nextId());
            e.setOrderNo(o.getOrderNo());
            e.setUserId(o.getUserId());
            e.setUsername(user != null ? user.getUsername() : "");
            e.setAmount(o.getAmount());
            e.setActualAmount(o.getActualAmount() != null ? o.getActualAmount() : o.getAmount());
            e.setPayMethod("BANK");
            e.setChannelName("法币通道");
            e.setArrivalStatus(success ? "ARRIVED" : "PENDING");
            e.setAuditStatus(large && success ? FinanceAuditStatus.PENDING.getCode()
                    : (success ? FinanceAuditStatus.SUCCESS.getCode() : FinanceAuditStatus.PENDING.getCode()));
            e.setRiskFlag(large ? 1 : 0);
            e.setSubmitTime(o.getCreatedAt());
            e.setCreateTime(LocalDateTime.now());
            e.setUpdateTime(LocalDateTime.now());
            rechargeAuditMapper.insert(e);
            if (large) createRiskIfAbsent(o.getUserId(), e.getUsername(), FinanceRiskType.LARGE_RECHARGE, o.getAmount(), o.getOrderNo(), "大额充值");
            count++;
        }
        List<CryptoRecharge> cryptoList = cryptoRechargeMapper.selectList(new LambdaQueryWrapper<CryptoRecharge>()
                .ge(CryptoRecharge::getCreatedAt, since));
        for (CryptoRecharge c : cryptoList) {
            if (rechargeAuditMapper.selectCount(new LambdaQueryWrapper<FinanceRechargeAuditEntity>()
                    .eq(FinanceRechargeAuditEntity::getOrderNo, c.getRechargeNo())) > 0) continue;
            User user = userMapper.selectById(c.getUserId());
            boolean large = c.getAmount().compareTo(LARGE_RECHARGE) >= 0;
            FinanceRechargeAuditEntity e = new FinanceRechargeAuditEntity();
            e.setId(snowflakeIdGenerator.nextId());
            e.setAuditNo("FRA" + snowflakeIdGenerator.nextId());
            e.setOrderNo(c.getRechargeNo());
            e.setUserId(c.getUserId());
            e.setUsername(user != null ? user.getUsername() : "");
            e.setAmount(c.getAmount());
            e.setActualAmount(c.getAmount());
            e.setPayMethod("USDT");
            e.setChannelName(c.getChainType());
            e.setArrivalStatus(c.getStatus() != null && c.getStatus() == 2 ? "ARRIVED" : "PENDING");
            e.setAuditStatus(large ? FinanceAuditStatus.PENDING.getCode() : FinanceAuditStatus.SUCCESS.getCode());
            e.setRiskFlag(large ? 1 : 0);
            e.setSubmitTime(c.getCreatedAt());
            e.setCreateTime(LocalDateTime.now());
            e.setUpdateTime(LocalDateTime.now());
            rechargeAuditMapper.insert(e);
            count++;
        }
        return count;
    }

    @Override
    @Transactional
    public int syncWithdrawAudits() {
        int count = 0;
        LocalDateTime since = LocalDateTime.now().minusDays(SYNC_LOOKBACK_DAYS);
        for (WithdrawOrder o : withdrawOrderMapper.selectList(new LambdaQueryWrapper<WithdrawOrder>()
                .ge(WithdrawOrder::getCreatedAt, since))) {
            if (syncWithdrawRecord(o.getOrderNo(), o.getUserId(), o.getAmount(), o.getFee(), o.getActualAmount(),
                    "BANK", o.getBankInfo(), o.getCreatedAt(), mapFiatWithdrawStatus(o.getStatus()),
                    o.getAmount().compareTo(LARGE_WITHDRAW) >= 0)) count++;
        }
        for (CryptoWithdraw w : cryptoWithdrawMapper.selectList(new LambdaQueryWrapper<CryptoWithdraw>()
                .ge(CryptoWithdraw::getCreatedAt, since))) {
            if (syncWithdrawRecord(w.getWithdrawNo(), w.getUserId(), w.getAmount(), w.getFee(), w.getActualAmount(),
                    "USDT", w.getToAddress(), w.getCreatedAt(), mapCryptoWithdrawStatus(w.getStatus()),
                    w.getAmount().compareTo(LARGE_WITHDRAW) >= 0)) count++;
        }
        return count;
    }

    @Override
    @Transactional
    public int generateDailyReport(LocalDate date) {
        if (dailyReportMapper.selectCount(new LambdaQueryWrapper<FinanceDailyReportEntity>()
                .eq(FinanceDailyReportEntity::getReportDate, date)) > 0) return 0;

        LocalDateTime start = date.atStartOfDay();
        LocalDateTime end = date.plusDays(1).atStartOfDay();

        BigDecimal totalRecharge = nvl(jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(COALESCE(actual_amount, amount)),0) FROM recharge_order WHERE status=2 AND COALESCE(paid_at, created_at)>=? AND COALESCE(paid_at, created_at)<?",
                BigDecimal.class, start, end))
                .add(nvl(jdbcTemplate.queryForObject(
                        "SELECT COALESCE(SUM(amount),0) FROM usdt_recharge WHERE status=2 AND COALESCE(confirmed_at, created_at)>=? AND COALESCE(confirmed_at, created_at)<?",
                        BigDecimal.class, start, end)));

        BigDecimal totalWithdraw = nvl(jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(amount),0) FROM withdraw_order WHERE status=3 AND COALESCE(paid_at, created_at)>=? AND COALESCE(paid_at, created_at)<?",
                BigDecimal.class, start, end))
                .add(nvl(jdbcTemplate.queryForObject(
                        "SELECT COALESCE(SUM(amount),0) FROM usdt_withdraw WHERE status=3 AND COALESCE(updated_at, created_at)>=? AND COALESCE(updated_at, created_at)<?",
                        BigDecimal.class, start, end)));

        Integer rechargeUsers = nvlInt(jdbcTemplate.queryForObject(
                "SELECT COUNT(DISTINCT user_id) FROM recharge_order WHERE status=2 AND paid_at>=? AND paid_at<?",
                Integer.class, start, end));
        Integer withdrawUsers = nvlInt(jdbcTemplate.queryForObject(
                "SELECT COUNT(DISTINCT user_id) FROM withdraw_order WHERE status=3 AND paid_at>=? AND paid_at<?",
                Integer.class, start, end));

        BigDecimal sportBet = nvl(jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(total_stake),0) FROM bet_order WHERE created_at>=? AND created_at<?",
                BigDecimal.class, start, end));
        BigDecimal sportGgr = nvl(jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(total_stake - actual_win),0) FROM bet_order WHERE created_at>=? AND created_at<? AND status IN (2,3)",
                BigDecimal.class, start, end));

        BigDecimal thirdBet = nvl(jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(valid_bet_amount),0) FROM third_game_bet_order WHERE bet_time>=? AND bet_time<? AND order_status='SETTLED'",
                BigDecimal.class, start, end));
        BigDecimal thirdGgr = nvl(jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(-win_loss_amount),0) FROM third_game_bet_order WHERE bet_time>=? AND bet_time<? AND order_status='SETTLED'",
                BigDecimal.class, start, end));

        BigDecimal liveBet = nvl(jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(valid_bet_amount),0) FROM third_game_bet_order WHERE game_category='LIVE' AND bet_time>=? AND bet_time<?",
                BigDecimal.class, start, end));
        BigDecimal slotBet = nvl(jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(valid_bet_amount),0) FROM third_game_bet_order WHERE game_category='SLOT' AND bet_time>=? AND bet_time<?",
                BigDecimal.class, start, end));
        BigDecimal lotteryBet = nvl(jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(amount),0) FROM lottery_order WHERE created_at>=? AND created_at<?",
                BigDecimal.class, start, end));

        BigDecimal totalBet = sportBet.add(thirdBet).add(lotteryBet);
        BigDecimal totalGgr = sportGgr.add(thirdGgr);
        BigDecimal netProfit = totalGgr.subtract(nvl(jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(reward_amount),0) FROM reward_issue_record WHERE issued_at>=? AND issued_at<?",
                BigDecimal.class, start, end)));

        FinanceDailyReportEntity report = new FinanceDailyReportEntity();
        report.setId(snowflakeIdGenerator.nextId());
        report.setReportDate(date);
        report.setTotalRecharge(totalRecharge);
        report.setTotalWithdraw(totalWithdraw);
        report.setRechargeUserCount(rechargeUsers);
        report.setWithdrawUserCount(withdrawUsers);
        report.setTotalBetAmount(totalBet);
        report.setTotalWinLoss(totalGgr.negate());
        report.setPlatformGgr(totalGgr);
        report.setPlatformNetProfit(netProfit);
        report.setSportBet(sportBet);
        report.setSportGgr(sportGgr);
        report.setLotteryBet(lotteryBet);
        report.setLotteryGgr(BigDecimal.ZERO);
        report.setLiveBet(liveBet);
        report.setLiveGgr(liveBet.multiply(new BigDecimal("0.02")));
        report.setSlotBet(slotBet);
        report.setSlotGgr(slotBet.multiply(new BigDecimal("0.03")));
        report.setCreateTime(LocalDateTime.now());
        report.setUpdateTime(LocalDateTime.now());
        dailyReportMapper.insert(report);
        return 1;
    }

    @Override
    @Transactional
    public int generateMonthlyReport(String month) {
        if (monthlyReportMapper.selectCount(new LambdaQueryWrapper<FinanceMonthlyReportEntity>()
                .eq(FinanceMonthlyReportEntity::getReportMonth, month)) > 0) return 0;

        YearMonth ym = YearMonth.parse(month);
        LocalDate start = ym.atDay(1);
        LocalDate end = ym.plusMonths(1).atDay(1);

        BigDecimal totalRecharge = nvl(jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(total_recharge),0) FROM finance_daily_report WHERE report_date>=? AND report_date<?",
                BigDecimal.class, start, end));
        BigDecimal totalWithdraw = nvl(jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(total_withdraw),0) FROM finance_daily_report WHERE report_date>=? AND report_date<?",
                BigDecimal.class, start, end));
        BigDecimal totalTurnover = nvl(jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(total_bet_amount),0) FROM finance_daily_report WHERE report_date>=? AND report_date<?",
                BigDecimal.class, start, end));
        BigDecimal platformGgr = nvl(jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(platform_ggr),0) FROM finance_daily_report WHERE report_date>=? AND report_date<?",
                BigDecimal.class, start, end));
        BigDecimal netProfit = nvl(jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(platform_net_profit),0) FROM finance_daily_report WHERE report_date>=? AND report_date<?",
                BigDecimal.class, start, end));

        BigDecimal agentCommission = nvl(jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(commission_amount),0) FROM agent_commission_record WHERE status='ISSUED' AND issue_time>=? AND issue_time<?",
                BigDecimal.class, start.atStartOfDay(), end.atStartOfDay()));
        BigDecimal vipReward = nvl(jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(reward_amount),0) FROM vip_reward_record WHERE status='ISSUED' AND issue_time>=? AND issue_time<?",
                BigDecimal.class, start.atStartOfDay(), end.atStartOfDay()));
        BigDecimal activityReward = nvl(jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(reward_amount),0) FROM reward_issue_record WHERE reward_type IN ('ACTIVITY','REFERRAL') AND issued_at>=? AND issued_at<?",
                BigDecimal.class, start.atStartOfDay(), end.atStartOfDay()));

        FinanceMonthlyReportEntity report = new FinanceMonthlyReportEntity();
        report.setId(snowflakeIdGenerator.nextId());
        report.setReportMonth(month);
        report.setTotalRecharge(totalRecharge);
        report.setTotalWithdraw(totalWithdraw);
        report.setTotalTurnover(totalTurnover);
        report.setPlatformGgr(platformGgr);
        report.setPlatformNetProfit(netProfit.subtract(agentCommission).subtract(vipReward).subtract(activityReward));
        report.setAgentCommission(agentCommission);
        report.setVipReward(vipReward);
        report.setActivityReward(activityReward);
        report.setCreateTime(LocalDateTime.now());
        report.setUpdateTime(LocalDateTime.now());
        monthlyReportMapper.insert(report);
        return 1;
    }

    @Override
    @Transactional
    public int scanLargeTransactions() {
        int hits = 0;
        LocalDateTime since = LocalDateTime.now().minusMinutes(30);
        List<RechargeOrder> largeRecharges = rechargeOrderMapper.selectList(new LambdaQueryWrapper<RechargeOrder>()
                .ge(RechargeOrder::getAmount, LARGE_RECHARGE)
                .ge(RechargeOrder::getCreatedAt, since));
        for (RechargeOrder o : largeRecharges) {
            User user = userMapper.selectById(o.getUserId());
            if (createRiskIfAbsent(o.getUserId(), user != null ? user.getUsername() : "",
                    FinanceRiskType.LARGE_RECHARGE, o.getAmount(), o.getOrderNo(), "单笔充值超阈值")) hits++;
        }
        List<WithdrawOrder> largeWithdraws = withdrawOrderMapper.selectList(new LambdaQueryWrapper<WithdrawOrder>()
                .ge(WithdrawOrder::getAmount, LARGE_WITHDRAW)
                .ge(WithdrawOrder::getCreatedAt, since));
        for (WithdrawOrder o : largeWithdraws) {
            User user = userMapper.selectById(o.getUserId());
            if (createRiskIfAbsent(o.getUserId(), user != null ? user.getUsername() : "",
                    FinanceRiskType.LARGE_WITHDRAW, o.getAmount(), o.getOrderNo(), "单笔提现超阈值")) hits++;
            FinanceWithdrawAuditEntity audit = withdrawAuditMapper.selectOne(new LambdaQueryWrapper<FinanceWithdrawAuditEntity>()
                    .eq(FinanceWithdrawAuditEntity::getOrderNo, o.getOrderNo()));
            if (audit != null && FinanceWithdrawStatus.PENDING.getCode().equals(audit.getAuditStatus())) {
                audit.setAuditStatus(FinanceWithdrawStatus.RISK_REVIEW.getCode());
                audit.setRiskStatus("FLAGGED");
                audit.setUpdateTime(LocalDateTime.now());
                withdrawAuditMapper.updateById(audit);
            }
        }
        return hits;
    }

    @Override
    @Transactional
    public int scanRiskFunds() {
        int hits = 0;
        hits += scanFrequentWithdraw();
        hits += scanCycleRechargeWithdraw();
        hits += syncThirdTransfers();
        return hits;
    }

    // ---- private helpers ----

    private int scanFrequentWithdraw() {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                SELECT user_id, COUNT(*) AS cnt FROM withdraw_order
                WHERE created_at >= DATE_SUB(NOW(), INTERVAL 24 HOUR) GROUP BY user_id HAVING cnt >= 5
                """);
        int hits = 0;
        for (Map<String, Object> row : rows) {
            Long uid = ((Number) row.get("user_id")).longValue();
            User user = userMapper.selectById(uid);
            if (createRiskIfAbsent(uid, user != null ? user.getUsername() : "",
                    FinanceRiskType.FREQUENT_WITHDRAW, BigDecimal.ZERO, "",
                    "24小时内提现" + row.get("cnt") + "次")) hits++;
        }
        return hits;
    }

    private int scanCycleRechargeWithdraw() {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                SELECT r.user_id, COUNT(*) AS cnt FROM recharge_order r
                INNER JOIN withdraw_order w ON r.user_id=w.user_id
                WHERE r.status=2 AND w.status IN (0,1,2,3)
                AND r.paid_at >= DATE_SUB(NOW(), INTERVAL 48 HOUR)
                AND w.created_at >= DATE_SUB(NOW(), INTERVAL 48 HOUR)
                GROUP BY r.user_id HAVING cnt >= 3
                """);
        int hits = 0;
        for (Map<String, Object> row : rows) {
            Long uid = ((Number) row.get("user_id")).longValue();
            User user = userMapper.selectById(uid);
            if (createRiskIfAbsent(uid, user != null ? user.getUsername() : "",
                    FinanceRiskType.CYCLE_RW, BigDecimal.ZERO, "",
                    "48小时内循环充提")) hits++;
        }
        return hits;
    }

    private int syncThirdTransfers() {
        LocalDateTime since = LocalDateTime.now().minusDays(SYNC_LOOKBACK_DAYS);
        List<Map<String, Object>> bets = jdbcTemplate.queryForList("""
                SELECT order_no, user_id, username, game_platform, bet_amount, bet_time
                FROM third_game_bet_order WHERE bet_time >= ? ORDER BY bet_time DESC LIMIT 500
                """, since);
        int count = 0;
        for (Map<String, Object> b : bets) {
            String orderNo = String.valueOf(b.get("order_no"));
            if (transferRecordMapper.selectCount(new LambdaQueryWrapper<FinanceTransferRecordEntity>()
                    .eq(FinanceTransferRecordEntity::getRelatedOrderNo, orderNo)) > 0) continue;
            FinanceTransferRecordEntity t = new FinanceTransferRecordEntity();
            t.setId(snowflakeIdGenerator.nextId());
            t.setTransferNo("FTR" + snowflakeIdGenerator.nextId());
            t.setUserId(((Number) b.get("user_id")).longValue());
            t.setUsername(String.valueOf(b.get("username")));
            t.setPlatform(String.valueOf(b.get("game_platform")));
            t.setDirection("OUT");
            t.setAmount(new BigDecimal(String.valueOf(b.get("bet_amount"))));
            t.setStatus("SUCCESS");
            t.setRelatedOrderNo(orderNo);
            t.setTransferTime(toLocalDateTime(b.get("bet_time")));
            t.setRemark("三方游戏投注转出");
            t.setCreateTime(LocalDateTime.now());
            transferRecordMapper.insert(t);
            count++;
        }
        return count;
    }

    private boolean syncWithdrawRecord(String orderNo, Long userId, BigDecimal amount, BigDecimal fee,
                                       BigDecimal actual, String method, String accountInfo,
                                       LocalDateTime applyTime, String status, boolean large) {
        if (withdrawAuditMapper.selectCount(new LambdaQueryWrapper<FinanceWithdrawAuditEntity>()
                .eq(FinanceWithdrawAuditEntity::getOrderNo, orderNo)) > 0) return false;
        User user = userMapper.selectById(userId);
        FinanceWithdrawAuditEntity e = new FinanceWithdrawAuditEntity();
        e.setId(snowflakeIdGenerator.nextId());
        e.setAuditNo("FWA" + snowflakeIdGenerator.nextId());
        e.setOrderNo(orderNo);
        e.setUserId(userId);
        e.setUsername(user != null ? user.getUsername() : "");
        e.setAmount(amount);
        e.setFee(fee != null ? fee : BigDecimal.ZERO);
        e.setActualAmount(actual != null ? actual : amount);
        e.setWithdrawMethod(method);
        e.setAccountInfo(accountInfo != null ? accountInfo : "");
        e.setAuditStatus(large ? FinanceWithdrawStatus.RISK_REVIEW.getCode() : status);
        e.setRiskStatus(large ? "FLAGGED" : "NORMAL");
        e.setApplyTime(applyTime);
        e.setCreateTime(LocalDateTime.now());
        e.setUpdateTime(LocalDateTime.now());
        withdrawAuditMapper.insert(e);
        if (large) createRiskIfAbsent(userId, e.getUsername(), FinanceRiskType.LARGE_WITHDRAW, amount, orderNo, "大额提现待审");
        return true;
    }

    private boolean createRiskIfAbsent(Long userId, String username, FinanceRiskType type,
                                       BigDecimal amount, String orderNo, String reason) {
        Long exists = riskMonitorMapper.selectCount(new LambdaQueryWrapper<FinanceRiskMonitorEntity>()
                .eq(FinanceRiskMonitorEntity::getUserId, userId)
                .eq(FinanceRiskMonitorEntity::getRiskType, type.getCode())
                .eq(FinanceRiskMonitorEntity::getRelatedOrderNo, orderNo)
                .eq(FinanceRiskMonitorEntity::getStatus, "PENDING"));
        if (exists != null && exists > 0) return false;
        FinanceRiskMonitorEntity risk = new FinanceRiskMonitorEntity();
        risk.setId(snowflakeIdGenerator.nextId());
        risk.setUserId(userId);
        risk.setUsername(username != null ? username : "");
        risk.setRiskType(type.getCode());
        risk.setRiskScore(type.getDefaultScore());
        risk.setRiskReason(reason);
        risk.setRelatedAmount(amount != null ? amount : BigDecimal.ZERO);
        risk.setRelatedOrderNo(orderNo != null ? orderNo : "");
        risk.setStatus("PENDING");
        risk.setCreateTime(LocalDateTime.now());
        risk.setUpdateTime(LocalDateTime.now());
        riskMonitorMapper.insert(risk);
        return true;
    }

    private String mapFiatWithdrawStatus(int code) {
        WithdrawOrderStatus s = WithdrawOrderStatus.fromCode(code);
        return switch (s) {
            case PENDING_AUDIT -> FinanceWithdrawStatus.PENDING.getCode();
            case APPROVED, PAYING -> FinanceWithdrawStatus.APPROVED.getCode();
            case SUCCESS -> FinanceWithdrawStatus.PAID.getCode();
            case REJECTED, FAILED -> FinanceWithdrawStatus.REJECTED.getCode();
        };
    }

    private String mapCryptoWithdrawStatus(int code) {
        return switch (com.sportbet.crypto.domain.enums.CryptoWithdrawStatus.fromCode(code)) {
            case PENDING_AUDIT -> FinanceWithdrawStatus.PENDING.getCode();
            case APPROVED, BROADCASTING -> FinanceWithdrawStatus.APPROVED.getCode();
            case SUCCESS -> FinanceWithdrawStatus.PAID.getCode();
            case REJECTED, FAILED -> FinanceWithdrawStatus.REJECTED.getCode();
        };
    }

    private int countRechargePending() {
        Long c = rechargeAuditMapper.selectCount(new LambdaQueryWrapper<FinanceRechargeAuditEntity>()
                .eq(FinanceRechargeAuditEntity::getAuditStatus, FinanceAuditStatus.PENDING.getCode()));
        return c != null ? c.intValue() : 0;
    }

    private int countWithdrawPending() {
        Long c = withdrawAuditMapper.selectCount(new LambdaQueryWrapper<FinanceWithdrawAuditEntity>()
                .in(FinanceWithdrawAuditEntity::getAuditStatus,
                        FinanceWithdrawStatus.PENDING.getCode(), FinanceWithdrawStatus.RISK_REVIEW.getCode()));
        return c != null ? c.intValue() : 0;
    }

    private int countByAdjustStatus(String status) {
        Long c = manualAdjustMapper.selectCount(new LambdaQueryWrapper<FinanceManualAdjustEntity>()
                .eq(FinanceManualAdjustEntity::getStatus, status));
        return c != null ? c.intValue() : 0;
    }

    private int countRiskPending() {
        Long c = riskMonitorMapper.selectCount(new LambdaQueryWrapper<FinanceRiskMonitorEntity>()
                .eq(FinanceRiskMonitorEntity::getStatus, "PENDING"));
        return c != null ? c.intValue() : 0;
    }

    private LambdaQueryWrapper<FinanceRechargeAuditEntity> buildRechargeWrapper(FinanceQueryDTO query) {
        LambdaQueryWrapper<FinanceRechargeAuditEntity> w = new LambdaQueryWrapper<>();
        if (query.getUserId() != null) w.eq(FinanceRechargeAuditEntity::getUserId, query.getUserId());
        if (StringUtils.hasText(query.getAuditStatus())) w.eq(FinanceRechargeAuditEntity::getAuditStatus, query.getAuditStatus());
        if (StringUtils.hasText(query.getPayMethod())) w.eq(FinanceRechargeAuditEntity::getPayMethod, query.getPayMethod());
        w.orderByDesc(FinanceRechargeAuditEntity::getSubmitTime);
        return w;
    }

    private LambdaQueryWrapper<FinanceWithdrawAuditEntity> buildWithdrawWrapper(FinanceQueryDTO query) {
        LambdaQueryWrapper<FinanceWithdrawAuditEntity> w = new LambdaQueryWrapper<>();
        if (query.getUserId() != null) w.eq(FinanceWithdrawAuditEntity::getUserId, query.getUserId());
        if (StringUtils.hasText(query.getAuditStatus())) w.eq(FinanceWithdrawAuditEntity::getAuditStatus, query.getAuditStatus());
        if (StringUtils.hasText(query.getWithdrawMethod())) w.eq(FinanceWithdrawAuditEntity::getWithdrawMethod, query.getWithdrawMethod());
        w.orderByDesc(FinanceWithdrawAuditEntity::getApplyTime);
        return w;
    }

    private FinanceRechargeAuditVO toRechargeVO(FinanceRechargeAuditEntity e) {
        FinanceRechargeAuditVO vo = new FinanceRechargeAuditVO();
        vo.setId(e.getId());
        vo.setAuditNo(e.getAuditNo());
        vo.setOrderNo(e.getOrderNo());
        vo.setUserId(e.getUserId());
        vo.setUsername(e.getUsername());
        vo.setAmount(e.getAmount());
        vo.setActualAmount(e.getActualAmount());
        vo.setPayMethod(e.getPayMethod());
        vo.setChannelName(e.getChannelName());
        vo.setArrivalStatus(e.getArrivalStatus());
        vo.setAuditStatus(e.getAuditStatus());
        vo.setAuditStatusLabel(FinanceAuditStatus.labelOf(e.getAuditStatus()));
        vo.setRiskFlag(e.getRiskFlag());
        vo.setSubmitTime(e.getSubmitTime());
        vo.setAuditTime(e.getAuditTime());
        vo.setAuditorName(e.getAuditorName());
        vo.setRemark(e.getRemark());
        return vo;
    }

    private FinanceWithdrawAuditVO toWithdrawVO(FinanceWithdrawAuditEntity e) {
        FinanceWithdrawAuditVO vo = new FinanceWithdrawAuditVO();
        vo.setId(e.getId());
        vo.setAuditNo(e.getAuditNo());
        vo.setOrderNo(e.getOrderNo());
        vo.setUserId(e.getUserId());
        vo.setUsername(e.getUsername());
        vo.setAmount(e.getAmount());
        vo.setFee(e.getFee());
        vo.setActualAmount(e.getActualAmount());
        vo.setWithdrawMethod(e.getWithdrawMethod());
        vo.setAccountInfo(e.getAccountInfo());
        vo.setAuditStatus(e.getAuditStatus());
        vo.setAuditStatusLabel(FinanceWithdrawStatus.labelOf(e.getAuditStatus()));
        vo.setRiskStatus(e.getRiskStatus());
        vo.setApplyTime(e.getApplyTime());
        vo.setAuditTime(e.getAuditTime());
        vo.setAuditorName(e.getAuditorName());
        vo.setPayerName(e.getPayerName());
        vo.setPaidTime(e.getPaidTime());
        vo.setRemark(e.getRemark());
        return vo;
    }

    private FinanceManualAdjustVO toAdjustVO(FinanceManualAdjustEntity e) {
        FinanceManualAdjustVO vo = new FinanceManualAdjustVO();
        vo.setId(e.getId());
        vo.setAdjustNo(e.getAdjustNo());
        vo.setUserId(e.getUserId());
        vo.setUsername(e.getUsername());
        vo.setDirection(e.getDirection());
        vo.setDirectionLabel("IN".equals(e.getDirection()) ? "加款" : "扣款");
        vo.setAmount(e.getAmount());
        vo.setBeforeBalance(e.getBeforeBalance());
        vo.setAfterBalance(e.getAfterBalance());
        vo.setCurrency(e.getCurrency());
        vo.setReason(e.getReason());
        vo.setStatus(e.getStatus());
        vo.setStatusLabel(FinanceAdjustStatus.labelOf(e.getStatus()));
        vo.setOperatorName(e.getOperatorName());
        vo.setApproverName(e.getApproverName());
        vo.setApproveTime(e.getApproveTime());
        vo.setExecuteTime(e.getExecuteTime());
        vo.setCreateTime(e.getCreateTime());
        return vo;
    }

    private FinanceTransferVO toTransferVO(FinanceTransferRecordEntity e) {
        FinanceTransferVO vo = new FinanceTransferVO();
        vo.setId(e.getId());
        vo.setTransferNo(e.getTransferNo());
        vo.setUserId(e.getUserId());
        vo.setUsername(e.getUsername());
        vo.setPlatform(e.getPlatform());
        vo.setDirection(e.getDirection());
        vo.setDirectionLabel("IN".equals(e.getDirection()) ? "转入" : "转出");
        vo.setAmount(e.getAmount());
        vo.setStatus(e.getStatus());
        vo.setRelatedOrderNo(e.getRelatedOrderNo());
        vo.setTransferTime(e.getTransferTime());
        return vo;
    }

    private FinanceDailyReportVO toDailyVO(FinanceDailyReportEntity e) {
        FinanceDailyReportVO vo = new FinanceDailyReportVO();
        vo.setReportDate(e.getReportDate());
        vo.setTotalRecharge(e.getTotalRecharge());
        vo.setTotalWithdraw(e.getTotalWithdraw());
        vo.setRechargeUserCount(e.getRechargeUserCount());
        vo.setWithdrawUserCount(e.getWithdrawUserCount());
        vo.setTotalBetAmount(e.getTotalBetAmount());
        vo.setTotalWinLoss(e.getTotalWinLoss());
        vo.setPlatformGgr(e.getPlatformGgr());
        vo.setPlatformNetProfit(e.getPlatformNetProfit());
        vo.setSportBet(e.getSportBet());
        vo.setSportGgr(e.getSportGgr());
        vo.setLotteryBet(e.getLotteryBet());
        vo.setLotteryGgr(e.getLotteryGgr());
        vo.setLiveBet(e.getLiveBet());
        vo.setLiveGgr(e.getLiveGgr());
        vo.setSlotBet(e.getSlotBet());
        vo.setSlotGgr(e.getSlotGgr());
        return vo;
    }

    private FinanceMonthlyReportVO toMonthlyVO(FinanceMonthlyReportEntity e) {
        FinanceMonthlyReportVO vo = new FinanceMonthlyReportVO();
        vo.setReportMonth(e.getReportMonth());
        vo.setTotalRecharge(e.getTotalRecharge());
        vo.setTotalWithdraw(e.getTotalWithdraw());
        vo.setTotalTurnover(e.getTotalTurnover());
        vo.setPlatformGgr(e.getPlatformGgr());
        vo.setPlatformNetProfit(e.getPlatformNetProfit());
        vo.setAgentCommission(e.getAgentCommission());
        vo.setVipReward(e.getVipReward());
        vo.setActivityReward(e.getActivityReward());
        return vo;
    }

    private FinanceRiskMonitorVO toRiskVO(FinanceRiskMonitorEntity e) {
        FinanceRiskMonitorVO vo = new FinanceRiskMonitorVO();
        vo.setId(e.getId());
        vo.setUserId(e.getUserId());
        vo.setUsername(e.getUsername());
        vo.setRiskType(e.getRiskType());
        vo.setRiskTypeLabel(FinanceRiskType.labelOf(e.getRiskType()));
        vo.setRiskScore(e.getRiskScore());
        vo.setRiskReason(e.getRiskReason());
        vo.setRelatedAmount(e.getRelatedAmount());
        vo.setRelatedOrderNo(e.getRelatedOrderNo());
        vo.setStatus(e.getStatus());
        vo.setStatusLabel(e.getStatus());
        vo.setHandlerName(e.getHandlerName());
        vo.setHandleTime(e.getHandleTime());
        vo.setCreateTime(e.getCreateTime());
        return vo;
    }

    /**
     * 读取财务页面前同步订单、三方转账，并回填缺失的历史报表。
     */
    private void prepareFinanceReads() {
        try {
            syncRechargeAudits();
        } catch (Exception ignored) {
            // 同步失败不阻断查询
        }
        try {
            syncWithdrawAudits();
        } catch (Exception ignored) {
            // 同步失败不阻断查询
        }
        try {
            syncThirdTransfers();
        } catch (Exception ignored) {
            // 同步失败不阻断查询
        }
        try {
            backfillDailyReports(BACKFILL_REPORT_DAYS);
            backfillMonthlyReports();
        } catch (Exception ignored) {
            // 报表回填失败不阻断查询
        }
    }

    private void backfillDailyReports(int days) {
        LocalDate today = LocalDate.now();
        for (int i = 0; i < days; i++) {
            generateDailyReport(today.minusDays(i));
        }
    }

    private void backfillMonthlyReports() {
        YearMonth current = YearMonth.now();
        generateMonthlyReport(current.format(DateTimeFormatter.ofPattern("yyyy-MM")));
        generateMonthlyReport(current.minusMonths(1).format(DateTimeFormatter.ofPattern("yyyy-MM")));
    }

    private BigDecimal sumRechargeForRange(LocalDateTime start, LocalDateTime end) {
        return nvl(jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(COALESCE(actual_amount, amount)),0) FROM recharge_order WHERE status=2 AND COALESCE(paid_at, created_at)>=? AND COALESCE(paid_at, created_at)<?",
                BigDecimal.class, start, end))
                .add(nvl(jdbcTemplate.queryForObject(
                        "SELECT COALESCE(SUM(amount),0) FROM usdt_recharge WHERE status=2 AND COALESCE(confirmed_at, created_at)>=? AND COALESCE(confirmed_at, created_at)<?",
                        BigDecimal.class, start, end)));
    }

    private BigDecimal sumWithdrawForRange(LocalDateTime start, LocalDateTime end) {
        return nvl(jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(amount),0) FROM withdraw_order WHERE status=3 AND COALESCE(paid_at, created_at)>=? AND COALESCE(paid_at, created_at)<?",
                BigDecimal.class, start, end))
                .add(nvl(jdbcTemplate.queryForObject(
                        "SELECT COALESCE(SUM(amount),0) FROM usdt_withdraw WHERE status=3 AND COALESCE(updated_at, created_at)>=? AND COALESCE(updated_at, created_at)<?",
                        BigDecimal.class, start, end)));
    }

    private BigDecimal sumGgrForRange(LocalDateTime start, LocalDateTime end) {
        BigDecimal sportGgr = nvl(jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(total_stake - actual_win),0) FROM bet_order WHERE created_at>=? AND created_at<? AND status IN (2,3)",
                BigDecimal.class, start, end));
        BigDecimal thirdGgr = nvl(jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(-win_loss_amount),0) FROM third_game_bet_order WHERE bet_time>=? AND bet_time<? AND order_status='SETTLED'",
                BigDecimal.class, start, end));
        return sportGgr.add(thirdGgr);
    }

    private BigDecimal sumRewardsForRange(LocalDateTime start, LocalDateTime end) {
        return nvl(jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(reward_amount),0) FROM reward_issue_record WHERE issued_at>=? AND issued_at<?",
                BigDecimal.class, start, end));
    }

    private LocalDateTime toLocalDateTime(Object value) {
        if (value == null) {
            return LocalDateTime.now();
        }
        if (value instanceof LocalDateTime localDateTime) {
            return localDateTime;
        }
        if (value instanceof java.sql.Timestamp timestamp) {
            return timestamp.toLocalDateTime();
        }
        if (value instanceof java.util.Date date) {
            return new java.sql.Timestamp(date.getTime()).toLocalDateTime();
        }
        return LocalDateTime.parse(String.valueOf(value).replace(' ', 'T'));
    }

    private BigDecimal nvl(BigDecimal v) { return v != null ? v : BigDecimal.ZERO; }
    private int nvlInt(Integer v) { return v != null ? v : 0; }
}
