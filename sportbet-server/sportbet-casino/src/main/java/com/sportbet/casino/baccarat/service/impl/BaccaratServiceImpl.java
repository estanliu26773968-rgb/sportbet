package com.sportbet.casino.baccarat.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.casino.baccarat.dto.BaccaratAdminTableSaveDTO;
import com.sportbet.casino.baccarat.dto.BaccaratBetAreaDTO;
import com.sportbet.casino.baccarat.dto.BaccaratBetDTO;
import com.sportbet.casino.baccarat.dto.BaccaratOrderQueryDTO;
import com.sportbet.casino.baccarat.entity.BaccaratBetOrder;
import com.sportbet.casino.baccarat.entity.BaccaratRound;
import com.sportbet.casino.baccarat.entity.BaccaratStatistics;
import com.sportbet.casino.baccarat.entity.BaccaratTable;
import com.sportbet.casino.baccarat.engine.BaccaratOddsTable;
import com.sportbet.casino.baccarat.enums.BaccaratBetArea;
import com.sportbet.casino.baccarat.enums.BaccaratOrderStatus;
import com.sportbet.casino.baccarat.enums.BaccaratRoundStatus;
import com.sportbet.casino.baccarat.enums.BaccaratTableType;
import com.sportbet.casino.baccarat.mapper.BaccaratBetOrderMapper;
import com.sportbet.casino.baccarat.mapper.BaccaratRoundMapper;
import com.sportbet.casino.baccarat.mapper.BaccaratStatisticsMapper;
import com.sportbet.casino.baccarat.mapper.BaccaratTableMapper;
import com.sportbet.casino.baccarat.service.BaccaratIdempotentService;
import com.sportbet.casino.baccarat.service.BaccaratRoundService;
import com.sportbet.casino.baccarat.service.BaccaratService;
import com.sportbet.casino.baccarat.vo.BaccaratBetAreaVO;
import com.sportbet.casino.baccarat.vo.BaccaratBetCreateVO;
import com.sportbet.casino.baccarat.vo.BaccaratOrderVO;
import com.sportbet.casino.baccarat.vo.BaccaratRoadmapVO;
import com.sportbet.casino.baccarat.vo.BaccaratRoundVO;
import com.sportbet.casino.baccarat.vo.BaccaratTableVO;
import com.sportbet.casino.domain.dto.BetAreaDTO;
import com.sportbet.casino.util.BetLimitUtil;
import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import com.sportbet.common.result.PageResult;
import com.sportbet.common.tenant.TenantContext;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.outbox.domain.enums.OutboxEventType;
import com.sportbet.outbox.service.OutboxService;
import com.sportbet.risk.domain.dto.RiskEvaluateDTO;
import com.sportbet.risk.domain.enums.RiskDecisionEnum;
import com.sportbet.risk.domain.vo.RiskEvaluateVO;
import com.sportbet.risk.service.RiskEngineService;
import com.sportbet.wallet.domain.enums.AccountType;
import com.sportbet.wallet.domain.enums.LedgerBizType;
import com.sportbet.wallet.mq.WalletLedgerMessage;
import com.sportbet.wallet.support.FundAuditTraceService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class BaccaratServiceImpl implements BaccaratService {

    private final BaccaratTableMapper tableMapper;
    private final BaccaratRoundMapper roundMapper;
    private final BaccaratBetOrderMapper betOrderMapper;
    private final BaccaratStatisticsMapper statisticsMapper;
    private final BaccaratRoundService roundService;
    private final BaccaratIdempotentService idempotentService;
    private final OutboxService outboxService;
    private final RiskEngineService riskEngineService;
    private final FundAuditTraceService fundAuditTraceService;
    private final SnowflakeIdGenerator snowflakeIdGenerator;
    private final ObjectMapper objectMapper;

    public BaccaratServiceImpl(BaccaratTableMapper tableMapper,
                               BaccaratRoundMapper roundMapper,
                               BaccaratBetOrderMapper betOrderMapper,
                               BaccaratStatisticsMapper statisticsMapper,
                               BaccaratRoundService roundService,
                               BaccaratIdempotentService idempotentService,
                               OutboxService outboxService,
                               RiskEngineService riskEngineService,
                               FundAuditTraceService fundAuditTraceService,
                               SnowflakeIdGenerator snowflakeIdGenerator,
                               ObjectMapper objectMapper) {
        this.tableMapper = tableMapper;
        this.roundMapper = roundMapper;
        this.betOrderMapper = betOrderMapper;
        this.statisticsMapper = statisticsMapper;
        this.roundService = roundService;
        this.idempotentService = idempotentService;
        this.outboxService = outboxService;
        this.riskEngineService = riskEngineService;
        this.fundAuditTraceService = fundAuditTraceService;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
        this.objectMapper = objectMapper;
    }

    @Override
    public Map<String, Object> getOddsConfig() {
        return BaccaratOddsTable.toPublicMap();
    }

    @Override
    public List<BaccaratTableVO> listTables() {
        return tableMapper.selectOpenTables(TenantContext.getTenantId()).stream()
                .map(this::toTableVO)
                .collect(Collectors.toList());
    }

    @Override
    public BaccaratRoundVO getCurrentRound(Long tableId) {
        BaccaratTable table = tableMapper.selectById(tableId);
        if (table == null) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "桌台不存在");
        }
        BaccaratRound round = roundMapper.selectActiveRound(tableId);
        if (round == null) {
            round = roundService.ensureActiveRound(table);
        }
        return roundService.toRoundVO(round);
    }

    @Override
    public BaccaratRoadmapVO getRoadmap(Long tableId) {
        List<BaccaratRound> recent = roundMapper.selectRecentCompleted(tableId, 60);
        List<String> results = new ArrayList<>();
        int bankerWins = 0;
        int playerWins = 0;
        int ties = 0;
        int bankerPairs = 0;
        int playerPairs = 0;
        for (BaccaratRound round : recent) {
            if (round.getResult() == null) {
                continue;
            }
            results.add(round.getResult());
            switch (round.getResult()) {
                case "BANKER" -> bankerWins++;
                case "PLAYER" -> playerWins++;
                case "TIE" -> ties++;
                default -> {
                }
            }
            if (round.getBankerPair() != null && round.getBankerPair() == 1) {
                bankerPairs++;
            }
            if (round.getPlayerPair() != null && round.getPlayerPair() == 1) {
                playerPairs++;
            }
        }
        return BaccaratRoadmapVO.builder()
                .tableId(tableId)
                .bigRoad(results)
                .recentResults(results)
                .bankerWins(bankerWins)
                .playerWins(playerWins)
                .ties(ties)
                .bankerPairs(bankerPairs)
                .playerPairs(playerPairs)
                .build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BaccaratBetCreateVO placeBet(Long userId, String clientIp, BaccaratBetDTO request) {
        BaccaratBetCreateVO cached = idempotentService.getCachedBet(userId, request.getIdempotentKey());
        if (cached != null) {
            return cached;
        }

        BaccaratTable table = tableMapper.selectByIdForUpdate(request.getTableId());
        if (table == null) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "桌台不存在");
        }
        if (table.getStatus() != 1) {
            throw new BizException(ResultCodeEnum.TABLE_CLOSED);
        }

        BaccaratRound round = roundMapper.selectActiveRound(table.getId());
        if (round == null) {
            round = roundService.ensureActiveRound(table);
        }
        if (!BaccaratRoundStatus.BETTING.getCode().equals(round.getStatus())) {
            throw new BizException(ResultCodeEnum.ORDER_STATUS_ERROR, "下注已截止");
        }
        if (round.getCountdownEndAt() != null
                && !LocalDateTime.now().isBefore(round.getCountdownEndAt())) {
            throw new BizException(ResultCodeEnum.ORDER_STATUS_ERROR, "下注已截止");
        }

        BaccaratBetOrder existing = betOrderMapper.selectByUserRound(userId, round.getId());
        if (existing != null) {
            throw new BizException(ResultCodeEnum.DUPLICATE_OPERATION, "本局已下注");
        }

        validateBetAreas(request.getBetAreas(), table);

        BigDecimal totalStake = request.getBetAreas().stream()
                .map(BaccaratBetAreaDTO::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(4, RoundingMode.HALF_UP);

        String orderNo = "BB" + snowflakeIdGenerator.nextId();
        String traceId = orderNo;
        String idempotentKey = StringUtils.hasText(request.getIdempotentKey())
                ? request.getIdempotentKey() : orderNo;

        RiskEvaluateDTO riskDto = new RiskEvaluateDTO();
        riskDto.setUserId(userId);
        riskDto.setBizType("CASINO_BET");
        riskDto.setBizOrderNo(orderNo);
        riskDto.setAmount(totalStake);
        riskDto.setClientIp(clientIp);
        RiskEvaluateVO riskResult = riskEngineService.evaluate(riskDto);
        if (RiskDecisionEnum.FREEZE.name().equals(riskResult.getDecision())
                || RiskDecisionEnum.BLOCK.name().equals(riskResult.getDecision())) {
            throw new BizException(ResultCodeEnum.ACCOUNT_FROZEN, riskResult.getMessage());
        }

        BaccaratBetOrder order = new BaccaratBetOrder();
        order.setId(snowflakeIdGenerator.nextId());
        order.setTenantId(TenantContext.getTenantId());
        order.setOrderNo(orderNo);
        order.setUserId(userId);
        order.setTableId(table.getId());
        order.setRoundId(round.getId());
        order.setRoundNo(round.getRoundNo());
        order.setBetAreasJson(toJson(request.getBetAreas()));
        order.setTotalStake(totalStake);
        order.setWinAmount(BigDecimal.ZERO);
        order.setNetAmount(BigDecimal.ZERO);
        order.setStatus(BaccaratOrderStatus.PENDING.getCode());
        order.setIdempotentKey(idempotentKey);
        order.setClientIp(clientIp);
        order.setCreatedAt(LocalDateTime.now());
        order.setUpdatedAt(LocalDateTime.now());

        try {
            betOrderMapper.insert(order);
        } catch (DuplicateKeyException ex) {
            throw new BizException(ResultCodeEnum.DUPLICATE_OPERATION, "本局已下注");
        }

        fundAuditTraceService.append(traceId, userId, orderNo, "CASINO_BET", "BET_PLACED",
                "baccarat_bet_order", order.getId(), orderNo, totalStake,
                BigDecimal.ZERO, BigDecimal.ZERO, "下注订单已创建，待异步冻结");

        saveWalletFreezeOutbox(userId, orderNo, order.getId(), totalStake, traceId);

        BaccaratBetCreateVO result = BaccaratBetCreateVO.builder()
                .orderNo(orderNo)
                .roundNo(round.getRoundNo())
                .roundId(round.getId())
                .totalStake(totalStake)
                .betAreas(toBetAreaVOList(request.getBetAreas(), null))
                .status(order.getStatus())
                .statusDesc(BaccaratOrderStatus.PENDING.getDesc())
                .build();
        idempotentService.cacheBet(userId, request.getIdempotentKey(), result);
        return result;
    }

    @Override
    public PageResult<BaccaratOrderVO> listOrders(Long userId, BaccaratOrderQueryDTO query) {
        LambdaQueryWrapper<BaccaratBetOrder> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BaccaratBetOrder::getUserId, userId);
        if (query.getStatus() != null) {
            wrapper.eq(BaccaratBetOrder::getStatus, query.getStatus());
        }
        if (query.getTableId() != null) {
            wrapper.eq(BaccaratBetOrder::getTableId, query.getTableId());
        }
        if (query.getRoundId() != null) {
            wrapper.eq(BaccaratBetOrder::getRoundId, query.getRoundId());
        }
        if (StringUtils.hasText(query.getRoundNo())) {
            wrapper.eq(BaccaratBetOrder::getRoundNo, query.getRoundNo());
        }
        wrapper.orderByDesc(BaccaratBetOrder::getCreatedAt);
        Page<BaccaratBetOrder> page = betOrderMapper.selectPage(
                new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
        List<BaccaratOrderVO> records = page.getRecords().stream()
                .map(this::toOrderVO)
                .collect(Collectors.toList());
        return PageResult.of(page.getTotal(), records);
    }

    @Override
    public BaccaratOrderVO getOrderDetail(Long userId, String orderNo) {
        BaccaratBetOrder order = betOrderMapper.selectByOrderNo(orderNo);
        if (order == null) {
            throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND);
        }
        if (!order.getUserId().equals(userId)) {
            throw new BizException(ResultCodeEnum.FORBIDDEN);
        }
        return toOrderVO(order);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaccaratTable saveTable(BaccaratAdminTableSaveDTO dto) {
        BaccaratTableType.fromCode(dto.getTableType());
        LocalDateTime now = LocalDateTime.now();
        BaccaratTable table;
        if (dto.getId() != null) {
            table = tableMapper.selectByIdForUpdate(dto.getId());
            if (table == null) {
                throw new BizException(ResultCodeEnum.PARAM_ERROR, "桌台不存在");
            }
        } else {
            table = new BaccaratTable();
            table.setId(snowflakeIdGenerator.nextId());
            table.setTenantId(TenantContext.getTenantId());
            table.setCreatedAt(now);
            table.setCreatedBy("admin");
            table.setOnlinePlayers(0);
        }
        table.setTableCode(dto.getTableCode());
        table.setTableName(dto.getTableName());
        table.setTableType(dto.getTableType());
        table.setHallCode(dto.getHallCode());
        table.setMinBet(dto.getMinBet());
        table.setMaxBet(dto.getMaxBet());
        table.setBetLimitJson(dto.getBetLimitJson());
        table.setDealerName(dto.getDealerName());
        table.setStreamUrl(dto.getStreamUrl());
        table.setStatus(dto.getStatus());
        table.setSortOrder(dto.getSortOrder());
        table.setUpdatedAt(now);
        table.setUpdatedBy("admin");
        if (dto.getId() != null) {
            tableMapper.updateById(table);
        } else {
            tableMapper.insert(table);
        }
        return table;
    }

    public PageResult<BaccaratTableVO> listAllTables(int pageNum, int pageSize) {
        Page<BaccaratTable> page = tableMapper.selectPage(new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<BaccaratTable>()
                        .eq(BaccaratTable::getTenantId, TenantContext.getTenantId())
                        .orderByAsc(BaccaratTable::getSortOrder));
        return PageResult.of(page.getTotal(), page.getRecords().stream().map(this::toTableVO).toList());
    }

    public PageResult<BaccaratOrderVO> listAllOrders(BaccaratOrderQueryDTO query) {
        LambdaQueryWrapper<BaccaratBetOrder> wrapper = new LambdaQueryWrapper<>();
        if (query.getStatus() != null) {
            wrapper.eq(BaccaratBetOrder::getStatus, query.getStatus());
        }
        if (query.getTableId() != null) {
            wrapper.eq(BaccaratBetOrder::getTableId, query.getTableId());
        }
        wrapper.orderByDesc(BaccaratBetOrder::getCreatedAt);
        Page<BaccaratBetOrder> page = betOrderMapper.selectPage(
                new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
        return PageResult.of(page.getTotal(), page.getRecords().stream().map(this::toOrderVO).toList());
    }

    public List<BaccaratStatistics> listStatistics(LocalDate startDate, LocalDate endDate) {
        return statisticsMapper.selectByDateRange(TenantContext.getTenantId(), startDate, endDate);
    }

    public List<BaccaratRoundVO> listRecentRounds(Long tableId, int limit) {
        return roundMapper.selectRecentCompleted(tableId, limit).stream()
                .map(roundService::toRoundVO)
                .toList();
    }

    private void saveWalletFreezeOutbox(Long userId, String orderNo, Long betOrderId,
                                        BigDecimal amount, String traceId) {
        try {
            WalletLedgerMessage msg = new WalletLedgerMessage();
            msg.setOperation("FREEZE");
            msg.setIdempotentKey("BACCARAT:FREEZE:" + orderNo);
            msg.setUserId(userId);
            msg.setAccountType(AccountType.FIAT);
            msg.setCurrency("CNY");
            msg.setBizType(LedgerBizType.CASINO_BET);
            msg.setBizOrderNo(orderNo);
            msg.setAmount(amount);
            Map<String, Object> meta = new HashMap<>();
            meta.put("betOrderId", betOrderId);
            meta.put("traceId", traceId);
            msg.setRemark(objectMapper.writeValueAsString(meta));
            outboxService.save("BACCARAT_BET_ORDER", orderNo, OutboxEventType.WALLET_FREEZE,
                    objectMapper.writeValueAsString(msg), traceId);
        } catch (Exception ex) {
            throw new BizException(ResultCodeEnum.SYSTEM_BUSY, "资金冻结事件写入失败");
        }
    }

    private void validateBetAreas(List<BaccaratBetAreaDTO> betAreas, BaccaratTable table) {
        for (BaccaratBetAreaDTO area : betAreas) {
            BaccaratBetArea.fromCode(area.getArea());
        }
        List<BetAreaDTO> converted = betAreas.stream().map(a -> {
            BetAreaDTO dto = new BetAreaDTO();
            dto.setArea(a.getArea());
            dto.setAmount(a.getAmount());
            return dto;
        }).toList();
        try {
            BetLimitUtil.validate(converted, table.getMinBet(), table.getMaxBet(),
                    table.getBetLimitJson(), objectMapper);
        } catch (IllegalArgumentException ex) {
            throw new BizException(ResultCodeEnum.AREA_LIMIT_EXCEEDED, ex.getMessage());
        }
    }

    private BaccaratTableVO toTableVO(BaccaratTable table) {
        BaccaratRound round = roundMapper.selectActiveRound(table.getId());
        Integer countdown = null;
        String roundStatus = null;
        if (round != null) {
            roundStatus = round.getStatus();
            if (round.getCountdownEndAt() != null
                    && BaccaratRoundStatus.BETTING.getCode().equals(round.getStatus())) {
                countdown = (int) Math.max(0, Duration.between(LocalDateTime.now(), round.getCountdownEndAt()).getSeconds());
            }
        }
        String typeDesc = table.getTableType();
        try {
            typeDesc = BaccaratTableType.fromCode(table.getTableType()).getDesc();
        } catch (IllegalArgumentException ignored) {
            // keep raw code
        }
        String statusDesc = switch (table.getStatus() != null ? table.getStatus() : 0) {
            case 1 -> "开放";
            case 2 -> "关闭";
            default -> "维护";
        };
        return BaccaratTableVO.builder()
                .tableId(table.getId())
                .tableCode(table.getTableCode())
                .tableName(table.getTableName())
                .tableType(table.getTableType())
                .tableTypeDesc(typeDesc)
                .hallCode(table.getHallCode())
                .minBet(table.getMinBet())
                .maxBet(table.getMaxBet())
                .dealerName(table.getDealerName())
                .currentRoundNo(table.getCurrentRoundNo())
                .onlinePlayers(table.getOnlinePlayers())
                .streamUrl(table.getStreamUrl())
                .status(table.getStatus())
                .statusDesc(statusDesc)
                .roundStatus(roundStatus)
                .countdownSeconds(countdown)
                .build();
    }

    private BaccaratOrderVO toOrderVO(BaccaratBetOrder order) {
        BaccaratTable table = tableMapper.selectById(order.getTableId());
        BaccaratOrderStatus status = BaccaratOrderStatus.fromCode(order.getStatus());
        return BaccaratOrderVO.builder()
                .orderNo(order.getOrderNo())
                .tableId(order.getTableId())
                .tableName(table != null ? table.getTableName() : null)
                .roundId(order.getRoundId())
                .roundNo(order.getRoundNo())
                .totalStake(order.getTotalStake())
                .winAmount(order.getWinAmount())
                .netAmount(order.getNetAmount())
                .status(order.getStatus())
                .statusDesc(status.getDesc())
                .displayStatus(BaccaratOrderStatus.resolveDisplayStatus(order.getStatus(), order.getSettleResult()))
                .settleResult(order.getSettleResult())
                .betAreas(toBetAreaVOList(parseBetAreas(order.getBetAreasJson()), order.getSettleAreasJson()))
                .createdAt(order.getCreatedAt())
                .settledAt(order.getSettledAt())
                .build();
    }

    private List<BaccaratBetAreaVO> toBetAreaVOList(List<BaccaratBetAreaDTO> areas, String settleAreasJson) {
        Map<String, BigDecimal> payoutMap = parseSettlePayoutMap(settleAreasJson);
        return areas.stream().map(area -> BaccaratBetAreaVO.builder()
                .area(area.getArea())
                .areaDesc(BaccaratBetArea.fromCode(area.getArea()).getDesc())
                .amount(area.getAmount())
                .payout(payoutMap.get(area.getArea()))
                .build()).collect(Collectors.toList());
    }

    private Map<String, BigDecimal> parseSettlePayoutMap(String settleAreasJson) {
        if (settleAreasJson == null || settleAreasJson.isBlank()) {
            return Map.of();
        }
        try {
            List<Map<String, Object>> list = objectMapper.readValue(settleAreasJson, new TypeReference<>() {
            });
            Map<String, BigDecimal> map = new HashMap<>();
            for (Map<String, Object> item : list) {
                Object area = item.get("area");
                Object payout = item.get("payout");
                if (area != null && payout != null) {
                    map.put(String.valueOf(area), new BigDecimal(String.valueOf(payout)));
                }
            }
            return map;
        } catch (Exception ex) {
            return Map.of();
        }
    }

    private List<BaccaratBetAreaDTO> parseBetAreas(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<>() {
            });
        } catch (Exception ex) {
            throw new BizException(ResultCodeEnum.SYSTEM_ERROR, "下注数据解析失败");
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void closeTable(Long tableId) {
        BaccaratTable table = tableMapper.selectByIdForUpdate(tableId);
        if (table == null) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "桌台不存在");
        }
        table.setStatus(2);
        table.setUpdatedAt(LocalDateTime.now());
        table.setUpdatedBy("admin");
        tableMapper.updateById(table);
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception ex) {
            throw new BizException(ResultCodeEnum.SYSTEM_ERROR);
        }
    }
}
