package com.sportbet.activity.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sportbet.activity.domain.dto.ClaimRewardDTO;
import com.sportbet.activity.domain.dto.RewardQueryDTO;
import com.sportbet.activity.domain.dto.SignupDTO;
import com.sportbet.activity.domain.dto.TurnoverQueryDTO;
import com.sportbet.activity.domain.entity.ActivityConfig;
import com.sportbet.activity.domain.entity.ActivityRecord;
import com.sportbet.activity.domain.entity.CheckInRecord;
import com.sportbet.activity.domain.entity.RewardRecord;
import com.sportbet.activity.domain.entity.TurnoverStatistics;
import com.sportbet.activity.domain.enums.ActivityRecordStatus;
import com.sportbet.activity.domain.enums.ActivityStatus;
import com.sportbet.activity.domain.enums.ActivityType;
import com.sportbet.activity.domain.enums.RewardStatus;
import com.sportbet.activity.domain.enums.TurnoverSource;
import com.sportbet.activity.domain.model.ActivityRules;
import com.sportbet.activity.domain.vo.ActivityVO;
import com.sportbet.activity.domain.vo.CheckInHistoryVO;
import com.sportbet.activity.domain.vo.CheckInVO;
import com.sportbet.activity.domain.vo.RewardVO;
import com.sportbet.activity.domain.vo.SignupVO;
import com.sportbet.activity.domain.vo.TurnoverVO;
import com.sportbet.activity.domain.vo.WithdrawCheckVO;
import com.sportbet.activity.mapper.ActivityConfigMapper;
import com.sportbet.activity.mapper.ActivityRechargeMapper;
import com.sportbet.activity.mapper.ActivityRecordMapper;
import com.sportbet.activity.mapper.CheckInRecordMapper;
import com.sportbet.activity.mapper.RewardRecordMapper;
import com.sportbet.activity.mapper.TurnoverStatisticsMapper;
import com.sportbet.activity.mq.ActivityMqProducer;
import com.sportbet.activity.properties.ActivityProperties;
import com.sportbet.activity.service.ActivityIdempotentService;
import com.sportbet.activity.service.ActivityService;
import com.sportbet.activity.util.ActivityRulesParser;
import com.sportbet.activity.util.CheckInRewardCalculator;
import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import com.sportbet.common.result.PageResult;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.wallet.domain.dto.LedgerCommand;
import com.sportbet.wallet.domain.enums.AccountType;
import com.sportbet.wallet.domain.enums.LedgerBizType;
import com.sportbet.wallet.domain.vo.LedgerResult;
import com.sportbet.wallet.service.LedgerService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
public class ActivityServiceImpl implements ActivityService {

    private static final String TURNOVER_CACHE_PREFIX = "activity:turnover:cache:";

    private final ActivityConfigMapper activityConfigMapper;
    private final ActivityRecordMapper activityRecordMapper;
    private final RewardRecordMapper rewardRecordMapper;
    private final CheckInRecordMapper checkInRecordMapper;
    private final TurnoverStatisticsMapper turnoverStatisticsMapper;
    private final ActivityRechargeMapper activityRechargeMapper;
    private final LedgerService ledgerService;
    private final ActivityIdempotentService idempotentService;
    private final ActivityMqProducer activityMqProducer;
    private final ActivityProperties activityProperties;
    private final ActivityRulesParser activityRulesParser;
    private final SnowflakeIdGenerator snowflakeIdGenerator;
    private final StringRedisTemplate stringRedisTemplate;

