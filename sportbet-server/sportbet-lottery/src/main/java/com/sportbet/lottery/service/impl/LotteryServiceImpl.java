package com.sportbet.lottery.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import com.sportbet.common.result.PageResult;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.lottery.domain.dto.BetDTO;
import com.sportbet.lottery.domain.dto.ChaseCancelDTO;
import com.sportbet.lottery.domain.dto.ChaseDTO;
import com.sportbet.lottery.domain.dto.OrderQueryDTO;
import com.sportbet.lottery.domain.dto.ResultCallbackDTO;
import com.sportbet.lottery.domain.entity.LotteryBetLine;
import com.sportbet.lottery.domain.entity.LotteryChase;
import com.sportbet.lottery.domain.entity.LotteryDrawResult;
import com.sportbet.lottery.domain.entity.LotteryIssue;
import com.sportbet.lottery.domain.entity.LotteryOrder;
import com.sportbet.lottery.domain.entity.LotterySettlement;
import com.sportbet.lottery.domain.enums.BetMode;
import com.sportbet.lottery.domain.enums.ChaseStatus;
import com.sportbet.lottery.domain.enums.IssueStatus;
import com.sportbet.lottery.domain.enums.LotteryType;
import com.sportbet.lottery.domain.enums.OrderStatus;
import com.sportbet.lottery.domain.enums.SettlementStatus;
import com.sportbet.lottery.domain.vo.BetCreateVO;
import com.sportbet.lottery.domain.vo.ChaseCreateVO;
import com.sportbet.lottery.domain.vo.IssueVO;
import com.sportbet.lottery.domain.vo.OrderDetailVO;
import com.sportbet.lottery.domain.vo.OrderVO;
import com.sportbet.lottery.domain.vo.ResultCallbackVO;
import com.sportbet.lottery.mapper.LotteryBetLineMapper;
import com.sportbet.lottery.mapper.LotteryChaseMapper;
import com.sportbet.lottery.mapper.LotteryDrawResultMapper;
import com.sportbet.lottery.mapper.LotteryIssueMapper;
import com.sportbet.lottery.mapper.LotteryOrderMapper;
import com.sportbet.lottery.mapper.LotterySettlementMapper;
import com.sportbet.lottery.mq.LotteryMqProducer;
import com.sportbet.lottery.properties.LotteryProperties;
import com.sportbet.lottery.service.LotteryIdempotentService;
import com.sportbet.lottery.service.LotteryService;
import com.sportbet.lottery.support.LotteryOutboxService;
import com.sportbet.lottery.util.LotterySignUtil;
import com.sportbet.lottery.util.SsqCompoundUtil;
import com.sportbet.lottery.util.SsqNumberUtil;
import com.sportbet.lottery.util.SsqPrizeUtil;
import com.sportbet.risk.domain.dto.RiskEvaluateDTO;
import com.sportbet.risk.domain.enums.RiskDecisionEnum;
import com.sportbet.risk.domain.vo.RiskEvaluateVO;
import com.sportbet.risk.service.RiskEngineService;
import com.sportbet.wallet.domain.dto.LedgerCommand;
import com.sportbet.wallet.domain.enums.AccountType;
import com.sportbet.wallet.domain.enums.LedgerBizType;
import com.sportbet.wallet.domain.enums.SettleType;
import com.sportbet.wallet.domain.vo.LedgerResult;
import com.sportbet.wallet.service.LedgerService;
import com.sportbet.wallet.support.FundAuditTraceService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class LotteryServiceImpl implements LotteryService {

    private final LotteryIssueMapper lotteryIssueMapper;
    private final LotteryOrderMapper lotteryOrderMapper;
    private final LotteryBetLineMapper lotteryBetLineMapper;
    private final LotteryDrawResultMapper lotteryDrawResultMapper;
    private final LotteryChaseMapper lotteryChaseMapper;
    private final LotterySettlementMapper lotterySettlementMapper;
    private final LedgerService ledgerService;
    private final LotteryIdempotentService idempotentService;
    private final LotteryMqProducer lotteryMqProducer;
    private final LotteryProperties lotteryProperties;
    private final SnowflakeIdGenerator snowflakeIdGenerator;
    private final LotteryOutboxService lotteryOutboxService;
    private final RiskEngineService riskEngineService;
    private final FundAuditTraceService fundAuditTraceService;

    public LotteryServiceImpl(LotteryIssueMapper lotteryIssueMapper,
                              LotteryOrderMapper lotteryOrderMapper,
                              LotteryBetLineMapper lotteryBetLineMapper,
                              LotteryDrawResultMapper lotteryDrawResultMapper,
                              LotteryChaseMapper lotteryChaseMapper,
                              LotterySettlementMapper lotterySettlementMapper,
                              LedgerService ledgerService,
                              LotteryIdempotentService idempotentService,
                              LotteryMqProducer lotteryMqProducer,
                              LotteryProperties lotteryProperties,
                              SnowflakeIdGenerator snowflakeIdGenerator,
                              LotteryOutboxService lotteryOutboxService,
                              RiskEngineService riskEngineService,
                              FundAuditTraceService fundAuditTraceService) {
        this.lotteryIssueMapper = lotteryIssueMapper;
        this.lotteryOrderMapper = lotteryOrderMapper;
        this.lotteryBetLineMapper = lotteryBetLineMapper;
        this.lotteryDrawResultMapper = lotteryDrawResultMapper;
        this.lotteryChaseMapper = lotteryChaseMapper;
        this.lotterySettlementMapper = lotterySettlementMapper;
        this.ledgerService = ledgerService;
        this.idempotentService = idempotentService;
        this.lotteryMqProducer = lotteryMqProducer;
        this.lotteryProperties = lotteryProperties;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
        this.lotteryOutboxService = lotteryOutboxService;
        this.riskEngineService = riskEngineService;
        this.fundAuditTraceService = fundAuditTraceService;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public IssueVO getCurrentIssue(String lotteryType) {
        LotteryType type = parseLotteryType(lotteryType);
        LotteryIssue issue = lotteryIssueMapper.selectCurrentOnSale(type.getCode());
        if (issue == null) {
            issue = ensureOnSaleIssue(type.getCode());
        }
        if (issue == null) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "当前无可售期号");
        }
        return toIssueVO(issue);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BetCreateVO placeBet(Long userId, String clientIp, BetDTO request) {
        BetCreateVO cached = idempotentService.getCachedBet(userId, request.getIdempotentKey());
        if (cached != null) {
            return cached;
        }

        LotteryType type = parseLotteryType(request.getLotteryType());
        BetMode betMode = BetMode.fromCode(request.getBetMode());
        SsqCompoundUtil.ExpandResult expanded = SsqCompoundUtil.expand(
                request.getBetNumbers(),
                betMode == BetMode.COMPOUND,
                lotteryProperties.getMaxCompoundLines());
        int betCount = expanded.getBetCount();
        if (request.getBetCount() != null && request.getBetCount() != betCount) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "注数与号码不匹配");
        }
        validateMultiple(request.getMultiple());

        LotteryIssue issue = loadOpenIssue(type.getCode(), request.getIssueNo());
        String orderNo = "LO" + snowflakeIdGenerator.nextId();
        String traceId = orderNo;
        BigDecimal amount = calcAmount(betCount, request.getMultiple());

        evaluateRisk(userId, clientIp, orderNo, amount);

        LotteryOrder order = buildOrder(userId, orderNo, type.getCode(), issue.getIssueNo(),
                betMode.getCode(), request.getBetNumbers(), betCount, request.getMultiple(), amount,
                false, null, null, null, request.getIdempotentKey(), clientIp);
        lotteryOrderMapper.insert(order);
        insertBetLines(orderNo, expanded.getLines());

        fundAuditTraceService.append(traceId, userId, orderNo, "LOTTERY_BET", "BET_PLACED",
                "lottery_order", order.getId(), orderNo, amount,
                BigDecimal.ZERO, BigDecimal.ZERO, "彩票订单已创建，待异步冻结");
        lotteryOutboxService.saveWalletFreeze(orderNo, order.getId(), userId, amount, traceId);

        BetCreateVO result = BetCreateVO.builder()
                .orderNo(orderNo)
                .issueNo(issue.getIssueNo())
                .lotteryType(type.getCode())
                .betCount(betCount)
                .multiple(request.getMultiple())
                .amount(amount)
                .status(OrderStatus.PENDING.getCode())
                .statusDesc(OrderStatus.PENDING.getDesc())
                .build();
        idempotentService.cacheBet(userId, request.getIdempotentKey(), result);
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ChaseCreateVO placeChase(Long userId, String clientIp, ChaseDTO request) {
        ChaseCreateVO cached = idempotentService.getCachedChase(userId, request.getIdempotentKey());
        if (cached != null) {
            return cached;
        }

        LotteryType type = parseLotteryType(request.getLotteryType());
        if (request.getChasePeriods() > lotteryProperties.getMaxChasePeriods()) {
            throw new BizException(ResultCodeEnum.BET_LIMIT_EXCEEDED, "追号期数超限");
        }
        BetMode betMode = BetMode.SINGLE;
        SsqCompoundUtil.ExpandResult expanded = SsqCompoundUtil.expand(
                request.getBetNumbers(), false, lotteryProperties.getMaxCompoundLines());
        validateMultiple(request.getMultiple());
        LotteryIssue issue = loadOpenIssue(type.getCode(), request.getIssueNo());

        boolean stopOnWin = request.getStopOnWin() != null ? request.getStopOnWin() : lotteryProperties.isStopOnWin();
        BigDecimal amountPerPeriod = calcAmount(expanded.getBetCount(), request.getMultiple());
        String chaseNo = "LC" + snowflakeIdGenerator.nextId();

        LotteryChase chase = new LotteryChase();
        chase.setChaseNo(chaseNo);
        chase.setUserId(userId);
        chase.setLotteryType(type.getCode());
        chase.setBetNumbers(request.getBetNumbers());
        chase.setBetCount(expanded.getBetCount());
        chase.setMultiple(request.getMultiple());
        chase.setAmountPerPeriod(amountPerPeriod);
        chase.setTotalPeriods(request.getChasePeriods());
        chase.setRemainingPeriods(request.getChasePeriods() - 1);
        chase.setStopOnWin(stopOnWin ? 1 : 0);
        chase.setStatus(ChaseStatus.ACTIVE.getCode());
        chase.setStartIssueNo(issue.getIssueNo());
        chase.setCreatedAt(LocalDateTime.now());
        chase.setUpdatedAt(LocalDateTime.now());
        lotteryChaseMapper.insert(chase);

        String firstOrderNo = createChaseOrder(userId, clientIp, chase, issue.getIssueNo(), expanded.getLines(), 1);

        ChaseCreateVO result = ChaseCreateVO.builder()
                .chaseNo(chaseNo)
                .firstOrderNo(firstOrderNo)
                .issueNo(issue.getIssueNo())
                .totalPeriods(request.getChasePeriods())
                .remainingPeriods(chase.getRemainingPeriods())
                .amountPerPeriod(amountPerPeriod)
                .stopOnWin(stopOnWin)
                .status(ChaseStatus.ACTIVE.getCode())
                .statusDesc(ChaseStatus.ACTIVE.getDesc())
                .build();
        idempotentService.cacheChase(userId, request.getIdempotentKey(), result);
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelChase(Long userId, ChaseCancelDTO request) {
        LotteryChase chase = lotteryChaseMapper.selectByChaseNoForUpdate(request.getChaseNo());
        if (chase == null) {
            throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND, "追号不存在");
        }
        if (!chase.getUserId().equals(userId)) {
            throw new BizException(ResultCodeEnum.FORBIDDEN);
        }
        if (chase.getStatus() != ChaseStatus.ACTIVE.getCode()) {
            throw new BizException(ResultCodeEnum.ORDER_STATUS_ERROR, "追号不可取消");
        }

        List<LotteryOrder> pendingOrders = lotteryOrderMapper.selectPendingByChase(chase.getChaseNo());
        for (LotteryOrder order : pendingOrders) {
            unfreezeOrder(order);
            order.setStatus(OrderStatus.CANCELLED.getCode());
            order.setUpdatedAt(LocalDateTime.now());
            lotteryOrderMapper.updateById(order);
        }

        chase.setRemainingPeriods(0);
        chase.setStatus(ChaseStatus.CANCELLED.getCode());
        chase.setUpdatedAt(LocalDateTime.now());
        lotteryChaseMapper.updateById(chase);
    }

    @Override
    public PageResult<OrderVO> listOrders(Long userId, OrderQueryDTO query) {
        LambdaQueryWrapper<LotteryOrder> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LotteryOrder::getUserId, userId);
        if (StringUtils.hasText(query.getLotteryType())) {
            wrapper.eq(LotteryOrder::getLotteryType, query.getLotteryType());
        }
        if (StringUtils.hasText(query.getIssueNo())) {
            wrapper.eq(LotteryOrder::getPeriod, query.getIssueNo());
        }
        if (query.getStatus() != null) {
            wrapper.eq(LotteryOrder::getStatus, query.getStatus());
        }
        wrapper.orderByDesc(LotteryOrder::getCreatedAt);

        Page<LotteryOrder> page = lotteryOrderMapper.selectPage(
                new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
        List<OrderVO> records = page.getRecords().stream().map(this::toOrderVO).collect(Collectors.toList());
        return PageResult.of(page.getTotal(), records);
    }

    @Override
    public OrderDetailVO getOrderDetail(Long userId, String orderNo) {
        LotteryOrder order = lotteryOrderMapper.selectByOrderNo(orderNo);
        if (order == null) {
            throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND);
        }
        if (!order.getUserId().equals(userId)) {
            throw new BizException(ResultCodeEnum.FORBIDDEN);
        }
        LotteryIssue issue = lotteryIssueMapper.selectByTypeAndIssueNo(
                order.getLotteryType(), order.getPeriod());
        return toOrderDetailVO(order, issue);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ResultCallbackVO handleResultCallback(ResultCallbackDTO request) {
        verifySign(request);
        SsqNumberUtil.parseDrawResult(request.getResult());

        String callbackId = request.getIssueNo() + ":" + request.getTimestamp();
        if (idempotentService.isCallbackProcessed(callbackId)) {
            return successResponse();
        }
        if (lotteryDrawResultMapper.selectByCallbackId(callbackId) != null) {
            return successResponse();
        }

        LotteryIssue issue = lotteryIssueMapper.selectByTypeAndIssueNoForUpdate(
                LotteryType.SSQ.getCode(), request.getIssueNo());
        if (issue == null) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "期号不存在");
        }
        if (issue.getStatus() == IssueStatus.DRAWN.getCode()
                && request.getResult().equals(issue.getDrawNumbers())) {
            return successResponse();
        }

        LocalDateTime now = LocalDateTime.now();
        LotteryDrawResult drawResult = new LotteryDrawResult();
        drawResult.setLotteryType(LotteryType.SSQ.getCode());
        drawResult.setPeriod(request.getIssueNo());
        drawResult.setDrawNumbers(request.getResult());
        drawResult.setDrawTime(now);
        drawResult.setSource("THIRD_PARTY");
        drawResult.setCallbackId(callbackId);
        drawResult.setSignVerified(1);
        drawResult.setStatus(1);
        drawResult.setConfirmedAt(now);
        drawResult.setCreatedAt(now);
        try {
            lotteryDrawResultMapper.insert(drawResult);
        } catch (DuplicateKeyException ignored) {
            return successResponse();
        }

        issue.setDrawNumbers(request.getResult());
        issue.setDrawTime(now);
        issue.setStatus(IssueStatus.DRAWN.getCode());
        issue.setUpdatedAt(now);
        lotteryIssueMapper.updateById(issue);

        idempotentService.markCallbackProcessed(callbackId);
        lotteryMqProducer.publishResult(request.getIssueNo(), request.getResult(), callbackId);
        lotteryMqProducer.publishSettlement(request.getIssueNo(), callbackId);
        return successResponse();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void settleByIssue(String issueNo, String drawNumbers, String callbackId) {
        LotteryIssue issue = lotteryIssueMapper.selectByTypeAndIssueNoForUpdate(
                LotteryType.SSQ.getCode(), issueNo);
        if (issue == null) {
            return;
        }
        if (issue.getStatus() == IssueStatus.SETTLED.getCode()) {
            return;
        }
        issue.setStatus(IssueStatus.SETTLING.getCode());
        issue.setUpdatedAt(LocalDateTime.now());
        lotteryIssueMapper.updateById(issue);

        List<LotteryOrder> orders = lotteryOrderMapper.selectPendingByIssue(LotteryType.SSQ.getCode(), issueNo);
        for (LotteryOrder order : orders) {
            settleOrder(order, drawNumbers, callbackId);
        }

        issue.setStatus(IssueStatus.SETTLED.getCode());
        issue.setUpdatedAt(LocalDateTime.now());
        lotteryIssueMapper.updateById(issue);
        processChasesAfterDraw(issueNo);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void processChaseNextPeriod(String chaseNo, String nextIssueNo) {
        LotteryChase chase = lotteryChaseMapper.selectByChaseNoForUpdate(chaseNo);
        if (chase == null || chase.getStatus() != ChaseStatus.ACTIVE.getCode()) {
            return;
        }
        if (chase.getRemainingPeriods() == null || chase.getRemainingPeriods() <= 0) {
            chase.setStatus(ChaseStatus.COMPLETED.getCode());
            chase.setUpdatedAt(LocalDateTime.now());
            lotteryChaseMapper.updateById(chase);
            return;
        }

        LotteryIssue issue = lotteryIssueMapper.selectByTypeAndIssueNoForUpdate(
                chase.getLotteryType(), nextIssueNo);
        if (issue == null || issue.getStatus() != IssueStatus.ON_SALE.getCode()
                || issue.getSaleEnd().isBefore(LocalDateTime.now())) {
            return;
        }

        SsqCompoundUtil.ExpandResult expanded = SsqCompoundUtil.expand(
                chase.getBetNumbers(), false, lotteryProperties.getMaxCompoundLines());
        int chaseSeq = chase.getTotalPeriods() - chase.getRemainingPeriods();
        createChaseOrder(chase.getUserId(), null, chase, nextIssueNo, expanded.getLines(), chaseSeq + 1);
        chase.setRemainingPeriods(chase.getRemainingPeriods() - 1);
        if (chase.getRemainingPeriods() <= 0) {
            chase.setStatus(ChaseStatus.COMPLETED.getCode());
        }
        chase.setUpdatedAt(LocalDateTime.now());
        lotteryChaseMapper.updateById(chase);
    }

    private void settleOrder(LotteryOrder order, String drawNumbers, String callbackId) {
        LotteryOrder locked = lotteryOrderMapper.selectByOrderNoForUpdate(order.getOrderNo());
        if (!isAwaitingDraw(locked)) {
            return;
        }
        if (lotterySettlementMapper.selectByCallbackAndOrder(callbackId, locked.getOrderNo()) != null) {
            return;
        }

        SsqPrizeUtil.PrizeResult prize = matchOrderPrize(locked, drawNumbers);

        LedgerCommand command = buildLedgerCommand(locked.getUserId(), locked.getOrderNo(),
                locked.getAmount(), "LOTTERY:SETTLE:" + locked.getOrderNo(), LedgerBizType.LOTTERY_BET);
        if (prize.isWin()) {
            command.setSettleType(SettleType.WIN);
            command.setWinAmount(prize.getPrizeAmount());
        } else {
            command.setSettleType(SettleType.LOSE);
        }

        LedgerResult ledgerResult = ledgerService.settle(command);

        locked.setPrizeLevel(prize.getPrizeLevel());
        locked.setPrizeAmount(prize.getPrizeAmount());
        locked.setStatus(prize.isWin() ? OrderStatus.SETTLED.getCode() : OrderStatus.LOSE.getCode());
        locked.setPrizeLedgerId(ledgerResult.getLedgerId());
        locked.setUpdatedAt(LocalDateTime.now());
        lotteryOrderMapper.updateById(locked);

        insertSettlement(locked, drawNumbers, callbackId, prize, ledgerResult.getLedgerId());

        if (prize.isWin() && locked.getIsChase() != null && locked.getIsChase() == 1
                && StringUtils.hasText(locked.getChaseId())) {
            handleChaseWinStop(locked.getChaseId());
        }
    }

    private SsqPrizeUtil.PrizeResult matchOrderPrize(LotteryOrder order, String drawNumbers) {
        List<LotteryBetLine> lines = lotteryBetLineMapper.selectByOrderNo(order.getOrderNo());
        if (lines.isEmpty()) {
            return SsqPrizeUtil.match(order.getBetNumbers(), drawNumbers, order.getMultiple());
        }
        int bestLevel = 0;
        BigDecimal totalPrize = BigDecimal.ZERO;
        for (LotteryBetLine line : lines) {
            SsqPrizeUtil.PrizeResult linePrize = SsqPrizeUtil.match(
                    line.getNumbers(), drawNumbers, order.getMultiple());
            line.setStatus(linePrize.isWin() ? 1 : 2);
            line.setPrizeLevel(linePrize.getPrizeLevel());
            line.setPrizeAmount(linePrize.getPrizeAmount());
            lotteryBetLineMapper.updateById(line);
            if (linePrize.isWin()) {
                totalPrize = totalPrize.add(linePrize.getPrizeAmount());
                if (linePrize.getPrizeLevel() < bestLevel || bestLevel == 0) {
                    bestLevel = linePrize.getPrizeLevel();
                }
            }
        }
        if (totalPrize.compareTo(BigDecimal.ZERO) > 0) {
            return SsqPrizeUtil.PrizeResult.builder()
                    .prizeLevel(bestLevel)
                    .prizeAmount(totalPrize)
                    .win(true)
                    .build();
        }
        return SsqPrizeUtil.PrizeResult.builder()
                .prizeLevel(0)
                .prizeAmount(BigDecimal.ZERO)
                .win(false)
                .build();
    }

    private boolean isAwaitingDraw(LotteryOrder order) {
        if (order.getStatus() == OrderStatus.FROZEN.getCode()) {
            return true;
        }
        return order.getStatus() == OrderStatus.PENDING.getCode() && order.getFreezeLedgerId() != null;
    }

    private void handleChaseWinStop(String chaseNo) {
        LotteryChase chase = lotteryChaseMapper.selectByChaseNoForUpdate(chaseNo);
        if (chase == null || chase.getStatus() != ChaseStatus.ACTIVE.getCode()) {
            return;
        }
        if (chase.getStopOnWin() != null && chase.getStopOnWin() == 1) {
            List<LotteryOrder> pendingOrders = lotteryOrderMapper.selectPendingByChase(chaseNo);
            for (LotteryOrder pending : pendingOrders) {
                unfreezeOrder(pending);
                pending.setStatus(OrderStatus.CANCELLED.getCode());
                pending.setUpdatedAt(LocalDateTime.now());
                lotteryOrderMapper.updateById(pending);
            }
            chase.setRemainingPeriods(0);
            chase.setStatus(ChaseStatus.WIN_STOPPED.getCode());
            chase.setUpdatedAt(LocalDateTime.now());
            lotteryChaseMapper.updateById(chase);
        }
    }

    private void processChasesAfterDraw(String issueNo) {
        List<LotteryChase> activeChases = lotteryChaseMapper.selectActiveChases();
        for (LotteryChase chase : activeChases) {
            if (chase.getRemainingPeriods() == null || chase.getRemainingPeriods() <= 0) {
                continue;
            }
            LotteryIssue nextIssue = lotteryIssueMapper.selectNextIssue(chase.getLotteryType(), issueNo);
            if (nextIssue != null) {
                lotteryMqProducer.publishChase(chase.getChaseNo(), nextIssue.getIssueNo());
            }
        }
    }

    private String createChaseOrder(Long userId, String clientIp, LotteryChase chase, String issueNo,
                                    List<String> lines, int chaseSeq) {
        loadOpenIssue(chase.getLotteryType(), issueNo);
        String orderNo = "LO" + snowflakeIdGenerator.nextId();
        String traceId = orderNo;
        evaluateRisk(userId, clientIp, orderNo, chase.getAmountPerPeriod());

        LotteryOrder order = buildOrder(userId, orderNo, chase.getLotteryType(), issueNo,
                BetMode.SINGLE.getCode(), chase.getBetNumbers(), chase.getBetCount(), chase.getMultiple(),
                chase.getAmountPerPeriod(), true, chase.getChaseNo(), chase.getRemainingPeriods(),
                chaseSeq, null, clientIp);
        lotteryOrderMapper.insert(order);
        insertBetLines(orderNo, lines);

        fundAuditTraceService.append(traceId, userId, orderNo, "LOTTERY_BET", "BET_PLACED",
                "lottery_order", order.getId(), orderNo, chase.getAmountPerPeriod(),
                BigDecimal.ZERO, BigDecimal.ZERO, "追号订单已创建，待异步冻结");
        lotteryOutboxService.saveWalletFreeze(orderNo, order.getId(), userId, chase.getAmountPerPeriod(), traceId);
        return orderNo;
    }

    private void insertBetLines(String orderNo, List<String> lines) {
        LocalDateTime now = LocalDateTime.now();
        int lineNo = 1;
        for (String numbers : lines) {
            LotteryBetLine line = new LotteryBetLine();
            line.setOrderNo(orderNo);
            line.setLineNo(lineNo++);
            line.setNumbers(numbers);
            line.setStatus(0);
            line.setPrizeAmount(BigDecimal.ZERO);
            line.setCreatedAt(now);
            lotteryBetLineMapper.insert(line);
        }
    }

    private void evaluateRisk(Long userId, String clientIp, String orderNo, BigDecimal amount) {
        RiskEvaluateDTO riskDto = new RiskEvaluateDTO();
        riskDto.setUserId(userId);
        riskDto.setBizType("LOTTERY_BET");
        riskDto.setBizOrderNo(orderNo);
        riskDto.setAmount(amount);
        riskDto.setClientIp(clientIp);
        RiskEvaluateVO riskResult = riskEngineService.evaluate(riskDto);
        if (RiskDecisionEnum.FREEZE.name().equals(riskResult.getDecision())
                || RiskDecisionEnum.BLOCK.name().equals(riskResult.getDecision())) {
            throw new BizException(ResultCodeEnum.ACCOUNT_FROZEN, riskResult.getMessage());
        }
    }

    private void unfreezeOrder(LotteryOrder order) {
        if (order.getFreezeLedgerId() == null) {
            return;
        }
        LedgerCommand command = buildLedgerCommand(order.getUserId(), order.getOrderNo(),
                order.getAmount(), "LOTTERY:UNFREEZE:" + order.getOrderNo(), LedgerBizType.LOTTERY_BET);
        ledgerService.unfreeze(command);
    }

    private void insertSettlement(LotteryOrder order, String drawNumbers, String callbackId,
                                  SsqPrizeUtil.PrizeResult prize, Long ledgerId) {
        LotterySettlement settlement = new LotterySettlement();
        settlement.setSettlementNo("LS" + snowflakeIdGenerator.nextId());
        settlement.setOrderNo(order.getOrderNo());
        settlement.setIssueNo(order.getPeriod());
        settlement.setLotteryType(order.getLotteryType());
        settlement.setPrizeLevel(prize.getPrizeLevel());
        settlement.setPrizeAmount(prize.getPrizeAmount());
        settlement.setNetAmount(prize.isWin()
                ? prize.getPrizeAmount().subtract(order.getAmount())
                : order.getAmount().negate());
        settlement.setCallbackId(callbackId);
        settlement.setStatus(SettlementStatus.SETTLED.getCode());
        settlement.setSettleLedgerId(ledgerId);
        settlement.setSettledAt(LocalDateTime.now());
        settlement.setCreatedAt(LocalDateTime.now());
        try {
            lotterySettlementMapper.insert(settlement);
        } catch (DuplicateKeyException ignored) {
            // idempotent
        }
    }

    private LotteryOrder buildOrder(Long userId, String orderNo, String lotteryType, String issueNo,
                                    int betMode, String betNumbers, int betCount, int multiple, BigDecimal amount,
                                    boolean chase, String chaseNo, Integer chaseRemaining, Integer chaseSeq,
                                    String idempotentKey, String clientIp) {
        LotteryOrder order = new LotteryOrder();
        order.setOrderNo(orderNo);
        order.setUserId(userId);
        order.setLotteryType(lotteryType);
        order.setPeriod(issueNo);
        order.setBetMode(betMode);
        order.setBetNumbers(betNumbers);
        order.setBetCount(betCount);
        order.setMultiple(multiple);
        order.setAmount(amount);
        order.setIsChase(chase ? 1 : 0);
        order.setChaseId(chaseNo);
        order.setChaseRemaining(chaseRemaining);
        order.setChaseSeq(chaseSeq);
        order.setStatus(OrderStatus.PENDING.getCode());
        order.setPrizeAmount(BigDecimal.ZERO);
        order.setIdempotentKey(idempotentKey);
        order.setClientIp(clientIp);
        order.setCreatedAt(LocalDateTime.now());
        order.setUpdatedAt(LocalDateTime.now());
        return order;
    }

    private LotteryIssue loadOpenIssue(String lotteryType, String issueNo) {
        LotteryIssue issue = lotteryIssueMapper.selectByTypeAndIssueNoForUpdate(lotteryType, issueNo);
        if (issue == null) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "期号不存在");
        }
        if (issue.getStatus() != IssueStatus.ON_SALE.getCode()
                || issue.getSaleEnd().isBefore(LocalDateTime.now())) {
            throw new BizException(ResultCodeEnum.ORDER_STATUS_ERROR, "期号已截止");
        }
        return issue;
    }

    private void validateMultiple(int multiple) {
        if (multiple > lotteryProperties.getMaxMultiple()) {
            throw new BizException(ResultCodeEnum.BET_LIMIT_EXCEEDED, "倍数超限");
        }
    }

    private BigDecimal calcAmount(int betCount, int multiple) {
        return lotteryProperties.getPricePerBet()
                .multiply(BigDecimal.valueOf(betCount))
                .multiply(BigDecimal.valueOf(multiple))
                .setScale(4, RoundingMode.HALF_UP);
    }

    private LedgerCommand buildLedgerCommand(Long userId, String orderNo, BigDecimal amount,
                                             String idempotentKey, LedgerBizType bizType) {
        LedgerCommand command = new LedgerCommand();
        command.setIdempotentKey(idempotentKey);
        command.setUserId(userId);
        command.setAccountType(AccountType.FIAT);
        command.setCurrency("CNY");
        command.setBizType(bizType);
        command.setBizOrderNo(orderNo);
        command.setAmount(amount);
        command.setRemark("彩票投注");
        return command;
    }

    private void verifySign(ResultCallbackDTO request) {
        String content = LotterySignUtil.buildSignContent(
                request.getIssueNo(), request.getResult(), request.getTimestamp());
        if (!LotterySignUtil.verify(lotteryProperties.getApiKey(), content, request.getSign())) {
            throw new BizException(ResultCodeEnum.SIGN_VERIFY_FAILED);
        }
    }

    private LotteryType parseLotteryType(String code) {
        if (!StringUtils.hasText(code)) {
            return LotteryType.SSQ;
        }
        return LotteryType.fromCode(code);
    }

    private IssueVO toIssueVO(LotteryIssue issue) {
        IssueStatus status = IssueStatus.fromCode(issue.getStatus());
        return IssueVO.builder()
                .issueNo(issue.getIssueNo())
                .lotteryType(issue.getLotteryType())
                .lotteryTypeDesc(LotteryType.SSQ.getDesc())
                .saleStart(issue.getSaleStart())
                .saleEnd(issue.getSaleEnd())
                .drawTime(issue.getDrawTime())
                .drawNumbers(issue.getDrawNumbers())
                .status(issue.getStatus())
                .statusDesc(status.getDesc())
                .build();
    }

    /**
     * 无可售期号时自动续期最近一期或创建默认期次，避免前端包号/投注入口长期不可用。
     */
    private LotteryIssue ensureOnSaleIssue(String lotteryType) {
        LocalDateTime now = LocalDateTime.now();
        LotteryIssue latest = lotteryIssueMapper.selectLatestByType(lotteryType);
        if (latest != null) {
            latest.setStatus(IssueStatus.ON_SALE.getCode());
            if (latest.getSaleStart() == null || latest.getSaleStart().isAfter(now)) {
                latest.setSaleStart(now.minusDays(1));
            }
            latest.setSaleEnd(now.plusDays(2));
            latest.setUpdatedAt(now);
            lotteryIssueMapper.updateById(latest);
            return latest;
        }

        LotteryIssue created = new LotteryIssue();
        created.setId(snowflakeIdGenerator.nextId());
        created.setIssueNo(now.getYear() + "001");
        created.setLotteryType(lotteryType);
        created.setSaleStart(now.minusDays(1));
        created.setSaleEnd(now.plusDays(2));
        created.setStatus(IssueStatus.ON_SALE.getCode());
        created.setCreatedAt(now);
        created.setUpdatedAt(now);
        lotteryIssueMapper.insert(created);
        return created;
    }

    private OrderVO toOrderVO(LotteryOrder order) {
        OrderStatus status = OrderStatus.fromCode(order.getStatus());
        return OrderVO.builder()
                .orderNo(order.getOrderNo())
                .lotteryType(order.getLotteryType())
                .issueNo(order.getPeriod())
                .betNumbers(order.getBetNumbers())
                .betCount(order.getBetCount())
                .multiple(order.getMultiple())
                .amount(order.getAmount())
                .chase(order.getIsChase() != null && order.getIsChase() == 1)
                .chaseNo(order.getChaseId())
                .status(order.getStatus())
                .statusDesc(status.getDesc())
                .prizeLevel(order.getPrizeLevel())
                .prizeAmount(order.getPrizeAmount())
                .createdAt(order.getCreatedAt())
                .build();
    }

    private OrderDetailVO toOrderDetailVO(LotteryOrder order, LotteryIssue issue) {
        OrderStatus status = OrderStatus.fromCode(order.getStatus());
        return OrderDetailVO.builder()
                .orderNo(order.getOrderNo())
                .lotteryType(order.getLotteryType())
                .issueNo(order.getPeriod())
                .betNumbers(order.getBetNumbers())
                .betCount(order.getBetCount())
                .multiple(order.getMultiple())
                .amount(order.getAmount())
                .chase(order.getIsChase() != null && order.getIsChase() == 1)
                .chaseNo(order.getChaseId())
                .chaseRemaining(order.getChaseRemaining())
                .status(order.getStatus())
                .statusDesc(status.getDesc())
                .prizeLevel(order.getPrizeLevel())
                .prizeAmount(order.getPrizeAmount())
                .drawNumbers(issue != null ? issue.getDrawNumbers() : null)
                .createdAt(order.getCreatedAt())
                .updatedAt(order.getUpdatedAt())
                .build();
    }

    private ResultCallbackVO successResponse() {
        return ResultCallbackVO.builder().code("SUCCESS").message("success").build();
    }
}
