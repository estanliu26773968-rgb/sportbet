package com.sportbet.casino.dragontiger.mq;

import com.rabbitmq.client.Channel;
import com.sportbet.casino.dragontiger.domain.entity.DragonTigerOrder;
import com.sportbet.casino.dragontiger.mapper.DragonTigerOrderMapper;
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
public class DragonTigerWalletConfirmConsumer {

    private final DragonTigerOrderMapper orderMapper;
    private final MqIdempotentService idempotentService;
    private final FundAuditTraceService fundAuditTraceService;

    public DragonTigerWalletConfirmConsumer(DragonTigerOrderMapper orderMapper,
                                            MqIdempotentService idempotentService,
                                            FundAuditTraceService fundAuditTraceService) {
        this.orderMapper = orderMapper;
        this.idempotentService = idempotentService;
        this.fundAuditTraceService = fundAuditTraceService;
    }

    @RabbitListener(queues = DragonTigerMqConstants.QUEUE_WALLET_CONFIRM)
    @Transactional(rollbackFor = Exception.class)
    public void onMessage(WalletConfirmedMessage message, Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        if (message.getOrderNo() == null || !message.getOrderNo().startsWith(DragonTigerMqConstants.ORDER_PREFIX)) {
            channel.basicAck(deliveryTag, false);
            return;
        }
        String msgId = message.getMessageId() != null ? message.getMessageId() : message.getOrderNo();
        if (!idempotentService.tryConsume(msgId, DragonTigerMqConstants.QUEUE_WALLET_CONFIRM, "dt-confirm")) {
            channel.basicAck(deliveryTag, false);
            return;
        }
        try {
            DragonTigerOrder order = orderMapper.selectByOrderNo(message.getOrderNo());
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
            order.setFreezeLedgerId(message.getLedgerId());
            order.setUpdatedAt(LocalDateTime.now());
            orderMapper.updateById(order);
            fundAuditTraceService.append(message.getTraceId(), order.getUserId(), order.getOrderNo(),
                    "CASINO_BET", "BET_CONFIRMED", "dragontiger_order", order.getId(), order.getOrderNo(),
                    order.getTotalBet(), BigDecimal.ZERO, BigDecimal.ZERO, "龙虎冻结确认成功");
            channel.basicAck(deliveryTag, false);
        } catch (Exception ex) {
            log.error("dragontiger wallet confirm failed, orderNo={}", message.getOrderNo(), ex);
            idempotentService.markFailed(msgId, DragonTigerMqConstants.QUEUE_WALLET_CONFIRM, ex.getMessage());
            channel.basicNack(deliveryTag, false, false);
        }
    }
}
