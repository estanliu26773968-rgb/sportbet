package com.sportbet.casino.dragontiger.service;

import com.sportbet.casino.dragontiger.domain.entity.DragonTigerOrder;
import com.sportbet.casino.dragontiger.domain.enums.DtSettleStatus;
import com.sportbet.casino.dragontiger.engine.model.DtPayoutResult;
import com.sportbet.casino.dragontiger.mq.DragonTigerMessage;
import com.sportbet.casino.dragontiger.mq.DragonTigerMqConstants;
import com.sportbet.casino.dragontiger.mq.DragonTigerMqProducer;
import com.sportbet.casino.support.CasinoOutboxService;
import com.sportbet.wallet.domain.enums.SettleType;
import org.springframework.stereotype.Component;

@Component
public class DragonTigerSettlementFacade {

    private final CasinoOutboxService casinoOutboxService;
    private final DragonTigerMqProducer mqProducer;

    public DragonTigerSettlementFacade(CasinoOutboxService casinoOutboxService,
                                       DragonTigerMqProducer mqProducer) {
        this.casinoOutboxService = casinoOutboxService;
        this.mqProducer = mqProducer;
    }

    public void publishOutboxAndMq(DragonTigerOrder order, DtPayoutResult payout, String traceId) {
        casinoOutboxService.saveWalletFreeze(
                DragonTigerMqConstants.AGGREGATE_TYPE,
                order.getOrderNo(),
                order.getId(),
                order.getUserId(),
                order.getTotalBet(),
                DragonTigerMqConstants.IDEMPOTENT_PREFIX,
                traceId);

        SettleType settleType = payout.getSettleStatus() == DtSettleStatus.WIN
                ? SettleType.WIN : SettleType.LOSE;
        casinoOutboxService.saveWalletSettle(
                DragonTigerMqConstants.AGGREGATE_TYPE,
                order.getOrderNo(),
                order.getId(),
                order.getUserId(),
                order.getTotalBet(),
                order.getTotalPayout(),
                settleType,
                DragonTigerMqConstants.IDEMPOTENT_PREFIX,
                traceId);

        DragonTigerMessage created = buildMessage(order);
        mqProducer.publishRoundCreated(created);

        DragonTigerMessage settled = buildMessage(order);
        mqProducer.publishRoundSettled(settled);
    }

    private DragonTigerMessage buildMessage(DragonTigerOrder order) {
        DragonTigerMessage message = new DragonTigerMessage();
        message.setOrderNo(order.getOrderNo());
        message.setUserId(order.getUserId());
        message.setTableId(order.getTableId());
        message.setTotalBet(order.getTotalBet());
        message.setTotalPayout(order.getTotalPayout());
        message.setWinner(order.getWinner());
        message.setDragonCard(order.getDragonCard());
        message.setTigerCard(order.getTigerCard());
        message.setSettleStatus(order.getSettleStatus());
        message.setDebugSeed(order.getDebugSeed());
        return message;
    }
}
