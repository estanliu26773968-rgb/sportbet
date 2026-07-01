package com.sportbet.sportsbook.parlay.service.impl;

import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import com.sportbet.outbox.domain.enums.OutboxEventType;
import com.sportbet.outbox.service.OutboxService;
import com.sportbet.sportsbook.domain.entity.MatchInfo;
import com.sportbet.sportsbook.domain.enums.MatchStatus;
import com.sportbet.sportsbook.mapper.MatchInfoMapper;
import com.sportbet.sportsbook.parlay.domain.entity.ParlayItem;
import com.sportbet.sportsbook.parlay.domain.entity.ParlayOrder;
import com.sportbet.sportsbook.parlay.domain.enums.ParlayItemResult;
import com.sportbet.sportsbook.parlay.domain.enums.ParlayOrderStatus;
import com.sportbet.sportsbook.parlay.domain.enums.ParlaySettleStatus;
import com.sportbet.sportsbook.parlay.engine.ParlaySettlementAggregator;
import com.sportbet.sportsbook.parlay.engine.ParlaySettlementCalculator;
import com.sportbet.sportsbook.parlay.mapper.ParlayItemMapper;
import com.sportbet.sportsbook.parlay.mapper.ParlayOrderMapper;
import com.sportbet.sportsbook.parlay.mq.ParlayMessage;
import com.sportbet.sportsbook.parlay.mq.ParlayMqProducer;
import com.sportbet.risk.exposure.service.RiskExposureService;
import com.sportbet.sportsbook.parlay.service.ParlaySettlementService;
import com.sportbet.sportsbook.parlay.support.ParlayLegResultEvaluator;
import com.sportbet.wallet.domain.enums.AccountType;
import com.sportbet.wallet.domain.enums.LedgerBizType;
import com.sportbet.wallet.domain.enums.SettleType;
import com.sportbet.wallet.mq.WalletLedgerMessage;
import com.sportbet.wallet.support.FundAuditTraceService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
public class ParlaySettlementServiceImpl implements ParlaySettlementService {

    private final MatchInfoMapper matchInfoMapper;
    private final ParlayOrderMapper parlayOrderMapper;
    private final ParlayItemMapper parlayItemMapper;
    private final OutboxService outboxService;
    private final ParlayMqProducer parlayMqProducer;
    private final FundAuditTraceService fundAuditTraceService;
    private final ObjectMapper objectMapper;
    private final RiskExposureService riskExposureService;

    public ParlaySettlementServiceImpl(MatchInfoMapper matchInfoMapper,
                                       ParlayOrderMapper parlayOrderMapper,
                                       ParlayItemMapper parlayItemMapper,
                                       OutboxService outboxService,
                                       ParlayMqProducer parlayMqProducer,
                                       FundAuditTraceService fundAuditTraceService,
                                       ObjectMapper objectMapper,
                                       RiskExposureService riskExposureService) {
        this.matchInfoMapper = matchInfoMapper;
        this.parlayOrderMapper = parlayOrderMapper;
        this.parlayItemMapper = parlayItemMapper;
        this.outboxService = outboxService;
        this.parlayMqProducer = parlayMqProducer;
        this.fundAuditTraceService = fundAuditTraceService;
        this.objectMapper = objectMapper;
        this.riskExposureService = riskExposureService;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void settleByMatch(Long matchId) {
        MatchInfo match = matchInfoMapper.selectById(matchId);
        if (match == null) {
            return;
        }
        if (match.getMatchStatus() != MatchStatus.FINISHED.getCode()
                && match.getMatchStatus() != MatchStatus.CANCELLED.getCode()) {
            return;
        }

        List<ParlayItem> touchedItems = parlayItemMapper.selectUnsettledByMatchId(matchId);
        Set<String> orderNos = new LinkedHashSet<>();
        for (ParlayItem item : touchedItems) {
            if (StringUtils.hasText(item.getOrderNo())) {
                orderNos.add(item.getOrderNo());
            }
        }
        for (String orderNo : orderNos) {
            settleParlayOrder(orderNo, match);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelParlayOrder(String orderNo, String reason) {
        ParlayOrder locked = parlayOrderMapper.selectByOrderNoForUpdate(orderNo);
        if (locked == null) {
            throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND, "串关订单不存在");
        }
        if (!ParlayOrderStatus.ACCEPTED.getCode().equals(locked.getStatus())) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "仅已接单串关可取消");
        }
        List<ParlayItem> items = parlayItemMapper.selectByParlayOrderId(locked.getId());
        for (ParlayItem item : items) {
            item.setResult(ParlayItemResult.VOID.getCode());
            parlayItemMapper.updateById(item);
        }
        finalizeSettlement(locked, items, ParlaySettleStatus.CANCEL, reason);
    }