    public ActivityServiceImpl(ActivityConfigMapper activityConfigMapper,
                               ActivityRecordMapper activityRecordMapper,
                               RewardRecordMapper rewardRecordMapper,
                               CheckInRecordMapper checkInRecordMapper,
                               TurnoverStatisticsMapper turnoverStatisticsMapper,
                               ActivityRechargeMapper activityRechargeMapper,
                               LedgerService ledgerService,
                               ActivityIdempotentService idempotentService,
                               ActivityMqProducer activityMqProducer,
                               ActivityProperties activityProperties,
                               ActivityRulesParser activityRulesParser,
                               SnowflakeIdGenerator snowflakeIdGenerator,
                               StringRedisTemplate stringRedisTemplate) {
        this.activityConfigMapper = activityConfigMapper;
        this.activityRecordMapper = activityRecordMapper;
        this.rewardRecordMapper = rewardRecordMapper;
        this.checkInRecordMapper = checkInRecordMapper;
        this.turnoverStatisticsMapper = turnoverStatisticsMapper;
        this.activityRechargeMapper = activityRechargeMapper;
        this.ledgerService = ledgerService;
        this.idempotentService = idempotentService;
        this.activityMqProducer = activityMqProducer;
        this.activityProperties = activityProperties;
        this.activityRulesParser = activityRulesParser;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
        this.stringRedisTemplate = stringRedisTemplate;
    }

