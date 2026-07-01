package com.sportbet.agent.commission.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sportbet.agent.commission.domain.dto.AgentCommissionAuditQueryDTO;
import com.sportbet.agent.commission.domain.dto.AgentCommissionConfigSaveDTO;
import com.sportbet.agent.commission.domain.dto.AgentLevelSaveDTO;
import com.sportbet.agent.commission.domain.entity.AgentCommissionAuditEntity;
import com.sportbet.agent.commission.domain.entity.AgentCommissionConfigEntity;
import com.sportbet.agent.commission.domain.entity.AgentCommissionRecordEntity;
import com.sportbet.agent.commission.domain.entity.AgentCommissionRiskEntity;
import com.sportbet.agent.commission.domain.entity.AgentLevelConfig;
import com.sportbet.agent.commission.domain.entity.AgentTeamStatisticsEntity;
import com.sportbet.agent.commission.domain.enums.AgentCommissionRiskType;
import com.sportbet.agent.commission.domain.enums.AgentCommissionStatus;
import com.sportbet.agent.commission.domain.enums.CommissionCalcMode;
import com.sportbet.agent.commission.domain.enums.CommissionSettleCycle;
import com.sportbet.agent.commission.domain.vo.AgentCommissionAuditVO;
import com.sportbet.agent.commission.domain.vo.AgentCommissionConfigVO;
import com.sportbet.agent.commission.domain.vo.AgentCommissionRiskVO;
import com.sportbet.agent.commission.domain.vo.AgentLevelVO;
import com.sportbet.agent.commission.domain.vo.AgentTeamMemberVO;
import com.sportbet.agent.commission.domain.vo.AgentTeamReportVO;
import com.sportbet.agent.commission.mapper.AgentCommissionAuditMapper;
import com.sportbet.agent.commission.mapper.AgentCommissionConfigMapper;
import com.sportbet.agent.commission.mapper.AgentCommissionRecordEntityMapper;
import com.sportbet.agent.commission.mapper.AgentCommissionRiskMapper;
import com.sportbet.agent.commission.mapper.AgentLevelConfigMapper;
import com.sportbet.agent.commission.mapper.AgentTeamStatisticsMapper;
import com.sportbet.agent.commission.service.AgentCommissionService;
import com.sportbet.agent.commission.support.CommissionIssueSupport;
import com.sportbet.agent.domain.entity.AgentInfo;
import com.sportbet.agent.domain.entity.AgentRelation;
import com.sportbet.agent.domain.entity.CommissionRecord;
import com.sportbet.agent.domain.enums.AgentLevel;
import com.sportbet.agent.domain.vo.TeamMemberVO;
import com.sportbet.agent.mapper.AgentInfoMapper;
import com.sportbet.agent.mapper.AgentRelationMapper;
import com.sportbet.agent.mapper.CommissionRecordMapper;
import com.sportbet.agent.service.AgentService;
import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import com.sportbet.common.result.PageResult;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.user.domain.entity.User;
import com.sportbet.user.mapper.UserMapper;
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
import java.time.format.DateTimeFormatter;
import java.time.temporal.WeekFields;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
public class AgentCommissionServiceImpl implements AgentCommissionService {

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final AgentLevelConfigMapper levelMapper;
    private final AgentCommissionConfigMapper configMapper;
    private final AgentCommissionRecordEntityMapper recordMapper;
    private final AgentCommissionAuditMapper auditMapper;
    private final AgentTeamStatisticsMapper teamStatsMapper;
    private final AgentCommissionRiskMapper riskMapper;
    private final AgentInfoMapper agentInfoMapper;
    private final AgentRelationMapper agentRelationMapper;
    private final CommissionRecordMapper legacyCommissionMapper;
    private final UserMapper userMapper;
    private final AgentService agentService;
    private final LedgerService ledgerService;
    private final CommissionIssueSupport issueSupport;
    private final JdbcTemplate jdbcTemplate;
    private final SnowflakeIdGenerator snowflakeIdGenerator;

    public AgentCommissionServiceImpl(AgentLevelConfigMapper levelMapper,
                                        AgentCommissionConfigMapper configMapper,
                                        AgentCommissionRecordEntityMapper recordMapper,
                                        AgentCommissionAuditMapper auditMapper,
                                        AgentTeamStatisticsMapper teamStatsMapper,
                                        AgentCommissionRiskMapper riskMapper,
                                        AgentInfoMapper agentInfoMapper,
                                        AgentRelationMapper agentRelationMapper,
                                        CommissionRecordMapper legacyCommissionMapper,
                                        UserMapper userMapper,
                                        AgentService agentService,
                                        LedgerService ledgerService,
                                        CommissionIssueSupport issueSupport,
                                        JdbcTemplate jdbcTemplate,
                                        SnowflakeIdGenerator snowflakeIdGenerator) {
        this.levelMapper = levelMapper;
        this.configMapper = configMapper;
        this.recordMapper = recordMapper;
        this.auditMapper = auditMapper;
        this.teamStatsMapper = teamStatsMapper;
        this.riskMapper = riskMapper;
        this.agentInfoMapper = agentInfoMapper;
        this.agentRelationMapper = agentRelationMapper;
        this.legacyCommissionMapper = legacyCommissionMapper;
        this.userMapper = userMapper;
        this.agentService = agentService;
        this.ledgerService = ledgerService;
        this.issueSupport = issueSupport;
        this.jdbcTemplate = jdbcTemplate;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
    }