    private void settleParlayOrder(String orderNo, MatchInfo triggerMatch) {
        ParlayOrder locked = parlayOrderMapper.selectByOrderNoForUpdate(orderNo);
        if (locked == null || !ParlayOrderStatus.ACCEPTED.getCode().equals(locked.getStatus())) {
            return;
        }

        List<ParlayItem> items = parlayItemMapper.selectByParlayOrderId(locked.getId());
        Map<Long, MatchInfo> matchCache = new HashMap<>();
        matchCache.put(triggerMatch.getId(), triggerMatch);

        List<String> legResults = new ArrayList<>();
        for (ParlayItem item : items) {
            MatchInfo match = matchCache.computeIfAbsent(item.getMatchId(), matchInfoMapper::selectById);
            if (match == null) {
                legResults.add(null);
                continue;
            }
            if (!StringUtils.hasText(item.getResult())) {
                String result = ParlayLegResultEvaluator.evaluateLeg(match, item);
                item.setResult(result);
                parlayItemMapper.updateById(item);
            }
            legResults.add(item.getResult());
        }

        if (legResults.stream().anyMatch(r -> !StringUtils.hasText(r))) {
            return;
        }

        ParlaySettleStatus settleStatus = ParlaySettlementAggregator.aggregate(legResults);
        finalizeSettlement(locked, items, settleStatus, "串关赛果结算");
    }

    private void finalizeSettlement(ParlayOrder order, List<ParlayItem> items,
                                    ParlaySettleStatus settleStatus, String remark) {
        BigDecimal payout = ParlaySettlementCalculator.calculatePayout(
                order.getStakeAmount(), items, settleStatus);
        saveWalletSettleOutbox(order, settleStatus, payout, remark);

        int claimed = parlayOrderMapper.transitionToSettled(
                order.getOrderNo(),
                ParlayOrderStatus.ACCEPTED.getCode(),
                ParlayOrderStatus.SETTLED.getCode(),
                settleStatus.getCode(),
                payout);
        if (claimed == 0) {
            log.debug("finalizeSettlement skipped (already settled), orderNo={}", order.getOrderNo());
            return;
        }

        fundAuditTraceService.append(order.getOrderNo(), order.getUserId(), order.getOrderNo(),
                "SPORT_PARLAY", "PARLAY_SETTLED", "sport_parlay_order", order.getId(), order.getOrderNo(),
                order.getStakeAmount(), payout, BigDecimal.ZERO, remark);

        publishParlaySettled(order, settleStatus, payout);
        riskExposureService.releaseOnSettle(order.getOrderNo(), settleStatus.getCode());
    }

    private void saveWalletSettleOutbox(ParlayOrder order, ParlaySettleStatus settleStatus,
                                      BigDecimal payout, String remark) {
        try {
            WalletLedgerMessage msg = new WalletLedgerMessage();
            msg.setOperation("SETTLE");
            msg.setIdempotentKey("SPORT:SETTLE:" + order.getOrderNo());
            msg.setUserId(order.getUserId());
            msg.setAccountType(AccountType.FIAT);
            msg.setCurrency("CNY");
            msg.setBizType(LedgerBizType.SPORT_SETTLE);
            msg.setBizOrderNo(order.getOrderNo());
            msg.setAmount(order.getStakeAmount());
            msg.setWinAmount(payout);
            msg.setSettleType(resolveSettleType(settleStatus));
            Map<String, Object> meta = new HashMap<>();
            meta.put("parlayOrderId", order.getId());
            meta.put("settleStatus", settleStatus.getCode());
            meta.put("traceId", order.getOrderNo());
            meta.put("orderKind", "PARLAY");
            meta.put("remark", remark);
            msg.setRemark(objectMapper.writeValueAsString(meta));
            outboxService.save("PARLAY_ORDER", order.getOrderNo(), OutboxEventType.WALLET_SETTLE,
                    objectMapper.writeValueAsString(msg), order.getOrderNo());
        } catch (Exception ex) {
            throw new BizException(ResultCodeEnum.SYSTEM_BUSY, "串关结算账变事件写入失败");
        }
    }

    private SettleType resolveSettleType(ParlaySettleStatus settleStatus) {
        return switch (settleStatus) {
            case WIN, HALF_WIN, HALF_LOSE -> SettleType.WIN;
            case LOSE -> SettleType.LOSE;
            case VOID, CANCEL -> SettleType.PUSH;
        };
    }

    private void publishParlaySettled(ParlayOrder order, ParlaySettleStatus settleStatus, BigDecimal payout) {
        ParlayMessage message = new ParlayMessage();
        message.setOrderNo(order.getOrderNo());
        message.setUserId(order.getUserId());
        message.setBetType(order.getBetType());
        message.setBetCount(order.getBetCount());
        message.setStakeAmount(order.getStakeAmount());
        message.setTotalOdds(order.getTotalOdds());
        message.setPotentialWin(order.getPotentialWin());
        message.setSettleStatus(settleStatus.getCode());
        message.setActualWin(payout);
        parlayMqProducer.publishParlaySettled(message);
    }
}