    @Override
    public List<ActivityVO> listActivities(Long userId) {
        List<ActivityConfig> activities = activityConfigMapper.selectActiveActivities();
        return activities.stream().map(config -> {
            ActivityRecord record = activityRecordMapper.selectByActivityAndUser(config.getId(), userId);
            ActivityType type = ActivityType.fromCode(config.getActivityType());
            return ActivityVO.builder()
                    .activityId(config.getId())
                    .activityCode(config.getActivityCode())
                    .activityName(config.getActivityName())
                    .activityType(config.getActivityType())
                    .activityTypeDesc(type.getDesc())
                    .description(config.getDescription())
                    .startTime(config.getStartTime())
                    .endTime(config.getEndTime())
                    .status(config.getStatus())
                    .statusDesc(ActivityStatus.fromCode(config.getStatus()).getDesc())
                    .joined(record != null)
                    .currentProgress(record != null ? record.getCurrentAmount() : BigDecimal.ZERO)
                    .targetProgress(record != null ? record.getTargetAmount() : null)
                    .recordStatus(record != null ? record.getStatus() : null)
                    .build();
        }).collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SignupVO signup(Long userId, SignupDTO request) {
        ActivityConfig config = requireActivity(request.getActivityCode());
        validateActivityOpen(config);
        if (activityRecordMapper.selectByActivityAndUser(config.getId(), userId) != null) {
            throw new BizException(ResultCodeEnum.DUPLICATE_OPERATION, "重复报名");
        }
        ActivityRecord record = new ActivityRecord();
        record.setRecordNo("AR" + snowflakeIdGenerator.nextId());
        record.setActivityId(config.getId());
        record.setUserId(userId);
        record.setCurrentAmount(BigDecimal.ZERO);
        record.setRewardAmount(BigDecimal.ZERO);
        record.setStatus(ActivityRecordStatus.IN_PROGRESS.getCode());
        record.setCreatedAt(LocalDateTime.now());
        try {
            activityRecordMapper.insert(record);
        } catch (DuplicateKeyException ex) {
            throw new BizException(ResultCodeEnum.DUPLICATE_OPERATION, "重复报名");
        }
        activityMqProducer.publishSignup(userId, config.getId(), config.getActivityCode());
        return SignupVO.builder()
                .activityCode(config.getActivityCode())
                .recordNo(record.getRecordNo())
                .message("报名成功")
                .build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CheckInVO checkIn(Long userId) {
        ActivityConfig config = requireActivityByType(ActivityType.DAILY_CHECKIN);
        validateActivityOpen(config);
        LocalDate today = LocalDate.now();
        if (checkInRecordMapper.selectByUserAndDate(userId, today) != null) {
            throw new BizException(ResultCodeEnum.DUPLICATE_OPERATION, "重复签到");
        }
        ActivityRules rules = activityRulesParser.parse(config.getRulesJson(), ActivityType.DAILY_CHECKIN);
        CheckInRecord latest = checkInRecordMapper.selectLatestByUser(userId);
        int streakDay = 1;
        if (latest != null && latest.getCheckInDate().equals(today.minusDays(1))) {
            streakDay = latest.getStreakDay() + 1;
        }
        BigDecimal rewardAmount = CheckInRewardCalculator.resolveReward(rules.getRewards(), streakDay);
        if (rewardAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "签到奖励未配置");
        }
        RewardRecord rewardRecord = createRewardRecord(userId, config, null, ActivityType.DAILY_CHECKIN.getCode(),
                rewardAmount, rules.getTurnoverMultiple(), today, "CHECKIN", today.toString());
        CheckInRecord checkInRecord = new CheckInRecord();
        checkInRecord.setUserId(userId);
        checkInRecord.setCheckInDate(today);
        checkInRecord.setStreakDay(streakDay);
        checkInRecord.setRewardAmount(rewardAmount);
        checkInRecord.setRewardRecordId(rewardRecord.getId());
        checkInRecord.setCreatedAt(LocalDateTime.now());
        checkInRecordMapper.insert(checkInRecord);
        publishRewardIfNeeded(rewardRecord);
        return CheckInVO.builder()
                .streakDay(streakDay)
                .rewardAmount(rewardAmount)
                .rewardNo(rewardRecord.getRewardNo())
                .message("签到成功")
                .build();
    }

    @Override
    public List<CheckInHistoryVO> checkInHistory(Long userId) {
        return checkInRecordMapper.selectRecentByUser(userId, 30).stream()
                .map(record -> CheckInHistoryVO.builder()
                        .checkInDate(record.getCheckInDate())
                        .streakDay(record.getStreakDay())
                        .rewardAmount(record.getRewardAmount())
                        .build())
                .collect(Collectors.toList());
    }

    @Override
    public TurnoverVO getTurnover(Long userId, TurnoverQueryDTO query) {
        LocalDate today = LocalDate.now();
        String cacheKey = TURNOVER_CACHE_PREFIX + userId + ":" + today;
        Long activityId = null;
        if (query != null && StringUtils.hasText(query.getActivityCode())) {
            ActivityConfig config = activityConfigMapper.selectByCode(query.getActivityCode());
            if (config != null) {
                activityId = config.getId();
            }
        }
        BigDecimal todayTurnover = turnoverStatisticsMapper.sumDailyByUser(userId, today);
        BigDecimal totalTurnover = turnoverStatisticsMapper.sumTotalByUser(userId);
        BigDecimal activityTurnover = activityId == null ? BigDecimal.ZERO
                : turnoverStatisticsMapper.sumActivityTurnover(userId, activityId, today.minusDays(30));
        List<TurnoverStatistics> stats = turnoverStatisticsMapper.selectByUserAndDate(userId, today);
        if (query != null && StringUtils.hasText(query.getSourceType())) {
            stats = stats.stream()
                    .filter(item -> query.getSourceType().equalsIgnoreCase(item.getSourceType()))
                    .collect(Collectors.toList());
        }
        List<TurnoverVO.TurnoverItemVO> items = stats.stream().map(stat -> {
            TurnoverSource source = TurnoverSource.fromCode(stat.getSourceType());
            return TurnoverVO.TurnoverItemVO.builder()
                    .sourceType(stat.getSourceType())
                    .sourceDesc(source.getDesc())
                    .dailyAmount(stat.getDailyAmount())
                    .totalAmount(stat.getTotalAmount())
                    .build();
        }).collect(Collectors.toList());
        stringRedisTemplate.opsForValue().set(cacheKey, todayTurnover.toPlainString(),
                activityProperties.getTurnoverCacheTtlMinutes(), TimeUnit.MINUTES);
        return TurnoverVO.builder()
                .statDate(today)
                .todayTurnover(todayTurnover)
                .totalTurnover(totalTurnover)
                .activityTurnover(activityTurnover)
                .items(items)
                .build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RewardVO claimReward(Long userId, ClaimRewardDTO request) {
        ActivityConfig config = requireActivity(request.getActivityCode());
        validateActivityOpen(config);
        ActivityType type = ActivityType.fromCode(config.getActivityType());
        if (type != ActivityType.DEPOSIT_CASHBACK) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "该活动不支持手动领奖");
        }
        LocalDate today = LocalDate.now();
        if (rewardRecordMapper.selectByUserActivityAndDate(userId, config.getId(), today) != null) {
            throw new BizException(ResultCodeEnum.DUPLICATE_OPERATION, "重复领奖");
        }
        ActivityRecord record = activityRecordMapper.selectByActivityAndUserForUpdate(config.getId(), userId);
        if (record == null) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "请先报名活动");
        }
        ActivityRules rules = activityRulesParser.parse(config.getRulesJson(), ActivityType.DEPOSIT_CASHBACK);
        BigDecimal dailyDeposit = record.getCurrentAmount();
        ActivityRules.DepositCashbackTier tier = resolveCashbackTier(rules.getCashbackTiers(), dailyDeposit);
        if (tier == null) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "充值不足");
        }
        BigDecimal rewardAmount = dailyDeposit.multiply(tier.getRate()).setScale(4, RoundingMode.HALF_UP);
        if (rewardAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "返利金额为0");
        }
        RewardRecord rewardRecord = createRewardRecord(userId, config, record.getId(),
                ActivityType.DEPOSIT_CASHBACK.getCode(), rewardAmount, rules.getTurnoverMultiple(),
                today, "CASHBACK", today.toString());
        record.setRewardAmount(rewardAmount);
        record.setStatus(ActivityRecordStatus.REWARDED.getCode());
        record.setRewardedAt(LocalDateTime.now());
        activityRecordMapper.updateById(record);
        publishRewardIfNeeded(rewardRecord);
        return toRewardVO(rewardRecord, config);
    }

    @Override
    public PageResult<RewardVO> rewardHistory(Long userId, RewardQueryDTO query) {
        LambdaQueryWrapper<RewardRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(RewardRecord::getUserId, userId);
        if (query != null && StringUtils.hasText(query.getActivityCode())) {
            ActivityConfig config = activityConfigMapper.selectByCode(query.getActivityCode());
            if (config != null) {
                wrapper.eq(RewardRecord::getActivityId, config.getId());
            }
        }
        wrapper.orderByDesc(RewardRecord::getCreatedAt);
        int pageNum = query == null || query.getPageNum() == null ? 1 : query.getPageNum();
        int pageSize = query == null || query.getPageSize() == null ? 20 : query.getPageSize();
        Page<RewardRecord> page = rewardRecordMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        List<RewardVO> records = page.getRecords().stream().map(reward -> {
            ActivityConfig config = activityConfigMapper.selectById(reward.getActivityId());
            return toRewardVO(reward, config);
        }).collect(Collectors.toList());
        return PageResult.of(page.getTotal(), records);
    }

    @Override
    public WithdrawCheckVO withdrawCheck(Long userId) {
        int rechargeCount = activityRechargeMapper.countSuccessRecharge(userId);
        BigDecimal remainTurnover = rewardRecordMapper.sumRemainTurnover(userId);
        if (remainTurnover == null) {
            remainTurnover = BigDecimal.ZERO;
        }
        BigDecimal lockedBonus = rewardRecordMapper.sumLockedBonus(userId);
        if (lockedBonus == null) {
            lockedBonus = BigDecimal.ZERO;
        }
        List<String> reasons = new ArrayList<>();
        if (rechargeCount <= 0) {
            reasons.add("未完成首充");
        }
        if (remainTurnover.compareTo(BigDecimal.ZERO) > 0) {
            reasons.add("活动流水未达标");
        }
        if (lockedBonus.compareTo(BigDecimal.ZERO) > 0) {
            reasons.add("存在冻结奖金");
        }
        List<ActivityRecord> inProgress = activityRecordMapper.selectList(new LambdaQueryWrapper<ActivityRecord>()
                .eq(ActivityRecord::getUserId, userId)
                .eq(ActivityRecord::getStatus, ActivityRecordStatus.IN_PROGRESS.getCode()));
        if (!inProgress.isEmpty()) {
            reasons.add("存在未完成活动");
        }
        boolean allowWithdraw = reasons.isEmpty();
        return WithdrawCheckVO.builder()
                .allowWithdraw(allowWithdraw)
                .remainTurnover(remainTurnover)
                .lockedBonus(lockedBonus)
                .reason(allowWithdraw ? "允许提款" : String.join("；", reasons))
                .build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void processPaymentSuccess(Long userId, String orderNo, BigDecimal amount) {
        if (idempotentService.isPaymentProcessed(orderNo)) {
            return;
        }
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            idempotentService.markPaymentProcessed(orderNo);
            return;
        }
        handleFirstDeposit(userId, orderNo, amount);
        handleDepositCashback(userId, amount);
        idempotentService.markPaymentProcessed(orderNo);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void processBetTurnover(Long userId, TurnoverSource source, BigDecimal amount, String bizRef) {
        if (!StringUtils.hasText(bizRef) || amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }
        if (idempotentService.isTurnoverProcessed(bizRef)) {
            return;
        }
        LocalDate today = LocalDate.now();
        incrementTurnover(userId, source.getCode(), today, null, amount);
        applyTurnoverToRewards(userId, amount);
        ActivityConfig turnoverActivity = activityConfigMapper.selectActiveActivities().stream()
                .filter(item -> ActivityType.TURNOVER_BONUS.getCode().equals(item.getActivityType()))
                .findFirst().orElse(null);
        if (turnoverActivity != null) {
            ActivityRules rules = activityRulesParser.parse(turnoverActivity.getRulesJson(), ActivityType.TURNOVER_BONUS);
            if (rules.getGameTypes() != null && rules.getGameTypes().contains(source.getCode())) {
                incrementTurnover(userId, source.getCode(), today, turnoverActivity.getId(), amount);
                evaluateTurnoverBonus(userId, turnoverActivity, rules);
            }
        }
        idempotentService.markTurnoverProcessed(bizRef);
        activityMqProducer.publishTurnover(userId, source.getCode(), amount, bizRef);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void settleReward(String rewardNo) {
        if (idempotentService.isRewardProcessed(rewardNo)) {
            return;
        }
        RewardRecord record = rewardRecordMapper.selectByRewardNo(rewardNo);
        if (record == null) {
            return;
        }
        if (record.getStatus() == RewardStatus.SETTLED.getCode()) {
            idempotentService.markRewardProcessed(rewardNo);
            return;
        }
        ActivityConfig config = activityConfigMapper.selectByIdForUpdate(record.getActivityId());
        if (config != null && config.getBudget() != null) {
            BigDecimal used = config.getUsedBudget() == null ? BigDecimal.ZERO : config.getUsedBudget();
            if (used.add(record.getRewardAmount()).compareTo(config.getBudget()) > 0) {
                record.setStatus(RewardStatus.CANCELLED.getCode());
                rewardRecordMapper.updateById(record);
                throw new BizException(ResultCodeEnum.SYSTEM_BUSY, "活动预算不足");
            }
        }
        LedgerCommand command = new LedgerCommand();
        command.setIdempotentKey("ACTIVITY:REWARD:" + rewardNo);
        command.setUserId(record.getUserId());
        command.setAccountType(AccountType.FIAT);
        command.setCurrency("CNY");
        command.setBizType(LedgerBizType.ACTIVITY_REWARD);
        command.setBizOrderNo(rewardNo);
        command.setAmount(record.getRewardAmount());
        command.setRemark("活动奖励入账");
        LedgerResult result = ledgerService.recharge(command);
        record.setStatus(RewardStatus.SETTLED.getCode());
        record.setLedgerId(result.getLedgerId());
        record.setRewardedAt(LocalDateTime.now());
        rewardRecordMapper.updateById(record);
        if (config != null) {
            config.setUsedBudget((config.getUsedBudget() == null ? BigDecimal.ZERO : config.getUsedBudget())
                    .add(record.getRewardAmount()));
            config.setUpdatedAt(LocalDateTime.now());
            activityConfigMapper.updateById(config);
        }
        if (record.getActivityRecordId() != null) {
            ActivityRecord activityRecord = activityRecordMapper.selectById(record.getActivityRecordId());
            if (activityRecord != null && activityRecord.getStatus() != ActivityRecordStatus.REWARDED.getCode()) {
                activityRecord.setStatus(ActivityRecordStatus.REWARDED.getCode());
                activityRecord.setLedgerId(result.getLedgerId());
                activityRecord.setRewardedAt(LocalDateTime.now());
                activityRecordMapper.updateById(activityRecord);
            }
        }
        idempotentService.markRewardProcessed(rewardNo);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void compensateReward(String rewardNo) {
        settleReward(rewardNo);
    }

    private void handleFirstDeposit(Long userId, String orderNo, BigDecimal amount) {
        ActivityConfig config = findActivityByType(ActivityType.FIRST_DEPOSIT);
        if (config == null) {
            return;
        }
        ActivityRecord record = activityRecordMapper.selectByActivityAndUser(config.getId(), userId);
        if (record == null || record.getStatus() == ActivityRecordStatus.REWARDED.getCode()) {
            return;
        }
        if (activityRechargeMapper.countSuccessRecharge(userId) != 1) {
            return;
        }
        ActivityRules rules = activityRulesParser.parse(config.getRulesJson(), ActivityType.FIRST_DEPOSIT);
        if (rules.getMinDeposit() == null || amount.compareTo(rules.getMinDeposit()) < 0) {
            return;
        }
        if (rules.getBonusAmount() == null || rules.getBonusAmount().compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }
        RewardRecord existing = rewardRecordMapper.selectList(new LambdaQueryWrapper<RewardRecord>()
                .eq(RewardRecord::getUserId, userId)
                .eq(RewardRecord::getActivityId, config.getId())).stream().findFirst().orElse(null);
        if (existing != null) {
            return;
        }
        RewardRecord rewardRecord = createRewardRecord(userId, config, record.getId(),
                ActivityType.FIRST_DEPOSIT.getCode(), rules.getBonusAmount(), rules.getTurnoverMultiple(),
                LocalDate.now(), "FIRST_DEPOSIT", orderNo);
        record.setCurrentAmount(amount);
        record.setTargetAmount(rules.getMinDeposit());
        record.setRewardAmount(rules.getBonusAmount());
        record.setStatus(ActivityRecordStatus.REWARDED.getCode());
        record.setRewardedAt(LocalDateTime.now());
        activityRecordMapper.updateById(record);
        publishRewardIfNeeded(rewardRecord);
    }

    private void handleDepositCashback(Long userId, BigDecimal amount) {
        ActivityConfig config = findActivityByType(ActivityType.DEPOSIT_CASHBACK);
        if (config == null) {
            return;
        }
        ActivityRecord record = activityRecordMapper.selectByActivityAndUserForUpdate(config.getId(), userId);
        if (record == null) {
            return;
        }
        LocalDateTime start = LocalDate.now().atStartOfDay();
        LocalDateTime end = LocalDate.now().plusDays(1).atStartOfDay();
        BigDecimal dailyAmount = activityRechargeMapper.sumSuccessAmountByUserAndDate(userId, start, end);
        record.setCurrentAmount(dailyAmount);
        ActivityRules rules = activityRulesParser.parse(config.getRulesJson(), ActivityType.DEPOSIT_CASHBACK);
        ActivityRules.DepositCashbackTier tier = resolveCashbackTier(rules.getCashbackTiers(), dailyAmount);
        if (tier != null) {
            record.setTargetAmount(tier.getMinDeposit());
            record.setStatus(ActivityRecordStatus.ELIGIBLE.getCode());
        }
        activityRecordMapper.updateById(record);
    }

    private void evaluateTurnoverBonus(Long userId, ActivityConfig config, ActivityRules rules) {
        ActivityRecord record = activityRecordMapper.selectByActivityAndUser(config.getId(), userId);
        if (record == null) {
            return;
        }
        int periodDays = rules.getPeriodDays() == null ? 7 : rules.getPeriodDays();
        LocalDate startDate = LocalDate.now().minusDays(periodDays - 1L);
        BigDecimal activityTurnover = turnoverStatisticsMapper.sumActivityTurnover(userId, config.getId(), startDate);
        if (activityTurnover == null) {
            activityTurnover = BigDecimal.ZERO;
        }
        record.setCurrentAmount(activityTurnover);
        activityRecordMapper.updateById(record);
        if (rules.getTurnoverTiers() == null) {
            return;
        }
        List<ActivityRules.TurnoverTier> sorted = rules.getTurnoverTiers().stream()
                .sorted(Comparator.comparing(ActivityRules.TurnoverTier::getMinTurnover).reversed())
                .collect(Collectors.toList());
        for (ActivityRules.TurnoverTier tier : sorted) {
            if (tier.getMinTurnover() != null && activityTurnover.compareTo(tier.getMinTurnover()) >= 0) {
                String bizRef = "TURNOVER:" + config.getId() + ":" + userId + ":" + tier.getMinTurnover();
                boolean exists = rewardRecordMapper.selectList(new LambdaQueryWrapper<RewardRecord>()
                        .eq(RewardRecord::getUserId, userId)
                        .eq(RewardRecord::getActivityId, config.getId())
                        .eq(RewardRecord::getBizRef, bizRef)).stream().findFirst().isPresent();
                if (!exists && tier.getReward() != null && tier.getReward().compareTo(BigDecimal.ZERO) > 0) {
                    RewardRecord rewardRecord = createRewardRecord(userId, config, record.getId(),
                            ActivityType.TURNOVER_BONUS.getCode(), tier.getReward(), rules.getTurnoverMultiple(),
                            LocalDate.now(), "TURNOVER", bizRef);
                    publishRewardIfNeeded(rewardRecord);
                }
                break;
            }
        }
    }

    private void incrementTurnover(Long userId, String sourceType, LocalDate statDate,
                                   Long activityId, BigDecimal amount) {
        TurnoverStatistics stat = turnoverStatisticsMapper.selectByUserSourceDateActivityForUpdate(
                userId, sourceType, statDate, activityId);
        if (stat == null) {
            stat = new TurnoverStatistics();
            stat.setUserId(userId);
            stat.setSourceType(sourceType);
            stat.setStatDate(statDate);
            stat.setActivityId(activityId);
            stat.setDailyAmount(amount);
            stat.setTotalAmount(amount);
            stat.setUpdatedAt(LocalDateTime.now());
            try {
                turnoverStatisticsMapper.insert(stat);
            } catch (DuplicateKeyException ex) {
                stat = turnoverStatisticsMapper.selectByUserSourceDateActivityForUpdate(
                        userId, sourceType, statDate, activityId);
                if (stat != null) {
                    stat.setDailyAmount(stat.getDailyAmount().add(amount));
                    stat.setTotalAmount(stat.getTotalAmount().add(amount));
                    stat.setUpdatedAt(LocalDateTime.now());
                    turnoverStatisticsMapper.updateById(stat);
                }
            }
        } else {
            stat.setDailyAmount(stat.getDailyAmount().add(amount));
            stat.setTotalAmount(stat.getTotalAmount().add(amount));
            stat.setUpdatedAt(LocalDateTime.now());
            turnoverStatisticsMapper.updateById(stat);
        }
        stringRedisTemplate.delete(TURNOVER_CACHE_PREFIX + userId + ":" + statDate);
    }

    private void applyTurnoverToRewards(Long userId, BigDecimal amount) {
        List<RewardRecord> lockedRewards = rewardRecordMapper.selectLockedRewards(userId);
        for (RewardRecord reward : lockedRewards) {
            BigDecimal completed = reward.getTurnoverCompleted().add(amount);
            reward.setTurnoverCompleted(completed);
            if (completed.compareTo(reward.getTurnoverRequirement()) >= 0) {
                reward.setStatus(RewardStatus.SETTLED.getCode());
            }
            rewardRecordMapper.updateById(reward);
        }
    }

    private RewardRecord createRewardRecord(Long userId, ActivityConfig config, Long activityRecordId,
                                            String rewardType, BigDecimal rewardAmount, Integer turnoverMultiple,
                                            LocalDate claimDate, String bizSource, String bizRef) {
        RewardRecord record = new RewardRecord();
        record.setRewardNo("RW" + snowflakeIdGenerator.nextId());
        record.setUserId(userId);
        record.setActivityId(config.getId());
        record.setActivityRecordId(activityRecordId);
        record.setRewardType(rewardType);
        record.setRewardAmount(rewardAmount);
        int multiple = turnoverMultiple == null ? activityProperties.getDefaultTurnoverMultiple() : turnoverMultiple;
        record.setTurnoverRequirement(rewardAmount.multiply(BigDecimal.valueOf(multiple)));
        record.setTurnoverCompleted(BigDecimal.ZERO);
        record.setStatus(RewardStatus.PENDING.getCode());
        record.setBizSource(bizSource);
        record.setBizRef(bizRef);
        record.setClaimDate(claimDate);
        record.setCreatedAt(LocalDateTime.now());
        try {
            rewardRecordMapper.insert(record);
        } catch (DuplicateKeyException ex) {
            throw new BizException(ResultCodeEnum.DUPLICATE_OPERATION, "重复派奖");
        }
        return record;
    }

    private void publishRewardIfNeeded(RewardRecord rewardRecord) {
        if (activityProperties.isRewardSettleImmediate()) {
            activityMqProducer.publishReward(rewardRecord.getRewardNo(), rewardRecord.getUserId(),
                    rewardRecord.getActivityId());
        }
    }

    private ActivityRules.DepositCashbackTier resolveCashbackTier(List<ActivityRules.DepositCashbackTier> tiers,
                                                                  BigDecimal amount) {
        if (tiers == null || amount == null) {
            return null;
        }
        return tiers.stream()
                .filter(tier -> tier.getMinDeposit() != null && amount.compareTo(tier.getMinDeposit()) >= 0)
                .max(Comparator.comparing(ActivityRules.DepositCashbackTier::getMinDeposit))
                .orElse(null);
    }

    private ActivityConfig requireActivity(String activityCode) {
        ActivityConfig config = activityConfigMapper.selectByCode(activityCode);
        if (config == null) {
            throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND, "活动不存在");
        }
        return config;
    }

    private ActivityConfig requireActivityByType(ActivityType type) {
        ActivityConfig config = findActivityByType(type);
        if (config == null) {
            throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND, "活动不存在");
        }
        return config;
    }

    private ActivityConfig findActivityByType(ActivityType type) {
        return activityConfigMapper.selectActiveActivities().stream()
                .filter(item -> type.getCode().equals(item.getActivityType()))
                .findFirst().orElse(null);
    }

    private void validateActivityOpen(ActivityConfig config) {
        LocalDateTime now = LocalDateTime.now();
        if (config.getStatus() == null || config.getStatus() != ActivityStatus.ACTIVE.getCode()) {
            throw new BizException(ResultCodeEnum.ORDER_STATUS_ERROR, "活动未开始或已结束");
        }
        if (config.getStartTime() != null && now.isBefore(config.getStartTime())) {
            throw new BizException(ResultCodeEnum.ORDER_STATUS_ERROR, "活动未开始");
        }
        if (config.getEndTime() != null && now.isAfter(config.getEndTime())) {
            throw new BizException(ResultCodeEnum.ORDER_STATUS_ERROR, "活动已结束");
        }
    }

    private RewardVO toRewardVO(RewardRecord record, ActivityConfig config) {
        RewardStatus status = RewardStatus.SETTLED.getCode() == record.getStatus()
                ? RewardStatus.SETTLED : RewardStatus.PENDING;
        return RewardVO.builder()
                .rewardNo(record.getRewardNo())
                .activityCode(config != null ? config.getActivityCode() : null)
                .activityName(config != null ? config.getActivityName() : null)
                .rewardType(record.getRewardType())
                .rewardAmount(record.getRewardAmount())
                .turnoverRequirement(record.getTurnoverRequirement())
                .turnoverCompleted(record.getTurnoverCompleted())
                .status(record.getStatus())
                .statusDesc(status.getDesc())
                .claimDate(record.getClaimDate())
                .rewardedAt(record.getRewardedAt())
                .build();
    }
}