    @Override
    public List<AgentLevelVO> listLevels() {
        return levelMapper.selectList(new LambdaQueryWrapper<AgentLevelConfig>()
                        .orderByAsc(AgentLevelConfig::getSortOrder))
                .stream().map(this::toLevelVO).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public AgentLevelVO saveLevel(AgentLevelSaveDTO dto) {
        validateLevel(dto);
        AgentLevelConfig entity;
        if (dto.getId() != null) {
            entity = levelMapper.selectById(dto.getId());
            if (entity == null) {
                throw new BizException(ResultCodeEnum.PARAM_ERROR, "等级不存在");
            }
        } else {
            entity = new AgentLevelConfig();
            entity.setId(snowflakeIdGenerator.nextId());
            entity.setCreateTime(LocalDateTime.now());
        }
        entity.setLevelCode(dto.getLevelCode().trim());
        entity.setLevelName(dto.getLevelName().trim());
        entity.setLevelRank(dto.getLevelRank() == null ? 0 : dto.getLevelRank());
        entity.setSportsRate(dto.getSportsRate());
        entity.setLotteryRate(dto.getLotteryRate());
        entity.setLiveRate(dto.getLiveRate());
        entity.setSlotRate(dto.getSlotRate());
        entity.setChessRate(dto.getChessRate());
        entity.setStatus(StringUtils.hasText(dto.getStatus()) ? dto.getStatus() : "ENABLED");
        entity.setSortOrder(dto.getSortOrder() == null ? 0 : dto.getSortOrder());
        entity.setRemark(dto.getRemark() == null ? "" : dto.getRemark());
        entity.setUpdateTime(LocalDateTime.now());
        if (dto.getId() != null) {
            levelMapper.updateById(entity);
        } else {
            levelMapper.insert(entity);
        }
        return toLevelVO(entity);
    }

    @Override
    @Transactional
    public void deleteLevel(Long id) {
        levelMapper.deleteById(id);
    }

    @Override
    public AgentCommissionConfigVO getActiveConfig() {
        AgentCommissionConfigEntity config = resolveConfig();
        return toConfigVO(config);
    }

    @Override
    @Transactional
    public AgentCommissionConfigVO saveConfig(AgentCommissionConfigSaveDTO dto) {
        AgentCommissionConfigEntity entity;
        if (dto.getId() != null) {
            entity = configMapper.selectById(dto.getId());
            if (entity == null) {
                throw new BizException(ResultCodeEnum.PARAM_ERROR, "配置不存在");
            }
        } else {
            entity = new AgentCommissionConfigEntity();
            entity.setId(snowflakeIdGenerator.nextId());
            entity.setCreateTime(LocalDateTime.now());
        }
        entity.setConfigName(dto.getConfigName() == null ? "默认佣金规则" : dto.getConfigName());
        entity.setCalcMode(StringUtils.hasText(dto.getCalcMode()) ? dto.getCalcMode() : CommissionCalcMode.VALID_BET.getCode());
        entity.setValidBetWeight(dto.getValidBetWeight() == null ? BigDecimal.ONE : dto.getValidBetWeight());
        entity.setNetLossWeight(dto.getNetLossWeight() == null ? BigDecimal.ONE : dto.getNetLossWeight());
        entity.setSettleCycle(StringUtils.hasText(dto.getSettleCycle()) ? dto.getSettleCycle() : CommissionSettleCycle.DAILY.getCode());
        entity.setMaxAgentLevels(dto.getMaxAgentLevels() == null ? 3 : dto.getMaxAgentLevels());
        entity.setAutoIssueEnabled(Boolean.TRUE.equals(dto.getAutoIssueEnabled()) ? 1 : 0);
        entity.setStatus(StringUtils.hasText(dto.getStatus()) ? dto.getStatus() : "ENABLED");
        if (StringUtils.hasText(dto.getEffectiveTime())) {
            entity.setEffectiveTime(LocalDateTime.parse(dto.getEffectiveTime(), DT_FMT));
        }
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
    public AgentTeamReportVO getTeamReport(Long userId) {
        AgentInfo agent = agentInfoMapper.selectByUserId(userId);
        if (agent == null) {
            AgentRelation relation = agentRelationMapper.selectByUserId(userId);
            if (relation == null) {
                return emptyTeamReport();
            }
            agent = agentInfoMapper.selectById(relation.getAgentId());
        }
        if (agent == null) {
            return emptyTeamReport();
        }
        refreshTeamStatistics(agent.getId());
        AgentTeamStatisticsEntity stats = teamStatsMapper.selectOne(new LambdaQueryWrapper<AgentTeamStatisticsEntity>()
                .eq(AgentTeamStatisticsEntity::getAgentId, agent.getId())
                .eq(AgentTeamStatisticsEntity::getStatDate, LocalDate.now()));
        List<TeamMemberVO> team = agentService.getTeam(userId);
        List<AgentTeamMemberVO> members = team.stream().limit(50).map(m -> AgentTeamMemberVO.builder()
                .userId(m.getUserId())
                .username(m.getUsername())
                .level(m.getLevel())
                .levelDesc(m.getLevelDesc())
                .bindAt(m.getBindAt())
                .build()).collect(Collectors.toList());

        if (stats == null) {
            return AgentTeamReportVO.builder()
                    .directCount(countDirect(team))
                    .teamCount(agent.getTeamCount() == null ? team.size() : agent.getTeamCount())
                    .todayNew(countTodayNew(team))
                    .activeCount(0)
                    .totalRecharge(BigDecimal.ZERO)
                    .totalWithdraw(BigDecimal.ZERO)
                    .totalBet(agent.getTotalBetAmount())
                    .totalWinLoss(BigDecimal.ZERO)
                    .totalCommission(agent.getTotalCommission())
                    .pendingCommission(sumPending(agent.getId()))
                    .members(members)
                    .build();
        }
        return AgentTeamReportVO.builder()
                .directCount(stats.getDirectCount())
                .teamCount(stats.getTeamCount())
                .todayNew(stats.getTodayNew())
                .activeCount(stats.getActiveCount())
                .totalRecharge(stats.getTotalRecharge())
                .totalWithdraw(stats.getTotalWithdraw())
                .totalBet(stats.getTotalBet())
                .totalWinLoss(stats.getTotalWinLoss())
                .totalCommission(stats.getTotalCommission())
                .pendingCommission(stats.getPendingCommission())
                .members(members)
                .build();
    }

    @Override
    @Transactional
    public void refreshTeamStatistics(Long agentId) {
        AgentInfo agent = agentInfoMapper.selectById(agentId);
        if (agent == null) {
            return;
        }
        LocalDate today = LocalDate.now();
        List<Long> teamUserIds = listTeamUserIds(agent);
        BigDecimal recharge = sumRecharge(teamUserIds);
        BigDecimal withdraw = sumWithdraw(teamUserIds);
        BigDecimal pending = sumPending(agentId);

        AgentTeamStatisticsEntity stats = teamStatsMapper.selectOne(new LambdaQueryWrapper<AgentTeamStatisticsEntity>()
                .eq(AgentTeamStatisticsEntity::getAgentId, agentId)
                .eq(AgentTeamStatisticsEntity::getStatDate, today));
        if (stats == null) {
            stats = new AgentTeamStatisticsEntity();
            stats.setId(snowflakeIdGenerator.nextId());
            stats.setAgentId(agentId);
            stats.setUserId(agent.getUserId());
            stats.setStatDate(today);
            stats.setCreateTime(LocalDateTime.now());
        }
        List<TeamMemberVO> team = agentService.getTeam(agent.getUserId());
        stats.setDirectCount(countDirect(team));
        stats.setTeamCount(agent.getTeamCount() == null ? team.size() : agent.getTeamCount());
        stats.setTodayNew(countTodayNew(team));
        stats.setActiveCount(countActive(teamUserIds, today));
        stats.setTotalRecharge(recharge);
        stats.setTotalWithdraw(withdraw);
        stats.setTotalBet(agent.getTotalBetAmount() == null ? BigDecimal.ZERO : agent.getTotalBetAmount());
        stats.setTotalWinLoss(sumWinLoss(teamUserIds, today));
        stats.setTotalCommission(agent.getTotalCommission() == null ? BigDecimal.ZERO : agent.getTotalCommission());
        stats.setPendingCommission(pending);
        stats.setUpdateTime(LocalDateTime.now());
        if (teamStatsMapper.selectById(stats.getId()) == null) {
            teamStatsMapper.insert(stats);
        } else {
            teamStatsMapper.updateById(stats);
        }
    }

    @Override
    @Transactional
    public int runPeriodSettlement(String settleCycle) {
        AgentCommissionConfigEntity config = resolveConfig();
        if (!"ENABLED".equals(config.getStatus())) {
            return 0;
        }
        String period = resolvePeriod(settleCycle == null ? config.getSettleCycle() : settleCycle);
        List<AgentInfo> agents = agentInfoMapper.selectList(new LambdaQueryWrapper<AgentInfo>()
                .gt(AgentInfo::getLevel, AgentLevel.MASTER.getCode())
                .eq(AgentInfo::getStatus, 1));
        int created = 0;
        for (AgentInfo agent : agents) {
            if (hasOpenRisk(agent.getId())) {
                continue;
            }
            if (recordMapper.selectCount(new LambdaQueryWrapper<AgentCommissionRecordEntity>()
                    .eq(AgentCommissionRecordEntity::getAgentId, agent.getId())
                    .eq(AgentCommissionRecordEntity::getSettlePeriod, period)
                    .eq(AgentCommissionRecordEntity::getGameCategory, "ALL")) > 0) {
                continue;
            }
            AgentLevelConfig level = resolveLevel(agent.getAgentLevel());
            BigDecimal validBet = sumLegacyBet(agent.getId(), period);
            BigDecimal netLoss = sumLegacyNetLoss(agent.getId(), period);
            BigDecimal rate = avgRate(level);
            BigDecimal amount = calcCommission(config, rate, validBet, netLoss);
            if (amount.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            User user = userMapper.selectById(agent.getUserId());
            String recordNo = "ACR" + snowflakeIdGenerator.nextId();
            AgentCommissionRecordEntity record = new AgentCommissionRecordEntity();
            record.setId(snowflakeIdGenerator.nextId());
            record.setRecordNo(recordNo);
            record.setAgentId(agent.getId());
            record.setUserId(agent.getUserId());
            record.setUsername(user == null ? "" : user.getUsername());
            record.setLevelCode(level == null ? "NORMAL" : level.getLevelCode());
            record.setSettlePeriod(period);
            record.setSettleCycle(config.getSettleCycle());
            record.setGameCategory("ALL");
            record.setValidBetAmount(validBet);
            record.setNetLossAmount(netLoss);
            record.setCommissionRate(rate);
            record.setCommissionAmount(amount);
            record.setCalcMode(config.getCalcMode());
            record.setStatus(AgentCommissionStatus.PENDING_AUDIT.getCode());
            record.setApplyTime(LocalDateTime.now());
            record.setCreateTime(LocalDateTime.now());
            record.setUpdateTime(LocalDateTime.now());
            recordMapper.insert(record);

            AgentCommissionAuditEntity audit = new AgentCommissionAuditEntity();
            audit.setId(snowflakeIdGenerator.nextId());
            audit.setRecordId(record.getId());
            audit.setRecordNo(recordNo);
            audit.setAgentId(agent.getId());
            audit.setUsername(record.getUsername());
            audit.setLevelCode(record.getLevelCode());
            audit.setSettlePeriod(period);
            audit.setCommissionAmount(amount);
            audit.setAuditStatus(AgentCommissionStatus.PENDING_AUDIT.getCode());
            audit.setCreateTime(LocalDateTime.now());
            audit.setUpdateTime(LocalDateTime.now());
            auditMapper.insert(audit);
            created++;
        }
        return created;
    }

    @Override
    public PageResult<AgentCommissionAuditVO> listAudits(AgentCommissionAuditQueryDTO query) {
        Page<AgentCommissionAuditEntity> page = auditMapper.selectPage(
                new Page<>(query.resolvePage(), query.resolveSize()), buildAuditWrapper(query));
        List<AgentCommissionAuditVO> records = page.getRecords().stream()
                .map(this::toAuditVO).collect(Collectors.toList());
        return PageResult.of(page.getTotal(), records);
    }

    @Override
    @Transactional
    public void approveAudit(Long id, Long operatorId, String operatorName) {
        AgentCommissionAuditEntity audit = requireAudit(id);
        if (!AgentCommissionStatus.PENDING_AUDIT.getCode().equals(audit.getAuditStatus())) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "仅待审核记录可通过");
        }
        audit.setAuditStatus(AgentCommissionStatus.PENDING_ISSUE.getCode());
        audit.setAuditorId(operatorId);
        audit.setAuditorName(operatorName == null ? "" : operatorName);
        audit.setAuditTime(LocalDateTime.now());
        audit.setUpdateTime(LocalDateTime.now());
        auditMapper.updateById(audit);

        AgentCommissionRecordEntity record = recordMapper.selectById(audit.getRecordId());
        if (record != null) {
            record.setStatus(AgentCommissionStatus.PENDING_ISSUE.getCode());
            record.setAuditorId(operatorId);
            record.setAuditorName(operatorName == null ? "" : operatorName);
            record.setReviewTime(LocalDateTime.now());
            record.setUpdateTime(LocalDateTime.now());
            recordMapper.updateById(record);
        }
        AgentCommissionConfigEntity config = resolveConfig();
        if (config.getAutoIssueEnabled() != null && config.getAutoIssueEnabled() == 1) {
            issueSingle(audit.getId(), operatorId, operatorName == null ? "system-auto" : operatorName);
        }
    }

    @Override
    @Transactional
    public void rejectAudit(Long id, Long operatorId, String operatorName, String remark) {
        AgentCommissionAuditEntity audit = requireAudit(id);
        audit.setAuditStatus(AgentCommissionStatus.REJECTED.getCode());
        audit.setAuditorId(operatorId);
        audit.setAuditorName(operatorName == null ? "" : operatorName);
        audit.setAuditTime(LocalDateTime.now());
        audit.setRemark(remark == null ? "" : remark);
        audit.setUpdateTime(LocalDateTime.now());
        auditMapper.updateById(audit);
        AgentCommissionRecordEntity record = recordMapper.selectById(audit.getRecordId());
        if (record != null) {
            record.setStatus(AgentCommissionStatus.REJECTED.getCode());
            record.setRemark(remark == null ? "" : remark);
            record.setUpdateTime(LocalDateTime.now());
            recordMapper.updateById(record);
        }
    }

    @Override
    @Transactional
    public int batchIssue(List<Long> ids, Long operatorId, String operatorName) {
        if (ids == null || ids.isEmpty()) {
            return 0;
        }
        int issued = 0;
        for (Long id : ids) {
            if (issueSingle(id, operatorId, operatorName)) {
                issued++;
            }
        }
        return issued;
    }

    @Override
    @Transactional
    public int autoIssuePending() {
        List<AgentCommissionAuditEntity> audits = auditMapper.selectList(new LambdaQueryWrapper<AgentCommissionAuditEntity>()
                .eq(AgentCommissionAuditEntity::getAuditStatus, AgentCommissionStatus.PENDING_ISSUE.getCode()));
        AgentCommissionConfigEntity config = resolveConfig();
        if (config.getAutoIssueEnabled() == null || config.getAutoIssueEnabled() != 1) {
            return 0;
        }
        int issued = 0;
        for (AgentCommissionAuditEntity audit : audits) {
            if (issueSingle(audit.getId(), 0L, "system-scheduler")) {
                issued++;
            }
        }
        return issued;
    }

    @Override
    public PageResult<AgentCommissionRiskVO> listRisks(AgentCommissionAuditQueryDTO query) {
        LambdaQueryWrapper<AgentCommissionRiskEntity> w = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(query.getUsername())) {
            w.like(AgentCommissionRiskEntity::getUsername, query.getUsername());
        }
        if (query.getAgentId() != null) {
            w.eq(AgentCommissionRiskEntity::getAgentId, query.getAgentId());
        }
        if (StringUtils.hasText(query.getAuditStatus())) {
            w.eq(AgentCommissionRiskEntity::getStatus, query.getAuditStatus());
        }
        w.orderByDesc(AgentCommissionRiskEntity::getCreateTime);
        Page<AgentCommissionRiskEntity> page = riskMapper.selectPage(
                new Page<>(query.resolvePage(), query.resolveSize()), w);
        return PageResult.of(page.getTotal(), page.getRecords().stream().map(this::toRiskVO).collect(Collectors.toList()));
    }

