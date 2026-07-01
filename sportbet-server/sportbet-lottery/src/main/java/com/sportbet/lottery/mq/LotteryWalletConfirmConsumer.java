package com.sportbet.lottery.mq;

import com.rabbitmq.client.Channel;
import com.sportbet.common.mq.MqIdempotentService;
import com.sportbet.lottery.domain.entity.LotteryOrder;
import com.sportbet.lottery.domain.enums.OrderStatus;
import com.sportbet.lottery.mapper.LotteryOrderMapper;
import com.sportbet.wallet.mq.WalletConfirmedMessage;
import com.sportbet.wallet.mq.WalletMqConstants;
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
public class LotteryWalletConfirmConsumer {

    private final LotteryOrderMapper lotteryOrderMapper;
    private final LotteryMqProducer lotteryMqProducer;
    private final MqIdempotentService idempotentService;
    private final FundAuditTraceService fundAuditTraceService;

    public LotteryWalletConfirmConsumer(LotteryOrderMapper lotteryOrderMapper,
                                        LotteryMqProducer lotteryMqProducer,
                                        MqIdempotentService idempotentService,
                                        FundAuditTraceService fundAuditTraceService) {
        this.lotteryOrderMapper = lotteryOrderMapper;
        this.lotteryMqProducer = lotteryMqProducer;
        this.idempotentService = idempotentService;
        this.fundAuditTraceService = fundAuditTraceService;
    }

    @RabbitListener(queues = WalletMqConstants.QUEUE_WALLET_CONFIRMED)
    @Transactional(rollbackFor = Exception.class)
    public void onMessage(WalletConfirmedMessage message, Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        if (message.getOrderNo() == null || !message.getOrderNo().startsWith("LO")) {
            channel.basicNack(deliveryTag, false, true);
            return;
        }
        String msgId = message.getMessageId() != null ? message.getMessageId() : message.getOrderNo();
        if (!idempotentService.tryConsume(msgId, WalletMqConstants.QUEUE_WALLET_CONFIRMED, "lottery-confirm")) {
            channel.basicAck(deliveryTag, false);
            return;
        }
        try {
            LotteryOrder order = lotteryOrderMapper.selectByOrderNo(message.getOrderNo());
            if (order == null) {
                channel.basicAck(deliveryTag, false);
                return;
            }
            if (order.getStatus() != OrderStatus.PENDING.getCode()) {
                channel.basicAck(deliveryTag, false);
                return;
            }
            String traceId = message.getTraceId() != null ? message.getTraceId() : order.getOrderNo();
            if (message.isSuccess()) {
                order.setStatus(OrderStatus.FROZEN.getCode());
                order.setFreezeLedgerId(message.getLedgerId());
                order.setUpdatedAt(java.time.LocalDateTime.now());
                lotteryOrderMapper.updateById(order);
                fundAuditTraceService.append(traceId, order.getUserId(), order.getOrderNo(),
                        "LOTTERY_BET", "BET_CONFIRMED", "lottery_order", order.getId(), order.getOrderNo(),
                        order.getAmount(), BigDecimal.ZERO, BigDecimal.ZERO, "钱包冻结确认成功");
                lotteryMqProducer.publishBet(order.getOrderNo(), order.getUserId(), order.getPeriod());
            } else {
                order.setStatus(OrderStatus.CANCELLED.getCode());
                order.setUpdatedAt(java.time.LocalDateTime.now());
                lotteryOrderMapper.updateById(order);
                fundAuditTraceService.append(traceId, order.getUserId(), order.getOrderNo(),
                        "LOTTERY_BET", "BET_CANCELLED", "lottery_order", order.getId(), order.getOrderNo(),
                        order.getAmount(), BigDecimal.ZERO, BigDecimal.ZERO,
                        message.getErrorMsg() != null ? message.getErrorMsg() : "钱包冻结失败");
            }
            channel.basicAck(deliveryTag, false);
        } catch (Exception ex) {
            log.error("lottery wallet confirm failed, orderNo={}", message.getOrderNo(), ex);
            idempotentService.markFailed(msgId, WalletMqConstants.QUEUE_WALLET_CONFIRMED, ex.getMessage());
            channel.basicNack(deliveryTag, false, false);
        }
    }
}
