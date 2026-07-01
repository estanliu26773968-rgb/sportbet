package com.sportbet.agent.mq;

import com.sportbet.common.util.SnowflakeIdGenerator;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class AgentMqProducer {

    private final RabbitTemplate rabbitTemplate;
    private final SnowflakeIdGenerator snowflakeIdGenerator;

    public AgentMqProducer(RabbitTemplate rabbitTemplate, SnowflakeIdGenerator snowflakeIdGenerator) {
        this.rabbitTemplate = rabbitTemplate;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
    }

    public void publishCommission(String commissionNo, Long agentId) {
        AgentMessage message = AgentMessage.builder()
                .messageId(String.valueOf(snowflakeIdGenerator.nextId()))
                .commissionNo(commissionNo)
                .agentId(agentId)
                .build();
        rabbitTemplate.convertAndSend(AgentMqConstants.EXCHANGE_AGENT, AgentMqConstants.ROUTING_COMMISSION, message);
    }

    public void publishReport(Long agentId) {
        AgentMessage message = AgentMessage.builder()
                .messageId(String.valueOf(snowflakeIdGenerator.nextId()))
                .agentId(agentId)
                .build();
        rabbitTemplate.convertAndSend(AgentMqConstants.EXCHANGE_AGENT, AgentMqConstants.ROUTING_REPORT, message);
    }

    public void publishCompensate(String commissionNo) {
        AgentMessage message = AgentMessage.builder()
                .messageId(String.valueOf(snowflakeIdGenerator.nextId()))
                .commissionNo(commissionNo)
                .build();
        rabbitTemplate.convertAndSend(AgentMqConstants.EXCHANGE_AGENT, AgentMqConstants.ROUTING_COMPENSATE, message);
    }
}
