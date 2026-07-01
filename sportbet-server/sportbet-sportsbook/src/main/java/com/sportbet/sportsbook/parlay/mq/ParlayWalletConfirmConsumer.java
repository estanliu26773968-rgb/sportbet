package com.sportbet.sportsbook.parlay.mq;

import com.rabbitmq.client.Channel;
import com.sportbet.common.mq.MqIdempotentService;
import com.sportbet.risk.exposure.service.RiskExposureService;
import com.sportbet.sportsbook.parlay.domain.entity.ParlayOrder;
import com.sportbet.sportsbook.parlay.domain.enums.ParlayOrderStatus;
import com.sportbet.sportsbook.parlay.mapper.ParlayOrderMapper;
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
public class ParlayWalletConfirmConsumer {

    private final ParlayOrderMapper parlayOrderMapper;
    private final ParlayMqProducer parlayMqProducer;
    private final MqIdempotentService idempotentService;
    private final FundAuditTraceService fundAuditTraceService;
    private final RiskExposureService riskExposureService;

    public ParlayWalletConfirmConsumer(ParlayOrderMapper parlayOrderMapper,
                                       ParlayMqProducer parlayMqProducer,
                                       MqIdempotentService idempotentService,
                                       FundAuditTraceService fundAuditTraceService,
                                       RiskExposureService riskExposureService) {
        this.parlayOrderMapper = parlayOrderMapper;
        this.parlayMqProducer = parlayMqProducer;
        this.idempotentService = idempotentService;
        this.fundAuditTraceService = fundAuditTraceService;
        this.riskExposureService = riskExposureService;
    }

    @RabbitListener(queues = ParlayMqConstants.QUEUE_PARLAY_WALLET_CONFIRM)
    @Transactional(rollbackFor = Exception.class)
    public void onMessage(WalletConfirmedMessage message, Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        if (message.getOrderNo() == null || !message.getOrderNo().startsWith(ParlayMqConstants.ORDER_PREFIX)) {
            channel.basicAck(deliveryTag, false);
            return;
        }
        String msgId = message.getMessageId() != null ? message.getMessageId() : message.getOrderNo();
        if (!idempotentService.tryConsume(msgId, ParlayMqConstants.QUEUE_PARLAY_WALLET_CONFIRM, "parlay-confirm")) {
            channel.basicAck(deliveryTag, false);
            return;
        }
        try {
            ParlayOrder order = parlayOrderMapper.selectByOrderNo(message.getOrderNo());
            if (order == null) {
                channel.basicAck(deliveryTag, false);
                return;
            }
            if (!ParlayOrderStatus.PENDING.getCode().equals(order.getStatus())) {
                channel.basicAck(deliveryTag, false);
                return;
            }
            if (message.isSuccess()) {
                order.setStatus(ParlayOrderStatus.ACCEPTED.getCode());
                order.setFreezeLedgerId(message.getLedgerId());
                parlayOrderMapper.updateById(order);
                riskExposureService.commitExposure(order.getOrderNo());
                fundAuditTraceService.append(message.getTraceId(), order.getUserId(), order.getOrderNo(),
                        "SPORT_PARLAY", "PARLAY_CONFIRMED", "sport_parlay_order", order.getId(), order.getOrderNo(),
                        order.getStakeAmount(), BigDecimal.ZERO, BigDecimal.ZERO, "串关钱包冻结确认成功");
                ParlayMessage placed = new ParlayMessage();
                placed.setOrderNo(order.getOrderNo());
                placed.setUserId(order.getUserId());
                placed.setBetType(order.getBetType());
                placed.setBetCount(order.getBetCount());
                placed.setStakeAmount(order.getStakeAmount());
                placed.setTotalOdds(order.getTotalOdds());
                placed.setPotentialWin(order.getPotentialWin());
                parlayMqProducer.publishParlayBetPlaced(placed);
            } else {
                order.setStatus(ParlayOrderStatus.CANCELLED.getCode());
                parlayOrderMapper.updateById(order);
                riskExposureService.releaseExposureByOrderNo(order.getOrderNo(), "PARLAY_CANCELLED");
                fundAuditTraceService.append(message.getTraceId(), order.getUserId(), order.getOrderNo(),
                        "SPORT_PARLAY", "PARLAY_CANCELLED", "sport_parlay_order", order.getId(), order.getOrderNo(),
                        order.getStakeAmount(), BigDecimal.ZERO, BigDecimal.ZERO,
                        message.getErrorMsg() != null ? message.getErrorMsg() : "串关钱包冻结失败");
            }
            channel.basicAck(deliveryTag, false);
        } catch (Exception ex) {
            log.error("parlay wallet confirm failed, orderNo={}", message.getOrderNo(), ex);
            idempotentService.markFailed(msgId, ParlayMqConstants.QUEUE_PARLAY_WALLET_CONFIRM, ex.getMessage());
            channel.basicNack(deliveryTag, false, false);
        }
    }
}
