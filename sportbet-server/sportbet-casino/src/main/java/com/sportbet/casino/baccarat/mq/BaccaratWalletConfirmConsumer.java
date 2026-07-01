package com.sportbet.casino.baccarat.mq;

import com.rabbitmq.client.Channel;
import com.sportbet.casino.baccarat.entity.BaccaratBetOrder;
import com.sportbet.casino.baccarat.enums.BaccaratOrderStatus;
import com.sportbet.casino.baccarat.mapper.BaccaratBetOrderMapper;
import com.sportbet.common.mq.MqIdempotentService;
import com.sportbet.wallet.mq.WalletConfirmedMessage;
import com.sportbet.wallet.support.FundAuditTraceService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.math.BigDecimal;

@Slf4j
@Component
public class BaccaratWalletConfirmConsumer {

    private static final String ORDER_PREFIX = "BB";

    private final BaccaratBetOrderMapper betOrderMapper;
    private final BaccaratMqProducer baccaratMqProducer;
    private final MqIdempotentService idempotentService;
    private final FundAuditTraceService fundAuditTraceService;

    public BaccaratWalletConfirmConsumer(BaccaratBetOrderMapper betOrderMapper,
                                         BaccaratMqProducer baccaratMqProducer,
                                         MqIdempotentService idempotentService,
                                         FundAuditTraceService fundAuditTraceService) {
        this.betOrderMapper = betOrderMapper;
        this.baccaratMqProducer = baccaratMqProducer;
        this.idempotentService = idempotentService;
        this.fundAuditTraceService = fundAuditTraceService;
    }

    @RabbitListener(queues = BaccaratMqConstants.QUEUE_WALLET_CONFIRM)
    @Transactional(rollbackFor = Exception.class)
    public void onMessage(WalletConfirmedMessage message, Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        if (message.getOrderNo() == null || !message.getOrderNo().startsWith(ORDER_PREFIX)) {
            channel.basicAck(deliveryTag, false);
            return;
        }
        String msgId = message.getMessageId() != null ? message.getMessageId() : message.getOrderNo();
        if (!idempotentService.tryConsume(msgId, BaccaratMqConstants.QUEUE_WALLET_CONFIRM, "baccarat-confirm")) {
            channel.basicAck(deliveryTag, false);
            return;
        }
        try {
            BaccaratBetOrder order = betOrderMapper.selectByOrderNo(message.getOrderNo());
            if (order == null) {
                channel.basicAck(deliveryTag, false);
                return;
            }
            if (order.getStatus() != BaccaratOrderStatus.PENDING.getCode()) {
                channel.basicAck(deliveryTag, false);
                return;
            }
            if (message.isSuccess()) {
                order.setStatus(BaccaratOrderStatus.FROZEN.getCode());
                order.setFreezeLedgerId(message.getLedgerId());
                order.setUpdatedAt(java.time.LocalDateTime.now());
                betOrderMapper.updateById(order);
                fundAuditTraceService.append(message.getTraceId(), order.getUserId(), order.getOrderNo(),
                        "CASINO_BET", "BET_CONFIRMED", "baccarat_bet_order", order.getId(), order.getOrderNo(),
                        order.getTotalStake(), BigDecimal.ZERO, BigDecimal.ZERO, "钱包冻结确认成功");
                BaccaratMessage betMsg = new BaccaratMessage();
                betMsg.setEventType("BET_PLACED");
                betMsg.setBizNo(order.getOrderNo());
                betMsg.setUserId(order.getUserId());
                betMsg.setTableId(order.getTableId());
                betMsg.setRoundId(order.getRoundId());
                betMsg.setRoundNo(order.getRoundNo());
                betMsg.setAmount(order.getTotalStake());
                baccaratMqProducer.publishBet(betMsg);
            } else {
                order.setStatus(BaccaratOrderStatus.CANCELLED.getCode());
                order.setUpdatedAt(java.time.LocalDateTime.now());
                betOrderMapper.updateById(order);
                fundAuditTraceService.append(message.getTraceId(), order.getUserId(), order.getOrderNo(),
                        "CASINO_BET", "BET_CANCELLED", "baccarat_bet_order", order.getId(), order.getOrderNo(),
                        order.getTotalStake(), BigDecimal.ZERO, BigDecimal.ZERO,
                        message.getErrorMsg() != null ? message.getErrorMsg() : "钱包冻结失败");
            }
            channel.basicAck(deliveryTag, false);
        } catch (Exception ex) {
            log.error("baccarat wallet confirm failed, orderNo={}", message.getOrderNo(), ex);
            idempotentService.markFailed(msgId, BaccaratMqConstants.QUEUE_WALLET_CONFIRM, ex.getMessage());
            channel.basicNack(deliveryTag, false, false);
        }
    }
}
