package com.sportbet.agent.mq;

import com.rabbitmq.client.Channel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Slf4j
@Component
public class AgentReportConsumer {

    @RabbitListener(queues = AgentMqConstants.QUEUE_AGENT_REPORT)
    public void onMessage(AgentMessage message, Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        try {
            log.info("agent.report consumed, agentId={}", message != null ? message.getAgentId() : null);
            channel.basicAck(deliveryTag, false);
        } catch (Exception ex) {
            log.error("agent.report consume failed", ex);
            channel.basicNack(deliveryTag, false, false);
        }
    }
}
