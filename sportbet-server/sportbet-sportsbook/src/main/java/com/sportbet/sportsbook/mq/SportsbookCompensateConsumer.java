package com.sportbet.sportsbook.mq;

import com.rabbitmq.client.Channel;
import com.sportbet.sportsbook.parlay.service.ParlaySettlementService;
import com.sportbet.sportsbook.service.SportsbookService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Slf4j
@Component
public class SportsbookCompensateConsumer {

    private final SportsbookService sportsbookService;
    private final ParlaySettlementService parlaySettlementService;

    public SportsbookCompensateConsumer(SportsbookService sportsbookService,
                                          ParlaySettlementService parlaySettlementService) {
        this.sportsbookService = sportsbookService;
        this.parlaySettlementService = parlaySettlementService;
    }

    @RabbitListener(queues = SportsbookMqConstants.QUEUE_SPORTSBOOK_COMPENSATE)
    public void onMessage(SportsbookMessage message, Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        try {
            log.info("sportsbook compensate task, matchId={}", message.getMatchId());
            if (message.getMatchId() != null) {
                sportsbookService.settleByMatch(message.getMatchId());
                parlaySettlementService.settleByMatch(message.getMatchId());
            }
            channel.basicAck(deliveryTag, false);
        } catch (Exception ex) {
            log.error("sportsbook.compensate consume failed", ex);
            channel.basicNack(deliveryTag, false, false);
        }
    }
}
