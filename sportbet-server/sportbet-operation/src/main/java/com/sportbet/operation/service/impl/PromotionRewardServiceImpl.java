package com.sportbet.operation.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import com.sportbet.common.result.PageResult;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.operation.domain.dto.PromotionRewardClaimDTO;
import com.sportbet.operation.domain.dto.PromotionRewardConfigSaveDTO;
import com.sportbet.operation.domain.dto.PromotionRewardRecordQueryDTO;
import com.sportbet.operation.domain.entity.AccountChangeLog;
import com.sportbet.operation.domain.entity.PromotionRewardActivity;
import com.sportbet.operation.domain.entity.PromotionRewardConfig;
import com.sportbet.operation.domain.entity.PromotionRewardRecord;
import com.sportbet.operation.domain.entity.RewardIssueRecord;
import com.sportbet.operation.domain.entity.ThirdGameBetOrder;
import com.sportbet.operation.domain.enums.AccountChangeStatus;
import com.sportbet.operation.domain.enums.AccountChangeType;
import com.sportbet.operation.domain.enums.PromotionRewardActivityStatus;
import com.sportbet.operation.domain.enums.PromotionRewardConfigStatus;
import com.sportbet.operation.domain.enums.PromotionRewardDisplayStatus;
import com.sportbet.operation.domain.enums.PromotionRewardRecordStatus;
import com.sportbet.operation.domain.enums.RewardIssueType;
import com.sportbet.operation.domain.vo.PromotionRewardConfigVO;
import com.sportbet.operation.domain.vo.PromotionRewardProgressVO;
import com.sportbet.operation.domain.vo.PromotionRewardRecordVO;
import com.sportbet.operation.domain.vo.PromotionRewardTierVO;
import com.sportbet.operation.mapper.AccountChangeLogMapper;
import com.sportbet.operation.mapper.PromotionRewardActivityMapper;
import com.sportbet.operation.mapper.PromotionRewardConfigMapper;
import com.sportbet.operation.mapper.PromotionRewardRecordMapper;
import com.sportbet.operation.mapper.RewardIssueRecordMapper;
import com.sportbet.operation.mapper.ThirdGameBetOrderMapper;
import com.sportbet.operation.service.PromotionRewardRiskService;
import com.sportbet.operation.service.PromotionRewardService;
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
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class PromotionRewardServiceImpl implements PromotionRewardService {

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final PromotionRewardActivityMapper activityMapper;
    private final PromotionRewardConfigMapper configMapper;
    private final PromotionRewardRecordMapper recordMapper;
    private final UserMapper userMapper;
    private final ThirdGameBetOrderMapper thirdGameBetOrderMapper;
    private final RewardIssueRecordMapper rewardIssueRecordMapper;
    private final AccountChangeLogMapper accountChangeLogMapper;
    private final LedgerService ledgerService;
    private final SnowflakeIdGenerator snowflakeIdGenerator;
    private final PromotionRewardRiskService riskService;

    public PromotionRewardServiceImpl(PromotionRewardActivityMapper activityMapper,
                                      PromotionRewardConfigMapper configMapper,
                                      PromotionRewardRecordMapper recordMapper,
                                      UserMapper userMapper,
                                      ThirdGameBetOrderMapper thirdGameBetOrderMapper,
                                      RewardIssueRecordMapper rewardIssueRecordMapper,
                                      AccountChangeLogMapper accountChangeLogMapper,
                                      LedgerService ledgerService,
                                      SnowflakeIdGenerator snowflakeIdGenerator,
                                      PromotionRewardRiskService riskService) {
        this.activityMapper = activityMapper;
        this.configMapper = configMapper;
        this.recordMapper = recordMapper;
        this.userMapper = userMapper;
        this.thirdGameBetOrderMapper = thirdGameBetOrderMapper;
        this.rewardIssueRecordMapper = rewardIssueRecordMapper;
        this.accountChangeLogMapper = accountChangeLogMapper;
        this.ledgerService = ledgerService;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
        this.riskService = riskService;
    }

    @Override
    public List<PromotionRewardConfigVO> listActiveConfigs(Long activityId) {
        LocalDateTime now = LocalDateTime.now();
        LambdaQueryWrapper<PromotionRewardConfig> w = new LambdaQueryWrapper<PromotionRewardConfig>()
                .eq(PromotionRewardConfig::getStatus, PromotionRewardConfigStatus.ENABLED.getCode())
                .orderByAsc(PromotionRewardConfig::getSortOrder);
        if (activityId != null) {
            w.eq(PromotionRewardConfig::getActivityId, activityId);
        }
        List<PromotionRewardConfig> configs = configMapper.selectList(w);
        return configs.stream()
                .filter(c -> isTierVisible(c, now))
                .map(this::toConfigVO)
                .collect(Collectors.toList());
    }

    @Override
    public List<PromotionRewardConfigVO> listAllConfigs(Long activityId) {
        LambdaQueryWrapper<PromotionRewardConfig> w = new LambdaQueryWrapper<PromotionRewardConfig>()
                .orderByAsc(PromotionRewardConfig::getSortOrder);
        if (activityId != null) {
            w.eq(PromotionRewardConfig::getActivityId, activityId);
        }
        return configMapper.selectList(w).stream().map(this::toConfigVO).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public PromotionRewardConfigVO saveConfig(PromotionRewardConfigSaveDTO dto) {
        validateConfigDto(dto);
        PromotionRewardConfig entity;
        if (dto.getId() != null) {
            entity = requireConfig(dto.getId());
        } else {
            entity = new PromotionRewardConfig();
            entity.setId(snowflakeIdGenerator.nextId());
            entity.setCreateTime(LocalDateTime.now());
        }
        entity.setActivityId(dto.getActivityId() == null ? 0L : dto.getActivityId());
        entity.setLevelName(dto.getLevelName().trim());
        entity.setRequiredReferrals(dto.getRequiredReferrals());
        entity.setRequiredTurnover(dto.getRequiredTurnover());
        entity.setRewardAmount(dto.getRewardAmount());
        entity.setSortOrder(dto.getSortOrder() == null ? 0 : dto.getSortOrder());
        entity.setStatus(StringUtils.hasText(dto.getStatus())
                ? dto.getStatus() : PromotionRewardConfigStatus.ENABLED.getCode());
        entity.setStartTime(parseDateTime(dto.getStartTime()));
        entity.setEndTime(parseDateTime(dto.getEndTime()));
        entity.setRemark(dto.getRemark() == null ? "" : dto.getRemark());
        entity.setUpdateTime(LocalDateTime.now());
        if (dto.getId() != null) {
            configMapper.updateById(entity);
        } else {
            configMapper.insert(entity);
        }
        return toConfigVO(entity);
    }

    @Override
    @Transactional
    public void deleteConfig(Long id) {
        requireConfig(id);
        Long bound = recordMapper.selectCount(new LambdaQueryWrapper<PromotionRewardRecord>()
                .eq(PromotionRewardRecord::getConfigId, id));
        if (bound != null && bound > 0) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "该档位已有领取记录，不可删除，请改为停用");
        }
        configMapper.deleteById(id);
    }

    @Override
    public List<PromotionRewardProgressVO> listUserProgress(Long userId) {
        List<PromotionRewardActivity> activities = listVisibleActivities();
        List<PromotionRewardProgressVO> result = new ArrayList<>();
        for (PromotionRewardActivity activity : activities) {
            result.add(buildProgress(userId, activity));
        }
        return result;
    }

    @Override
    public PromotionRewardProgressVO getUserProgress(Long userId, Long activityId) {
        if (activityId == null) {
            List<PromotionRewardProgressVO> all = listUserProgress(userId);
            return all.isEmpty() ? buildProgress(userId, null) : all.get(0);
        }
        PromotionRewardActivity activity = activityMapper.selectById(activityId);
        return buildProgress(userId, activity);
    }

    @Override
    public List<PromotionRewardRecordVO> listUserClaimedRecords(Long userId, Long activityId) {
        LambdaQueryWrapper<PromotionRewardRecord> w = new LambdaQueryWrapper<PromotionRewardRecord>()
                .eq(PromotionRewardRecord::getUserId, userId)
                .orderByDesc(PromotionRewardRecord::getApplyTime);
        if (activityId != null) {
            w.eq(PromotionRewardRecord::getActivityId, activityId);
        }
        Map<Long, String> activityNames = loadActivityNameMap();
        return recordMapper.selectList(w).stream()
                .map(r -> toRecordVO(r, activityNames.get(r.getActivityId())))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void claimReward(Long userId, PromotionRewardClaimDTO dto) {
        if (dto == null || dto.getConfigId() == null) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "请选择领取档位");
        }
        PromotionRewardConfig config = requireConfig(dto.getConfigId());
        Long activityId = dto.getActivityId() != null ? dto.getActivityId() : config.getActivityId();
        PromotionRewardActivity activity = activityId == null || activityId == 0L
                ? null : activityMapper.selectById(activityId);

        if (!PromotionRewardConfigStatus.ENABLED.getCode().equals(config.getStatus())) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "该档位已停用");
        }
        if (!isTierActive(config, activity)) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "该档位不在活动时间内");
        }

        riskService.checkBeforeClaim(userId, activityId);

        Long exists = recordMapper.selectCount(new LambdaQueryWrapper<PromotionRewardRecord>()
                .eq(PromotionRewardRecord::getUserId, userId)
                .eq(PromotionRewardRecord::getConfigId, config.getId()));
        if (exists != null && exists > 0) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "该档位奖励已申请，不可重复领取");
        }

        List<User> directMembers = listDirectMembers(userId);
        MemberStats stats = computeMemberStats(directMembers, config, activity);
        if (stats.qualifiedCount < config.getRequiredReferrals()) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "未满足档位达标条件");
        }

        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(ResultCodeEnum.USER_NOT_FOUND);
        }

        PromotionRewardRecord record = new PromotionRewardRecord();
        record.setId(snowflakeIdGenerator.nextId());
        record.setUserId(userId);
        record.setUsername(user.getUsername());
        record.setConfigId(config.getId());
        record.setActivityId(activityId == null ? 0L : activityId);
        record.setLevelName(config.getLevelName());
        record.setQualifiedCount(stats.qualifiedCount);
        record.setTotalTurnover(stats.totalTurnover);
        record.setRewardAmount(config.getRewardAmount());
        record.setStatus(PromotionRewardRecordStatus.PENDING_REVIEW.getCode());
        record.setApplyTime(LocalDateTime.now());
        record.setCreateTime(LocalDateTime.now());
        record.setUpdateTime(LocalDateTime.now());
        recordMapper.insert(record);
    }

    @Override
    public PageResult<PromotionRewardRecordVO> listRecords(PromotionRewardRecordQueryDTO query) {
        Page<PromotionRewardRecord> page = recordMapper.selectPage(
                new Page<>(query.resolvePage(), query.resolveSize()), buildRecordWrapper(query));
        Map<Long, String> activityNames = loadActivityNameMap();
        List<PromotionRewardRecordVO> records = page.getRecords().stream()
                .map(r -> toRecordVO(r, activityNames.get(r.getActivityId())))
                .collect(Collectors.toList());
        return PageResult.of(page.getTotal(), records);
    }

    @Override
    @Transactional
    public void approveRecord(Long id, Long operatorId, String operatorName) {
        PromotionRewardRecord record = requireRecord(id);
        if (!PromotionRewardRecordStatus.PENDING_REVIEW.getCode().equals(record.getStatus())) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "仅审核中记录可通过");
        }
        record.setStatus(PromotionRewardRecordStatus.APPROVED.getCode());
        record.setAuditorId(operatorId);
        record.setAuditorName(operatorName == null ? "" : operatorName);
        record.setReviewTime(LocalDateTime.now());
        record.setUpdateTime(LocalDateTime.now());
        recordMapper.updateById(record);

        PromotionRewardActivity activity = record.getActivityId() == null || record.getActivityId() == 0L
                ? null : activityMapper.selectById(record.getActivityId());
        if (activity != null && activity.getAutoIssueEnabled() != null && activity.getAutoIssueEnabled() == 1) {
            issueSingleRecord(record, operatorId, operatorName == null ? "system-auto" : operatorName);
        }
    }

    @Override
    @Transactional
    public void rejectRecord(Long id, Long operatorId, String operatorName, String remark) {
        PromotionRewardRecord record = requireRecord(id);
        if (!PromotionRewardRecordStatus.PENDING_REVIEW.getCode().equals(record.getStatus())) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "仅审核中记录可驳回");
        }
        record.setStatus(PromotionRewardRecordStatus.REJECTED.getCode());
        record.setAuditorId(operatorId);
        record.setAuditorName(operatorName == null ? "" : operatorName);
        record.setReviewTime(LocalDateTime.now());
        record.setRemark(remark == null ? "" : remark);
        record.setUpdateTime(LocalDateTime.now());
        recordMapper.updateById(record);
    }

    @Override
    @Transactional
    public int batchIssueRecords(List<Long> ids, Long operatorId, String operatorName) {
        if (ids == null || ids.isEmpty()) {
            return 0;
        }
        int issued = 0;
        for (Long id : ids) {
            PromotionRewardRecord record = recordMapper.selectById(id);
            if (record == null || !PromotionRewardRecordStatus.APPROVED.getCode().equals(record.getStatus())) {
                continue;
            }
            if (issueSingleRecord(record, operatorId, operatorName)) {
                issued++;
            }
        }
        return issued;
    }

    @Override
    @Transactional
    public int autoIssueApprovedRecords() {
        List<PromotionRewardRecord> records = recordMapper.selectList(new LambdaQueryWrapper<PromotionRewardRecord>()
                .eq(PromotionRewardRecord::getStatus, PromotionRewardRecordStatus.APPROVED.getCode()));
        int issued = 0;
        for (PromotionRewardRecord record : records) {
            PromotionRewardActivity activity = record.getActivityId() == null || record.getActivityId() == 0L
                    ? null : activityMapper.selectById(record.getActivityId());
            if (activity == null || activity.getAutoIssueEnabled() == null || activity.getAutoIssueEnabled() != 1) {
                continue;
            }
            if (issueSingleRecord(record, 0L, "system-scheduler")) {
                issued++;
            }
        }
        return issued;
    }

    private boolean issueSingleRecord(PromotionRewardRecord record, Long operatorId, String operatorName) {
        if (!PromotionRewardRecordStatus.APPROVED.getCode().equals(record.getStatus())) {
            return false;
        }
        String issueNo = "PRI" + snowflakeIdGenerator.nextId();
        LedgerCommand command = new LedgerCommand();
        command.setUserId(record.getUserId());
        command.setAccountType(AccountType.FIAT);
        command.setCurrency("CNY");
        command.setBizType(LedgerBizType.ACTIVITY_REWARD);
        command.setBizOrderNo(issueNo);
        command.setAmount(record.getRewardAmount());
        command.setRemark("推荐鼓励金 " + record.getLevelName());
        command.setOperatorId(operatorId);
        ledgerService.recharge(command);

        RewardIssueRecord issue = new RewardIssueRecord();
        issue.setId(snowflakeIdGenerator.nextId());
        issue.setIssueNo(issueNo);
        issue.setUserId(record.getUserId());
        issue.setUsername(record.getUsername());
        issue.setRewardType(RewardIssueType.PROMOTION_REWARD.getCode());
        issue.setRewardAmount(record.getRewardAmount());
        issue.setStatus("ISSUED");
        issue.setIssuerId(operatorId);
        issue.setIssuerName(operatorName == null ? "" : operatorName);
        issue.setRelatedOrderNo(String.valueOf(record.getId()));
        issue.setRemark("推荐鼓励金 " + record.getLevelName());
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
        change.setRemark("推荐鼓励金发放 " + record.getLevelName());
        change.setCreatedAt(LocalDateTime.now());
        accountChangeLogMapper.insert(change);

        record.setStatus(PromotionRewardRecordStatus.ISSUED.getCode());
        record.setIssueTime(LocalDateTime.now());
        record.setUpdateTime(LocalDateTime.now());
        recordMapper.updateById(record);
        return true;
    }

    private PromotionRewardProgressVO buildProgress(Long userId, PromotionRewardActivity activity) {
        Long activityId = activity == null ? null : activity.getId();
        List<PromotionRewardConfig> configs = configMapper.selectList(new LambdaQueryWrapper<PromotionRewardConfig>()
                .eq(activityId != null, PromotionRewardConfig::getActivityId, activityId)
                .eq(PromotionRewardConfig::getStatus, PromotionRewardConfigStatus.ENABLED.getCode())
                .orderByAsc(PromotionRewardConfig::getSortOrder));

        List<User> directMembers = listDirectMembers(userId);
        Map<Long, PromotionRewardRecord> recordMap = loadRecordMap(userId, activityId);

        int directCount = directMembers.size();
        List<PromotionRewardTierVO> tiers = new ArrayList<>();
        String highestCompleted = null;
        String nextLevelName = null;
        Integer referralsGap = null;
        Integer qualifiedForNext = null;
        BigDecimal estimatedReward = BigDecimal.ZERO;

        for (PromotionRewardConfig config : configs) {
            MemberStats stats = computeMemberStats(directMembers, config, activity);
            PromotionRewardRecord record = recordMap.get(config.getId());
            boolean achievementCompleted = stats.qualifiedCount >= config.getRequiredReferrals();
            PromotionRewardDisplayStatus displayStatus = resolveDisplayStatus(config, activity, achievementCompleted, record);
            boolean canClaim = displayStatus == PromotionRewardDisplayStatus.CLAIMABLE;

            if (achievementCompleted) {
                highestCompleted = config.getLevelName();
            }
            if (canClaim) {
                estimatedReward = estimatedReward.add(config.getRewardAmount());
            }
            if (nextLevelName == null && !achievementCompleted && isTierActive(config, activity)) {
                nextLevelName = config.getLevelName();
                referralsGap = Math.max(0, config.getRequiredReferrals() - stats.qualifiedCount);
                qualifiedForNext = stats.qualifiedCount;
            }

            tiers.add(PromotionRewardTierVO.builder()
                    .configId(config.getId())
                    .levelName(config.getLevelName())
                    .requiredReferrals(config.getRequiredReferrals())
                    .requiredTurnover(config.getRequiredTurnover())
                    .rewardAmount(config.getRewardAmount())
                    .sortOrder(config.getSortOrder())
                    .achievementCompleted(achievementCompleted)
                    .achievementLabel(achievementCompleted ? "已完成" : "未完成")
                    .displayStatus(displayStatus.getCode())
                    .displayStatusLabel(displayStatus.getLabel())
                    .recordId(record == null ? null : record.getId())
                    .canClaim(canClaim)
                    .build());
        }

        int qualifiedCount = qualifiedForNext != null ? qualifiedForNext : countMaxQualified(directMembers, configs, activity);
        Long countdown = null;
        if (activity != null && activity.getEndTime() != null) {
            countdown = Math.max(0, Duration.between(LocalDateTime.now(), activity.getEndTime()).getSeconds());
        }

        List<PromotionRewardRecordVO> claimedRecords = listUserClaimedRecords(userId, activityId);

        return PromotionRewardProgressVO.builder()
                .activityId(activityId)
                .activityName(activity == null ? "推荐奖励" : activity.getActivityName())
                .countdownSeconds(countdown)
                .directMemberCount(directCount)
                .qualifiedCount(qualifiedCount)
                .highestCompletedLevelName(highestCompleted)
                .nextLevelName(nextLevelName)
                .referralsGap(referralsGap)
                .estimatedRewardAmount(estimatedReward)
                .tiers(tiers)
                .claimedRecords(claimedRecords)
                .build();
    }

    private List<PromotionRewardActivity> listVisibleActivities() {
        LocalDateTime now = LocalDateTime.now();
        return activityMapper.selectList(new LambdaQueryWrapper<PromotionRewardActivity>()
                .eq(PromotionRewardActivity::getStatus, PromotionRewardActivityStatus.ENABLED.getCode())
                .le(PromotionRewardActivity::getStartTime, now)
                .ge(PromotionRewardActivity::getEndTime, now)
                .orderByAsc(PromotionRewardActivity::getSortOrder));
    }

    private PromotionRewardDisplayStatus resolveDisplayStatus(PromotionRewardConfig config,
                                                              PromotionRewardActivity activity,
                                                              boolean achievementCompleted,
                                                              PromotionRewardRecord record) {
        if (record != null) {
            if (PromotionRewardRecordStatus.ISSUED.getCode().equals(record.getStatus())) {
                return PromotionRewardDisplayStatus.ISSUED;
            }
            if (PromotionRewardRecordStatus.PENDING_REVIEW.getCode().equals(record.getStatus())
                    || PromotionRewardRecordStatus.APPROVED.getCode().equals(record.getStatus())) {
                return PromotionRewardDisplayStatus.PENDING_REVIEW;
            }
            if (PromotionRewardRecordStatus.REJECTED.getCode().equals(record.getStatus())) {
                return PromotionRewardDisplayStatus.REJECTED;
            }
            if (PromotionRewardRecordStatus.EXPIRED.getCode().equals(record.getStatus())) {
                return PromotionRewardDisplayStatus.EXPIRED;
            }
        }
        if (!isTierActive(config, activity)) {
            LocalDateTime end = resolveEndTime(config, activity);
            if (end != null && LocalDateTime.now().isAfter(end)) {
                return PromotionRewardDisplayStatus.EXPIRED;
            }
            return PromotionRewardDisplayStatus.NOT_QUALIFIED;
        }
        if (!achievementCompleted) {
            return PromotionRewardDisplayStatus.NOT_QUALIFIED;
        }
        return PromotionRewardDisplayStatus.CLAIMABLE;
    }

    private boolean isTierActive(PromotionRewardConfig config, PromotionRewardActivity activity) {
        if (!PromotionRewardConfigStatus.ENABLED.getCode().equals(config.getStatus())) {
            return false;
        }
        if (activity != null) {
            if (!PromotionRewardActivityStatus.ENABLED.getCode().equals(activity.getStatus())) {
                return false;
            }
            LocalDateTime now = LocalDateTime.now();
            return !now.isBefore(activity.getStartTime()) && !now.isAfter(activity.getEndTime());
        }
        return isConfigTimeActive(config);
    }

    private boolean isTierVisible(PromotionRewardConfig config, LocalDateTime now) {
        if (config.getActivityId() != null && config.getActivityId() > 0) {
            PromotionRewardActivity activity = activityMapper.selectById(config.getActivityId());
            return activity != null
                    && PromotionRewardActivityStatus.ENABLED.getCode().equals(activity.getStatus())
                    && !now.isBefore(activity.getStartTime())
                    && !now.isAfter(activity.getEndTime());
        }
        return isConfigTimeActive(config);
    }

    private boolean isConfigTimeActive(PromotionRewardConfig config) {
        LocalDateTime now = LocalDateTime.now();
        if (config.getStartTime() != null && now.isBefore(config.getStartTime())) {
            return false;
        }
        if (config.getEndTime() != null && now.isAfter(config.getEndTime())) {
            return false;
        }
        return true;
    }

    private LocalDateTime resolveStartTime(PromotionRewardConfig config, PromotionRewardActivity activity) {
        if (activity != null) {
            return activity.getStartTime();
        }
        return config.getStartTime();
    }

    private LocalDateTime resolveEndTime(PromotionRewardConfig config, PromotionRewardActivity activity) {
        if (activity != null) {
            return activity.getEndTime();
        }
        return config.getEndTime();
    }

    private MemberStats computeMemberStats(List<User> directMembers, PromotionRewardConfig config,
                                           PromotionRewardActivity activity) {
        LocalDateTime start = resolveStartTime(config, activity);
        LocalDateTime end = resolveEndTime(config, activity);
        int qualified = 0;
        BigDecimal total = BigDecimal.ZERO;
        for (User member : directMembers) {
            BigDecimal turnover = sumValidBet(member.getId(), start, end);
            total = total.add(turnover);
            if (turnover.compareTo(config.getRequiredTurnover()) >= 0) {
                qualified++;
            }
        }
        return new MemberStats(qualified, total);
    }

    private int countMaxQualified(List<User> directMembers, List<PromotionRewardConfig> configs,
                                  PromotionRewardActivity activity) {
        int max = 0;
        for (PromotionRewardConfig config : configs) {
            MemberStats stats = computeMemberStats(directMembers, config, activity);
            max = Math.max(max, stats.qualifiedCount);
        }
        return max;
    }

    private BigDecimal sumValidBet(Long userId, LocalDateTime start, LocalDateTime end) {
        LambdaQueryWrapper<ThirdGameBetOrder> w = new LambdaQueryWrapper<ThirdGameBetOrder>()
                .eq(ThirdGameBetOrder::getUserId, userId)
                .eq(ThirdGameBetOrder::getOrderStatus, "SETTLED");
        if (start != null) {
            w.ge(ThirdGameBetOrder::getBetTime, start);
        }
        if (end != null) {
            w.le(ThirdGameBetOrder::getBetTime, end);
        }
        List<ThirdGameBetOrder> orders = thirdGameBetOrderMapper.selectList(w);
        BigDecimal sum = BigDecimal.ZERO;
        for (ThirdGameBetOrder order : orders) {
            if (order.getValidBetAmount() != null) {
                sum = sum.add(order.getValidBetAmount());
            }
        }
        return sum;
    }

    private List<User> listDirectMembers(Long userId) {
        return userMapper.selectList(new LambdaQueryWrapper<User>().eq(User::getInviterId, userId));
    }

    private Map<Long, PromotionRewardRecord> loadRecordMap(Long userId, Long activityId) {
        LambdaQueryWrapper<PromotionRewardRecord> w = new LambdaQueryWrapper<PromotionRewardRecord>()
                .eq(PromotionRewardRecord::getUserId, userId);
        if (activityId != null) {
            w.eq(PromotionRewardRecord::getActivityId, activityId);
        }
        List<PromotionRewardRecord> records = recordMapper.selectList(w);
        Map<Long, PromotionRewardRecord> map = new HashMap<>();
        for (PromotionRewardRecord record : records) {
            map.put(record.getConfigId(), record);
        }
        return map;
    }

    private Map<Long, String> loadActivityNameMap() {
        return activityMapper.selectList(null).stream()
                .collect(Collectors.toMap(PromotionRewardActivity::getId, PromotionRewardActivity::getActivityName));
    }

    private PromotionRewardConfig requireConfig(Long id) {
        PromotionRewardConfig config = configMapper.selectById(id);
        if (config == null) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "档位配置不存在");
        }
        return config;
    }

    private PromotionRewardRecord requireRecord(Long id) {
        PromotionRewardRecord record = recordMapper.selectById(id);
        if (record == null) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "领取记录不存在");
        }
        return record;
    }

    private void validateConfigDto(PromotionRewardConfigSaveDTO dto) {
        if (dto == null || !StringUtils.hasText(dto.getLevelName())) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "档位名称不能为空");
        }
        if (dto.getRequiredReferrals() == null || dto.getRequiredReferrals() <= 0) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "推荐人数要求必须大于0");
        }
        if (dto.getRequiredTurnover() == null || dto.getRequiredTurnover().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "单人流水要求必须大于0");
        }
        if (dto.getRewardAmount() == null || dto.getRewardAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "奖励金额必须大于0");
        }
    }

    private LocalDateTime parseDateTime(String text) {
        if (!StringUtils.hasText(text)) {
            return null;
        }
        return LocalDateTime.parse(text, DT_FMT);
    }

    private LambdaQueryWrapper<PromotionRewardRecord> buildRecordWrapper(PromotionRewardRecordQueryDTO query) {
        LambdaQueryWrapper<PromotionRewardRecord> w = new LambdaQueryWrapper<>();
        if (query.getUserId() != null) {
            w.eq(PromotionRewardRecord::getUserId, query.getUserId());
        }
        if (StringUtils.hasText(query.getUsername())) {
            w.like(PromotionRewardRecord::getUsername, query.getUsername());
        }
        if (query.getActivityId() != null) {
            w.eq(PromotionRewardRecord::getActivityId, query.getActivityId());
        }
        if (query.getConfigId() != null) {
            w.eq(PromotionRewardRecord::getConfigId, query.getConfigId());
        }
        if (StringUtils.hasText(query.getLevelName())) {
            w.like(PromotionRewardRecord::getLevelName, query.getLevelName());
        }
        if (StringUtils.hasText(query.getStatus())) {
            w.eq(PromotionRewardRecord::getStatus, query.getStatus());
        }
        if (StringUtils.hasText(query.getStartTime())) {
            w.ge(PromotionRewardRecord::getApplyTime, query.getStartTime());
        }
        if (StringUtils.hasText(query.getEndTime())) {
            w.le(PromotionRewardRecord::getApplyTime, query.getEndTime());
        }
        w.orderByDesc(PromotionRewardRecord::getApplyTime);
        return w;
    }

    private PromotionRewardConfigVO toConfigVO(PromotionRewardConfig e) {
        return PromotionRewardConfigVO.builder()
                .id(e.getId())
                .activityId(e.getActivityId())
                .levelName(e.getLevelName())
                .requiredReferrals(e.getRequiredReferrals())
                .requiredTurnover(e.getRequiredTurnover())
                .rewardAmount(e.getRewardAmount())
                .sortOrder(e.getSortOrder())
                .status(e.getStatus())
                .statusLabel(PromotionRewardConfigStatus.labelOf(e.getStatus()))
                .startTime(e.getStartTime())
                .endTime(e.getEndTime())
                .remark(e.getRemark())
                .createTime(e.getCreateTime())
                .updateTime(e.getUpdateTime())
                .build();
    }

    private PromotionRewardRecordVO toRecordVO(PromotionRewardRecord e, String activityName) {
        return PromotionRewardRecordVO.builder()
                .id(e.getId())
                .username(e.getUsername())
                .userId(e.getUserId())
                .activityId(e.getActivityId())
                .activityName(activityName)
                .configId(e.getConfigId())
                .levelName(e.getLevelName())
                .qualifiedCount(e.getQualifiedCount())
                .totalTurnover(e.getTotalTurnover())
                .rewardAmount(e.getRewardAmount())
                .status(e.getStatus())
                .statusLabel(PromotionRewardRecordStatus.labelOf(e.getStatus()))
                .applyTime(e.getApplyTime())
                .reviewTime(e.getReviewTime())
                .issueTime(e.getIssueTime())
                .auditorName(e.getAuditorName())
                .remark(e.getRemark())
                .build();
    }

    private static class MemberStats {
        private final int qualifiedCount;
        private final BigDecimal totalTurnover;

        private MemberStats(int qualifiedCount, BigDecimal totalTurnover) {
            this.qualifiedCount = qualifiedCount;
            this.totalTurnover = totalTurnover;
        }
    }
}
