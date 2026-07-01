package com.sportbet.casino.roulette.service;

import com.sportbet.casino.roulette.domain.entity.RouletteOrder;
import com.sportbet.casino.roulette.domain.enums.RlSettleStatus;
import com.sportbet.casino.roulette.engine.model.RlPayoutResult;
import com.sportbet.casino.roulette.mq.RouletteMessage;
import com.sportbet.casino.roulette.mq.RouletteMqConstants;
import com.sportbet.casino.roulette.mq.RouletteMqProducer;
import com.sportbet.casino.support.CasinoOutboxService;
import com.sportbet.wallet.domain.enums.SettleType;
import org.springframework.stereotype.Component;

@Component
public class RouletteSettlementFacade {

    private final CasinoOutboxService casinoOutboxService;
    private final RouletteMqProducer rouletteMqProducer;

    public RouletteSettlementFacade(CasinoOutboxService casinoOutboxService,
                                    RouletteMqProducer rouletteMqProducer) {
        this.casinoOutboxService = casinoOutboxService;
        this.rouletteMqProducer = rouletteMqProducer;
    }

    public void publishOutboxAndMq(RouletteOrder order, RlPayoutResult payout, String traceId) {
        casinoOutboxService.saveWalletFreeze(
                RouletteMqConstants.AGGREGATE_TYPE,
                order.getOrderNo(),
                order.getId(),
                order.getUserId(),
                order.getTotalBet(),
                RouletteMqConstants.IDEMPOTENT_PREFIX,
                traceId);

        SettleType settleType = payout.getSettleStatus() == RlSettleStatus.WIN
                ? SettleType.WIN : SettleType.LOSE;
        casinoOutboxService.saveWalletSettle(
                RouletteMqConstants.AGGREGATE_TYPE,
                order.getOrderNo(),
                order.getId(),
                order.getUserId(),
                order.getTotalBet(),
                order.getTotalPayout(),
                settleType,
                RouletteMqConstants.IDEMPOTENT_PREFIX,
                traceId);

        RouletteMessage created = buildMessage(order);
        rouletteMqProducer.publishSpinCreated(created);

        RouletteMessage settled = buildMessage(order);
        rouletteMqProducer.publishSpinSettled(settled);
    }

    private RouletteMessage buildMessage(RouletteOrder order) {
        RouletteMessage message = new RouletteMessage();
        message.setOrderNo(order.getOrderNo());
        message.setUserId(order.getUserId());
        message.setTableId(order.getTableId());
        message.setTotalBet(order.getTotalBet());
        message.setTotalPayout(order.getTotalPayout());
        message.setSpinResult(order.getSpinResult());
        message.setSettleStatus(order.getSettleStatus());
        message.setDebugSeed(order.getDebugSeed());
        return message;
    }
}
