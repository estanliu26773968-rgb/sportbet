package com.sportbet.operation.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.operation.domain.dto.PromotionRewardActivitySaveDTO;
import com.sportbet.operation.domain.dto.PromotionRewardConfigSaveDTO;
import com.sportbet.operation.domain.dto.PromotionRewardRiskRuleSaveDTO;
import com.sportbet.operation.domain.entity.PromotionRewardActivity;
import com.sportbet.operation.domain.entity.PromotionRewardConfig;
import com.sportbet.operation.domain.entity.PromotionRewardRecord;
import com.sportbet.operation.domain.enums.PromotionRewardActivityStatus;
import com.sportbet.operation.domain.enums.PromotionRewardConfigStatus;
import com.sportbet.operation.domain.enums.PromotionRewardRecordStatus;
import com.sportbet.operation.domain.vo.PromotionRewardActivityVO;
import com.sportbet.operation.domain.vo.PromotionRewardConfigVO;
import com.sportbet.operation.domain.vo.PromotionRewardStatsVO;
import com.sportbet.operation.mapper.PromotionRewardActivityMapper;
import com.sportbet.operation.mapper.PromotionRewardConfigMapper;
import com.sportbet.operation.mapper.PromotionRewardRecordMapper;
import com.sportbet.operation.service.PromotionRewardActivityService;
import com.sportbet.operation.service.PromotionRewardRiskService;
import com.sportbet.user.domain.entity.User;
import com.sportbet.user.mapper.UserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class PromotionRewardActivityServiceImpl implements PromotionRewardActivityService {

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final PromotionRewardActivityMapper activityMapper;
    private final PromotionRewardConfigMapper configMapper;
    private final PromotionRewardRecordMapper recordMapper;
    private final UserMapper userMapper;
    private final PromotionRewardRiskService riskService;
    private final SnowflakeIdGenerator snowflakeIdGenerator;

    public PromotionRewardActivityServiceImpl(PromotionRewardActivityMapper activityMapper,
                                              PromotionRewardConfigMapper configMapper,
                                              PromotionRewardRecordMapper recordMapper,
                                              UserMapper userMapper,
                                              PromotionRewardRiskService riskService,
                                              SnowflakeIdGenerator snowflakeIdGenerator) {
        this.activityMapper = activityMapper;
        this.configMapper = configMapper;
        this.recordMapper = recordMapper;
        this.userMapper = userMapper;
        this.riskService = riskService;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
    }

    @Override
    public List<PromotionRewardActivityVO> listAllActivities() {
        return activityMapper.selectList(new LambdaQueryWrapper<PromotionRewardActivity>()
                        .orderByAsc(PromotionRewardActivity::getSortOrder))
                .stream().map(this::toActivityVO).collect(Collectors.toList());
    }

    @Override
    public List<PromotionRewardActivityVO> listActiveActivities() {
        LocalDateTime now = LocalDateTime.now();
        return activityMapper.selectList(new LambdaQueryWrapper<PromotionRewardActivity>()
                        .eq(PromotionRewardActivity::getStatus, PromotionRewardActivityStatus.ENABLED.getCode())
                        .le(PromotionRewardActivity::getStartTime, now)
                        .ge(PromotionRewardActivity::getEndTime, now)
                        .orderByAsc(PromotionRewardActivity::getSortOrder))
                .stream().map(a -> toActivityVO(a, true)).collect(Collectors.toList());
    }

    @Override
    public PromotionRewardActivityVO getActivityDetail(Long id) {
        PromotionRewardActivity activity = requireActivity(id);
        PromotionRewardActivityVO vo = toActivityVO(activity, false);
        vo.setTiers(listTiers(id));
        vo.setRiskRule(riskService.getRiskRule(id));
        return vo;
    }

    @Override
    @Transactional
    public PromotionRewardActivityVO saveActivity(PromotionRewardActivitySaveDTO dto) {
        validateActivity(dto);
        PromotionRewardActivity entity;
        if (dto.getId() != null) {
            entity = requireActivity(dto.getId());
        } else {
            entity = new PromotionRewardActivity();
            entity.setId(snowflakeIdGenerator.nextId());
            entity.setCreateTime(LocalDateTime.now());
        }
        entity.setActivityName(dto.getActivityName().trim());
        entity.setActivityCode(dto.getActivityCode().trim());
        entity.setStartTime(parseDateTime(dto.getStartTime()));
        entity.setEndTime(parseDateTime(dto.getEndTime()));
        entity.setStatus(StringUtils.hasText(dto.getStatus())
                ? dto.getStatus() : PromotionRewardActivityStatus.ENABLED.getCode());
        entity.setJoinCondition(dto.getJoinCondition());
        entity.setAutoIssueEnabled(Boolean.TRUE.equals(dto.getAutoIssueEnabled()) ? 1 : 0);
        entity.setSortOrder(dto.getSortOrder() == null ? 0 : dto.getSortOrder());
        entity.setRemark(dto.getRemark() == null ? "" : dto.getRemark());
        entity.setUpdateTime(LocalDateTime.now());

        Long codeDup = activityMapper.selectCount(new LambdaQueryWrapper<PromotionRewardActivity>()
                .eq(PromotionRewardActivity::getActivityCode, entity.getActivityCode())
                .ne(dto.getId() != null, PromotionRewardActivity::getId, dto.getId()));
        if (codeDup != null && codeDup > 0) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "活动编码已存在");
        }

        if (dto.getId() != null) {
            activityMapper.updateById(entity);
        } else {
            activityMapper.insert(entity);
        }

        saveTiers(entity.getId(), dto.getTiers(), entity.getStartTime(), entity.getEndTime());
        if (dto.getRiskRule() != null) {
            dto.getRiskRule().setActivityId(entity.getId());
            riskService.saveRiskRule(dto.getRiskRule());
        } else {
            PromotionRewardRiskRuleSaveDTO defaultRule = new PromotionRewardRiskRuleSaveDTO();
            defaultRule.setActivityId(entity.getId());
            defaultRule.setSameIpEnabled(true);
            defaultRule.setSameIpThreshold(2);
            defaultRule.setSameDeviceEnabled(true);
            defaultRule.setSameDeviceThreshold(2);
            defaultRule.setSameBankEnabled(true);
            defaultRule.setSameBankThreshold(2);
            defaultRule.setSameRealnameEnabled(true);
            defaultRule.setSameRealnameThreshold(2);
            defaultRule.setAutoBlockEnabled(true);
            riskService.saveRiskRule(defaultRule);
        }
        return getActivityDetail(entity.getId());
    }

    @Override
    @Transactional
    public void deleteActivity(Long id) {
        requireActivity(id);
        Long records = recordMapper.selectCount(new LambdaQueryWrapper<PromotionRewardRecord>()
                .eq(PromotionRewardRecord::getActivityId, id));
        if (records != null && records > 0) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "活动已有领取记录，不可删除，请改为停用");
        }
        configMapper.delete(new LambdaQueryWrapper<PromotionRewardConfig>().eq(PromotionRewardConfig::getActivityId, id));
        activityMapper.deleteById(id);
    }

    @Override
    public List<PromotionRewardStatsVO> listActivityStats() {
        List<PromotionRewardActivity> activities = activityMapper.selectList(new LambdaQueryWrapper<PromotionRewardActivity>()
                .orderByAsc(PromotionRewardActivity::getSortOrder));
        List<PromotionRewardStatsVO> stats = new ArrayList<>();
        for (PromotionRewardActivity activity : activities) {
            stats.add(buildStats(activity));
        }
        return stats;
    }

    private PromotionRewardStatsVO buildStats(PromotionRewardActivity activity) {
        Long activityId = activity.getId();
        List<PromotionRewardRecord> records = recordMapper.selectList(new LambdaQueryWrapper<PromotionRewardRecord>()
                .eq(PromotionRewardRecord::getActivityId, activityId));

        int claimedCount = records.size();
        int pendingReview = (int) records.stream()
                .filter(r -> PromotionRewardRecordStatus.PENDING_REVIEW.getCode().equals(r.getStatus())).count();
        int issuedCount = (int) records.stream()
                .filter(r -> PromotionRewardRecordStatus.ISSUED.getCode().equals(r.getStatus())).count();
        BigDecimal issuedAmount = records.stream()
                .filter(r -> PromotionRewardRecordStatus.ISSUED.getCode().equals(r.getStatus()))
                .map(PromotionRewardRecord::getRewardAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal pendingAmount = records.stream()
                .filter(r -> PromotionRewardRecordStatus.APPROVED.getCode().equals(r.getStatus()))
                .map(PromotionRewardRecord::getRewardAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Set<Long> participants = new HashSet<>();
        for (PromotionRewardRecord record : records) {
            participants.add(record.getUserId());
        }
        List<User> inviters = userMapper.selectList(new LambdaQueryWrapper<User>()
                .ge(User::getCreatedAt, activity.getStartTime())
                .le(User::getCreatedAt, activity.getEndTime())
                .isNotNull(User::getInviterId));
        for (User user : inviters) {
            participants.add(user.getInviterId());
        }

        int qualifiedCount = (int) records.stream()
                .filter(r -> r.getQualifiedCount() != null && r.getQualifiedCount() > 0)
                .map(PromotionRewardRecord::getUserId).distinct().count();

        return PromotionRewardStatsVO.builder()
                .activityId(activityId)
                .activityName(activity.getActivityName())
                .activityCode(activity.getActivityCode())
                .participantCount(participants.size())
                .qualifiedCount(qualifiedCount)
                .claimedCount(claimedCount)
                .pendingReviewCount(pendingReview)
                .issuedCount(issuedCount)
                .issuedAmount(issuedAmount)
                .pendingAmount(pendingAmount)
                .build();
    }

    private void saveTiers(Long activityId, List<PromotionRewardConfigSaveDTO> tiers,
                           LocalDateTime start, LocalDateTime end) {
        if (tiers == null) {
            return;
        }
        Set<Long> keepIds = new HashSet<>();
        for (PromotionRewardConfigSaveDTO tier : tiers) {
            PromotionRewardConfig entity;
            if (tier.getId() != null) {
                entity = configMapper.selectById(tier.getId());
                if (entity == null) {
                    entity = new PromotionRewardConfig();
                    entity.setId(snowflakeIdGenerator.nextId());
                    entity.setCreateTime(LocalDateTime.now());
                }
            } else {
                entity = new PromotionRewardConfig();
                entity.setId(snowflakeIdGenerator.nextId());
                entity.setCreateTime(LocalDateTime.now());
            }
            entity.setActivityId(activityId);
            entity.setLevelName(tier.getLevelName());
            entity.setRequiredReferrals(tier.getRequiredReferrals());
            entity.setRequiredTurnover(tier.getRequiredTurnover());
            entity.setRewardAmount(tier.getRewardAmount());
            entity.setSortOrder(tier.getSortOrder() == null ? 0 : tier.getSortOrder());
            entity.setStatus(StringUtils.hasText(tier.getStatus())
                    ? tier.getStatus() : PromotionRewardConfigStatus.ENABLED.getCode());
            entity.setStartTime(start);
            entity.setEndTime(end);
            entity.setRemark(tier.getRemark() == null ? "" : tier.getRemark());
            entity.setUpdateTime(LocalDateTime.now());
            if (tier.getId() != null && configMapper.selectById(entity.getId()) != null) {
                configMapper.updateById(entity);
            } else {
                configMapper.insert(entity);
            }
            keepIds.add(entity.getId());
        }
        if (!keepIds.isEmpty()) {
            configMapper.delete(new LambdaQueryWrapper<PromotionRewardConfig>()
                    .eq(PromotionRewardConfig::getActivityId, activityId)
                    .notIn(PromotionRewardConfig::getId, keepIds));
        }
    }

    private List<PromotionRewardConfigVO> listTiers(Long activityId) {
        return configMapper.selectList(new LambdaQueryWrapper<PromotionRewardConfig>()
                        .eq(PromotionRewardConfig::getActivityId, activityId)
                        .orderByAsc(PromotionRewardConfig::getSortOrder))
                .stream().map(this::toConfigVO).collect(Collectors.toList());
    }

    private PromotionRewardActivity requireActivity(Long id) {
        PromotionRewardActivity activity = activityMapper.selectById(id);
        if (activity == null) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "活动不存在");
        }
        return activity;
    }

    private void validateActivity(PromotionRewardActivitySaveDTO dto) {
        if (dto == null || !StringUtils.hasText(dto.getActivityName()) || !StringUtils.hasText(dto.getActivityCode())) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "活动名称和编码不能为空");
        }
        if (!StringUtils.hasText(dto.getStartTime()) || !StringUtils.hasText(dto.getEndTime())) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "活动时间不能为空");
        }
    }

    private LocalDateTime parseDateTime(String text) {
        return LocalDateTime.parse(text, DT_FMT);
    }

    private PromotionRewardActivityVO toActivityVO(PromotionRewardActivity e) {
        return toActivityVO(e, false);
    }

    private PromotionRewardActivityVO toActivityVO(PromotionRewardActivity e, boolean withCountdown) {
        Long countdown = null;
        if (withCountdown && e.getEndTime() != null) {
            countdown = Math.max(0, Duration.between(LocalDateTime.now(), e.getEndTime()).getSeconds());
        }
        return PromotionRewardActivityVO.builder()
                .id(e.getId())
                .activityName(e.getActivityName())
                .activityCode(e.getActivityCode())
                .startTime(e.getStartTime())
                .endTime(e.getEndTime())
                .status(e.getStatus())
                .statusLabel(PromotionRewardActivityStatus.labelOf(e.getStatus()))
                .joinCondition(e.getJoinCondition())
                .autoIssueEnabled(e.getAutoIssueEnabled() != null && e.getAutoIssueEnabled() == 1)
                .sortOrder(e.getSortOrder())
                .remark(e.getRemark())
                .countdownSeconds(countdown)
                .createTime(e.getCreateTime())
                .updateTime(e.getUpdateTime())
                .build();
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
}
