package com.sportbet.vip.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import com.sportbet.common.result.PageResult;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.user.domain.entity.User;
import com.sportbet.user.domain.entity.UserProfile;
import com.sportbet.user.mapper.UserMapper;
import com.sportbet.user.mapper.UserProfileMapper;
import com.sportbet.vip.domain.dto.VipPageQueryDTO;
import com.sportbet.vip.domain.dto.VipGrowthConfigSaveDTO;
import com.sportbet.vip.domain.dto.VipLevelSaveDTO;
import com.sportbet.vip.domain.dto.VipRewardQueryDTO;
import com.sportbet.vip.domain.dto.VipRiskQueryDTO;
import com.sportbet.vip.domain.entity.VipGrowthConfigEntity;
import com.sportbet.vip.domain.entity.VipGrowthRecordEntity;
import com.sportbet.vip.domain.entity.VipLevelEntity;
import com.sportbet.vip.domain.entity.VipPrivilegeEntity;
import com.sportbet.vip.domain.entity.VipRewardRecordEntity;
import com.sportbet.vip.domain.entity.VipRiskRecordEntity;
import com.sportbet.vip.domain.entity.VipUserEntity;
import com.sportbet.vip.domain.enums.VipGrowthSource;
import com.sportbet.vip.domain.enums.VipRewardStatus;
import com.sportbet.vip.domain.enums.VipRewardType;
import com.sportbet.vip.domain.enums.VipRiskType;
import com.sportbet.vip.domain.vo.VipCenterVO;
import com.sportbet.vip.domain.vo.VipClaimableRewardVO;
import com.sportbet.vip.domain.vo.VipGrowthConfigVO;
import com.sportbet.vip.domain.vo.VipGrowthRecordVO;
import com.sportbet.vip.domain.vo.VipInfoVO;
import com.sportbet.vip.domain.vo.VipLevelDetailVO;
import com.sportbet.vip.domain.vo.VipLevelBriefVO;
import com.sportbet.vip.domain.vo.VipLevelVO;
import com.sportbet.vip.domain.vo.VipRewardRecordVO;
import com.sportbet.vip.domain.vo.VipRiskRecordVO;
import com.sportbet.vip.mapper.VipGrowthConfigMapper;
import com.sportbet.vip.mapper.VipGrowthRecordMapper;
import com.sportbet.vip.mapper.VipLevelMapper;
import com.sportbet.vip.mapper.VipPrivilegeMapper;
import com.sportbet.vip.mapper.VipRewardRecordMapper;
import com.sportbet.vip.mapper.VipRiskRecordMapper;
import com.sportbet.vip.mapper.VipUserMapper;
import com.sportbet.vip.service.VipService;
import com.sportbet.vip.support.VipIssueSupport;
import com.sportbet.wallet.domain.dto.LedgerCommand;
import com.sportbet.wallet.domain.enums.AccountType;
import com.sportbet.wallet.domain.enums.LedgerBizType;
import com.sportbet.wallet.service.LedgerService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.WeekFields;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class VipServiceImpl implements VipService {

    private static final int RETENTION_DAYS = 30;

    private final VipLevelMapper levelMapper;
    private final VipPrivilegeMapper privilegeMapper;
    private final VipGrowthConfigMapper growthConfigMapper;
    private final VipUserMapper vipUserMapper;
    private final VipGrowthRecordMapper growthRecordMapper;
    private final VipRewardRecordMapper rewardRecordMapper;
    private final VipRiskRecordMapper riskRecordMapper;
    private final UserMapper userMapper;
    private final UserProfileMapper userProfileMapper;
    private final JdbcTemplate jdbcTemplate;
    private final SnowflakeIdGenerator snowflakeIdGenerator;
    private final LedgerService ledgerService;
    private final VipIssueSupport vipIssueSupport;

    public VipServiceImpl(VipLevelMapper levelMapper, VipPrivilegeMapper privilegeMapper,
                          VipGrowthConfigMapper growthConfigMapper, VipUserMapper vipUserMapper,
                          VipGrowthRecordMapper growthRecordMapper, VipRewardRecordMapper rewardRecordMapper,
                          VipRiskRecordMapper riskRecordMapper, UserMapper userMapper,
                          UserProfileMapper userProfileMapper, JdbcTemplate jdbcTemplate,
                          SnowflakeIdGenerator snowflakeIdGenerator, LedgerService ledgerService,
                          VipIssueSupport vipIssueSupport) {
        this.levelMapper = levelMapper;
        this.privilegeMapper = privilegeMapper;
        this.growthConfigMapper = growthConfigMapper;
        this.vipUserMapper = vipUserMapper;
        this.growthRecordMapper = growthRecordMapper;
        this.rewardRecordMapper = rewardRecordMapper;
        this.riskRecordMapper = riskRecordMapper;
        this.userMapper = userMapper;
        this.userProfileMapper = userProfileMapper;
        this.jdbcTemplate = jdbcTemplate;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
        this.ledgerService = ledgerService;
        this.vipIssueSupport = vipIssueSupport;
    }

    @Override
    public VipCenterVO getCenter(Long userId) {
        VipUserEntity vipUser = ensureVipUser(userId);
        List<VipLevelEntity> levels = enabledLevels();
        VipLevelEntity current = resolveLevel(levels, vipUser.getTotalGrowth());
        VipLevelEntity next = nextLevel(levels, current);
        VipPrivilegeEntity privilege = privilegeOf(current.getId());

        VipCenterVO vo = new VipCenterVO();
        vo.setLevelCode(current.getLevelCode());
        vo.setLevelName(current.getLevelName());
        vo.setLevelRank(current.getLevelRank());
        vo.setTotalGrowth(vipUser.getTotalGrowth());
        vo.setUpgradeBonus(current.getUpgradeBonus());
        if (next != null) {
            vo.setNextLevelCode(next.getLevelCode());
            vo.setNextLevelName(next.getLevelName());
            vo.setNextLevelGrowth(next.getRequiredGrowth());
            vo.setGrowthToNext(Math.max(0, next.getRequiredGrowth() - vipUser.getTotalGrowth()));
            long span = next.getRequiredGrowth() - current.getRequiredGrowth();
            long progress = vipUser.getTotalGrowth() - current.getRequiredGrowth();
            vo.setProgressPercent(span <= 0 ? 100 : (int) Math.min(100, progress * 100 / span));
        } else {
            vo.setProgressPercent(100);
            vo.setGrowthToNext(0L);
        }
        if (privilege != null) {
            vo.setDedicatedCs(privilege.getDedicatedCs() != null && privilege.getDedicatedCs() == 1);
            vo.setRebateBonusRate(privilege.getRebateBonusRate());
            vo.setWithdrawCountDaily(privilege.getWithdrawCountDaily());
            vo.setWithdrawAmountLimit(privilege.getWithdrawAmountLimit());
        }

        List<VipRewardRecordEntity> pending = rewardRecordMapper.selectList(
                new LambdaQueryWrapper<VipRewardRecordEntity>()
                        .eq(VipRewardRecordEntity::getUserId, userId)
                        .eq(VipRewardRecordEntity::getStatus, VipRewardStatus.PENDING_CLAIM.getCode())
                        .orderByDesc(VipRewardRecordEntity::getCreateTime));
        boolean blocked = vipUser.getClaimBlocked() != null && vipUser.getClaimBlocked() == 1;
        vo.setClaimableRewards(pending.stream().map(r -> toClaimable(r, blocked)).collect(Collectors.toList()));

        vo.setAllLevels(levels.stream().map(l -> {
            VipLevelBriefVO b = new VipLevelBriefVO();
            b.setLevelCode(l.getLevelCode());
            b.setLevelName(l.getLevelName());
            b.setRequiredGrowth(l.getRequiredGrowth());
            b.setWeeklyBonus(l.getWeeklyBonus());
            b.setMonthlyBonus(l.getMonthlyBonus());
            VipPrivilegeEntity p = privilegeOf(l.getId());
            if (p != null) {
                b.setRebateBonusRate(p.getRebateBonusRate());
                b.setDedicatedCs(p.getDedicatedCs() != null && p.getDedicatedCs() == 1);
            }
            b.setCurrent(l.getLevelCode().equals(current.getLevelCode()));
            b.setAchieved(vipUser.getTotalGrowth() >= l.getRequiredGrowth());
            return b;
        }).collect(Collectors.toList()));

        List<VipRewardRecordEntity> recent = rewardRecordMapper.selectList(
                new LambdaQueryWrapper<VipRewardRecordEntity>()
                        .eq(VipRewardRecordEntity::getUserId, userId)
                        .in(VipRewardRecordEntity::getStatus,
                                VipRewardStatus.CLAIMED.getCode(), VipRewardStatus.ISSUED.getCode())
                        .orderByDesc(VipRewardRecordEntity::getCreateTime)
                        .last("LIMIT 20"));
        vo.setRecentRecords(recent.stream().map(this::toRewardVO).collect(Collectors.toList()));
        return vo;
    }

    @Override
    public VipInfoVO getInfo(Long userId) {
        VipUserEntity vipUser = ensureVipUser(userId);
        List<VipLevelEntity> levels = enabledLevels();
        VipLevelEntity current = resolveLevel(levels, vipUser.getTotalGrowth());
        VipLevelEntity next = nextLevel(levels, current);
        VipPrivilegeEntity privilege = privilegeOf(current.getId());

        VipInfoVO vo = new VipInfoVO();
        vo.setLevelCode(current.getLevelCode());
        vo.setLevelName(current.getLevelName());
        vo.setLevelRank(current.getLevelRank());
        vo.setCurrentGrowth(vipUser.getTotalGrowth());
        vo.setUpgradeBonus(current.getUpgradeBonus());
        vo.setRetentionRequiredTurnover(current.getRequiredGrowth());
        if (next != null) {
            vo.setNextLevelCode(next.getLevelCode());
            vo.setNextLevelName(next.getLevelName());
            vo.setNextLevelRequiredGrowth(next.getRequiredGrowth());
            vo.setGrowthToNext(Math.max(0, next.getRequiredGrowth() - vipUser.getTotalGrowth()));
            long span = next.getRequiredGrowth() - current.getRequiredGrowth();
            long progress = vipUser.getTotalGrowth() - current.getRequiredGrowth();
            vo.setProgressPercent(span <= 0 ? 100 : (int) Math.min(100, progress * 100 / span));
        } else {
            vo.setProgressPercent(100);
            vo.setGrowthToNext(0L);
        }

        LocalDate today = LocalDate.now();
        vo.setTodayBet(sumValidBetAmount(userId, today, today));
        vo.setTotalBet(sumValidBetAmount(userId, null, null));
        vo.setValidTurnover(vo.getTotalBet());
        vo.setTotalRebate(sumIssuedRebate(userId));

        if (privilege != null) {
            vo.setDedicatedCs(privilege.getDedicatedCs() != null && privilege.getDedicatedCs() == 1);
            vo.setRebateRate(privilege.getRebateBonusRate());
            vo.setRebateRatePercent(formatRatePercent(privilege.getRebateBonusRate()));
            vo.setWithdrawCountDaily(privilege.getWithdrawCountDaily());
            vo.setWithdrawAmountLimit(privilege.getWithdrawAmountLimit());
        }

        List<VipRewardRecordEntity> pending = rewardRecordMapper.selectList(
                new LambdaQueryWrapper<VipRewardRecordEntity>()
                        .eq(VipRewardRecordEntity::getUserId, userId)
                        .eq(VipRewardRecordEntity::getStatus, VipRewardStatus.PENDING_CLAIM.getCode())
                        .orderByDesc(VipRewardRecordEntity::getCreateTime));
        boolean blocked = vipUser.getClaimBlocked() != null && vipUser.getClaimBlocked() == 1;
        vo.setClaimableRewards(pending.stream().map(r -> toClaimable(r, blocked)).collect(Collectors.toList()));
        return vo;
    }

    @Override
    public List<VipLevelDetailVO> listLevelDetails() {
        return enabledLevels().stream().map(this::toLevelDetailVO).collect(Collectors.toList());
    }

    @Override
    public PageResult<VipGrowthRecordVO> listUserGrowthRecords(Long userId, VipPageQueryDTO query) {
        int pageNum = query.getPageNum() != null && query.getPageNum() > 0 ? query.getPageNum() : 1;
        int pageSize = query.getPageSize() != null && query.getPageSize() > 0 ? query.getPageSize() : 20;
        Page<VipGrowthRecordEntity> page = growthRecordMapper.selectPage(
                new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<VipGrowthRecordEntity>()
                        .eq(VipGrowthRecordEntity::getUserId, userId)
                        .orderByDesc(VipGrowthRecordEntity::getCreateTime));
        List<VipGrowthRecordVO> list = page.getRecords().stream().map(this::toGrowthRecordVO).collect(Collectors.toList());
        return PageResult.of(page.getTotal(), list);
    }

    @Override
    public PageResult<VipRewardRecordVO> listUserRewardRecords(Long userId, VipPageQueryDTO query) {
        int pageNum = query.getPageNum() != null && query.getPageNum() > 0 ? query.getPageNum() : 1;
        int pageSize = query.getPageSize() != null && query.getPageSize() > 0 ? query.getPageSize() : 20;
        Page<VipRewardRecordEntity> page = rewardRecordMapper.selectPage(
                new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<VipRewardRecordEntity>()
                        .eq(VipRewardRecordEntity::getUserId, userId)
                        .ne(VipRewardRecordEntity::getRewardType, VipRewardType.REBATE.getCode())
                        .orderByDesc(VipRewardRecordEntity::getCreateTime));
        return PageResult.of(page.getTotal(), page.getRecords().stream().map(this::toRewardVO).collect(Collectors.toList()));
    }

    @Override
    public PageResult<VipRewardRecordVO> listUserRebateRecords(Long userId, VipPageQueryDTO query) {
        int pageNum = query.getPageNum() != null && query.getPageNum() > 0 ? query.getPageNum() : 1;
        int pageSize = query.getPageSize() != null && query.getPageSize() > 0 ? query.getPageSize() : 20;
        Page<VipRewardRecordEntity> page = rewardRecordMapper.selectPage(
                new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<VipRewardRecordEntity>()
                        .eq(VipRewardRecordEntity::getUserId, userId)
                        .eq(VipRewardRecordEntity::getRewardType, VipRewardType.REBATE.getCode())
                        .orderByDesc(VipRewardRecordEntity::getCreateTime));
        return PageResult.of(page.getTotal(), page.getRecords().stream().map(this::toRewardVO).collect(Collectors.toList()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void receiveReward(Long userId, Long recordId) {
        VipUserEntity vipUser = ensureVipUser(userId);
        if (vipUser.getClaimBlocked() != null && vipUser.getClaimBlocked() == 1) {
            throw new BizException(ResultCodeEnum.FORBIDDEN, "账号存在风控限制，暂不可领取VIP礼金");
        }
        VipRewardRecordEntity record = rewardRecordMapper.selectById(recordId);
        if (record == null || !record.getUserId().equals(userId)) {
            throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND, "礼金记录不存在");
        }
        if (!VipRewardStatus.PENDING_CLAIM.getCode().equals(record.getStatus())) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "该礼金不可领取");
        }
        if ("BLOCKED".equals(record.getRiskStatus())) {
            throw new BizException(ResultCodeEnum.FORBIDDEN, "该礼金已被风控拦截");
        }
        record.setClaimTime(LocalDateTime.now());
        record.setUpdateTime(LocalDateTime.now());
        rewardRecordMapper.updateById(record);
        issueSingle(record, userId, vipUser.getUsername());
    }

    @Override
    @Transactional
    public void applyValidBetGrowth(Long userId, BigDecimal validAmount, String sourceType, String orderNo, LocalDate statDate) {
        if (validAmount == null || validAmount.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }
        long growth = validAmount.setScale(0, RoundingMode.DOWN).longValue();
        if (growth <= 0) {
            return;
        }
        applyGrowth(userId, growth, sourceType, validAmount, orderNo, statDate != null ? statDate : LocalDate.now());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void claimReward(Long userId, Long recordId) {
        VipUserEntity vipUser = ensureVipUser(userId);
        if (vipUser.getClaimBlocked() != null && vipUser.getClaimBlocked() == 1) {
            throw new BizException(ResultCodeEnum.FORBIDDEN, "账号存在风控限制，暂不可领取VIP礼金");
        }
        VipRewardRecordEntity record = rewardRecordMapper.selectById(recordId);
        if (record == null || !record.getUserId().equals(userId)) {
            throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND, "礼金记录不存在");
        }
        if (!VipRewardStatus.PENDING_CLAIM.getCode().equals(record.getStatus())) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "该礼金不可领取");
        }
        if ("BLOCKED".equals(record.getRiskStatus())) {
            throw new BizException(ResultCodeEnum.FORBIDDEN, "该礼金已被风控拦截");
        }
        record.setStatus(VipRewardStatus.CLAIMED.getCode());
        record.setClaimTime(LocalDateTime.now());
        record.setUpdateTime(LocalDateTime.now());
        rewardRecordMapper.updateById(record);
    }

    @Override
    public List<VipLevelVO> listLevels() {
        List<VipLevelEntity> levels = levelMapper.selectList(new LambdaQueryWrapper<VipLevelEntity>()
                .orderByAsc(VipLevelEntity::getSortOrder));
        return levels.stream().map(this::toLevelVO).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public VipLevelVO saveLevel(VipLevelSaveDTO dto) {
        if (dto == null || !StringUtils.hasText(dto.getLevelCode())) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "等级编码不能为空");
        }
        VipLevelEntity entity;
        if (dto.getId() != null) {
            entity = levelMapper.selectById(dto.getId());
            if (entity == null) {
                throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND, "等级不存在");
            }
        } else {
            entity = new VipLevelEntity();
            entity.setId(snowflakeIdGenerator.nextId());
            entity.setCreateTime(LocalDateTime.now());
        }
        entity.setLevelCode(dto.getLevelCode());
        entity.setLevelName(dto.getLevelName());
        entity.setLevelRank(dto.getLevelRank() != null ? dto.getLevelRank() : 0);
        entity.setRequiredGrowth(dto.getRequiredGrowth() != null ? dto.getRequiredGrowth() : 0L);
        entity.setUpgradeBonus(nvl(dto.getUpgradeBonus()));
        entity.setWeeklyBonus(nvl(dto.getWeeklyBonus()));
        entity.setMonthlyBonus(nvl(dto.getMonthlyBonus()));
        entity.setBirthdayBonus(nvl(dto.getBirthdayBonus()));
        entity.setRescueBonus(nvl(dto.getRescueBonus()));
        entity.setStatus(StringUtils.hasText(dto.getStatus()) ? dto.getStatus() : "ENABLED");
        entity.setSortOrder(dto.getSortOrder() != null ? dto.getSortOrder() : 0);
        entity.setRemark(dto.getRemark() != null ? dto.getRemark() : "");
        entity.setUpdateTime(LocalDateTime.now());
        if (levelMapper.selectById(entity.getId()) == null) {
            levelMapper.insert(entity);
        } else {
            levelMapper.updateById(entity);
        }
        savePrivilege(entity, dto);
        return toLevelVO(entity);
    }

    @Override
    @Transactional
    public void deleteLevel(Long id) {
        VipLevelEntity entity = levelMapper.selectById(id);
        if (entity == null) {
            return;
        }
        entity.setStatus("DISABLED");
        entity.setUpdateTime(LocalDateTime.now());
        levelMapper.updateById(entity);
    }

    @Override
    public List<VipGrowthConfigVO> listGrowthConfigs() {
        return growthConfigMapper.selectList(new LambdaQueryWrapper<VipGrowthConfigEntity>()
                        .orderByAsc(VipGrowthConfigEntity::getSortOrder))
                .stream().map(this::toGrowthConfigVO).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public VipGrowthConfigVO saveGrowthConfig(VipGrowthConfigSaveDTO dto) {
        if (dto == null || !StringUtils.hasText(dto.getSourceType())) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "来源类型不能为空");
        }
        VipGrowthConfigEntity entity;
        if (dto.getId() != null) {
            entity = growthConfigMapper.selectById(dto.getId());
        } else {
            entity = growthConfigMapper.selectOne(new LambdaQueryWrapper<VipGrowthConfigEntity>()
                    .eq(VipGrowthConfigEntity::getSourceType, dto.getSourceType()));
        }
        if (entity == null) {
            entity = new VipGrowthConfigEntity();
            entity.setId(snowflakeIdGenerator.nextId());
            entity.setCreateTime(LocalDateTime.now());
        }
        entity.setSourceType(dto.getSourceType());
        entity.setSourceName(dto.getSourceName());
        entity.setAmountPerUnit(dto.getAmountPerUnit() != null ? dto.getAmountPerUnit() : BigDecimal.valueOf(100));
        entity.setGrowthPerUnit(dto.getGrowthPerUnit() != null ? dto.getGrowthPerUnit() : BigDecimal.ONE);
        entity.setStatus(StringUtils.hasText(dto.getStatus()) ? dto.getStatus() : "ENABLED");
        entity.setSortOrder(dto.getSortOrder() != null ? dto.getSortOrder() : 0);
        entity.setRemark(dto.getRemark() != null ? dto.getRemark() : "");
        entity.setUpdateTime(LocalDateTime.now());
        if (growthConfigMapper.selectById(entity.getId()) == null) {
            growthConfigMapper.insert(entity);
        } else {
            growthConfigMapper.updateById(entity);
        }
        return toGrowthConfigVO(entity);
    }

    @Override
    public PageResult<VipRewardRecordVO> listRewardRecords(VipRewardQueryDTO query) {
        LambdaQueryWrapper<VipRewardRecordEntity> w = new LambdaQueryWrapper<>();
        if (query.getUserId() != null) {
            w.eq(VipRewardRecordEntity::getUserId, query.getUserId());
        }
        if (StringUtils.hasText(query.getUsername())) {
            w.like(VipRewardRecordEntity::getUsername, query.getUsername());
        }
        if (StringUtils.hasText(query.getRewardType())) {
            w.eq(VipRewardRecordEntity::getRewardType, query.getRewardType());
        }
        if (StringUtils.hasText(query.getStatus())) {
            w.eq(VipRewardRecordEntity::getStatus, query.getStatus());
        }
        w.orderByDesc(VipRewardRecordEntity::getCreateTime);
        Page<VipRewardRecordEntity> page = rewardRecordMapper.selectPage(
                new Page<>(query.getPage(), query.getPageSize()), w);
        List<VipRewardRecordVO> list = page.getRecords().stream().map(this::toRewardVO).collect(Collectors.toList());
        return PageResult.of(page.getTotal(), list);
    }

    @Override
    @Transactional
    public void issueReward(Long recordId, Long operatorId, String operatorName) {
        VipRewardRecordEntity record = rewardRecordMapper.selectById(recordId);
        if (record == null) {
            throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND, "记录不存在");
        }
        if (!VipRewardStatus.CLAIMED.getCode().equals(record.getStatus())) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "仅可发放已领取的礼金");
        }
        issueSingle(record, operatorId, operatorName);
    }

    @Override
    @Transactional
    public void rejectReward(Long recordId, String remark) {
        VipRewardRecordEntity record = rewardRecordMapper.selectById(recordId);
        if (record == null) {
            throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND, "记录不存在");
        }
        record.setStatus(VipRewardStatus.REJECTED.getCode());
        record.setRemark(remark != null ? remark : "");
        record.setUpdateTime(LocalDateTime.now());
        rewardRecordMapper.updateById(record);
    }

    @Override
    @Transactional
    public int autoIssuePending() {
        List<VipRewardRecordEntity> pending = rewardRecordMapper.selectList(
                new LambdaQueryWrapper<VipRewardRecordEntity>()
                        .eq(VipRewardRecordEntity::getStatus, VipRewardStatus.CLAIMED.getCode())
                        .eq(VipRewardRecordEntity::getRiskStatus, "NORMAL")
                        .last("LIMIT 100"));
        int issued = 0;
        for (VipRewardRecordEntity record : pending) {
            try {
                issueSingle(record, 0L, "SYSTEM");
                issued++;
            } catch (Exception ignored) {
                // skip failed
            }
        }
        return issued;
    }

    @Override
    public PageResult<VipRiskRecordVO> listRiskRecords(VipRiskQueryDTO query) {
        LambdaQueryWrapper<VipRiskRecordEntity> w = new LambdaQueryWrapper<>();
        if (query.getUserId() != null) {
            w.eq(VipRiskRecordEntity::getUserId, query.getUserId());
        }
        if (StringUtils.hasText(query.getRiskType())) {
            w.eq(VipRiskRecordEntity::getRiskType, query.getRiskType());
        }
        if (StringUtils.hasText(query.getStatus())) {
            w.eq(VipRiskRecordEntity::getStatus, query.getStatus());
        }
        w.orderByDesc(VipRiskRecordEntity::getCreateTime);
        Page<VipRiskRecordEntity> page = riskRecordMapper.selectPage(
                new Page<>(query.getPage(), query.getPageSize()), w);
        List<VipRiskRecordVO> list = page.getRecords().stream().map(this::toRiskVO).collect(Collectors.toList());
        return PageResult.of(page.getTotal(), list);
    }

    @Override
    @Transactional
    public void reviewRisk(Long riskId, boolean approved, Long auditorId, String auditorName, String remark) {
        VipRiskRecordEntity risk = riskRecordMapper.selectById(riskId);
        if (risk == null) {
            throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND, "风控记录不存在");
        }
        risk.setStatus(approved ? "APPROVED" : "REJECTED");
        risk.setAuditorId(auditorId);
        risk.setAuditorName(auditorName != null ? auditorName : "");
        risk.setReviewTime(LocalDateTime.now());
        risk.setRemark(remark != null ? remark : "");
        risk.setUpdateTime(LocalDateTime.now());
        riskRecordMapper.updateById(risk);

        VipUserEntity vipUser = vipUserMapper.selectOne(new LambdaQueryWrapper<VipUserEntity>()
                .eq(VipUserEntity::getUserId, risk.getUserId()));
        if (vipUser != null) {
            if (approved) {
                vipUser.setClaimBlocked(1);
            } else {
                vipUser.setClaimBlocked(0);
            }
            vipUser.setUpdateTime(LocalDateTime.now());
            vipUserMapper.updateById(vipUser);
        }
    }

    @Override
    @Transactional
    public int runDailyGrowth(LocalDate statDate) {
        int count = 0;
        Set<Long> userIds = new HashSet<>();
        collectValidBetUsers(statDate, userIds);

        for (Long userId : userIds) {
            try {
                BigDecimal sport = querySportSettledAmount(userId, statDate, statDate);
                BigDecimal lottery = queryLotteryValidAmount(userId, statDate, statDate);
                BigDecimal live = queryLiveValidAmount(userId, statDate, statDate);
                if (sport.compareTo(BigDecimal.ZERO) > 0) {
                    applyValidBetGrowth(userId, sport, VipGrowthSource.SPORT_SETTLED.getCode(), "", statDate);
                }
                if (lottery.compareTo(BigDecimal.ZERO) > 0) {
                    applyValidBetGrowth(userId, lottery, VipGrowthSource.LOTTERY_VALID.getCode(), "", statDate);
                }
                if (live.compareTo(BigDecimal.ZERO) > 0) {
                    applyValidBetGrowth(userId, live, VipGrowthSource.LIVE_VALID.getCode(), "", statDate);
                }
                if (sport.add(lottery).add(live).compareTo(BigDecimal.ZERO) > 0) {
                    count++;
                }
            } catch (Exception ignored) {
                // continue next user
            }
        }
        return count;
    }

    @Override
    @Transactional
    public int runDailyRebate(LocalDate statDate) {
        List<VipUserEntity> users = vipUserMapper.selectList(new LambdaQueryWrapper<>());
        List<VipLevelEntity> levels = enabledLevels();
        int issued = 0;
        String period = "REBATE-" + statDate;
        for (VipUserEntity user : users) {
            if (user.getLevelRank() == null || user.getLevelRank() <= 0) {
                continue;
            }
            VipLevelEntity level = levels.stream()
                    .filter(l -> l.getLevelCode().equals(user.getLevelCode()))
                    .findFirst().orElse(null);
            if (level == null) {
                continue;
            }
            VipPrivilegeEntity privilege = privilegeOf(level.getId());
            if (privilege == null || privilege.getRebateBonusRate() == null
                    || privilege.getRebateBonusRate().compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            BigDecimal validBet = sumValidBetAmount(user.getUserId(), statDate, statDate);
            if (validBet.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            BigDecimal rebateAmount = validBet.multiply(privilege.getRebateBonusRate())
                    .setScale(4, RoundingMode.DOWN);
            if (rebateAmount.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            if (!createRewardIfAbsent(user, level, VipRewardType.REBATE.getCode(), period, rebateAmount)) {
                continue;
            }
            VipRewardRecordEntity record = rewardRecordMapper.selectOne(new LambdaQueryWrapper<VipRewardRecordEntity>()
                    .eq(VipRewardRecordEntity::getUserId, user.getUserId())
                    .eq(VipRewardRecordEntity::getRewardType, VipRewardType.REBATE.getCode())
                    .eq(VipRewardRecordEntity::getRewardPeriod, period)
                    .last("LIMIT 1"));
            if (record != null) {
                record.setStatus(VipRewardStatus.CLAIMED.getCode());
                record.setClaimTime(LocalDateTime.now());
                record.setUpdateTime(LocalDateTime.now());
                rewardRecordMapper.updateById(record);
                try {
                    issueSingle(record, 0L, "SYSTEM");
                    issued++;
                } catch (Exception ignored) {
                    // skip failed issue
                }
            }
        }
        return issued;
    }

    @Override
    @Transactional
    public int runRetentionDowngrade() {
        List<VipUserEntity> users = vipUserMapper.selectList(new LambdaQueryWrapper<VipUserEntity>()
                .gt(VipUserEntity::getLevelRank, 0));
        List<VipLevelEntity> levels = enabledLevels();
        LocalDate end = LocalDate.now();
        LocalDate start = end.minusDays(RETENTION_DAYS);
        int downgraded = 0;
        for (VipUserEntity user : users) {
            VipLevelEntity current = levels.stream()
                    .filter(l -> l.getLevelCode().equals(user.getLevelCode()))
                    .findFirst().orElse(null);
            if (current == null || current.getLevelRank() <= 0) {
                continue;
            }
            BigDecimal turnover30 = sumValidBetAmount(user.getUserId(), start, end);
            if (turnover30.compareTo(BigDecimal.valueOf(current.getRequiredGrowth())) >= 0) {
                continue;
            }
            VipLevelEntity prev = levels.stream()
                    .filter(l -> l.getLevelRank() == current.getLevelRank() - 1)
                    .findFirst().orElse(null);
            if (prev == null) {
                continue;
            }
            long beforeGrowth = user.getTotalGrowth();
            String beforeLevel = user.getLevelCode();
            user.setLevelCode(prev.getLevelCode());
            user.setLevelRank(prev.getLevelRank());
            user.setTotalGrowth(Math.max(prev.getRequiredGrowth(), beforeGrowth - current.getRequiredGrowth()));
            user.setUpdateTime(LocalDateTime.now());
            vipUserMapper.updateById(user);

            VipGrowthRecordEntity gr = new VipGrowthRecordEntity();
            gr.setId(snowflakeIdGenerator.nextId());
            gr.setRecordNo("VGR" + snowflakeIdGenerator.nextId());
            gr.setUserId(user.getUserId());
            gr.setUsername(user.getUsername());
            gr.setSourceType(VipGrowthSource.RETENTION.getCode());
            gr.setSourceAmount(turnover30);
            gr.setGrowthValue(0L);
            gr.setBeforeGrowth(beforeGrowth);
            gr.setAfterGrowth(user.getTotalGrowth());
            gr.setBeforeLevel(beforeLevel);
            gr.setAfterLevel(user.getLevelCode());
            gr.setRemark("30天保级流水未达标自动降级");
            gr.setStatDate(end);
            gr.setCreateTime(LocalDateTime.now());
            growthRecordMapper.insert(gr);
            downgraded++;
        }
        return downgraded;
    }

    @Override
    @Transactional
    public int generateWeeklyRewards() {
        String period = weekPeriod(LocalDate.now());
        List<VipUserEntity> users = vipUserMapper.selectList(new LambdaQueryWrapper<>());
        List<VipLevelEntity> levels = enabledLevels();
        int created = 0;
        for (VipUserEntity user : users) {
            if (user.getLevelRank() == null || user.getLevelRank() <= 0) {
                continue;
            }
            VipLevelEntity level = levels.stream()
                    .filter(l -> l.getLevelCode().equals(user.getLevelCode()))
                    .findFirst().orElse(null);
            if (level == null || level.getWeeklyBonus().compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            if (createRewardIfAbsent(user, level, VipRewardType.WEEKLY.getCode(), period, level.getWeeklyBonus())) {
                created++;
            }
        }
        return created;
    }

    @Override
    @Transactional
    public int generateMonthlyRewards() {
        String period = LocalDate.now().getYear() + "-M" + String.format("%02d", LocalDate.now().getMonthValue());
        List<VipUserEntity> users = vipUserMapper.selectList(new LambdaQueryWrapper<>());
        List<VipLevelEntity> levels = enabledLevels();
        int created = 0;
        for (VipUserEntity user : users) {
            if (user.getLevelRank() == null || user.getLevelRank() <= 0) {
                continue;
            }
            VipLevelEntity level = levels.stream()
                    .filter(l -> l.getLevelCode().equals(user.getLevelCode()))
                    .findFirst().orElse(null);
            if (level == null || level.getMonthlyBonus().compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            if (createRewardIfAbsent(user, level, VipRewardType.MONTHLY.getCode(), period, level.getMonthlyBonus())) {
                created++;
            }
        }
        return created;
    }

    @Override
    @Transactional
    public int generateBirthdayRewards() {
        LocalDate today = LocalDate.now();
        List<UserProfile> profiles = userProfileMapper.selectList(new LambdaQueryWrapper<UserProfile>()
                .isNotNull(UserProfile::getBirthday));
        List<VipLevelEntity> levels = enabledLevels();
        int created = 0;
        String period = today.getYear() + "-BD";
        for (UserProfile profile : profiles) {
            if (profile.getBirthday() == null
                    || profile.getBirthday().getMonthValue() != today.getMonthValue()
                    || profile.getBirthday().getDayOfMonth() != today.getDayOfMonth()) {
                continue;
            }
            VipUserEntity user = ensureVipUser(profile.getUserId());
            if (user.getLevelRank() == null || user.getLevelRank() <= 0) {
                continue;
            }
            VipLevelEntity level = levels.stream()
                    .filter(l -> l.getLevelCode().equals(user.getLevelCode()))
                    .findFirst().orElse(null);
            if (level == null || level.getBirthdayBonus().compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            if (createRewardIfAbsent(user, level, VipRewardType.BIRTHDAY.getCode(), period, level.getBirthdayBonus())) {
                created++;
            }
        }
        return created;
    }

    @Override
    @Transactional
    public int scanRisk() {
        int hits = 0;
        hits += scanSameIp();
        hits += scanSameDevice();
        hits += scanAbnormalBet();
        return hits;
    }

    // ---- private helpers ----

    private void issueSingle(VipRewardRecordEntity record, Long operatorId, String operatorName) {
        LedgerCommand command = new LedgerCommand();
        command.setUserId(record.getUserId());
        command.setAccountType(AccountType.FIAT);
        command.setCurrency("CNY");
        command.setBizType(LedgerBizType.VIP_REWARD);
        command.setBizOrderNo(record.getRecordNo());
        command.setAmount(record.getRewardAmount());
        command.setRemark("VIP礼金 " + VipRewardType.labelOf(record.getRewardType()));
        ledgerService.recharge(command);

        User user = userMapper.selectById(record.getUserId());
        String username = user != null ? user.getUsername() : record.getUsername();
        vipIssueSupport.writeIssueLogs(record.getUserId(), username, record.getRewardAmount(),
                record.getRecordNo(), operatorId, operatorName, record.getRewardType());

        record.setStatus(VipRewardStatus.ISSUED.getCode());
        record.setIssueTime(LocalDateTime.now());
        record.setIssuerId(operatorId);
        record.setIssuerName(operatorName != null ? operatorName : "");
        record.setUpdateTime(LocalDateTime.now());
        rewardRecordMapper.updateById(record);
    }

    private boolean createRewardIfAbsent(VipUserEntity user, VipLevelEntity level,
                                         String rewardType, String period, BigDecimal amount) {
        Long exists = rewardRecordMapper.selectCount(new LambdaQueryWrapper<VipRewardRecordEntity>()
                .eq(VipRewardRecordEntity::getUserId, user.getUserId())
                .eq(VipRewardRecordEntity::getRewardType, rewardType)
                .eq(VipRewardRecordEntity::getRewardPeriod, period));
        if (exists != null && exists > 0) {
            return false;
        }
        VipRewardRecordEntity record = new VipRewardRecordEntity();
        record.setId(snowflakeIdGenerator.nextId());
        record.setRecordNo("VRR" + snowflakeIdGenerator.nextId());
        record.setUserId(user.getUserId());
        record.setUsername(user.getUsername());
        record.setLevelCode(level.getLevelCode());
        record.setRewardType(rewardType);
        record.setRewardAmount(amount);
        record.setRewardPeriod(period);
        record.setStatus(VipRewardStatus.PENDING_CLAIM.getCode());
        record.setRiskStatus("NORMAL");
        record.setCreateTime(LocalDateTime.now());
        record.setUpdateTime(LocalDateTime.now());
        rewardRecordMapper.insert(record);
        return true;
    }

    private void applyGrowth(Long userId, long growth, String sourceType, BigDecimal sourceAmount,
                             String orderNo, LocalDate statDate) {
        VipUserEntity vipUser = ensureVipUser(userId);
        long before = vipUser.getTotalGrowth();
        long after = before + growth;
        String beforeLevel = vipUser.getLevelCode();
        vipUser.setTotalGrowth(after);
        vipUser.setUpdateTime(LocalDateTime.now());

        List<VipLevelEntity> levels = enabledLevels();
        VipLevelEntity newLevel = resolveLevel(levels, after);
        boolean upgraded = !newLevel.getLevelCode().equals(beforeLevel);
        if (upgraded) {
            vipUser.setLevelCode(newLevel.getLevelCode());
            vipUser.setLevelRank(newLevel.getLevelRank());
            vipUser.setLastLevelUpTime(LocalDateTime.now());
            if (newLevel.getUpgradeBonus().compareTo(BigDecimal.ZERO) > 0) {
                String period = "UP-" + newLevel.getLevelCode() + "-" + userId;
                createRewardIfAbsent(vipUser, newLevel, VipRewardType.UPGRADE.getCode(),
                        period, newLevel.getUpgradeBonus());
            }
        }
        vipUserMapper.updateById(vipUser);

        VipGrowthRecordEntity gr = new VipGrowthRecordEntity();
        gr.setId(snowflakeIdGenerator.nextId());
        gr.setRecordNo("VGR" + snowflakeIdGenerator.nextId());
        gr.setUserId(userId);
        gr.setUsername(vipUser.getUsername());
        gr.setSourceType(sourceType != null ? sourceType : VipGrowthSource.DAILY_STAT.getCode());
        gr.setSourceAmount(sourceAmount != null ? sourceAmount : BigDecimal.ZERO);
        gr.setGrowthValue(growth);
        gr.setBeforeGrowth(before);
        gr.setAfterGrowth(after);
        gr.setBeforeLevel(beforeLevel);
        gr.setAfterLevel(vipUser.getLevelCode());
        gr.setRelatedOrderNo(orderNo != null ? orderNo : "");
        gr.setStatDate(statDate);
        gr.setCreateTime(LocalDateTime.now());
        growthRecordMapper.insert(gr);
    }

    private long calcGrowth(Long userId, LocalDate statDate, String sourceType,
                            Map<String, VipGrowthConfigEntity> configs) {
        VipGrowthConfigEntity config = configs.get(sourceType);
        if (config == null || !"ENABLED".equals(config.getStatus())) {
            return 0;
        }
        BigDecimal amount = querySourceAmount(userId, statDate, sourceType);
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            return 0;
        }
        return amount.divide(config.getAmountPerUnit(), 4, RoundingMode.DOWN)
                .multiply(config.getGrowthPerUnit())
                .setScale(0, RoundingMode.DOWN).longValue();
    }

    private BigDecimal querySourceAmount(Long userId, LocalDate statDate, String sourceType) {
        LocalDateTime start = statDate.atStartOfDay();
        LocalDateTime end = statDate.plusDays(1).atStartOfDay();
        if (VipGrowthSource.RECHARGE.getCode().equals(sourceType)) {
            BigDecimal fiat = jdbcTemplate.queryForObject(
                    "SELECT COALESCE(SUM(amount),0) FROM recharge_order WHERE user_id=? AND status=2 AND paid_at>=? AND paid_at<?",
                    BigDecimal.class, userId, start, end);
            BigDecimal usdt = jdbcTemplate.queryForObject(
                    "SELECT COALESCE(SUM(amount),0) FROM usdt_recharge WHERE user_id=? AND status=2 AND confirmed_at>=? AND confirmed_at<?",
                    BigDecimal.class, userId, start, end);
            return nvl(fiat).add(nvl(usdt));
        }
        if (VipGrowthSource.BET.getCode().equals(sourceType)) {
            BigDecimal sport = jdbcTemplate.queryForObject(
                    "SELECT COALESCE(SUM(total_stake),0) FROM bet_order WHERE user_id=? AND created_at>=? AND created_at<?",
                    BigDecimal.class, userId, start, end);
            BigDecimal third = jdbcTemplate.queryForObject(
                    "SELECT COALESCE(SUM(bet_amount),0) FROM third_game_bet_order WHERE user_id=? AND bet_time>=? AND bet_time<?",
                    BigDecimal.class, userId, start, end);
            return nvl(sport).add(nvl(third));
        }
        if (VipGrowthSource.VALID_BET.getCode().equals(sourceType)) {
            BigDecimal third = jdbcTemplate.queryForObject(
                    "SELECT COALESCE(SUM(valid_bet_amount),0) FROM third_game_bet_order WHERE user_id=? AND order_status='SETTLED' AND bet_time>=? AND bet_time<?",
                    BigDecimal.class, userId, start, end);
            BigDecimal turnover = jdbcTemplate.queryForObject(
                    "SELECT COALESCE(SUM(daily_amount),0) FROM turnover_statistics WHERE user_id=? AND stat_date=?",
                    BigDecimal.class, userId, statDate);
            return nvl(third).add(nvl(turnover));
        }
        return BigDecimal.ZERO;
    }

    private void collectValidBetUsers(LocalDate statDate, Set<Long> userIds) {
        LocalDateTime start = statDate.atStartOfDay();
        LocalDateTime end = statDate.plusDays(1).atStartOfDay();
        userIds.addAll(jdbcTemplate.queryForList(
                "SELECT DISTINCT user_id FROM bet_order WHERE status=2 AND settled_at>=? AND settled_at<?",
                Long.class, start, end));
        userIds.addAll(jdbcTemplate.queryForList(
                "SELECT DISTINCT user_id FROM lottery_order WHERE status IN (1,2) AND created_at>=? AND created_at<?",
                Long.class, start, end));
        userIds.addAll(jdbcTemplate.queryForList(
                "SELECT DISTINCT user_id FROM third_game_bet_order WHERE order_status='SETTLED' AND bet_time>=? AND bet_time<?",
                Long.class, start, end));
    }

    private BigDecimal querySportSettledAmount(Long userId, LocalDate from, LocalDate to) {
        StringBuilder sql = new StringBuilder(
                "SELECT COALESCE(SUM(total_stake),0) FROM bet_order WHERE user_id=? AND status=2");
        List<Object> args = new ArrayList<>();
        args.add(userId);
        if (from != null && to != null) {
            sql.append(" AND settled_at>=? AND settled_at<?");
            args.add(from.atStartOfDay());
            args.add(to.plusDays(1).atStartOfDay());
        }
        return nvl(jdbcTemplate.queryForObject(sql.toString(), BigDecimal.class, args.toArray()));
    }

    private BigDecimal queryLotteryValidAmount(Long userId, LocalDate from, LocalDate to) {
        StringBuilder sql = new StringBuilder(
                "SELECT COALESCE(SUM(amount),0) FROM lottery_order WHERE user_id=? AND status IN (1,2)");
        List<Object> args = new ArrayList<>();
        args.add(userId);
        if (from != null && to != null) {
            sql.append(" AND created_at>=? AND created_at<?");
            args.add(from.atStartOfDay());
            args.add(to.plusDays(1).atStartOfDay());
        }
        return nvl(jdbcTemplate.queryForObject(sql.toString(), BigDecimal.class, args.toArray()));
    }

    private BigDecimal queryLiveValidAmount(Long userId, LocalDate from, LocalDate to) {
        StringBuilder sql = new StringBuilder(
                "SELECT COALESCE(SUM(valid_bet_amount),0) FROM third_game_bet_order WHERE user_id=? AND order_status='SETTLED'");
        List<Object> args = new ArrayList<>();
        args.add(userId);
        if (from != null && to != null) {
            sql.append(" AND bet_time>=? AND bet_time<?");
            args.add(from.atStartOfDay());
            args.add(to.plusDays(1).atStartOfDay());
        }
        return nvl(jdbcTemplate.queryForObject(sql.toString(), BigDecimal.class, args.toArray()));
    }

    private BigDecimal sumValidBetAmount(Long userId, LocalDate from, LocalDate to) {
        return querySportSettledAmount(userId, from, to)
                .add(queryLotteryValidAmount(userId, from, to))
                .add(queryLiveValidAmount(userId, from, to));
    }

    private BigDecimal sumIssuedRebate(Long userId) {
        BigDecimal sum = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(reward_amount),0) FROM vip_reward_record WHERE user_id=? AND reward_type=? AND status=?",
                BigDecimal.class, userId, VipRewardType.REBATE.getCode(), VipRewardStatus.ISSUED.getCode());
        return nvl(sum);
    }

    private VipLevelDetailVO toLevelDetailVO(VipLevelEntity level) {
        VipLevelDetailVO vo = new VipLevelDetailVO();
        vo.setLevelCode(level.getLevelCode());
        vo.setLevelName(level.getLevelName());
        vo.setLevelRank(level.getLevelRank());
        vo.setRequiredGrowth(level.getRequiredGrowth());
        vo.setRetentionTurnover(level.getRequiredGrowth());
        vo.setUpgradeBonus(level.getUpgradeBonus());
        vo.setWeeklyBonus(level.getWeeklyBonus());
        vo.setMonthlyBonus(level.getMonthlyBonus());
        vo.setBirthdayBonus(level.getBirthdayBonus());
        vo.setRescueBonus(level.getRescueBonus());
        VipPrivilegeEntity p = privilegeOf(level.getId());
        if (p != null) {
            vo.setRebateRate(p.getRebateBonusRate());
            vo.setRebateRatePercent(formatRatePercent(p.getRebateBonusRate()));
            vo.setWithdrawCountDaily(p.getWithdrawCountDaily());
            vo.setWithdrawAmountLimit(p.getWithdrawAmountLimit());
            vo.setDedicatedCs(p.getDedicatedCs() != null && p.getDedicatedCs() == 1);
            vo.setActivityEligible(p.getActivityEligible() != null && p.getActivityEligible() == 1);
            vo.setPrivilegeDesc(p.getPrivilegeDesc());
        }
        return vo;
    }

    private VipGrowthRecordVO toGrowthRecordVO(VipGrowthRecordEntity entity) {
        VipGrowthRecordVO vo = new VipGrowthRecordVO();
        vo.setId(entity.getId());
        vo.setRecordNo(entity.getRecordNo());
        vo.setSourceType(entity.getSourceType());
        vo.setSourceTypeLabel(VipGrowthSource.labelOf(entity.getSourceType()));
        vo.setSourceAmount(entity.getSourceAmount());
        vo.setGrowthValue(entity.getGrowthValue());
        vo.setBeforeGrowth(entity.getBeforeGrowth());
        vo.setAfterGrowth(entity.getAfterGrowth());
        vo.setBeforeLevel(entity.getBeforeLevel());
        vo.setAfterLevel(entity.getAfterLevel());
        vo.setRelatedOrderNo(entity.getRelatedOrderNo());
        vo.setStatDate(entity.getStatDate());
        vo.setRemark(entity.getRemark());
        vo.setCreateTime(entity.getCreateTime());
        return vo;
    }

    private String formatRatePercent(BigDecimal rate) {
        if (rate == null) {
            return "0%";
        }
        return rate.multiply(BigDecimal.valueOf(100)).stripTrailingZeros().toPlainString() + "%";
    }

    private void collectRechargeUsers(LocalDate statDate, Set<Long> userIds) {
        LocalDateTime start = statDate.atStartOfDay();
        LocalDateTime end = statDate.plusDays(1).atStartOfDay();
        List<Long> ids = jdbcTemplate.queryForList(
                "SELECT DISTINCT user_id FROM recharge_order WHERE status=2 AND paid_at>=? AND paid_at<?",
                Long.class, start, end);
        userIds.addAll(ids);
        List<Long> usdtIds = jdbcTemplate.queryForList(
                "SELECT DISTINCT user_id FROM usdt_recharge WHERE status=2 AND confirmed_at>=? AND confirmed_at<?",
                Long.class, start, end);
        userIds.addAll(usdtIds);
    }

    private void collectBetUsers(LocalDate statDate, Set<Long> userIds) {
        LocalDateTime start = statDate.atStartOfDay();
        LocalDateTime end = statDate.plusDays(1).atStartOfDay();
        List<Long> sport = jdbcTemplate.queryForList(
                "SELECT DISTINCT user_id FROM bet_order WHERE created_at>=? AND created_at<?",
                Long.class, start, end);
        userIds.addAll(sport);
        List<Long> third = jdbcTemplate.queryForList(
                "SELECT DISTINCT user_id FROM third_game_bet_order WHERE bet_time>=? AND bet_time<?",
                Long.class, start, end);
        userIds.addAll(third);
    }

    private Map<String, VipGrowthConfigEntity> activeGrowthConfigs() {
        return growthConfigMapper.selectList(new LambdaQueryWrapper<VipGrowthConfigEntity>()
                        .eq(VipGrowthConfigEntity::getStatus, "ENABLED"))
                .stream().collect(Collectors.toMap(VipGrowthConfigEntity::getSourceType, c -> c, (a, b) -> a));
    }

    private int scanSameIp() {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                SELECT login_ip, COUNT(DISTINCT user_id) AS cnt
                FROM login_log
                WHERE login_at >= DATE_SUB(NOW(), INTERVAL 7 DAY) AND login_ip IS NOT NULL AND login_ip != ''
                GROUP BY login_ip HAVING cnt >= 3
                """);
        int hits = 0;
        for (Map<String, Object> row : rows) {
            String ip = String.valueOf(row.get("login_ip"));
            List<Long> users = jdbcTemplate.queryForList(
                    "SELECT DISTINCT user_id FROM login_log WHERE login_ip=? AND login_at >= DATE_SUB(NOW(), INTERVAL 7 DAY) LIMIT 20",
                    Long.class, ip);
            for (Long uid : users) {
                if (createRiskIfAbsent(uid, VipRiskType.SAME_IP.getCode(),
                        "同IP关联账号数:" + row.get("cnt") + " IP:" + ip, ((Number) row.get("cnt")).intValue())) {
                    hits++;
                }
            }
        }
        return hits;
    }

    private int scanSameDevice() {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                SELECT user_agent, COUNT(DISTINCT user_id) AS cnt
                FROM login_log
                WHERE login_at >= DATE_SUB(NOW(), INTERVAL 7 DAY) AND user_agent IS NOT NULL AND user_agent != ''
                GROUP BY user_agent HAVING cnt >= 3
                """);
        int hits = 0;
        for (Map<String, Object> row : rows) {
            String device = String.valueOf(row.get("user_agent"));
            List<Long> users = jdbcTemplate.queryForList(
                    "SELECT DISTINCT user_id FROM login_log WHERE user_agent=? AND login_at >= DATE_SUB(NOW(), INTERVAL 7 DAY) LIMIT 20",
                    Long.class, device);
            for (Long uid : users) {
                if (createRiskIfAbsent(uid, VipRiskType.SAME_DEVICE.getCode(),
                        "同设备关联账号数:" + row.get("cnt"), ((Number) row.get("cnt")).intValue())) {
                    hits++;
                }
            }
        }
        return hits;
    }

    private int scanAbnormalBet() {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                SELECT user_id, COUNT(*) AS cnt
                FROM third_game_bet_order
                WHERE bet_time >= DATE_SUB(NOW(), INTERVAL 1 DAY)
                GROUP BY user_id HAVING cnt >= 500
                """);
        int hits = 0;
        for (Map<String, Object> row : rows) {
            Long uid = ((Number) row.get("user_id")).longValue();
            if (createRiskIfAbsent(uid, VipRiskType.ABNORMAL_BET.getCode(),
                    "单日异常投注笔数:" + row.get("cnt"), ((Number) row.get("cnt")).intValue())) {
                hits++;
            }
        }
        return hits;
    }

    private boolean createRiskIfAbsent(Long userId, String riskType, String reason, int relatedCount) {
        Long exists = riskRecordMapper.selectCount(new LambdaQueryWrapper<VipRiskRecordEntity>()
                .eq(VipRiskRecordEntity::getUserId, userId)
                .eq(VipRiskRecordEntity::getRiskType, riskType)
                .eq(VipRiskRecordEntity::getStatus, "PENDING"));
        if (exists != null && exists > 0) {
            return false;
        }
        User user = userMapper.selectById(userId);
        VipRiskRecordEntity risk = new VipRiskRecordEntity();
        risk.setId(snowflakeIdGenerator.nextId());
        risk.setUserId(userId);
        risk.setUsername(user != null ? user.getUsername() : "");
        risk.setRiskType(riskType);
        risk.setRiskReason(reason);
        risk.setRelatedCount(relatedCount);
        risk.setStatus("PENDING");
        risk.setCreateTime(LocalDateTime.now());
        risk.setUpdateTime(LocalDateTime.now());
        riskRecordMapper.insert(risk);

        VipUserEntity vipUser = vipUserMapper.selectOne(new LambdaQueryWrapper<VipUserEntity>()
                .eq(VipUserEntity::getUserId, userId));
        if (vipUser != null) {
            vipUser.setClaimBlocked(1);
            vipUser.setUpdateTime(LocalDateTime.now());
            vipUserMapper.updateById(vipUser);
        }
        return true;
    }

    private VipUserEntity ensureVipUser(Long userId) {
        VipUserEntity existing = vipUserMapper.selectOne(new LambdaQueryWrapper<VipUserEntity>()
                .eq(VipUserEntity::getUserId, userId));
        if (existing != null) {
            return existing;
        }
        User user = userMapper.selectById(userId);
        VipUserEntity entity = new VipUserEntity();
        entity.setId(snowflakeIdGenerator.nextId());
        entity.setUserId(userId);
        entity.setUsername(user != null ? user.getUsername() : "");
        entity.setLevelCode("VIP0");
        entity.setLevelRank(0);
        entity.setTotalGrowth(0L);
        entity.setClaimBlocked(0);
        entity.setCreateTime(LocalDateTime.now());
        entity.setUpdateTime(LocalDateTime.now());
        vipUserMapper.insert(entity);
        return entity;
    }

    private List<VipLevelEntity> enabledLevels() {
        return levelMapper.selectList(new LambdaQueryWrapper<VipLevelEntity>()
                .eq(VipLevelEntity::getStatus, "ENABLED")
                .orderByAsc(VipLevelEntity::getLevelRank));
    }

    private VipLevelEntity resolveLevel(List<VipLevelEntity> levels, long growth) {
        return levels.stream()
                .filter(l -> growth >= l.getRequiredGrowth())
                .max(Comparator.comparing(VipLevelEntity::getLevelRank))
                .orElse(levels.get(0));
    }

    private VipLevelEntity nextLevel(List<VipLevelEntity> levels, VipLevelEntity current) {
        return levels.stream()
                .filter(l -> l.getLevelRank() > current.getLevelRank())
                .min(Comparator.comparing(VipLevelEntity::getLevelRank))
                .orElse(null);
    }

    private VipPrivilegeEntity privilegeOf(Long levelId) {
        return privilegeMapper.selectOne(new LambdaQueryWrapper<VipPrivilegeEntity>()
                .eq(VipPrivilegeEntity::getLevelId, levelId));
    }

    private void savePrivilege(VipLevelEntity level, VipLevelSaveDTO dto) {
        VipPrivilegeEntity p = privilegeMapper.selectOne(new LambdaQueryWrapper<VipPrivilegeEntity>()
                .eq(VipPrivilegeEntity::getLevelId, level.getId()));
        if (p == null) {
            p = new VipPrivilegeEntity();
            p.setId(snowflakeIdGenerator.nextId());
            p.setLevelId(level.getId());
            p.setCreateTime(LocalDateTime.now());
        }
        p.setLevelCode(level.getLevelCode());
        p.setWithdrawCountDaily(dto.getWithdrawCountDaily() != null ? dto.getWithdrawCountDaily() : 3);
        p.setWithdrawAmountLimit(dto.getWithdrawAmountLimit() != null ? dto.getWithdrawAmountLimit() : BigDecimal.valueOf(50000));
        p.setDedicatedCs(dto.getDedicatedCs() != null ? dto.getDedicatedCs() : 0);
        p.setActivityEligible(dto.getActivityEligible() != null ? dto.getActivityEligible() : 1);
        p.setRebateBonusRate(dto.getRebateBonusRate() != null ? dto.getRebateBonusRate() : BigDecimal.ZERO);
        p.setPrivilegeDesc(dto.getPrivilegeDesc() != null ? dto.getPrivilegeDesc() : "");
        p.setUpdateTime(LocalDateTime.now());
        if (privilegeMapper.selectById(p.getId()) == null) {
            privilegeMapper.insert(p);
        } else {
            privilegeMapper.updateById(p);
        }
    }

    private VipLevelVO toLevelVO(VipLevelEntity e) {
        VipLevelVO vo = new VipLevelVO();
        vo.setId(e.getId());
        vo.setLevelCode(e.getLevelCode());
        vo.setLevelName(e.getLevelName());
        vo.setLevelRank(e.getLevelRank());
        vo.setRequiredGrowth(e.getRequiredGrowth());
        vo.setUpgradeBonus(e.getUpgradeBonus());
        vo.setWeeklyBonus(e.getWeeklyBonus());
        vo.setMonthlyBonus(e.getMonthlyBonus());
        vo.setBirthdayBonus(e.getBirthdayBonus());
        vo.setRescueBonus(e.getRescueBonus());
        vo.setStatus(e.getStatus());
        vo.setStatusLabel("ENABLED".equals(e.getStatus()) ? "启用" : "停用");
        vo.setSortOrder(e.getSortOrder());
        vo.setRemark(e.getRemark());
        VipPrivilegeEntity p = privilegeOf(e.getId());
        if (p != null) {
            vo.setWithdrawCountDaily(p.getWithdrawCountDaily());
            vo.setWithdrawAmountLimit(p.getWithdrawAmountLimit());
            vo.setDedicatedCs(p.getDedicatedCs());
            vo.setDedicatedCsEnabled(p.getDedicatedCs() != null && p.getDedicatedCs() == 1);
            vo.setActivityEligible(p.getActivityEligible());
            vo.setActivityEligibleEnabled(p.getActivityEligible() != null && p.getActivityEligible() == 1);
            vo.setRebateBonusRate(p.getRebateBonusRate());
            vo.setPrivilegeDesc(p.getPrivilegeDesc());
        }
        return vo;
    }

    private VipGrowthConfigVO toGrowthConfigVO(VipGrowthConfigEntity e) {
        VipGrowthConfigVO vo = new VipGrowthConfigVO();
        vo.setId(e.getId());
        vo.setSourceType(e.getSourceType());
        vo.setSourceName(e.getSourceName());
        vo.setAmountPerUnit(e.getAmountPerUnit());
        vo.setGrowthPerUnit(e.getGrowthPerUnit());
        vo.setStatus(e.getStatus());
        vo.setStatusLabel("ENABLED".equals(e.getStatus()) ? "启用" : "停用");
        vo.setSortOrder(e.getSortOrder());
        vo.setRemark(e.getRemark());
        vo.setRuleDesc(e.getSourceName() + "：每" + e.getAmountPerUnit() + "元=" + e.getGrowthPerUnit() + "成长值");
        return vo;
    }

    private VipClaimableRewardVO toClaimable(VipRewardRecordEntity r, boolean blocked) {
        VipClaimableRewardVO vo = new VipClaimableRewardVO();
        vo.setRecordId(r.getId());
        vo.setRewardType(r.getRewardType());
        vo.setRewardTypeLabel(VipRewardType.labelOf(r.getRewardType()));
        vo.setRewardAmount(r.getRewardAmount());
        vo.setRewardPeriod(r.getRewardPeriod());
        vo.setStatus(r.getStatus());
        vo.setStatusLabel(VipRewardStatus.labelOf(r.getStatus()));
        vo.setCanClaim(!blocked && !"BLOCKED".equals(r.getRiskStatus()));
        return vo;
    }

    private VipRewardRecordVO toRewardVO(VipRewardRecordEntity r) {
        VipRewardRecordVO vo = new VipRewardRecordVO();
        vo.setId(r.getId());
        vo.setRecordNo(r.getRecordNo());
        vo.setUserId(r.getUserId());
        vo.setUsername(r.getUsername());
        vo.setLevelCode(r.getLevelCode());
        vo.setRewardType(r.getRewardType());
        vo.setRewardTypeLabel(VipRewardType.labelOf(r.getRewardType()));
        vo.setRewardAmount(r.getRewardAmount());
        vo.setRewardPeriod(r.getRewardPeriod());
        vo.setStatus(r.getStatus());
        vo.setStatusLabel(VipRewardStatus.labelOf(r.getStatus()));
        vo.setClaimTime(r.getClaimTime());
        vo.setIssueTime(r.getIssueTime());
        vo.setRiskStatus(r.getRiskStatus());
        return vo;
    }

    private VipRiskRecordVO toRiskVO(VipRiskRecordEntity r) {
        VipRiskRecordVO vo = new VipRiskRecordVO();
        vo.setId(r.getId());
        vo.setUserId(r.getUserId());
        vo.setUsername(r.getUsername());
        vo.setRiskType(r.getRiskType());
        vo.setRiskTypeLabel(VipRiskType.labelOf(r.getRiskType()));
        vo.setRiskReason(r.getRiskReason());
        vo.setRelatedCount(r.getRelatedCount());
        vo.setStatus(r.getStatus());
        vo.setStatusLabel(r.getStatus());
        vo.setAuditorName(r.getAuditorName());
        vo.setReviewTime(r.getReviewTime());
        vo.setCreateTime(r.getCreateTime());
        return vo;
    }

    private String weekPeriod(LocalDate date) {
        int week = date.get(WeekFields.of(Locale.getDefault()).weekOfWeekBasedYear());
        return date.getYear() + "-W" + String.format("%02d", week);
    }

    private BigDecimal nvl(BigDecimal v) {
        return v != null ? v : BigDecimal.ZERO;
    }
}
