package com.sportbet.casino.mq;

import com.rabbitmq.client.Channel;
import com.sportbet.casino.service.CasinoService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Slf4j
@Component
public class CasinoCompensateConsumer {

    private final CasinoService casinoService;

    public CasinoCompensateConsumer(CasinoService casinoService) {
        this.casinoService = casinoService;
    }

    @RabbitListener(queues = CasinoMqConstants.QUEUE_CASINO_COMPENSATE)
    public void onMessage(CasinoMessage message, Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        try {
            log.info("casino compensate task, tableId={}, roundNo={}",
                    message.getTableId(), message.getRoundNo());
            if (message.getTableId() != null && message.getRoundNo() != null && message.getGameResult() != null) {
                casinoService.settleByRound(message.getTableId(), message.getRoundNo(),
                        message.getGameResult(), message.getCallbackId());
            }
            channel.basicAck(deliveryTag, false);
        } catch (Exception ex) {
            log.error("casino.compensate consume failed", ex);
            channel.basicNack(deliveryTag, false, false);
        }
    }
}
