package com.sportbet.casino.baccarat.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.casino.baccarat.dto.BaccaratBetAreaDTO;
import com.sportbet.casino.baccarat.engine.BaccaratRulesEngine;
import com.sportbet.casino.baccarat.engine.BaccaratSettlementEngine;
import com.sportbet.casino.baccarat.entity.BaccaratBetOrder;
import com.sportbet.casino.baccarat.entity.BaccaratRound;
import com.sportbet.casino.baccarat.entity.BaccaratSettlementRecord;
import com.sportbet.casino.baccarat.entity.BaccaratStatistics;
import com.sportbet.casino.baccarat.entity.BaccaratTable;
import com.sportbet.casino.baccarat.enums.BaccaratOrderStatus;
import com.sportbet.casino.baccarat.enums.BaccaratRoundStatus;
import com.sportbet.casino.baccarat.enums.BaccaratTableType;
import com.sportbet.casino.baccarat.mapper.BaccaratBetOrderMapper;
import com.sportbet.casino.baccarat.mapper.BaccaratRoundMapper;
import com.sportbet.casino.baccarat.mapper.BaccaratSettlementRecordMapper;
import com.sportbet.casino.baccarat.mapper.BaccaratStatisticsMapper;
import com.sportbet.casino.baccarat.mapper.BaccaratTableMapper;
import com.sportbet.casino.baccarat.mq.BaccaratMessage;
import com.sportbet.casino.baccarat.mq.BaccaratMqProducer;
import com.sportbet.casino.baccarat.properties.BaccaratProperties;
import com.sportbet.casino.baccarat.service.BaccaratRoundService;
import com.sportbet.casino.baccarat.vo.BaccaratRoundVO;
import com.sportbet.casino.baccarat.websocket.BaccaratPushService;
import com.sportbet.common.tenant.TenantContext;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.wallet.domain.dto.LedgerCommand;
import com.sportbet.wallet.domain.enums.AccountType;
import com.sportbet.wallet.domain.enums.LedgerBizType;
import com.sportbet.wallet.domain.enums.SettleType;
import com.sportbet.wallet.domain.vo.LedgerResult;
import com.sportbet.wallet.service.LedgerService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class BaccaratRoundServiceImpl implements BaccaratRoundService {

    private final BaccaratTableMapper tableMapper;
    private final BaccaratRoundMapper roundMapper;
    private final BaccaratBetOrderMapper betOrderMapper;
    private final BaccaratSettlementRecordMapper settlementRecordMapper;
    private final BaccaratStatisticsMapper statisticsMapper;
    private final BaccaratGameRunner gameRunner;
    private final BaccaratPushService pushService;
    private final BaccaratMqProducer mqProducer;
    private final BaccaratProperties properties;
    private final LedgerService ledgerService;
    private final SnowflakeIdGenerator snowflakeIdGenerator;
    private final ObjectMapper objectMapper;

    public BaccaratRoundServiceImpl(BaccaratTableMapper tableMapper,
                                    BaccaratRoundMapper roundMapper,
                                    BaccaratBetOrderMapper betOrderMapper,
                                    BaccaratSettlementRecordMapper settlementRecordMapper,
                                    BaccaratStatisticsMapper statisticsMapper,
                                    BaccaratGameRunner gameRunner,
                                    BaccaratPushService pushService,
                                    BaccaratMqProducer mqProducer,
                                    BaccaratProperties properties,
                                    LedgerService ledgerService,
                                    SnowflakeIdGenerator snowflakeIdGenerator,
                                    ObjectMapper objectMapper) {
        this.tableMapper = tableMapper;
        this.roundMapper = roundMapper;
        this.betOrderMapper = betOrderMapper;
        this.settlementRecordMapper = settlementRecordMapper;
        this.statisticsMapper = statisticsMapper;
        this.gameRunner = gameRunner;
        this.pushService = pushService;
        this.mqProducer = mqProducer;
        this.properties = properties;
        this.ledgerService = ledgerService;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BaccaratRound ensureActiveRound(BaccaratTable table) {
        BaccaratRound active = roundMapper.selectActiveRound(table.getId());
        if (active != null) {
            return active;
        }
        try {
            return createRound(table);
        } catch (DuplicateKeyException ex) {
            active = roundMapper.selectActiveRound(table.getId());
            if (active != null) {
                return active;
            }
            return createRound(table);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void advanceRoundLifecycle(BaccaratRound round) {
        BaccaratRound locked = roundMapper.selectByIdForUpdate(round.getId());
        if (locked == null) {
            return;
        }
        BaccaratRoundStatus status = BaccaratRoundStatus.fromCode(locked.getStatus());
        LocalDateTime now = LocalDateTime.now();
        switch (status) {
            case BETTING -> {
                if (locked.getCountdownEndAt() != null && !now.isBefore(locked.getCountdownEndAt())) {
                    locked.setStatus(BaccaratRoundStatus.CLOSING.getCode());
                    locked.setBettingClosedAt(now);
                    locked.setCountdownEndAt(now.plusSeconds(properties.getClosingSeconds()));
                    locked.setUpdatedAt(now);
                    roundMapper.updateById(locked);
                    pushService.pushBettingClosed(locked.getTableId(), toRoundVO(locked));
                } else {
                    pushService.pushCountdown(locked.getTableId(), toRoundVO(locked));
                }
            }
            case CLOSING -> {
                if (locked.getCountdownEndAt() != null && !now.isBefore(locked.getCountdownEndAt())) {
                    locked.setStatus(BaccaratRoundStatus.DEALING.getCode());
                    locked.setUpdatedAt(now);
                    roundMapper.updateById(locked);
                    pushService.pushRoundUpdate(locked.getTableId(), toRoundVO(locked));
                    BaccaratRulesEngine.DealResult deal = gameRunner.dealRound(locked);
                    locked.setStatus(BaccaratRoundStatus.SETTLING.getCode());
                    locked.setUpdatedAt(now);
                    roundMapper.updateById(locked);
                    settleRoundOrders(locked, deal);
                    locked.setStatus(BaccaratRoundStatus.COMPLETE.getCode());
                    locked.setSettledAt(now);
                    locked.setCountdownEndAt(now.plusSeconds(properties.getCompleteSeconds()));
                    locked.setUpdatedAt(now);
                    roundMapper.updateById(locked);
                    updateTableCurrentRound(locked);
                    updateStatistics(locked);
                    publishSettlementEvent(locked);
                    pushService.pushResult(locked.getTableId(), locked);
                    pushService.pushRoundUpdate(locked.getTableId(), toRoundVO(locked));
                }
            }
            case COMPLETE -> {
                if (locked.getCountdownEndAt() != null && !now.isBefore(locked.getCountdownEndAt())) {
                    BaccaratTable table = tableMapper.selectById(locked.getTableId());
                    if (table != null && table.getStatus() == 1) {
                        createRound(table);
                    }
                }
            }
            default -> {
            }
        }
    }

    @Override
    public BaccaratRoundVO toRoundVO(BaccaratRound round) {
        if (round == null) {
            return null;
        }
        Integer countdown = null;
        if (round.getCountdownEndAt() != null) {
            String status = round.getStatus();
            if (BaccaratRoundStatus.BETTING.getCode().equals(status)
                    || BaccaratRoundStatus.CLOSING.getCode().equals(status)
                    || BaccaratRoundStatus.COMPLETE.getCode().equals(status)) {
                long seconds = Duration.between(LocalDateTime.now(), round.getCountdownEndAt()).getSeconds();
                countdown = (int) Math.max(0, seconds);
            }
        }
        List<Map<String, Object>> cards = null;
        Boolean perfectPair = null;
        Boolean anyPair = null;
        Boolean superSix = null;
        Boolean pandaEight = null;
        if (round.getCardsJson() != null && !round.getCardsJson().isBlank()) {
            try {
                Map<String, Object> parsed = objectMapper.readValue(round.getCardsJson(), new TypeReference<>() {
                });
                cards = List.of(parsed);
                perfectPair = toBool(parsed.get("perfectPair"));
                anyPair = toBool(parsed.get("anyPair"));
                superSix = toBool(parsed.get("superSix"));
                pandaEight = toBool(parsed.get("pandaEight"));
            } catch (Exception ignored) {
                // ignore parse failure
            }
        }
        return BaccaratRoundVO.builder()
                .roundId(round.getId())
                .tableId(round.getTableId())
                .roundNo(round.getRoundNo())
                .shoeNo(round.getShoeNo())
                .roundIndex(round.getRoundIndex())
                .status(round.getStatus())
                .statusDesc(BaccaratRoundStatus.fromCode(round.getStatus()).getDesc())
                .betSeconds(round.getBetSeconds())
                .countdownSeconds(countdown)
                .countdownEndAt(round.getCountdownEndAt())
                .bankerPoint(round.getBankerPoint())
                .playerPoint(round.getPlayerPoint())
                .result(round.getResult())
                .bankerPair(round.getBankerPair() != null && round.getBankerPair() == 1)
                .playerPair(round.getPlayerPair() != null && round.getPlayerPair() == 1)
                .luckySix(round.getLuckySix() != null && round.getLuckySix() == 1)
                .perfectPair(perfectPair)
                .anyPair(anyPair)
                .superSix(superSix)
                .pandaEight(pandaEight)
                .cards(cards)
                .totalBetAmount(round.getTotalBetAmount())
                .bettorCount(round.getBettorCount())
                .startedAt(round.getStartedAt())
                .build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void settleRound(BaccaratRound round) {
        BaccaratRulesEngine.DealResult deal = BaccaratRulesEngine.DealResult.builder()
                .playerPoint(round.getPlayerPoint() != null ? round.getPlayerPoint() : 0)
                .bankerPoint(round.getBankerPoint() != null ? round.getBankerPoint() : 0)
                .result(round.getResult())
                .bankerPair(round.getBankerPair() != null && round.getBankerPair() == 1)
                .playerPair(round.getPlayerPair() != null && round.getPlayerPair() == 1)
                .luckySix(round.getLuckySix() != null && round.getLuckySix() == 1)
                .build();
        settleRoundOrders(round, deal);
    }

    private BaccaratRound createRound(BaccaratTable table) {
        int betSeconds = BaccaratTableType.SPEED.getCode().equalsIgnoreCase(table.getTableType())
                ? properties.getSpeedBetSeconds() : properties.getBetSeconds();
        LocalDateTime now = LocalDateTime.now();
        String roundNo = "BR" + snowflakeIdGenerator.nextId();

        BaccaratRound round = new BaccaratRound();
        round.setId(snowflakeIdGenerator.nextId());
        round.setTenantId(TenantContext.getTenantId());
        round.setTableId(table.getId());
        round.setRoundNo(roundNo);
        round.setShoeNo(1);
        round.setRoundIndex(1);
        round.setStatus(BaccaratRoundStatus.BETTING.getCode());
        round.setBetSeconds(betSeconds);
        round.setCountdownEndAt(now.plusSeconds(betSeconds));
        round.setBankerPair(0);
        round.setPlayerPair(0);
        round.setLuckySix(0);
        round.setTotalBetAmount(BigDecimal.ZERO);
        round.setTotalPayoutAmount(BigDecimal.ZERO);
        round.setBettorCount(0);
        round.setStartedAt(now);
        round.setCreatedAt(now);
        round.setUpdatedAt(now);
        roundMapper.insert(round);

        table.setCurrentRoundNo(roundNo);
        table.setUpdatedAt(now);
        tableMapper.updateById(table);
        pushService.pushRoundUpdate(table.getId(), toRoundVO(round));
        return round;
    }

    private void settleRoundOrders(BaccaratRound round, BaccaratRulesEngine.DealResult deal) {
        List<BaccaratBetOrder> orders = betOrderMapper.selectUnsettledByRound(round.getId());
        BigDecimal totalBet = BigDecimal.ZERO;
        BigDecimal totalPayout = BigDecimal.ZERO;
        Set<Long> bettors = new HashSet<>();
        for (BaccaratBetOrder order : orders) {
            BaccaratBetOrder locked = betOrderMapper.selectByOrderNoForUpdate(order.getOrderNo());
            if (locked.getStatus() != BaccaratOrderStatus.FROZEN.getCode()) {
                continue;
            }
            if (settlementRecordMapper.selectByOrderId(locked.getId()) != null) {
                continue;
            }
            List<BaccaratBetAreaDTO> betAreas = parseBetAreas(locked.getBetAreasJson());
            BaccaratSettlementEngine.SettlementSummary summary =
                    BaccaratSettlementEngine.settleOrder(betAreas, deal);
            locked.setSettleAreasJson(writeSettleAreasJson(summary.areaDetails()));
            LedgerResult ledgerResult = settleLedger(locked, summary);
            locked.setStatus(BaccaratOrderStatus.SETTLED.getCode());
            locked.setSettleResult(summary.resultType().getCode());
            locked.setWinAmount(summary.totalPayout());
            locked.setNetAmount(summary.netAmount());
            locked.setSettleLedgerId(ledgerResult.getLedgerId());
            locked.setSettledAt(LocalDateTime.now());
            locked.setUpdatedAt(LocalDateTime.now());
            betOrderMapper.updateById(locked);

            BaccaratSettlementRecord settlement = new BaccaratSettlementRecord();
            settlement.setId(snowflakeIdGenerator.nextId());
            settlement.setTenantId(locked.getTenantId());
            settlement.setSettlementNo("BBS" + snowflakeIdGenerator.nextId());
            settlement.setOrderId(locked.getId());
            settlement.setOrderNo(locked.getOrderNo());
            settlement.setUserId(locked.getUserId());
            settlement.setRoundId(round.getId());
            settlement.setRoundNo(round.getRoundNo());
            settlement.setGameResult(deal.getResult());
            settlement.setTotalStake(summary.totalStake());
            settlement.setTotalPayout(summary.totalPayout());
            settlement.setNetAmount(summary.netAmount());
            settlement.setSettleResult(summary.resultType().getCode());
            settlement.setSettleLedgerId(ledgerResult.getLedgerId());
            settlement.setStatus(1);
            settlement.setCreatedAt(LocalDateTime.now());
            try {
                settlementRecordMapper.insert(settlement);
            } catch (DuplicateKeyException ignored) {
                // idempotent per order
            }
            totalBet = totalBet.add(summary.totalStake());
            totalPayout = totalPayout.add(summary.totalPayout());
            bettors.add(locked.getUserId());
        }
        round.setTotalBetAmount(totalBet);
        round.setTotalPayoutAmount(totalPayout);
        round.setBettorCount(bettors.size());
        roundMapper.updateById(round);
    }

    private LedgerResult settleLedger(BaccaratBetOrder order, BaccaratSettlementEngine.SettlementSummary summary) {
        LedgerCommand command = new LedgerCommand();
        command.setIdempotentKey("BACCARAT:SETTLE:" + order.getOrderNo());
        command.setUserId(order.getUserId());
        command.setAccountType(AccountType.FIAT);
        command.setCurrency("CNY");
        command.setBizType(LedgerBizType.CASINO_SETTLE);
        command.setBizOrderNo(order.getOrderNo());
        command.setAmount(order.getTotalStake());
        switch (summary.resultType()) {
            case WIN -> {
                command.setSettleType(SettleType.WIN);
                command.setWinAmount(summary.totalPayout());
            }
            case PUSH -> command.setSettleType(SettleType.PUSH);
            default -> command.setSettleType(SettleType.LOSE);
        }
        return ledgerService.settle(command);
    }

    private void updateTableCurrentRound(BaccaratRound round) {
        BaccaratTable table = tableMapper.selectById(round.getTableId());
        if (table != null) {
            table.setCurrentRoundNo(round.getRoundNo());
            table.setUpdatedAt(LocalDateTime.now());
            tableMapper.updateById(table);
        }
    }

    private void updateStatistics(BaccaratRound round) {
        LocalDate today = LocalDate.now();
        BaccaratStatistics stat = statisticsMapper.selectByDateAndTable(
                round.getTenantId(), today, round.getTableId());
        if (stat == null) {
            stat = new BaccaratStatistics();
            stat.setId(snowflakeIdGenerator.nextId());
            stat.setTenantId(round.getTenantId());
            stat.setStatDate(today);
            stat.setTableId(round.getTableId());
            stat.setBetAmount(round.getTotalBetAmount());
            stat.setPayoutAmount(round.getTotalPayoutAmount());
            stat.setGgr(round.getTotalBetAmount().subtract(round.getTotalPayoutAmount()));
            stat.setBettorCount(round.getBettorCount());
            stat.setBetOrderCount(betOrderMapper.selectByRoundId(round.getId()).size());
            stat.setRoundCount(1);
            stat.setOnlinePeak(0);
            stat.setUpdatedAt(LocalDateTime.now());
            statisticsMapper.insert(stat);
        } else {
            stat.setBetAmount(stat.getBetAmount().add(round.getTotalBetAmount()));
            stat.setPayoutAmount(stat.getPayoutAmount().add(round.getTotalPayoutAmount()));
            stat.setGgr(stat.getBetAmount().subtract(stat.getPayoutAmount()));
            stat.setBettorCount(stat.getBettorCount() + round.getBettorCount());
            stat.setBetOrderCount(stat.getBetOrderCount() + betOrderMapper.selectByRoundId(round.getId()).size());
            stat.setRoundCount(stat.getRoundCount() + 1);
            stat.setUpdatedAt(LocalDateTime.now());
            statisticsMapper.updateById(stat);
        }
    }

    private void publishSettlementEvent(BaccaratRound round) {
        BaccaratMessage message = new BaccaratMessage();
        message.setEventType("SETTLEMENT_DONE");
        message.setTableId(round.getTableId());
        message.setRoundId(round.getId());
        message.setRoundNo(round.getRoundNo());
        message.setGameResult(round.getResult());
        message.setAmount(round.getTotalBetAmount());
        mqProducer.publishSettlement(message);
    }

    private List<BaccaratBetAreaDTO> parseBetAreas(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<>() {
            });
        } catch (Exception ex) {
            throw new IllegalStateException("下注数据解析失败");
        }
    }

    private String writeSettleAreasJson(List<BaccaratSettlementEngine.AreaSettleDetail> details) {
        try {
            List<Map<String, Object>> payload = new ArrayList<>();
            for (BaccaratSettlementEngine.AreaSettleDetail detail : details) {
                Map<String, Object> item = new HashMap<>();
                item.put("area", detail.area());
                item.put("stake", detail.stake());
                item.put("payout", detail.payout());
                item.put("hit", detail.hit());
                payload.add(item);
            }
            return objectMapper.writeValueAsString(payload);
        } catch (Exception ex) {
            return "[]";
        }
    }

    private Boolean toBool(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Boolean bool) {
            return bool;
        }
        return Boolean.parseBoolean(String.valueOf(value));
    }
}