    @Override
    @Transactional
    public void approveRisk(Long id, Long operatorId, String operatorName) {
        AgentCommissionRiskEntity risk = requireRisk(id);
        risk.setStatus("APPROVED");
        risk.setAuditorId(operatorId);
        risk.setAuditorName(operatorName == null ? "" : operatorName);
        risk.setReviewTime(LocalDateTime.now());
        risk.setUpdateTime(LocalDateTime.now());
        riskMapper.updateById(risk);
    }

    @Override
    @Transactional
    public void rejectRisk(Long id, Long operatorId, String operatorName, String remark) {
        AgentCommissionRiskEntity risk = requireRisk(id);
        risk.setStatus("REJECTED");
        risk.setAuditorId(operatorId);
        risk.setAuditorName(operatorName == null ? "" : operatorName);
        risk.setReviewTime(LocalDateTime.now());
        risk.setRemark(remark == null ? "" : remark);
        risk.setUpdateTime(LocalDateTime.now());
        riskMapper.updateById(risk);
    }

    @Override
    @Transactional
    public void blacklistRisk(Long id, Long operatorId, String operatorName, String remark) {
        AgentCommissionRiskEntity risk = requireRisk(id);
        risk.setStatus("BLACKLISTED");
        risk.setAuditorId(operatorId);
        risk.setAuditorName(operatorName == null ? "" : operatorName);
        risk.setReviewTime(LocalDateTime.now());
        risk.setRemark(remark == null ? "风控拉黑" : remark);
        risk.setUpdateTime(LocalDateTime.now());
        riskMapper.updateById(risk);
    }

