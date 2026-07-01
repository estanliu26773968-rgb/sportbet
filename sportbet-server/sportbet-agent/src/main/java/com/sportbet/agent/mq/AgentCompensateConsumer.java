package com.sportbet.agent.mq;

import com.rabbitmq.client.Channel;
import com.sportbet.agent.service.AgentService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Slf4j
@Component
public class AgentCompensateConsumer {

    private final AgentService agentService;

    public AgentCompensateConsumer(AgentService agentService) {
        this.agentService = agentService;
    }

    @RabbitListener(queues = AgentMqConstants.QUEUE_AGENT_COMPENSATE)
    public void onMessage(AgentMessage message, Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        try {
            if (message != null && message.getCommissionNo() != null) {
                agentService.settleCommission(message.getCommissionNo());
            }
            channel.basicAck(deliveryTag, false);
        } catch (Exception ex) {
            log.error("agent.compensate consume failed", ex);
            channel.basicNack(deliveryTag, false, false);
        }
    }
}
