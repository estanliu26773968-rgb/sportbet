package com.sportbet.sportsbook.mq;

import com.rabbitmq.client.Channel;
import com.sportbet.common.mq.MqIdempotentService;
import com.sportbet.risk.exposure.service.RiskExposureService;
import com.sportbet.sportsbook.domain.entity.BetOrder;
import com.sportbet.sportsbook.domain.enums.BetOrderStatus;
import com.sportbet.sportsbook.mapper.BetOrderMapper;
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
public class SportsbookWalletConfirmConsumer {

    private final BetOrderMapper betOrderMapper;
    private final SportsbookMqProducer sportsbookMqProducer;
    private final MqIdempotentService idempotentService;
    private final FundAuditTraceService fundAuditTraceService;
    private final RiskExposureService riskExposureService;

    public SportsbookWalletConfirmConsumer(BetOrderMapper betOrderMapper,
                                           SportsbookMqProducer sportsbookMqProducer,
                                           MqIdempotentService idempotentService,
                                           FundAuditTraceService fundAuditTraceService,
                                           RiskExposureService riskExposureService) {
        this.betOrderMapper = betOrderMapper;
        this.sportsbookMqProducer = sportsbookMqProducer;
        this.idempotentService = idempotentService;
        this.fundAuditTraceService = fundAuditTraceService;
        this.riskExposureService = riskExposureService;
    }

    @RabbitListener(queues = WalletMqConstants.QUEUE_WALLET_CONFIRMED)
    @Transactional(rollbackFor = Exception.class)
    public void onMessage(WalletConfirmedMessage message, Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        if (message.getOrderNo() != null && message.getOrderNo().startsWith("LO")) {
            channel.basicNack(deliveryTag, false, true);
            return;
        }
        String msgId = message.getMessageId() != null ? message.getMessageId() : message.getOrderNo();
        if (!idempotentService.tryConsume(msgId, WalletMqConstants.QUEUE_WALLET_CONFIRMED, "sportsbook-confirm")) {
            channel.basicAck(deliveryTag, false);
            return;
        }
        try {
            if (message.getOrderNo() != null && message.getOrderNo().startsWith("PL")) {
                channel.basicAck(deliveryTag, false);
                return;
            }
            BetOrder order = betOrderMapper.selectByOrderNo(message.getOrderNo());
            if (order == null) {
                channel.basicAck(deliveryTag, false);
                return;
            }
            if (order.getStatus() == BetOrderStatus.FROZEN.getCode()) {
                channel.basicAck(deliveryTag, false);
                return;
            }
            if (order.getStatus() != BetOrderStatus.PENDING.getCode()) {
                channel.basicAck(deliveryTag, false);
                return;
            }
            if (message.isSuccess()) {
                order.setStatus(BetOrderStatus.FROZEN.getCode());
                order.setFreezeLedgerId(message.getLedgerId());
                betOrderMapper.updateById(order);
                riskExposureService.commitExposure(order.getOrderNo());
                fundAuditTraceService.append(message.getTraceId(), order.getUserId(), order.getOrderNo(),
                        "SPORT_BET", "BET_CONFIRMED", "bet_order", order.getId(), order.getOrderNo(),
                        order.getTotalStake(), BigDecimal.ZERO, BigDecimal.ZERO, "钱包冻结确认成功");
                SportsbookMessage betMsg = new SportsbookMessage();
                betMsg.setEventType("BET_PLACED");
                betMsg.setBizNo(order.getOrderNo());
                betMsg.setUserId(order.getUserId());
                betMsg.setBetType(order.getBetType());
                betMsg.setAmount(order.getTotalStake());
                sportsbookMqProducer.publishBet(betMsg);
            } else {
                order.setStatus(BetOrderStatus.CANCELLED.getCode());
                betOrderMapper.updateById(order);
                riskExposureService.releaseExposureByOrderNo(order.getOrderNo(), "BET_CANCELLED");
                fundAuditTraceService.append(message.getTraceId(), order.getUserId(), order.getOrderNo(),
                        "SPORT_BET", "BET_CANCELLED", "bet_order", order.getId(), order.getOrderNo(),
                        order.getTotalStake(), BigDecimal.ZERO, BigDecimal.ZERO,
                        message.getErrorMsg() != null ? message.getErrorMsg() : "钱包冻结失败");
            }
            channel.basicAck(deliveryTag, false);
        } catch (Exception ex) {
            log.error("sportsbook wallet confirm failed, orderNo={}", message.getOrderNo(), ex);
            idempotentService.markFailed(msgId, WalletMqConstants.QUEUE_WALLET_CONFIRMED, ex.getMessage());
            channel.basicNack(deliveryTag, false, false);
        }
    }
}