    private boolean issueSingle(Long auditId, Long operatorId, String operatorName) {
        AgentCommissionAuditEntity audit = auditMapper.selectById(auditId);
        if (audit == null || !AgentCommissionStatus.PENDING_ISSUE.getCode().equals(audit.getAuditStatus())) {
            return false;
        }
        AgentCommissionRecordEntity record = recordMapper.selectById(audit.getRecordId());
        if (record == null) {
            return false;
        }
        LedgerCommand command = new LedgerCommand();
        command.setUserId(record.getUserId());
        command.setAccountType(AccountType.FIAT);
        command.setCurrency("CNY");
        command.setBizType(LedgerBizType.AGENT_COMMISSION);
        command.setBizOrderNo(record.getRecordNo());
        command.setAmount(record.getCommissionAmount());
        command.setRemark("代理佣金结算 " + record.getSettlePeriod());
        command.setOperatorId(operatorId);
        ledgerService.recharge(command);

        issueSupport.writeIssueLogs(record.getUserId(), record.getUsername(), record.getCommissionAmount(),
                record.getRecordNo(), operatorId, operatorName, record.getLevelCode());

        LocalDateTime now = LocalDateTime.now();
        audit.setAuditStatus(AgentCommissionStatus.ISSUED.getCode());
        audit.setIssuerId(operatorId);
        audit.setIssuerName(operatorName == null ? "" : operatorName);
        audit.setIssueTime(now);
        audit.setUpdateTime(now);
        auditMapper.updateById(audit);

        record.setStatus(AgentCommissionStatus.ISSUED.getCode());
        record.setIssueTime(now);
        record.setUpdateTime(now);
        recordMapper.updateById(record);

        AgentInfo agent = agentInfoMapper.selectById(record.getAgentId());
        if (agent != null) {
            agent.setTotalCommission(agent.getTotalCommission().add(record.getCommissionAmount()));
            agent.setUpdatedAt(now);
            agentInfoMapper.updateById(agent);
        }
        return true;
    }

