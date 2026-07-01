package com.sportbet.casino.roulette.mq;

import com.rabbitmq.client.Channel;
import com.sportbet.casino.roulette.domain.entity.RouletteOrder;
import com.sportbet.casino.roulette.mapper.RouletteOrderMapper;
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
import java.time.LocalDateTime;

@Slf4j
@Component
public class RouletteWalletConfirmConsumer {

    private final RouletteOrderMapper orderMapper;
    private final MqIdempotentService idempotentService;
    private final FundAuditTraceService fundAuditTraceService;

    public RouletteWalletConfirmConsumer(RouletteOrderMapper orderMapper,
                                         MqIdempotentService idempotentService,
                                         FundAuditTraceService fundAuditTraceService) {
        this.orderMapper = orderMapper;
        this.idempotentService = idempotentService;
        this.fundAuditTraceService = fundAuditTraceService;
    }

    @RabbitListener(queues = RouletteMqConstants.QUEUE_WALLET_CONFIRM)
    @Transactional(rollbackFor = Exception.class)
    public void onMessage(WalletConfirmedMessage message, Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        if (message.getOrderNo() == null || !message.getOrderNo().startsWith(RouletteMqConstants.ORDER_PREFIX)) {
            channel.basicAck(deliveryTag, false);
            return;
        }
        String msgId = message.getMessageId() != null ? message.getMessageId() : message.getOrderNo();
        if (!idempotentService.tryConsume(msgId, RouletteMqConstants.QUEUE_WALLET_CONFIRM, "roulette-confirm")) {
            channel.basicAck(deliveryTag, false);
            return;
        }
        try {
            RouletteOrder order = orderMapper.selectByOrderNo(message.getOrderNo());
            if (order == null) {
                channel.basicAck(deliveryTag, false);
                return;
            }
            if (order.getFreezeLedgerId() != null) {
                channel.basicAck(deliveryTag, false);
                return;
            }
            if (!message.isSuccess()) {
                channel.basicAck(deliveryTag, false);
                return;
            }
            if (message.isSuccess()) {
                order.setFreezeLedgerId(message.getLedgerId());
                order.setUpdatedAt(LocalDateTime.now());
                orderMapper.updateById(order);
                fundAuditTraceService.append(message.getTraceId(), order.getUserId(), order.getOrderNo(),
                        "CASINO_BET", "BET_CONFIRMED", "roulette_order", order.getId(), order.getOrderNo(),
                        order.getTotalBet(), BigDecimal.ZERO, BigDecimal.ZERO, "轮盘冻结确认成功");
            }
            channel.basicAck(deliveryTag, false);
        } catch (Exception ex) {
            log.error("roulette wallet confirm failed, orderNo={}", message.getOrderNo(), ex);
            idempotentService.markFailed(msgId, RouletteMqConstants.QUEUE_WALLET_CONFIRM, ex.getMessage());
            channel.basicNack(deliveryTag, false, false);
        }
    }
}
