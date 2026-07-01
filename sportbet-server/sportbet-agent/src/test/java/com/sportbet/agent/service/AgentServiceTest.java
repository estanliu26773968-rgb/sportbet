package com.sportbet.agent.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sportbet.agent.domain.dto.CommissionQueryDTO;
import com.sportbet.agent.domain.dto.InviteDTO;
import com.sportbet.agent.domain.entity.AgentInfo;
import com.sportbet.agent.domain.entity.AgentRelation;
import com.sportbet.agent.domain.entity.AgentReport;
import com.sportbet.agent.domain.entity.CommissionRecord;
import com.sportbet.agent.domain.enums.AgentLevel;
import com.sportbet.agent.domain.enums.CommissionStatus;
import com.sportbet.agent.domain.model.SettledBetRow;
import com.sportbet.agent.mapper.AgentBetOrderMapper;
import com.sportbet.agent.mapper.AgentInfoMapper;
import com.sportbet.agent.mapper.AgentRelationMapper;
import com.sportbet.agent.mapper.AgentReportMapper;
import com.sportbet.agent.mapper.CommissionRecordMapper;
import com.sportbet.agent.mq.AgentMqProducer;
import com.sportbet.agent.properties.AgentProperties;
import com.sportbet.agent.service.impl.AgentServiceImpl;
import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.user.domain.entity.User;
import com.sportbet.user.mapper.UserMapper;
import com.sportbet.wallet.domain.dto.LedgerCommand;
import com.sportbet.wallet.domain.enums.LedgerBizType;
import com.sportbet.wallet.domain.vo.LedgerResult;
import com.sportbet.wallet.service.LedgerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.dao.DuplicateKeyException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AgentServiceTest {

    private static final Long USER_ID = 3001L;
    private static final Long AGENT_USER_ID = 90002L;
    private static final Long L1_AGENT_ID = 10001L;
    private static final Long L2_AGENT_ID = 10002L;

    @Mock
    private AgentInfoMapper agentInfoMapper;
    @Mock
    private AgentRelationMapper agentRelationMapper;
    @Mock
    private CommissionRecordMapper commissionRecordMapper;
    @Mock
    private AgentReportMapper agentReportMapper;
    @Mock
    private AgentBetOrderMapper agentBetOrderMapper;
    @Mock
    private UserMapper userMapper;
    @Mock
    private LedgerService ledgerService;
    @Mock
    private AgentIdempotentService idempotentService;
    @Mock
    private AgentMqProducer agentMqProducer;
    @Mock
    private SnowflakeIdGenerator snowflakeIdGenerator;

    private AgentServiceImpl agentService;
    private AgentProperties properties;
    private AgentInfo l2Agent;
    private AgentInfo l1Agent;

    @BeforeEach
    void setUp() {
        properties = new AgentProperties();
        properties.setCommissionSettleImmediate(true);
        agentService = new AgentServiceImpl(
                agentInfoMapper, agentRelationMapper, commissionRecordMapper, agentReportMapper,
                agentBetOrderMapper, userMapper, ledgerService, idempotentService,
                agentMqProducer, properties, snowflakeIdGenerator);

        l1Agent = buildAgent(L1_AGENT_ID, 90001L, AgentLevel.AGENT_L1.getCode(), 1L, "/1/10001/", new BigDecimal("0.0500"));
        l2Agent = buildAgent(L2_AGENT_ID, AGENT_USER_ID, AgentLevel.AGENT_L2.getCode(), L1_AGENT_ID, "/1/10001/10002/", new BigDecimal("0.0200"));

        when(snowflakeIdGenerator.nextId()).thenReturn(80001L, 80002L);
        when(ledgerService.recharge(any(LedgerCommand.class))).thenReturn(
                LedgerResult.builder().success(true).ledgerId(6001L).build());
    }

    @Test
    void bindOnRegister_byAgentInvite_success() {
        User inviter = buildUser(AGENT_USER_ID, "INVITE01");
        User newUser = buildUser(USER_ID, "NEW001");
        when(userMapper.selectByInviteCode("INVITE01")).thenReturn(inviter);
        when(agentRelationMapper.selectByUserId(USER_ID)).thenReturn(null);
        when(agentInfoMapper.selectByUserId(AGENT_USER_ID)).thenReturn(l2Agent);
        when(userMapper.selectById(USER_ID)).thenReturn(newUser);
        when(agentInfoMapper.selectByIdForUpdate(L2_AGENT_ID)).thenReturn(l2Agent);
        doAnswer(inv -> 1).when(agentRelationMapper).insert(any(AgentRelation.class));

        agentService.bindOnRegister(USER_ID, "INVITE01");

        verify(agentRelationMapper).insert(any(AgentRelation.class));
        verify(userMapper).updateById(any(User.class));
        assertEquals(L2_AGENT_ID, newUser.getAgentId());
    }

    @Test
    void bindOnRegister_inviteNotFound() {
        when(agentRelationMapper.selectByUserId(USER_ID)).thenReturn(null);
        when(userMapper.selectByInviteCode("BAD")).thenReturn(null);

        BizException ex = assertThrows(BizException.class, () -> agentService.bindOnRegister(USER_ID, "BAD"));
        assertEquals(ResultCodeEnum.PARAM_ERROR.getCode(), ex.getCode());
    }

    @Test
    void bindOnRegister_duplicateBind() {
        when(agentRelationMapper.selectByUserId(USER_ID)).thenReturn(new AgentRelation());

        assertThrows(BizException.class, () -> agentService.bindOnRegister(USER_ID, "INVITE01"));
    }

    @Test
    void processSportsbookSettlement_commissionAccrued() {
        SettledBetRow row = new SettledBetRow();
        row.setOrderNo("BO001");
        row.setUserId(USER_ID);
        row.setTotalStake(new BigDecimal("100.0000"));
        row.setActualWin(new BigDecimal("200.0000"));

        AgentRelation relation = buildRelation(USER_ID, L2_AGENT_ID, L1_AGENT_ID);
        when(idempotentService.isMatchProcessed(5001L)).thenReturn(false);
        when(agentBetOrderMapper.selectSettledByMatchId(5001L)).thenReturn(List.of(row));
        when(agentRelationMapper.selectByUserId(USER_ID)).thenReturn(relation);
        when(agentInfoMapper.selectById(L2_AGENT_ID)).thenReturn(l2Agent);
        when(agentInfoMapper.selectById(L1_AGENT_ID)).thenReturn(l1Agent);
        when(commissionRecordMapper.selectBySourceAndAgent("BO001", L2_AGENT_ID)).thenReturn(null);
        when(commissionRecordMapper.selectBySourceAndAgent("BO001", L1_AGENT_ID)).thenReturn(null);
        when(agentInfoMapper.selectByIdForUpdate(any())).thenReturn(l2Agent, l1Agent);
        when(agentReportMapper.selectByAgentAndDateForUpdate(any(), any(LocalDate.class))).thenReturn(null);
        doAnswer(inv -> 1).when(commissionRecordMapper).insert(any(CommissionRecord.class));
        doAnswer(inv -> 1).when(agentReportMapper).insert(any(AgentReport.class));

        agentService.processSportsbookSettlement(5001L);

        verify(commissionRecordMapper, times(2)).insert(any(CommissionRecord.class));
        verify(agentMqProducer, times(2)).publishCommission(any(), any());
    }

    @Test
    void getAgentInfo_success() {
        User agentUser = buildUser(AGENT_USER_ID, "INVITE01");
        when(agentInfoMapper.selectByUserId(AGENT_USER_ID)).thenReturn(l2Agent);
        when(userMapper.selectById(AGENT_USER_ID)).thenReturn(agentUser);

        var result = agentService.getAgentInfo(AGENT_USER_ID);

        assertEquals(L2_AGENT_ID, result.getAgentId());
        assertEquals("INVITE01", result.getInviteCode());
        assertEquals(AgentLevel.AGENT_L2.getDesc(), result.getAgentLevelDesc());
    }

    @Test
    void getAgentInfo_notAgent() {
        when(agentInfoMapper.selectByUserId(USER_ID)).thenReturn(null);
        assertThrows(BizException.class, () -> agentService.getAgentInfo(USER_ID));
    }

    @Test
    void getTeam_success() {
        AgentInfo childAgent = buildAgent(10003L, 90003L, AgentLevel.AGENT_L2.getCode(),
                L2_AGENT_ID, "/1/10001/10002/10003/", new BigDecimal("0.0100"));
        AgentRelation member = buildRelation(USER_ID, L2_AGENT_ID, L2_AGENT_ID);
        User childUser = buildUser(90003L, "CHILD01");
        User memberUser = buildUser(USER_ID, "MEMBER01");

        when(agentInfoMapper.selectByUserId(AGENT_USER_ID)).thenReturn(l2Agent);
        when(agentInfoMapper.selectByParentAgentId(L2_AGENT_ID)).thenReturn(List.of(childAgent));
        when(agentRelationMapper.selectByAgentPathPrefix("/1/10001/10002/10002/"))
                .thenReturn(List.of(member));
        when(userMapper.selectById(90003L)).thenReturn(childUser);
        when(userMapper.selectById(USER_ID)).thenReturn(memberUser);

        var team = agentService.getTeam(AGENT_USER_ID);

        assertEquals(2, team.size());
        assertTrue(team.stream().anyMatch(m -> m.getUserId().equals(90003L)));
        assertTrue(team.stream().anyMatch(m -> m.getUserId().equals(USER_ID)));
    }

    @Test
    void getReport_noReportToday() {
        l2Agent.setTeamCount(5);
        l2Agent.setTotalBetAmount(new BigDecimal("500.0000"));
        l2Agent.setTotalCommission(new BigDecimal("10.0000"));
        when(agentInfoMapper.selectByUserId(AGENT_USER_ID)).thenReturn(l2Agent);
        when(agentReportMapper.selectByAgentAndDate(L2_AGENT_ID, LocalDate.now())).thenReturn(null);

        var result = agentService.getReport(AGENT_USER_ID);

        assertEquals(0, result.getTodayBetUserCount());
        assertEquals(5, result.getTotalBetUserCount());
        assertEquals(new BigDecimal("500.0000"), result.getTotalBetAmount());
    }

    @Test
    void invite_shareInviteCode() {
        User agentUser = buildUser(AGENT_USER_ID, "INVITE01");
        when(agentInfoMapper.selectByUserId(AGENT_USER_ID)).thenReturn(l2Agent);
        when(userMapper.selectById(AGENT_USER_ID)).thenReturn(agentUser);

        var result = agentService.invite(AGENT_USER_ID, new InviteDTO());

        assertEquals("INVITE01", result.getInviteCode());
        assertEquals("分享邀请码给下级注册", result.getMessage());
    }

    @Test
    void bindOnRegister_emptyInviteCode() {
        BizException ex = assertThrows(BizException.class, () -> agentService.bindOnRegister(USER_ID, ""));
        assertEquals(ResultCodeEnum.PARAM_ERROR.getCode(), ex.getCode());
    }

    @Test
    void bindOnRegister_agentLevelAnomaly() {
        User inviter = buildUser(1L, "MASTER01");
        AgentInfo master = buildAgent(1L, 0L, AgentLevel.MASTER.getCode(), null, "/1/", BigDecimal.ZERO);
        when(agentRelationMapper.selectByUserId(USER_ID)).thenReturn(null);
        when(userMapper.selectByInviteCode("MASTER01")).thenReturn(inviter);
        when(agentInfoMapper.selectByUserId(1L)).thenReturn(master);

        BizException ex = assertThrows(BizException.class, () -> agentService.bindOnRegister(USER_ID, "MASTER01"));
        assertEquals(ResultCodeEnum.PARAM_ERROR.getCode(), ex.getCode());
    }

    @Test
    void bindOnRegister_memberInviterResolvesParentAgent() {
        Long memberInviterId = 4001L;
        User inviter = buildUser(memberInviterId, "MEMINV");
        AgentRelation inviterRelation = buildRelation(memberInviterId, L2_AGENT_ID, L1_AGENT_ID);
        User newUser = buildUser(USER_ID, "NEW001");

        when(agentRelationMapper.selectByUserId(USER_ID)).thenReturn(null);
        when(userMapper.selectByInviteCode("MEMINV")).thenReturn(inviter);
        when(agentInfoMapper.selectByUserId(memberInviterId)).thenReturn(null);
        when(agentRelationMapper.selectByUserId(memberInviterId)).thenReturn(inviterRelation);
        when(agentInfoMapper.selectById(L2_AGENT_ID)).thenReturn(l2Agent);
        when(userMapper.selectById(USER_ID)).thenReturn(newUser);
        when(agentInfoMapper.selectByIdForUpdate(L2_AGENT_ID)).thenReturn(l2Agent);
        doAnswer(inv -> 1).when(agentRelationMapper).insert(any(AgentRelation.class));

        agentService.bindOnRegister(USER_ID, "MEMINV");

        verify(agentRelationMapper).insert(any(AgentRelation.class));
        assertEquals(L2_AGENT_ID, newUser.getAgentId());
    }

    @Test
    void processSportsbookSettlement_duplicateMatchSkipped() {
        when(idempotentService.isMatchProcessed(5002L)).thenReturn(true);

        agentService.processSportsbookSettlement(5002L);

        verify(agentBetOrderMapper, never()).selectSettledByMatchId(any());
    }

    @Test
    void processSportsbookSettlement_noOrders() {
        when(idempotentService.isMatchProcessed(5003L)).thenReturn(false);
        when(agentBetOrderMapper.selectSettledByMatchId(5003L)).thenReturn(Collections.emptyList());

        agentService.processSportsbookSettlement(5003L);

        verify(idempotentService).markMatchProcessed(5003L);
        verify(commissionRecordMapper, never()).insert(any());
    }

    @Test
    void processSportsbookSettlement_skipDuplicateCommission() {
        SettledBetRow row = new SettledBetRow();
        row.setOrderNo("BO002");
        row.setUserId(USER_ID);
        row.setTotalStake(new BigDecimal("50.0000"));
        row.setActualWin(new BigDecimal("0.0000"));

        AgentRelation relation = buildRelation(USER_ID, L2_AGENT_ID, L1_AGENT_ID);
        CommissionRecord existing = buildPendingCommission("CM_EXIST", L2_AGENT_ID);

        when(idempotentService.isMatchProcessed(5004L)).thenReturn(false);
        when(agentBetOrderMapper.selectSettledByMatchId(5004L)).thenReturn(List.of(row));
        when(agentRelationMapper.selectByUserId(USER_ID)).thenReturn(relation);
        when(agentInfoMapper.selectById(L2_AGENT_ID)).thenReturn(l2Agent);
        when(agentInfoMapper.selectById(L1_AGENT_ID)).thenReturn(l1Agent);
        when(commissionRecordMapper.selectBySourceAndAgent("BO002", L2_AGENT_ID)).thenReturn(existing);
        when(commissionRecordMapper.selectBySourceAndAgent("BO002", L1_AGENT_ID)).thenReturn(null);
        when(agentInfoMapper.selectByIdForUpdate(L1_AGENT_ID)).thenReturn(l1Agent);
        when(agentReportMapper.selectByAgentAndDateForUpdate(any(), any(LocalDate.class))).thenReturn(null);
        doAnswer(inv -> 1).when(commissionRecordMapper).insert(any(CommissionRecord.class));
        doAnswer(inv -> 1).when(agentReportMapper).insert(any(AgentReport.class));

        agentService.processSportsbookSettlement(5004L);

        verify(commissionRecordMapper, times(1)).insert(any(CommissionRecord.class));
    }

    @Test
    void settleCommission_idempotentEarlyReturn() {
        when(idempotentService.isCommissionProcessed("CM004")).thenReturn(true);

        agentService.settleCommission("CM004");

        verify(commissionRecordMapper, never()).selectByCommissionNo(any());
        verify(ledgerService, never()).recharge(any());
    }

    @Test
    void listCommission_withFilters() {
        when(agentInfoMapper.selectByUserId(AGENT_USER_ID)).thenReturn(l2Agent);
        CommissionQueryDTO query = new CommissionQueryDTO();
        query.setSettlePeriod("2026-06-07");
        query.setStatus(CommissionStatus.SETTLED.getCode());
        Page<CommissionRecord> page = new Page<>(1, 10);
        page.setRecords(List.of());
        page.setTotal(0);
        when(commissionRecordMapper.selectPage(any(), any())).thenReturn(page);

        var result = agentService.listCommission(AGENT_USER_ID, query);

        assertNotNull(result);
        assertEquals(0, result.getTotal());
    }

    @Test
    void bindOnRegister_duplicateKeyOnInsert() {
        User inviter = buildUser(AGENT_USER_ID, "INVITE01");
        when(agentRelationMapper.selectByUserId(USER_ID)).thenReturn(null);
        when(userMapper.selectByInviteCode("INVITE01")).thenReturn(inviter);
        when(agentInfoMapper.selectByUserId(AGENT_USER_ID)).thenReturn(l2Agent);
        doThrow(new DuplicateKeyException("dup")).when(agentRelationMapper).insert(any(AgentRelation.class));

        assertThrows(BizException.class, () -> agentService.bindOnRegister(USER_ID, "INVITE01"));
    }

    @Test
    void settleCommission_success() {
        CommissionRecord record = buildPendingCommission("CM001", L2_AGENT_ID);
        when(idempotentService.isCommissionProcessed("CM001")).thenReturn(false);
        when(commissionRecordMapper.selectByCommissionNo("CM001")).thenReturn(record);
        when(agentInfoMapper.selectById(L2_AGENT_ID)).thenReturn(l2Agent);
        when(agentInfoMapper.selectByIdForUpdate(L2_AGENT_ID)).thenReturn(l2Agent);

        agentService.settleCommission("CM001");

        ArgumentCaptor<LedgerCommand> captor = ArgumentCaptor.forClass(LedgerCommand.class);
        verify(ledgerService).recharge(captor.capture());
        assertEquals(LedgerBizType.AGENT_COMMISSION, captor.getValue().getBizType());
        assertEquals(CommissionStatus.SETTLED.getCode(), record.getStatus());
    }

    @Test
    void settleCommission_duplicate() {
        CommissionRecord record = buildPendingCommission("CM002", L2_AGENT_ID);
        record.setStatus(CommissionStatus.SETTLED.getCode());
        when(idempotentService.isCommissionProcessed("CM002")).thenReturn(false);
        when(commissionRecordMapper.selectByCommissionNo("CM002")).thenReturn(record);

        agentService.settleCommission("CM002");

        verify(ledgerService, never()).recharge(any());
    }

    @Test
    void settleCommission_ledgerFailRollback() {
        CommissionRecord record = buildPendingCommission("CM003", L2_AGENT_ID);
        when(idempotentService.isCommissionProcessed("CM003")).thenReturn(false);
        when(commissionRecordMapper.selectByCommissionNo("CM003")).thenReturn(record);
        when(agentInfoMapper.selectById(L2_AGENT_ID)).thenReturn(l2Agent);
        doThrow(new BizException(ResultCodeEnum.SYSTEM_BUSY)).when(ledgerService).recharge(any());

        assertThrows(BizException.class, () -> agentService.settleCommission("CM003"));
        assertEquals(CommissionStatus.PENDING.getCode(), record.getStatus());
    }

    @Test
    void getReport_success() {
        when(agentInfoMapper.selectByUserId(AGENT_USER_ID)).thenReturn(l2Agent);
        AgentReport report = new AgentReport();
        report.setReportDate(LocalDate.now());
        report.setBetUserCount(3);
        report.setBetAmount(new BigDecimal("300.0000"));
        report.setWinLossAmount(new BigDecimal("50.0000"));
        report.setCommissionAmount(new BigDecimal("6.0000"));
        report.setTotalBetUserCount(10);
        report.setTotalBetAmount(new BigDecimal("1000.0000"));
        report.setTotalWinLossAmount(new BigDecimal("100.0000"));
        report.setTotalCommissionAmount(new BigDecimal("20.0000"));
        when(agentReportMapper.selectByAgentAndDate(L2_AGENT_ID, LocalDate.now())).thenReturn(report);

        var result = agentService.getReport(AGENT_USER_ID);
        assertEquals(3, result.getTodayBetUserCount());
        assertEquals(new BigDecimal("300.0000"), result.getTodayBetAmount());
    }

    @Test
    void listCommission_success() {
        when(agentInfoMapper.selectByUserId(AGENT_USER_ID)).thenReturn(l2Agent);
        CommissionRecord record = buildPendingCommission("CM010", L2_AGENT_ID);
        Page<CommissionRecord> page = new Page<>(1, 20);
        page.setRecords(List.of(record));
        page.setTotal(1);
        when(commissionRecordMapper.selectPage(any(), any())).thenReturn(page);

        var result = agentService.listCommission(AGENT_USER_ID, new CommissionQueryDTO());
        assertEquals(1, result.getTotal());
    }

    @Test
    void invite_bindWithCode() {
        User inviter = buildUser(AGENT_USER_ID, "INVITE01");
        User newUser = buildUser(USER_ID, "NEW001");
        when(userMapper.selectByInviteCode("INVITE01")).thenReturn(inviter);
        when(agentRelationMapper.selectByUserId(USER_ID)).thenReturn(null);
        when(agentInfoMapper.selectByUserId(AGENT_USER_ID)).thenReturn(l2Agent);
        when(userMapper.selectById(USER_ID)).thenReturn(newUser);
        when(agentInfoMapper.selectByIdForUpdate(L2_AGENT_ID)).thenReturn(l2Agent);
        doAnswer(inv -> 1).when(agentRelationMapper).insert(any(AgentRelation.class));

        InviteDTO dto = new InviteDTO();
        dto.setInviteCode("INVITE01");
        var result = agentService.invite(USER_ID, dto);
        assertEquals("绑定成功", result.getMessage());
    }

    private AgentInfo buildAgent(Long id, Long userId, int level, Long parentId, String path, BigDecimal rate) {
        AgentInfo agent = new AgentInfo();
        agent.setId(id);
        agent.setUserId(userId);
        agent.setAgentCode("A" + id);
        agent.setAgentLevel(AgentLevel.fromCode(level).getName());
        agent.setLevel(level);
        agent.setParentAgentId(parentId);
        agent.setAgentPath(path);
        agent.setCommissionRate(rate);
        agent.setTeamCount(0);
        agent.setTotalBetAmount(BigDecimal.ZERO);
        agent.setTotalCommission(BigDecimal.ZERO);
        agent.setStatus(1);
        agent.setCreatedAt(LocalDateTime.now());
        return agent;
    }

    private AgentRelation buildRelation(Long userId, Long agentId, Long parentAgentId) {
        AgentRelation relation = new AgentRelation();
        relation.setUserId(userId);
        relation.setAgentId(agentId);
        relation.setParentAgentId(parentAgentId);
        relation.setAgentPath("/1/10001/10002/");
        relation.setLevel(AgentLevel.MEMBER.getCode());
        relation.setStatus(1);
        return relation;
    }

    private User buildUser(Long id, String inviteCode) {
        User user = new User();
        user.setId(id);
        user.setUsername("user" + id);
        user.setInviteCode(inviteCode);
        return user;
    }

    private CommissionRecord buildPendingCommission(String no, Long agentId) {
        CommissionRecord record = new CommissionRecord();
        record.setCommissionNo(no);
        record.setAgentId(agentId);
        record.setUserId(USER_ID);
        record.setSourceOrderNo("BO001");
        record.setBetAmount(new BigDecimal("100.0000"));
        record.setCommissionRate(new BigDecimal("0.0200"));
        record.setCommissionAmount(new BigDecimal("2.0000"));
        record.setSettlePeriod("2026-06-07");
        record.setStatus(CommissionStatus.PENDING.getCode());
        return record;
    }
}
