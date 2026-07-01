package com.sportbet.operation.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import com.sportbet.common.result.PageResult;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.operation.domain.dto.AccountChangeQueryDTO;
import com.sportbet.operation.domain.dto.ReferralRewardQueryDTO;
import com.sportbet.operation.domain.dto.RewardIssueQueryDTO;
import com.sportbet.operation.domain.dto.ThirdGameBetQueryDTO;
import com.sportbet.operation.domain.dto.UserActionQueryDTO;
import com.sportbet.operation.domain.entity.AccountChangeLog;
import com.sportbet.operation.domain.entity.ReferralRewardRecord;
import com.sportbet.operation.domain.entity.RewardIssueRecord;
import com.sportbet.operation.domain.entity.ThirdGameBetOrder;
import com.sportbet.operation.domain.entity.UserActionLog;
import com.sportbet.operation.domain.enums.AccountChangeStatus;
import com.sportbet.operation.domain.enums.AccountChangeType;
import com.sportbet.operation.domain.enums.ReferralRewardStatus;
import com.sportbet.operation.domain.enums.RewardIssueType;
import com.sportbet.operation.domain.enums.ThirdGamePlatform;
import com.sportbet.operation.domain.enums.UserActionType;
import com.sportbet.operation.domain.vo.AccountChangeLogVO;
import com.sportbet.operation.domain.vo.ReferralRewardVO;
import com.sportbet.operation.domain.vo.RewardIssueVO;
import com.sportbet.operation.domain.vo.ThirdGameBetOrderVO;
import com.sportbet.operation.domain.vo.ThirdGameBetPageVO;
import com.sportbet.operation.domain.vo.ThirdGameBetSummaryVO;
import com.sportbet.operation.domain.vo.UserActionLogVO;
import com.sportbet.operation.mapper.AccountChangeLogMapper;
import com.sportbet.operation.mapper.ReferralRewardRecordMapper;
import com.sportbet.operation.mapper.RewardIssueRecordMapper;
import com.sportbet.operation.mapper.ThirdGameBetOrderMapper;
import com.sportbet.operation.mapper.UserActionLogMapper;
import com.sportbet.operation.service.OperationAdminService;
import com.sportbet.operation.support.OperationExportSupport;
import com.sportbet.user.domain.entity.User;
import com.sportbet.user.mapper.UserMapper;
import com.sportbet.wallet.domain.dto.LedgerCommand;
import com.sportbet.wallet.domain.enums.AccountType;
import com.sportbet.wallet.domain.enums.LedgerBizType;
import com.sportbet.wallet.service.LedgerService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class OperationAdminServiceImpl implements OperationAdminService {

    private static final BigDecimal REFERRAL_REWARD_AMOUNT = new BigDecimal("50.0000");
    private static final int QUALIFIED_DIRECT_REQUIRED = 3;
    private static final BigDecimal MONTHLY_TURNOVER_THRESHOLD = new BigDecimal("300.0000");

    private final AccountChangeLogMapper accountChangeLogMapper;
    private final UserActionLogMapper userActionLogMapper;
    private final ThirdGameBetOrderMapper thirdGameBetOrderMapper;
    private final ReferralRewardRecordMapper referralRewardRecordMapper;
    private final RewardIssueRecordMapper rewardIssueRecordMapper;
    private final UserMapper userMapper;
    private final LedgerService ledgerService;
    private final SnowflakeIdGenerator snowflakeIdGenerator;

    public OperationAdminServiceImpl(AccountChangeLogMapper accountChangeLogMapper,
                                     UserActionLogMapper userActionLogMapper,
                                     ThirdGameBetOrderMapper thirdGameBetOrderMapper,
                                     ReferralRewardRecordMapper referralRewardRecordMapper,
                                     RewardIssueRecordMapper rewardIssueRecordMapper,
                                     UserMapper userMapper,
                                     LedgerService ledgerService,
                                     SnowflakeIdGenerator snowflakeIdGenerator) {
        this.accountChangeLogMapper = accountChangeLogMapper;
        this.userActionLogMapper = userActionLogMapper;
        this.thirdGameBetOrderMapper = thirdGameBetOrderMapper;
        this.referralRewardRecordMapper = referralRewardRecordMapper;
        this.rewardIssueRecordMapper = rewardIssueRecordMapper;
        this.userMapper = userMapper;
        this.ledgerService = ledgerService;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
    }

    @Override
    public PageResult<AccountChangeLogVO> listAccountChanges(AccountChangeQueryDTO query) {
        Page<AccountChangeLog> page = accountChangeLogMapper.selectPage(
                new Page<>(query.resolvePage(), query.resolveSize()), buildAccountChangeWrapper(query));
        List<AccountChangeLogVO> records = page.getRecords().stream().map(this::toAccountChangeVO).collect(Collectors.toList());
        return PageResult.of(page.getTotal(), records);
    }

    @Override
    public byte[] exportAccountChanges(AccountChangeQueryDTO query) {
        query.setPageNum(1);
        query.setPageSize(5000);
        List<AccountChangeLogVO> records = listAccountChanges(query).getRecords();
        return OperationExportSupport.toCsv(
                new String[]{"时间", "用户名", "UID", "账变单号", "账变类型", "变动前余额", "变动金额", "变动后余额", "币种", "来源模块", "关联订单号", "操作人", "备注"},
                OperationExportSupport.mapRows(records, r -> new String[]{
                        fmt(r.getCreatedAt()), r.getUsername(), str(r.getUserId()), r.getChangeNo(),
                        r.getChangeTypeLabel(), str(r.getBeforeBalance()), str(r.getAmount()), str(r.getAfterBalance()),
                        r.getCurrency(), r.getSourceModule(), r.getRelatedOrderNo(), r.getOperatorName(), r.getRemark()
                }));
    }

    @Override
    public PageResult<UserActionLogVO> listUserActions(UserActionQueryDTO query) {
        Page<UserActionLog> page = userActionLogMapper.selectPage(
                new Page<>(query.resolvePage(), query.resolveSize()), buildUserActionWrapper(query));
        List<UserActionLogVO> records = page.getRecords().stream().map(this::toUserActionVO).collect(Collectors.toList());
        return PageResult.of(page.getTotal(), records);
    }

    @Override
    public ThirdGameBetPageVO listThirdGameBets(ThirdGameBetQueryDTO query) {
        Page<ThirdGameBetOrder> page = thirdGameBetOrderMapper.selectPage(
                new Page<>(query.resolvePage(), query.resolveSize()), buildThirdGameWrapper(query));
        ThirdGameBetSummaryVO summary = thirdGameBetOrderMapper.summarize(query);
        if (summary == null) {
            summary = ThirdGameBetSummaryVO.builder()
                    .totalBetAmount(BigDecimal.ZERO).totalValidBet(BigDecimal.ZERO)
                    .totalWinLoss(BigDecimal.ZERO).totalRebate(BigDecimal.ZERO).totalUsers(0L).build();
        }
        return ThirdGameBetPageVO.builder()
                .total(page.getTotal())
                .records(page.getRecords().stream().map(this::toThirdGameVO).collect(Collectors.toList()))
                .summary(summary)
                .build();
    }

    @Override
    public byte[] exportThirdGameBets(ThirdGameBetQueryDTO query, String format) {
        query.setPageNum(1);
        query.setPageSize(5000);
        List<ThirdGameBetOrderVO> records = listThirdGameBets(query).getRecords();
        return OperationExportSupport.toCsv(
                new String[]{"用户名", "UID", "游戏平台", "游戏名称", "注单号", "投注金额", "有效投注", "输赢金额", "返水金额", "状态", "下注时间", "结算时间"},
                OperationExportSupport.mapRows(records, r -> new String[]{
                        r.getUsername(), str(r.getUserId()), r.getGamePlatformLabel(), r.getGameName(), r.getOrderNo(),
                        str(r.getBetAmount()), str(r.getValidBetAmount()), str(r.getWinLossAmount()), str(r.getRebateAmount()),
                        r.getOrderStatus(), fmt(r.getBetTime()), fmt(r.getSettleTime())
                }));
    }

    @Override
    public PageResult<ReferralRewardVO> listReferralRewards(ReferralRewardQueryDTO query) {
        Page<ReferralRewardRecord> page = referralRewardRecordMapper.selectPage(
                new Page<>(query.resolvePage(), query.resolveSize()), buildReferralWrapper(query));
        List<ReferralRewardVO> records = page.getRecords().stream().map(this::toReferralVO).collect(Collectors.toList());
        return PageResult.of(page.getTotal(), records);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int generateReferralList(String statMonth, Long operatorId, String operatorName) {
        if (!StringUtils.hasText(statMonth)) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "统计月份不能为空");
        }
        List<User> users = userMapper.selectList(null);
        int created = 0;
        for (User user : users) {
            if (user == null || user.getId() == null) {
                continue;
            }
            if (referralRewardRecordMapper.selectCount(new LambdaQueryWrapper<ReferralRewardRecord>()
                    .eq(ReferralRewardRecord::getUserId, user.getId())
                    .eq(ReferralRewardRecord::getStatMonth, statMonth)) > 0) {
                continue;
            }
            int qualified = estimateQualifiedDirect(user.getId());
            if (qualified < QUALIFIED_DIRECT_REQUIRED) {
                continue;
            }
            ReferralRewardRecord record = new ReferralRewardRecord();
            record.setId(snowflakeIdGenerator.nextId());
            record.setUserId(user.getId());
            record.setUsername(user.getUsername());
            record.setStatMonth(statMonth);
            record.setQualifiedDirectCount(qualified);
            record.setTeamTurnover(MONTHLY_TURNOVER_THRESHOLD.multiply(BigDecimal.valueOf(qualified)));
            record.setRewardAmount(REFERRAL_REWARD_AMOUNT);
            record.setStatus(ReferralRewardStatus.PENDING_AUDIT.getCode());
            record.setRemark("系统自动统计");
            record.setCreatedAt(LocalDateTime.now());
            record.setUpdatedAt(LocalDateTime.now());
            referralRewardRecordMapper.insert(record);
            created++;
        }
        return created;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void auditReferralApprove(Long id, Long operatorId, String operatorName) {
        ReferralRewardRecord record = requireReferral(id);
        if (!ReferralRewardStatus.PENDING_AUDIT.getCode().equals(record.getStatus())) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "当前状态不可审核");
        }
        record.setStatus(ReferralRewardStatus.PENDING_ISSUE.getCode());
        record.setAuditorId(operatorId);
        record.setAuditorName(operatorName == null ? "" : operatorName);
        record.setAuditedAt(LocalDateTime.now());
        record.setUpdatedAt(LocalDateTime.now());
        referralRewardRecordMapper.updateById(record);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void auditReferralReject(Long id, Long operatorId, String operatorName, String remark) {
        ReferralRewardRecord record = requireReferral(id);
        if (!ReferralRewardStatus.PENDING_AUDIT.getCode().equals(record.getStatus())) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "当前状态不可驳回");
        }
        record.setStatus(ReferralRewardStatus.CANCELLED.getCode());
        record.setAuditorId(operatorId);
        record.setAuditorName(operatorName == null ? "" : operatorName);
        record.setAuditedAt(LocalDateTime.now());
        record.setRemark(remark == null ? "审核驳回" : remark);
        record.setUpdatedAt(LocalDateTime.now());
        referralRewardRecordMapper.updateById(record);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int batchIssueReferralRewards(List<Long> ids, Long operatorId, String operatorName) {
        if (ids == null || ids.isEmpty()) {
            return 0;
        }
        int issued = 0;
        for (Long id : ids) {
            ReferralRewardRecord record = requireReferral(id);
            if (!ReferralRewardStatus.PENDING_ISSUE.getCode().equals(record.getStatus())) {
                continue;
            }
            String issueNo = "RIR" + snowflakeIdGenerator.nextId();
            LedgerCommand command = new LedgerCommand();
            command.setUserId(record.getUserId());
            command.setAccountType(AccountType.FIAT);
            command.setCurrency("CNY");
            command.setBizType(LedgerBizType.ACTIVITY_REWARD);
            command.setBizOrderNo(issueNo);
            command.setAmount(record.getRewardAmount());
            command.setRemark("推荐鼓励金 " + record.getStatMonth());
            command.setOperatorId(operatorId);
            ledgerService.recharge(command);

            RewardIssueRecord issue = new RewardIssueRecord();
            issue.setId(snowflakeIdGenerator.nextId());
            issue.setIssueNo(issueNo);
            issue.setUserId(record.getUserId());
            issue.setUsername(record.getUsername());
            issue.setRewardType(RewardIssueType.REFERRAL.getCode());
            issue.setRewardAmount(record.getRewardAmount());
            issue.setStatus("ISSUED");
            issue.setIssuerId(operatorId);
            issue.setIssuerName(operatorName == null ? "" : operatorName);
            issue.setRelatedOrderNo(String.valueOf(record.getId()));
            issue.setRemark("推荐鼓励金 " + record.getStatMonth());
            issue.setIssuedAt(LocalDateTime.now());
            issue.setCreatedAt(LocalDateTime.now());
            rewardIssueRecordMapper.insert(issue);

            AccountChangeLog change = new AccountChangeLog();
            change.setId(snowflakeIdGenerator.nextId());
            change.setChangeNo("ACL" + snowflakeIdGenerator.nextId());
            change.setUserId(record.getUserId());
            change.setUsername(record.getUsername());
            change.setChangeType(AccountChangeType.REFERRAL_REWARD.getCode());
            change.setChangeStatus(AccountChangeStatus.SUCCESS.getCode());
            change.setAmount(record.getRewardAmount());
            change.setCurrency("CNY");
            change.setSourceModule("OPERATION");
            change.setRelatedOrderNo(issueNo);
            change.setOperatorId(operatorId);
            change.setOperatorName(operatorName == null ? "" : operatorName);
            change.setRemark("推荐鼓励金发放");
            change.setCreatedAt(LocalDateTime.now());
            accountChangeLogMapper.insert(change);

            record.setStatus(ReferralRewardStatus.ISSUED.getCode());
            record.setIssuerId(operatorId);
            record.setIssuerName(operatorName == null ? "" : operatorName);
            record.setIssuedAt(LocalDateTime.now());
            record.setUpdatedAt(LocalDateTime.now());
            referralRewardRecordMapper.updateById(record);
            issued++;
        }
        return issued;
    }

    @Override
    public byte[] exportReferralRewards(ReferralRewardQueryDTO query) {
        query.setPageNum(1);
        query.setPageSize(5000);
        List<ReferralRewardVO> records = listReferralRewards(query).getRecords();
        return OperationExportSupport.toCsv(
                new String[]{"用户名", "UID", "直属达标人数", "团队流水", "奖励金额", "统计月份", "状态", "审核人", "审核时间", "发放时间"},
                OperationExportSupport.mapRows(records, r -> new String[]{
                        r.getUsername(), str(r.getUserId()), str(r.getQualifiedDirectCount()), str(r.getTeamTurnover()),
                        str(r.getRewardAmount()), r.getStatMonth(), r.getStatusLabel(), r.getAuditorName(),
                        fmt(r.getAuditedAt()), fmt(r.getIssuedAt())
                }));
    }

    @Override
    public PageResult<RewardIssueVO> listRewardIssues(RewardIssueQueryDTO query) {
        Page<RewardIssueRecord> page = rewardIssueRecordMapper.selectPage(
                new Page<>(query.resolvePage(), query.resolveSize()), buildRewardIssueWrapper(query));
        List<RewardIssueVO> records = page.getRecords().stream().map(this::toRewardIssueVO).collect(Collectors.toList());
        return PageResult.of(page.getTotal(), records);
    }

    private int estimateQualifiedDirect(Long userId) {
        Long count = thirdGameBetOrderMapper.selectCount(new LambdaQueryWrapper<ThirdGameBetOrder>()
                .eq(ThirdGameBetOrder::getUserId, userId)
                .ge(ThirdGameBetOrder::getValidBetAmount, MONTHLY_TURNOVER_THRESHOLD));
        if (count != null && count >= QUALIFIED_DIRECT_REQUIRED) {
            return QUALIFIED_DIRECT_REQUIRED;
        }
        return count == null ? 0 : count.intValue();
    }

    private ReferralRewardRecord requireReferral(Long id) {
        ReferralRewardRecord record = referralRewardRecordMapper.selectById(id);
        if (record == null) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "推荐奖励记录不存在");
        }
        return record;
    }

    private LambdaQueryWrapper<AccountChangeLog> buildAccountChangeWrapper(AccountChangeQueryDTO query) {
        LambdaQueryWrapper<AccountChangeLog> w = new LambdaQueryWrapper<>();
        if (query.getUserId() != null) w.eq(AccountChangeLog::getUserId, query.getUserId());
        if (StringUtils.hasText(query.getUsername())) w.like(AccountChangeLog::getUsername, query.getUsername());
        if (StringUtils.hasText(query.getOrderNo())) w.eq(AccountChangeLog::getChangeNo, query.getOrderNo())
                .or().eq(AccountChangeLog::getRelatedOrderNo, query.getOrderNo());
        if (StringUtils.hasText(query.getChangeType())) w.eq(AccountChangeLog::getChangeType, query.getChangeType());
        if (StringUtils.hasText(query.getChangeStatus())) w.eq(AccountChangeLog::getChangeStatus, query.getChangeStatus());
        if (StringUtils.hasText(query.getStartTime())) w.ge(AccountChangeLog::getCreatedAt, query.getStartTime());
        if (StringUtils.hasText(query.getEndTime())) w.le(AccountChangeLog::getCreatedAt, query.getEndTime());
        w.orderByDesc(AccountChangeLog::getCreatedAt);
        return w;
    }

    private LambdaQueryWrapper<UserActionLog> buildUserActionWrapper(UserActionQueryDTO query) {
        LambdaQueryWrapper<UserActionLog> w = new LambdaQueryWrapper<>();
        if (query.getUserId() != null) w.eq(UserActionLog::getUserId, query.getUserId());
        if (StringUtils.hasText(query.getUsername())) w.like(UserActionLog::getUsername, query.getUsername());
        if (StringUtils.hasText(query.getActionType())) w.eq(UserActionLog::getActionType, query.getActionType());
        if (StringUtils.hasText(query.getIp())) w.eq(UserActionLog::getIp, query.getIp());
        if (StringUtils.hasText(query.getStartTime())) w.ge(UserActionLog::getCreatedAt, query.getStartTime());
        if (StringUtils.hasText(query.getEndTime())) w.le(UserActionLog::getCreatedAt, query.getEndTime());
        w.orderByDesc(UserActionLog::getCreatedAt);
        return w;
    }

    private LambdaQueryWrapper<ThirdGameBetOrder> buildThirdGameWrapper(ThirdGameBetQueryDTO query) {
        LambdaQueryWrapper<ThirdGameBetOrder> w = new LambdaQueryWrapper<>();
        if (query.getUserId() != null) w.eq(ThirdGameBetOrder::getUserId, query.getUserId());
        if (StringUtils.hasText(query.getUsername())) w.like(ThirdGameBetOrder::getUsername, query.getUsername());
        if (StringUtils.hasText(query.getOrderNo())) w.eq(ThirdGameBetOrder::getOrderNo, query.getOrderNo());
        if (StringUtils.hasText(query.getGamePlatform())) w.eq(ThirdGameBetOrder::getGamePlatform, query.getGamePlatform());
        if (StringUtils.hasText(query.getOrderStatus())) w.eq(ThirdGameBetOrder::getOrderStatus, query.getOrderStatus());
        if (StringUtils.hasText(query.getStartTime())) w.ge(ThirdGameBetOrder::getBetTime, query.getStartTime());
        if (StringUtils.hasText(query.getEndTime())) w.le(ThirdGameBetOrder::getBetTime, query.getEndTime());
        w.orderByDesc(ThirdGameBetOrder::getBetTime);
        return w;
    }

    private LambdaQueryWrapper<ReferralRewardRecord> buildReferralWrapper(ReferralRewardQueryDTO query) {
        LambdaQueryWrapper<ReferralRewardRecord> w = new LambdaQueryWrapper<>();
        if (query.getUserId() != null) w.eq(ReferralRewardRecord::getUserId, query.getUserId());
        if (StringUtils.hasText(query.getUsername())) w.like(ReferralRewardRecord::getUsername, query.getUsername());
        if (StringUtils.hasText(query.getStatMonth())) w.eq(ReferralRewardRecord::getStatMonth, query.getStatMonth());
        if (StringUtils.hasText(query.getStatus())) w.eq(ReferralRewardRecord::getStatus, query.getStatus());
        w.orderByDesc(ReferralRewardRecord::getStatMonth, ReferralRewardRecord::getCreatedAt);
        return w;
    }

    private LambdaQueryWrapper<RewardIssueRecord> buildRewardIssueWrapper(RewardIssueQueryDTO query) {
        LambdaQueryWrapper<RewardIssueRecord> w = new LambdaQueryWrapper<>();
        if (query.getUserId() != null) w.eq(RewardIssueRecord::getUserId, query.getUserId());
        if (StringUtils.hasText(query.getUsername())) w.like(RewardIssueRecord::getUsername, query.getUsername());
        if (StringUtils.hasText(query.getRewardType())) w.eq(RewardIssueRecord::getRewardType, query.getRewardType());
        if (StringUtils.hasText(query.getStatus())) w.eq(RewardIssueRecord::getStatus, query.getStatus());
        if (StringUtils.hasText(query.getStartTime())) w.ge(RewardIssueRecord::getIssuedAt, query.getStartTime());
        if (StringUtils.hasText(query.getEndTime())) w.le(RewardIssueRecord::getIssuedAt, query.getEndTime());
        w.orderByDesc(RewardIssueRecord::getIssuedAt);
        return w;
    }

    private AccountChangeLogVO toAccountChangeVO(AccountChangeLog e) {
        return AccountChangeLogVO.builder()
                .createdAt(e.getCreatedAt()).username(e.getUsername()).userId(e.getUserId())
                .changeNo(e.getChangeNo()).changeType(e.getChangeType())
                .changeTypeLabel(AccountChangeType.labelOf(e.getChangeType()))
                .changeStatus(e.getChangeStatus())
                .changeStatusLabel(AccountChangeStatus.labelOf(e.getChangeStatus()))
                .beforeBalance(e.getBeforeBalance()).amount(e.getAmount()).afterBalance(e.getAfterBalance())
                .currency(e.getCurrency()).sourceModule(e.getSourceModule())
                .relatedOrderNo(e.getRelatedOrderNo()).operatorName(e.getOperatorName()).remark(e.getRemark())
                .build();
    }

    private UserActionLogVO toUserActionVO(UserActionLog e) {
        return UserActionLogVO.builder()
                .createdAt(e.getCreatedAt()).username(e.getUsername()).userId(e.getUserId())
                .ip(e.getIp()).device(e.getDevice()).actionType(e.getActionType())
                .actionTypeLabel(UserActionType.labelOf(e.getActionType()))
                .actionDetail(e.getActionDetail())
                .build();
    }

    private ThirdGameBetOrderVO toThirdGameVO(ThirdGameBetOrder e) {
        return ThirdGameBetOrderVO.builder()
                .username(e.getUsername()).userId(e.getUserId())
                .gamePlatform(e.getGamePlatform())
                .gamePlatformLabel(ThirdGamePlatform.labelOf(e.getGamePlatform()))
                .gameName(e.getGameName()).orderNo(e.getOrderNo())
                .betAmount(e.getBetAmount()).validBetAmount(e.getValidBetAmount())
                .winLossAmount(e.getWinLossAmount()).rebateAmount(e.getRebateAmount())
                .orderStatus(e.getOrderStatus()).betTime(e.getBetTime()).settleTime(e.getSettleTime())
                .build();
    }

    private ReferralRewardVO toReferralVO(ReferralRewardRecord e) {
        return ReferralRewardVO.builder()
                .id(e.getId()).username(e.getUsername()).userId(e.getUserId())
                .qualifiedDirectCount(e.getQualifiedDirectCount()).teamTurnover(e.getTeamTurnover())
                .rewardAmount(e.getRewardAmount()).statMonth(e.getStatMonth()).status(e.getStatus())
                .statusLabel(ReferralRewardStatus.labelOf(e.getStatus()))
                .auditorName(e.getAuditorName()).auditedAt(e.getAuditedAt()).issuedAt(e.getIssuedAt())
                .remark(e.getRemark())
                .build();
    }

    private RewardIssueVO toRewardIssueVO(RewardIssueRecord e) {
        return RewardIssueVO.builder()
                .username(e.getUsername()).userId(e.getUserId())
                .rewardType(e.getRewardType()).rewardTypeLabel(RewardIssueType.labelOf(e.getRewardType()))
                .rewardAmount(e.getRewardAmount()).issuedAt(e.getIssuedAt())
                .issuerName(e.getIssuerName()).status(e.getStatus()).relatedOrderNo(e.getRelatedOrderNo())
                .build();
    }

    private static String fmt(LocalDateTime time) {
        return time == null ? "" : time.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    private static String str(Object v) {
        return v == null ? "" : String.valueOf(v);
    }
}
