package com.sportbet.agent.mq;

import com.rabbitmq.client.Channel;
import com.sportbet.agent.service.AgentService;
import com.sportbet.sportsbook.mq.SportsbookMessage;
import com.sportbet.sportsbook.mq.SportsbookMqConstants;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Slf4j
@Component
public class SportsbookSettlementAgentConsumer {

    private final AgentService agentService;

    public SportsbookSettlementAgentConsumer(AgentService agentService) {
        this.agentService = agentService;
    }

    @RabbitListener(queues = SportsbookMqConstants.QUEUE_SPORTSBOOK_SETTLEMENT)
    public void onMessage(SportsbookMessage message, Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        try {
            if (message != null && "SETTLEMENT_DONE".equals(message.getEventType()) && message.getMatchId() != null) {
                log.info("agent consume sportsbook.settlement, matchId={}", message.getMatchId());
                agentService.processSportsbookSettlement(message.getMatchId());
            }
            channel.basicAck(deliveryTag, false);
        } catch (Exception ex) {
            log.error("agent sportsbook.settlement consume failed", ex);
            channel.basicNack(deliveryTag, false, false);
        }
    }
}
