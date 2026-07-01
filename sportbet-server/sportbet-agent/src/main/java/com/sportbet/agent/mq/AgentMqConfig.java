package com.sportbet.agent.mq;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AgentMqConfig {

    @Bean
    public TopicExchange agentTopicExchange() {
        return new TopicExchange(AgentMqConstants.EXCHANGE_AGENT, true, false);
    }

    @Bean
    public Queue agentCommissionQueue() {
        return QueueBuilder.durable(AgentMqConstants.QUEUE_AGENT_COMMISSION).build();
    }

    @Bean
    public Queue agentReportQueue() {
        return QueueBuilder.durable(AgentMqConstants.QUEUE_AGENT_REPORT).build();
    }

    @Bean
    public Queue agentCompensateQueue() {
        return QueueBuilder.durable(AgentMqConstants.QUEUE_AGENT_COMPENSATE).build();
    }

    @Bean
    public Binding agentCommissionBinding(Queue agentCommissionQueue, TopicExchange agentTopicExchange) {
        return BindingBuilder.bind(agentCommissionQueue).to(agentTopicExchange).with(AgentMqConstants.ROUTING_COMMISSION);
    }

    @Bean
    public Binding agentReportBinding(Queue agentReportQueue, TopicExchange agentTopicExchange) {
        return BindingBuilder.bind(agentReportQueue).to(agentTopicExchange).with(AgentMqConstants.ROUTING_REPORT);
    }

    @Bean
    public Binding agentCompensateBinding(Queue agentCompensateQueue, TopicExchange agentTopicExchange) {
        return BindingBuilder.bind(agentCompensateQueue).to(agentTopicExchange).with(AgentMqConstants.ROUTING_COMPENSATE);
    }
}