    private BigDecimal calcCommission(AgentCommissionConfigEntity config, BigDecimal rate,
                                      BigDecimal validBet, BigDecimal netLoss) {
        String modeCode = config.getCalcMode() == null ? CommissionCalcMode.VALID_BET.getCode() : config.getCalcMode();
        BigDecimal betPart = validBet.multiply(rate);
        BigDecimal lossPart = netLoss.abs().multiply(rate);
        if (CommissionCalcMode.NET_LOSS.getCode().equals(modeCode)) {
            return lossPart.setScale(4, RoundingMode.HALF_UP);
        }
        if (CommissionCalcMode.MIXED.getCode().equals(modeCode)) {
            return betPart.multiply(config.getValidBetWeight())
                    .add(lossPart.multiply(config.getNetLossWeight()))
                    .setScale(4, RoundingMode.HALF_UP);
        }
        return betPart.setScale(4, RoundingMode.HALF_UP);
    }

    private BigDecimal avgRate(AgentLevelConfig level) {
        if (level == null) {
            return new BigDecimal("0.0050");
        }
        return level.getSportsRate()
                .add(level.getLotteryRate())
                .add(level.getLiveRate())
                .add(level.getSlotRate())
                .add(level.getChessRate())
                .divide(new BigDecimal("5"), 4, RoundingMode.HALF_UP);
    }

