package com.sportbet.casino.blackjack.mq;

import com.rabbitmq.client.Channel;
import com.sportbet.casino.blackjack.domain.entity.BlackjackOrder;
import com.sportbet.casino.blackjack.domain.enums.BjOrderStatus;
import com.sportbet.casino.blackjack.mapper.BlackjackOrderMapper;
import com.sportbet.casino.blackjack.service.BlackjackStateMachine;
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
public class BlackjackWalletConfirmConsumer {

    private final BlackjackOrderMapper orderMapper;
    private final BlackjackStateMachine stateMachine;
    private final MqIdempotentService idempotentService;
    private final FundAuditTraceService fundAuditTraceService;

    public BlackjackWalletConfirmConsumer(BlackjackOrderMapper orderMapper,
                                          BlackjackStateMachine stateMachine,
                                          MqIdempotentService idempotentService,
                                          FundAuditTraceService fundAuditTraceService) {
        this.orderMapper = orderMapper;
        this.stateMachine = stateMachine;
        this.idempotentService = idempotentService;
        this.fundAuditTraceService = fundAuditTraceService;
    }

    @RabbitListener(queues = BlackjackMqConstants.QUEUE_WALLET_CONFIRM)
    @Transactional(rollbackFor = Exception.class)
    public void onMessage(WalletConfirmedMessage message, Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        if (message.getOrderNo() == null || !message.getOrderNo().startsWith(BlackjackMqConstants.ORDER_PREFIX)) {
            channel.basicAck(deliveryTag, false);
            return;
        }
        String msgId = message.getMessageId() != null ? message.getMessageId() : message.getOrderNo();
        if (!idempotentService.tryConsume(msgId, BlackjackMqConstants.QUEUE_WALLET_CONFIRM, "blackjack-confirm")) {
            channel.basicAck(deliveryTag, false);
            return;
        }
        try {
            BlackjackOrder order = orderMapper.selectByOrderNo(message.getOrderNo());
            if (order == null) {
                channel.basicAck(deliveryTag, false);
                return;
            }
            if (order.getFreezeLedgerId() != null) {
                channel.basicAck(deliveryTag, false);
                return;
            }
            if (!message.isSuccess()) {
                if (!BjOrderStatus.PENDING.getCode().equals(order.getStatus())
                        && !BjOrderStatus.PLAYING.getCode().equals(order.getStatus())) {
                    channel.basicAck(deliveryTag, false);
                    return;
                }
            }
            if (message.isSuccess()) {
                order.setFreezeLedgerId(message.getLedgerId());
                order.setUpdatedAt(LocalDateTime.now());
                orderMapper.updateById(order);
                fundAuditTraceService.append(message.getTraceId(), order.getUserId(), order.getOrderNo(),
                        "CASINO_BET", "BET_CONFIRMED", "blackjack_order", order.getId(), order.getOrderNo(),
                        order.getBetAmount(), BigDecimal.ZERO, BigDecimal.ZERO, "21点冻结确认成功");
            } else {
                stateMachine.markCancelled(order);
                order.setUpdatedAt(LocalDateTime.now());
                orderMapper.updateById(order);
                fundAuditTraceService.append(message.getTraceId(), order.getUserId(), order.getOrderNo(),
                        "CASINO_BET", "BET_CANCELLED", "blackjack_order", order.getId(), order.getOrderNo(),
                        order.getBetAmount(), BigDecimal.ZERO, BigDecimal.ZERO,
                        message.getErrorMsg() != null ? message.getErrorMsg() : "21点冻结失败");
            }
            channel.basicAck(deliveryTag, false);
        } catch (Exception ex) {
            log.error("blackjack wallet confirm failed, orderNo={}", message.getOrderNo(), ex);
            idempotentService.markFailed(msgId, BlackjackMqConstants.QUEUE_WALLET_CONFIRM, ex.getMessage());
            channel.basicNack(deliveryTag, false, false);
        }
    }
}
