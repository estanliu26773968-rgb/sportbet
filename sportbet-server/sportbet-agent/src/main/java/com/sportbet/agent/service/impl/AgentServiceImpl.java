package com.sportbet.agent.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sportbet.agent.domain.dto.CommissionQueryDTO;
import com.sportbet.agent.domain.dto.InviteDTO;
import com.sportbet.agent.domain.entity.AgentInfo;
import com.sportbet.agent.domain.entity.AgentRelation;
import com.sportbet.agent.domain.entity.AgentReport;
import com.sportbet.agent.domain.entity.CommissionRecord;
import com.sportbet.agent.domain.enums.AgentLevel;
import com.sportbet.agent.domain.enums.BindSource;
import com.sportbet.agent.domain.enums.CommissionStatus;
import com.sportbet.agent.domain.model.SettledBetRow;
import com.sportbet.agent.domain.vo.AgentInfoVO;
import com.sportbet.agent.domain.vo.AgentReportVO;
import com.sportbet.agent.domain.vo.CommissionVO;
import com.sportbet.agent.domain.vo.InviteVO;
import com.sportbet.agent.domain.vo.PromotionTeamVO;
import com.sportbet.agent.domain.vo.TeamMemberVO;
import com.sportbet.agent.mapper.AgentBetOrderMapper;
import com.sportbet.agent.mapper.AgentInfoMapper;
import com.sportbet.agent.mapper.AgentRelationMapper;
import com.sportbet.agent.mapper.AgentReportMapper;
import com.sportbet.agent.mapper.CommissionRecordMapper;
import com.sportbet.agent.mq.AgentMqProducer;
import com.sportbet.agent.properties.AgentProperties;
import com.sportbet.agent.service.AgentIdempotentService;
import com.sportbet.agent.service.AgentService;
import com.sportbet.agent.util.CommissionCalculator;
import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import com.sportbet.common.result.PageResult;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.user.domain.entity.User;
import com.sportbet.user.mapper.UserMapper;
import com.sportbet.wallet.domain.dto.LedgerCommand;
import com.sportbet.wallet.domain.enums.AccountType;
import com.sportbet.wallet.domain.enums.LedgerBizType;
import com.sportbet.wallet.domain.vo.LedgerResult;
import com.sportbet.wallet.service.LedgerService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AgentServiceImpl implements AgentService {

    private static final DateTimeFormatter PERIOD_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final AgentInfoMapper agentInfoMapper;
    private final AgentRelationMapper agentRelationMapper;
    private final CommissionRecordMapper commissionRecordMapper;
    private final AgentReportMapper agentReportMapper;
    private final AgentBetOrderMapper agentBetOrderMapper;
    private final UserMapper userMapper;
    private final LedgerService ledgerService;
    private final AgentIdempotentService idempotentService;
    private final AgentMqProducer agentMqProducer;
    private final AgentProperties agentProperties;
    private final SnowflakeIdGenerator snowflakeIdGenerator;

    public AgentServiceImpl(AgentInfoMapper agentInfoMapper,
                            AgentRelationMapper agentRelationMapper,
                            CommissionRecordMapper commissionRecordMapper,
                            AgentReportMapper agentReportMapper,
                            AgentBetOrderMapper agentBetOrderMapper,
                            UserMapper userMapper,
                            LedgerService ledgerService,
                            AgentIdempotentService idempotentService,
                            AgentMqProducer agentMqProducer,
                            AgentProperties agentProperties,
                            SnowflakeIdGenerator snowflakeIdGenerator) {
        this.agentInfoMapper = agentInfoMapper;
        this.agentRelationMapper = agentRelationMapper;
        this.commissionRecordMapper = commissionRecordMapper;
        this.agentReportMapper = agentReportMapper;
        this.agentBetOrderMapper = agentBetOrderMapper;
        this.userMapper = userMapper;
        this.ledgerService = ledgerService;
        this.idempotentService = idempotentService;
        this.agentMqProducer = agentMqProducer;
        this.agentProperties = agentProperties;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
    }

    @Override
    public AgentInfoVO getAgentInfo(Long userId) {
        AgentInfo agent = requireAgent(userId);
        User user = userMapper.selectById(userId);
        return toAgentInfoVO(agent, user != null ? user.getInviteCode() : null);
    }

    @Override
    public List<TeamMemberVO> getTeam(Long userId) {
        AgentInfo agent = requireAgent(userId);
        String pathPrefix = agent.getAgentPath() + agent.getId() + "/";
        List<AgentRelation> relations = agentRelationMapper.selectByAgentPathPrefix(pathPrefix);
        List<AgentInfo> childAgents = agentInfoMapper.selectByParentAgentId(agent.getId());

        List<TeamMemberVO> team = new ArrayList<>();
        for (AgentInfo child : childAgents) {
            User user = userMapper.selectById(child.getUserId());
            team.add(TeamMemberVO.builder()
                    .userId(child.getUserId())
                    .username(user != null ? user.getUsername() : null)
                    .level(child.getLevel())
                    .levelDesc(AgentLevel.fromCode(child.getLevel()).getDesc())
                    .agentPath(child.getAgentPath())
                    .bindAt(child.getCreatedAt())
                    .build());
        }
        for (AgentRelation relation : relations) {
            if (relation.getLevel() != AgentLevel.MEMBER.getCode()) {
                continue;
            }
            User user = userMapper.selectById(relation.getUserId());
            team.add(TeamMemberVO.builder()
                    .userId(relation.getUserId())
                    .username(user != null ? user.getUsername() : null)
                    .level(relation.getLevel())
                    .levelDesc(AgentLevel.MEMBER.getDesc())
                    .agentPath(relation.getAgentPath())
                    .bindAt(relation.getCreatedAt())
                    .build());
        }
        return team;
    }

    @Override
    public AgentReportVO getReport(Long userId) {
        AgentInfo agent = requireAgent(userId);
        LocalDate today = LocalDate.now();
        AgentReport report = agentReportMapper.selectByAgentAndDate(agent.getId(), today);
        if (report == null) {
            return AgentReportVO.builder()
                    .reportDate(today)
                    .todayBetUserCount(0)
                    .todayBetAmount(BigDecimal.ZERO)
                    .todayWinLossAmount(BigDecimal.ZERO)
                    .todayCommissionAmount(BigDecimal.ZERO)
                    .totalBetUserCount(agent.getTeamCount())
                    .totalBetAmount(agent.getTotalBetAmount())
                    .totalWinLossAmount(BigDecimal.ZERO)
                    .totalCommissionAmount(agent.getTotalCommission())
                    .build();
        }
        return AgentReportVO.builder()
                .reportDate(report.getReportDate())
                .todayBetUserCount(report.getBetUserCount())
                .todayBetAmount(report.getBetAmount())
                .todayWinLossAmount(report.getWinLossAmount())
                .todayCommissionAmount(report.getCommissionAmount())
                .totalBetUserCount(report.getTotalBetUserCount())
                .totalBetAmount(report.getTotalBetAmount())
                .totalWinLossAmount(report.getTotalWinLossAmount())
                .totalCommissionAmount(report.getTotalCommissionAmount())
                .build();
    }

    @Override
    public PageResult<CommissionVO> listCommission(Long userId, CommissionQueryDTO query) {
        AgentInfo agent = requireAgent(userId);
        LambdaQueryWrapper<CommissionRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CommissionRecord::getAgentId, agent.getId());
        if (StringUtils.hasText(query.getSettlePeriod())) {
            wrapper.eq(CommissionRecord::getSettlePeriod, query.getSettlePeriod());
        }
        if (query.getStatus() != null) {
            wrapper.eq(CommissionRecord::getStatus, query.getStatus());
        }
        wrapper.orderByDesc(CommissionRecord::getCreatedAt);
        Page<CommissionRecord> page = commissionRecordMapper.selectPage(
                new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
        List<CommissionVO> records = page.getRecords().stream().map(this::toCommissionVO).collect(Collectors.toList());
        return PageResult.of(page.getTotal(), records);
    }

    @Override
    public PromotionTeamVO getPromotionTeam(Long userId) {
        User user = userMapper.selectById(userId);
        String inviteCode = user != null && StringUtils.hasText(user.getInviteCode()) ? user.getInviteCode() : "";
        String inviteLink = StringUtils.hasText(inviteCode)
                ? "https://sportbet.app/register?code=" + inviteCode
                : "";

        AgentInfo agent = agentInfoMapper.selectByUserId(userId);
        if (agent == null) {
            return PromotionTeamVO.builder()
                    .inviteCode(inviteCode)
                    .inviteLink(inviteLink)
                    .qrCodeUrl(StringUtils.hasText(inviteLink) ? inviteLink : null)
                    .directMemberCount(0)
                    .teamCount(0)
                    .todayNewMembers(0)
                    .activeMemberCount(0)
                    .totalCommission(BigDecimal.ZERO)
                    .todayCommission(BigDecimal.ZERO)
                    .directMembers(List.of())
                    .build();
        }

        List<TeamMemberVO> team = getTeam(userId);
        AgentReportVO report = getReport(userId);
        int directCount = (int) team.stream().filter(member -> member.getLevel() != null && member.getLevel() == 1).count();
        int todayNew = (int) team.stream()
                .filter(member -> member.getBindAt() != null && member.getBindAt().toLocalDate().equals(LocalDate.now()))
                .count();

        return PromotionTeamVO.builder()
                .inviteCode(inviteCode)
                .inviteLink(inviteLink)
                .qrCodeUrl(StringUtils.hasText(inviteLink) ? inviteLink : null)
                .directMemberCount(directCount)
                .teamCount(agent.getTeamCount() == null ? team.size() : agent.getTeamCount())
                .todayNewMembers(todayNew)
                .activeMemberCount(report.getTodayBetUserCount())
                .totalCommission(agent.getTotalCommission() == null ? BigDecimal.ZERO : agent.getTotalCommission())
                .todayCommission(report.getTodayCommissionAmount())
                .directMembers(team.stream().limit(20).collect(Collectors.toList()))
                .build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public InviteVO invite(Long userId, InviteDTO request) {
        if (request != null && StringUtils.hasText(request.getInviteCode())) {
            bindOnRegister(userId, request.getInviteCode());
            return InviteVO.builder()
                    .inviteCode(request.getInviteCode())
                    .message("绑定成功")
                    .build();
        }
        AgentInfo agent = agentInfoMapper.selectByUserId(userId);
        User user = userMapper.selectById(userId);
        if (agent != null && user != null) {
            return InviteVO.builder()
                    .inviteCode(user.getInviteCode())
                    .agentCode(agent.getAgentCode())
                    .agentLevel(agent.getAgentLevel())
                    .message("分享邀请码给下级注册")
                    .build();
        }
        throw new BizException(ResultCodeEnum.FORBIDDEN, "非代理用户无法生成邀请");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void bindOnRegister(Long userId, String inviteCode) {
        if (!StringUtils.hasText(inviteCode)) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "邀请码不存在");
        }
        if (agentRelationMapper.selectByUserId(userId) != null) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "重复绑定上级");
        }

        User inviter = userMapper.selectByInviteCode(inviteCode);
        if (inviter == null) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "邀请码不存在");
        }

        AgentInfo targetAgent = resolveTargetAgent(inviter);
        if (targetAgent == null) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "邀请码未关联合法代理");
        }
        validateAgentLevel(targetAgent);

        AgentRelation relation = new AgentRelation();
        relation.setUserId(userId);
        relation.setAgentId(targetAgent.getId());
        relation.setParentAgentId(targetAgent.getId());
        relation.setAgentPath(targetAgent.getAgentPath() + targetAgent.getId() + "/");
        relation.setLevel(AgentLevel.MEMBER.getCode());
        relation.setBindSource(BindSource.INVITE.getCode());
        relation.setStatus(1);
        relation.setCreatedAt(LocalDateTime.now());
        relation.setUpdatedAt(LocalDateTime.now());
        try {
            agentRelationMapper.insert(relation);
        } catch (DuplicateKeyException ex) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "重复绑定上级");
        }

        User user = userMapper.selectById(userId);
        if (user != null) {
            user.setAgentId(targetAgent.getId());
            user.setInviterId(inviter.getId());
            user.setUpdatedAt(LocalDateTime.now());
            userMapper.updateById(user);
        }

        AgentInfo lockedAgent = agentInfoMapper.selectByIdForUpdate(targetAgent.getId());
        lockedAgent.setTeamCount((lockedAgent.getTeamCount() == null ? 0 : lockedAgent.getTeamCount()) + 1);
        lockedAgent.setUpdatedAt(LocalDateTime.now());
        agentInfoMapper.updateById(lockedAgent);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void processSportsbookSettlement(Long matchId) {
        if (idempotentService.isMatchProcessed(matchId)) {
            return;
        }
        List<SettledBetRow> orders = agentBetOrderMapper.selectSettledByMatchId(matchId);
        if (orders.isEmpty()) {
            idempotentService.markMatchProcessed(matchId);
            return;
        }

        String settlePeriod = LocalDate.now().format(PERIOD_FMT);
        Set<Long> touchedAgents = new HashSet<>();
        for (SettledBetRow row : orders) {
            accrueCommission(row, settlePeriod, touchedAgents);
        }
        idempotentService.markMatchProcessed(matchId);
        for (Long agentId : touchedAgents) {
            agentMqProducer.publishReport(agentId);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void settleCommission(String commissionNo) {
        if (idempotentService.isCommissionProcessed(commissionNo)) {
            return;
        }
        CommissionRecord record = commissionRecordMapper.selectByCommissionNo(commissionNo);
        if (record == null) {
            return;
        }
        if (record.getStatus() == CommissionStatus.SETTLED.getCode()) {
            idempotentService.markCommissionProcessed(commissionNo);
            return;
        }

        LedgerCommand command = new LedgerCommand();
        command.setIdempotentKey("AGENT:COMM:" + commissionNo);
        command.setUserId(resolveAgentUserId(record.getAgentId()));
        command.setAccountType(AccountType.FIAT);
        command.setCurrency("CNY");
        command.setBizType(LedgerBizType.AGENT_COMMISSION);
        command.setBizOrderNo(commissionNo);
        command.setAmount(record.getCommissionAmount());
        command.setRemark("代理佣金入账");

        LedgerResult result = ledgerService.recharge(command);

        record.setStatus(CommissionStatus.SETTLED.getCode());
        record.setLedgerId(result.getLedgerId());
        record.setSettledAt(LocalDateTime.now());
        commissionRecordMapper.updateById(record);

        AgentInfo agent = agentInfoMapper.selectByIdForUpdate(record.getAgentId());
        if (agent != null) {
            agent.setTotalCommission(agent.getTotalCommission().add(record.getCommissionAmount()));
            agent.setUpdatedAt(LocalDateTime.now());
            agentInfoMapper.updateById(agent);
        }

        idempotentService.markCommissionProcessed(commissionNo);
    }

    private void accrueCommission(SettledBetRow row, String settlePeriod, Set<Long> touchedAgents) {
        AgentRelation relation = agentRelationMapper.selectByUserId(row.getUserId());
        if (relation == null) {
            return;
        }
        AgentInfo directAgent = agentInfoMapper.selectById(relation.getAgentId());
        if (directAgent == null) {
            return;
        }
        AgentInfo parentAgent = directAgent.getParentAgentId() == null
                ? null : agentInfoMapper.selectById(directAgent.getParentAgentId());

        List<CommissionCalculator.CommissionItem> items =
                CommissionCalculator.calculate(directAgent, parentAgent, row.getTotalStake());
        BigDecimal winLoss = row.getActualWin() == null ? BigDecimal.ZERO : row.getActualWin().subtract(row.getTotalStake());

        for (CommissionCalculator.CommissionItem item : items) {
            if (commissionRecordMapper.selectBySourceAndAgent(row.getOrderNo(), item.getAgentId()) != null) {
                continue;
            }
            CommissionRecord record = new CommissionRecord();
            record.setCommissionNo("CM" + snowflakeIdGenerator.nextId());
            record.setAgentId(item.getAgentId());
            record.setUserId(row.getUserId());
            record.setSourceOrderNo(row.getOrderNo());
            record.setBetAmount(row.getTotalStake());
            record.setCommissionRate(item.getRate());
            record.setCommissionAmount(item.getAmount());
            record.setSettlePeriod(settlePeriod);
            record.setStatus(CommissionStatus.PENDING.getCode());
            record.setCreatedAt(LocalDateTime.now());
            try {
                commissionRecordMapper.insert(record);
            } catch (DuplicateKeyException ignored) {
                continue;
            }

            updateAgentStats(item.getAgentId(), row.getUserId(), row.getTotalStake(), winLoss, item.getAmount());
            touchedAgents.add(item.getAgentId());

            if (agentProperties.isCommissionSettleImmediate()) {
                agentMqProducer.publishCommission(record.getCommissionNo(), item.getAgentId());
            }
        }
    }

    private void updateAgentStats(Long agentId, Long userId, BigDecimal betAmount,
                                  BigDecimal winLoss, BigDecimal commissionAmount) {
        AgentInfo agent = agentInfoMapper.selectByIdForUpdate(agentId);
        if (agent == null) {
            return;
        }
        agent.setTotalBetAmount(agent.getTotalBetAmount().add(betAmount));
        agent.setUpdatedAt(LocalDateTime.now());
        agentInfoMapper.updateById(agent);

        LocalDate today = LocalDate.now();
        AgentReport report = agentReportMapper.selectByAgentAndDateForUpdate(agentId, today);
        if (report == null) {
            report = new AgentReport();
            report.setAgentId(agentId);
            report.setReportDate(today);
            report.setBetUserCount(1);
            report.setBetAmount(betAmount);
            report.setWinLossAmount(winLoss);
            report.setCommissionAmount(commissionAmount);
            report.setTotalBetUserCount(agent.getTeamCount());
            report.setTotalBetAmount(agent.getTotalBetAmount());
            report.setTotalWinLossAmount(winLoss);
            report.setTotalCommissionAmount(agent.getTotalCommission().add(commissionAmount));
            report.setCreatedAt(LocalDateTime.now());
            report.setUpdatedAt(LocalDateTime.now());
            try {
                agentReportMapper.insert(report);
            } catch (DuplicateKeyException ex) {
                report = agentReportMapper.selectByAgentAndDateForUpdate(agentId, today);
                mergeReport(report, betAmount, winLoss, commissionAmount, agent);
                agentReportMapper.updateById(report);
            }
        } else {
            mergeReport(report, betAmount, winLoss, commissionAmount, agent);
            agentReportMapper.updateById(report);
        }
    }

    private void mergeReport(AgentReport report, BigDecimal betAmount, BigDecimal winLoss,
                             BigDecimal commissionAmount, AgentInfo agent) {
        report.setBetUserCount(report.getBetUserCount() + 1);
        report.setBetAmount(report.getBetAmount().add(betAmount));
        report.setWinLossAmount(report.getWinLossAmount().add(winLoss));
        report.setCommissionAmount(report.getCommissionAmount().add(commissionAmount));
        report.setTotalBetUserCount(agent.getTeamCount());
        report.setTotalBetAmount(agent.getTotalBetAmount());
        report.setTotalWinLossAmount(report.getTotalWinLossAmount().add(winLoss));
        report.setTotalCommissionAmount(agent.getTotalCommission().add(commissionAmount));
        report.setUpdatedAt(LocalDateTime.now());
    }

    private AgentInfo resolveTargetAgent(User inviter) {
        AgentInfo inviterAgent = agentInfoMapper.selectByUserId(inviter.getId());
        if (inviterAgent != null) {
            return inviterAgent;
        }
        AgentRelation inviterRelation = agentRelationMapper.selectByUserId(inviter.getId());
        if (inviterRelation == null) {
            return null;
        }
        return agentInfoMapper.selectById(inviterRelation.getAgentId());
    }

    private void validateAgentLevel(AgentInfo agent) {
        if (agent.getLevel() == null || agent.getLevel() == AgentLevel.MASTER.getCode()) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "代理层级异常");
        }
    }

    private AgentInfo requireAgent(Long userId) {
        AgentInfo agent = agentInfoMapper.selectByUserId(userId);
        if (agent == null) {
            throw new BizException(ResultCodeEnum.FORBIDDEN, "非代理用户");
        }
        return agent;
    }

    private Long resolveAgentUserId(Long agentId) {
        AgentInfo agent = agentInfoMapper.selectById(agentId);
        if (agent == null || agent.getUserId() == null || agent.getUserId() == 0L) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "代理用户不存在");
        }
        return agent.getUserId();
    }

    private AgentInfoVO toAgentInfoVO(AgentInfo agent, String inviteCode) {
        AgentLevel level = AgentLevel.fromCode(agent.getLevel());
        return AgentInfoVO.builder()
                .agentId(agent.getId())
                .userId(agent.getUserId())
                .agentCode(agent.getAgentCode())
                .agentLevel(agent.getAgentLevel())
                .agentLevelDesc(level.getDesc())
                .parentAgentId(agent.getParentAgentId())
                .agentPath(agent.getAgentPath())
                .inviteCode(inviteCode)
                .commissionRate(agent.getCommissionRate())
                .teamCount(agent.getTeamCount())
                .totalBetAmount(agent.getTotalBetAmount())
                .totalCommission(agent.getTotalCommission())
                .build();
    }

    private CommissionVO toCommissionVO(CommissionRecord record) {
        CommissionStatus status = record.getStatus() == CommissionStatus.SETTLED.getCode()
                ? CommissionStatus.SETTLED : CommissionStatus.PENDING;
        return CommissionVO.builder()
                .commissionNo(record.getCommissionNo())
                .userId(record.getUserId())
                .sourceOrderNo(record.getSourceOrderNo())
                .betAmount(record.getBetAmount())
                .commissionRate(record.getCommissionRate())
                .commissionAmount(record.getCommissionAmount())
                .settlePeriod(record.getSettlePeriod())
                .status(record.getStatus())
                .statusDesc(status.getDesc())
                .createdAt(record.getCreatedAt())
                .settledAt(record.getSettledAt())
                .build();
    }
}