    private AgentLevelConfig resolveLevel(String levelCode) {
        if (!StringUtils.hasText(levelCode)) {
            return levelMapper.selectOne(new LambdaQueryWrapper<AgentLevelConfig>()
                    .eq(AgentLevelConfig::getLevelCode, "NORMAL"));
        }
        AgentLevelConfig level = levelMapper.selectOne(new LambdaQueryWrapper<AgentLevelConfig>()
                .eq(AgentLevelConfig::getLevelCode, levelCode));
        if (level != null) {
            return level;
        }
        if ("AGENT_LEVEL_1".equals(levelCode)) {
            return levelMapper.selectOne(new LambdaQueryWrapper<AgentLevelConfig>().eq(AgentLevelConfig::getLevelCode, "ADVANCED"));
        }
        if ("AGENT_LEVEL_2".equals(levelCode)) {
            return levelMapper.selectOne(new LambdaQueryWrapper<AgentLevelConfig>().eq(AgentLevelConfig::getLevelCode, "NORMAL"));
        }
        return levelMapper.selectOne(new LambdaQueryWrapper<AgentLevelConfig>().eq(AgentLevelConfig::getLevelCode, "NORMAL"));
    }

    private AgentCommissionConfigEntity resolveConfig() {
        AgentCommissionConfigEntity config = configMapper.selectOne(new LambdaQueryWrapper<AgentCommissionConfigEntity>()
                .eq(AgentCommissionConfigEntity::getStatus, "ENABLED")
                .orderByDesc(AgentCommissionConfigEntity::getEffectiveTime)
                .last("LIMIT 1"));
        if (config == null) {
            config = new AgentCommissionConfigEntity();
            config.setCalcMode(CommissionCalcMode.VALID_BET.getCode());
            config.setSettleCycle(CommissionSettleCycle.DAILY.getCode());
            config.setValidBetWeight(BigDecimal.ONE);
            config.setNetLossWeight(BigDecimal.ONE);
            config.setAutoIssueEnabled(0);
        }
        return config;
    }

    private String resolvePeriod(String cycle) {
        LocalDate today = LocalDate.now().minusDays(1);
        if (CommissionSettleCycle.WEEKLY.getCode().equals(cycle)) {
            WeekFields wf = WeekFields.of(Locale.getDefault());
            int week = today.get(wf.weekOfWeekBasedYear());
            return today.getYear() + "-W" + week;
        }
        if (CommissionSettleCycle.MONTHLY.getCode().equals(cycle)) {
            return today.format(DateTimeFormatter.ofPattern("yyyy-MM"));
        }
        return today.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
    }

    private BigDecimal sumLegacyBet(Long agentId, String period) {
        List<CommissionRecord> records = legacyCommissionMapper.selectList(new LambdaQueryWrapper<CommissionRecord>()
                .eq(CommissionRecord::getAgentId, agentId)
                .eq(CommissionRecord::getSettlePeriod, period));
        return records.stream().map(CommissionRecord::getBetAmount)
                .filter(a -> a != null).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal sumLegacyNetLoss(Long agentId, String period) {
        return sumLegacyBet(agentId, period).multiply(new BigDecimal("0.1"));
    }

    private BigDecimal sumPending(Long agentId) {
        List<AgentCommissionRecordEntity> records = recordMapper.selectList(new LambdaQueryWrapper<AgentCommissionRecordEntity>()
                .eq(AgentCommissionRecordEntity::getAgentId, agentId)
                .in(AgentCommissionRecordEntity::getStatus,
                        AgentCommissionStatus.PENDING_AUDIT.getCode(),
                        AgentCommissionStatus.PENDING_ISSUE.getCode()));
        return records.stream().map(AgentCommissionRecordEntity::getCommissionAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private boolean hasOpenRisk(Long agentId) {
        Long count = riskMapper.selectCount(new LambdaQueryWrapper<AgentCommissionRiskEntity>()
                .eq(AgentCommissionRiskEntity::getAgentId, agentId)
                .in(AgentCommissionRiskEntity::getStatus, "PENDING", "BLACKLISTED"));
        return count != null && count > 0;
    }

    private List<Long> listTeamUserIds(AgentInfo agent) {
        String prefix = agent.getAgentPath() + agent.getId() + "/";
        List<AgentRelation> relations = agentRelationMapper.selectByAgentPathPrefix(prefix);
        List<Long> ids = new ArrayList<>();
        for (AgentRelation r : relations) {
            ids.add(r.getUserId());
        }
        return ids;
    }

    private BigDecimal sumRecharge(List<Long> userIds) {
        if (userIds.isEmpty()) {
            return BigDecimal.ZERO;
        }
        String in = userIds.stream().map(String::valueOf).collect(Collectors.joining(","));
        BigDecimal val = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(amount),0) FROM recharge_order WHERE user_id IN (" + in + ") AND status = 2",
                BigDecimal.class);
        return val == null ? BigDecimal.ZERO : val;
    }

    private BigDecimal sumWithdraw(List<Long> userIds) {
        if (userIds.isEmpty()) {
            return BigDecimal.ZERO;
        }
        String in = userIds.stream().map(String::valueOf).collect(Collectors.joining(","));
        BigDecimal val = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(amount),0) FROM withdraw_order WHERE user_id IN (" + in + ") AND status = 2",
                BigDecimal.class);
        return val == null ? BigDecimal.ZERO : val;
    }

    private BigDecimal sumWinLoss(List<Long> userIds, LocalDate date) {
        if (userIds.isEmpty()) {
            return BigDecimal.ZERO;
        }
        String in = userIds.stream().map(String::valueOf).collect(Collectors.joining(","));
        BigDecimal val = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(win_loss_amount),0) FROM third_game_bet_order WHERE user_id IN (" + in + ") AND DATE(bet_time)=?",
                BigDecimal.class, date);
        return val == null ? BigDecimal.ZERO : val;
    }

    private int countActive(List<Long> userIds, LocalDate date) {
        if (userIds.isEmpty()) {
            return 0;
        }
        String in = userIds.stream().map(String::valueOf).collect(Collectors.joining(","));
        Integer val = jdbcTemplate.queryForObject(
                "SELECT COUNT(DISTINCT user_id) FROM third_game_bet_order WHERE user_id IN (" + in + ") AND DATE(bet_time)=?",
                Integer.class, date);
        return val == null ? 0 : val;
    }

    private int countDirect(List<TeamMemberVO> team) {
        return (int) team.stream().filter(m -> m.getLevel() != null && m.getLevel() <= 2).count();
    }

    private int countTodayNew(List<TeamMemberVO> team) {
        return (int) team.stream()
                .filter(m -> m.getBindAt() != null && m.getBindAt().toLocalDate().equals(LocalDate.now()))
                .count();
    }

    private AgentTeamReportVO emptyTeamReport() {
        return AgentTeamReportVO.builder()
                .directCount(0).teamCount(0).todayNew(0).activeCount(0)
                .totalRecharge(BigDecimal.ZERO).totalWithdraw(BigDecimal.ZERO)
                .totalBet(BigDecimal.ZERO).totalWinLoss(BigDecimal.ZERO)
                .totalCommission(BigDecimal.ZERO).pendingCommission(BigDecimal.ZERO)
                .members(List.of()).build();
    }

    private void validateLevel(AgentLevelSaveDTO dto) {
        if (dto == null || !StringUtils.hasText(dto.getLevelCode()) || !StringUtils.hasText(dto.getLevelName())) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "等级编码和名称不能为空");
        }
    }

    private AgentCommissionAuditEntity requireAudit(Long id) {
        AgentCommissionAuditEntity audit = auditMapper.selectById(id);
        if (audit == null) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "审核记录不存在");
        }
        return audit;
    }

    private AgentCommissionRiskEntity requireRisk(Long id) {
        AgentCommissionRiskEntity risk = riskMapper.selectById(id);
        if (risk == null) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "风控记录不存在");
        }
        return risk;
    }

    private LambdaQueryWrapper<AgentCommissionAuditEntity> buildAuditWrapper(AgentCommissionAuditQueryDTO query) {
        LambdaQueryWrapper<AgentCommissionAuditEntity> w = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(query.getUsername())) {
            w.like(AgentCommissionAuditEntity::getUsername, query.getUsername());
        }
        if (query.getAgentId() != null) {
            w.eq(AgentCommissionAuditEntity::getAgentId, query.getAgentId());
        }
        if (StringUtils.hasText(query.getSettlePeriod())) {
            w.eq(AgentCommissionAuditEntity::getSettlePeriod, query.getSettlePeriod());
        }
        if (StringUtils.hasText(query.getAuditStatus())) {
            w.eq(AgentCommissionAuditEntity::getAuditStatus, query.getAuditStatus());
        }
        w.orderByDesc(AgentCommissionAuditEntity::getCreateTime);
        return w;
    }

    private AgentLevelVO toLevelVO(AgentLevelConfig e) {
        return AgentLevelVO.builder()
                .id(e.getId()).levelCode(e.getLevelCode()).levelName(e.getLevelName())
                .levelRank(e.getLevelRank()).sportsRate(e.getSportsRate()).lotteryRate(e.getLotteryRate())
                .liveRate(e.getLiveRate()).slotRate(e.getSlotRate()).chessRate(e.getChessRate())
                .status(e.getStatus()).statusLabel("ENABLED".equals(e.getStatus()) ? "启用" : "停用")
                .sortOrder(e.getSortOrder()).remark(e.getRemark()).build();
    }

    private AgentCommissionConfigVO toConfigVO(AgentCommissionConfigEntity e) {
        return AgentCommissionConfigVO.builder()
                .id(e.getId()).configName(e.getConfigName()).calcMode(e.getCalcMode())
                .calcModeLabel(CommissionCalcMode.labelOf(e.getCalcMode()))
                .validBetWeight(e.getValidBetWeight()).netLossWeight(e.getNetLossWeight())
                .settleCycle(e.getSettleCycle()).settleCycleLabel(CommissionSettleCycle.labelOf(e.getSettleCycle()))
                .maxAgentLevels(e.getMaxAgentLevels())
                .autoIssueEnabled(e.getAutoIssueEnabled() != null && e.getAutoIssueEnabled() == 1)
                .status(e.getStatus()).effectiveTime(e.getEffectiveTime()).remark(e.getRemark()).build();
    }

    private AgentCommissionAuditVO toAuditVO(AgentCommissionAuditEntity e) {
        AgentCommissionRecordEntity record = recordMapper.selectById(e.getRecordId());
        return AgentCommissionAuditVO.builder()
                .id(e.getId()).recordId(e.getRecordId()).recordNo(e.getRecordNo())
                .username(e.getUsername()).agentId(e.getAgentId()).levelCode(e.getLevelCode())
                .settlePeriod(e.getSettlePeriod()).commissionAmount(e.getCommissionAmount())
                .validBetAmount(record == null ? BigDecimal.ZERO : record.getValidBetAmount())
                .netLossAmount(record == null ? BigDecimal.ZERO : record.getNetLossAmount())
                .auditStatus(e.getAuditStatus()).auditStatusLabel(AgentCommissionStatus.labelOf(e.getAuditStatus()))
                .auditorName(e.getAuditorName()).issuerName(e.getIssuerName())
                .auditTime(e.getAuditTime()).issueTime(e.getIssueTime())
                .remark(e.getRemark()).createTime(e.getCreateTime()).build();
    }

    private AgentCommissionRiskVO toRiskVO(AgentCommissionRiskEntity e) {
        return AgentCommissionRiskVO.builder()
                .id(e.getId()).agentId(e.getAgentId()).username(e.getUsername())
                .riskType(e.getRiskType()).riskTypeLabel(AgentCommissionRiskType.labelOf(e.getRiskType()))
                .riskReason(e.getRiskReason()).relatedCount(e.getRelatedCount())
                .status(e.getStatus()).statusLabel(e.getStatus())
                .auditorName(e.getAuditorName()).reviewTime(e.getReviewTime())
                .remark(e.getRemark()).createTime(e.getCreateTime()).build();
    }
}
