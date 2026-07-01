package com.sportbet.sportsbook.mq;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SportsbookMqConfig {

    @Bean
    public TopicExchange sportsbookTopicExchange() {
        return new TopicExchange(SportsbookMqConstants.EXCHANGE_SPORTSBOOK, true, false);
    }

    @Bean
    public Queue sportsbookBetQueue() {
        return QueueBuilder.durable(SportsbookMqConstants.QUEUE_SPORTSBOOK_BET).build();
    }

    @Bean
    public Queue sportsbookResultQueue() {
        return QueueBuilder.durable(SportsbookMqConstants.QUEUE_SPORTSBOOK_RESULT).build();
    }

    @Bean
    public Queue sportsbookSettlementQueue() {
        return QueueBuilder.durable(SportsbookMqConstants.QUEUE_SPORTSBOOK_SETTLEMENT).build();
    }

    @Bean
    public Queue sportsbookCompensateQueue() {
        return QueueBuilder.durable(SportsbookMqConstants.QUEUE_SPORTSBOOK_COMPENSATE).build();
    }

    @Bean
    public Binding sportsbookBetBinding(Queue sportsbookBetQueue, TopicExchange sportsbookTopicExchange) {
        return BindingBuilder.bind(sportsbookBetQueue)
                .to(sportsbookTopicExchange).with(SportsbookMqConstants.ROUTING_BET);
    }

    @Bean
    public Binding sportsbookResultBinding(Queue sportsbookResultQueue, TopicExchange sportsbookTopicExchange) {
        return BindingBuilder.bind(sportsbookResultQueue)
                .to(sportsbookTopicExchange).with(SportsbookMqConstants.ROUTING_RESULT);
    }

    @Bean
    public Binding sportsbookSettlementBinding(Queue sportsbookSettlementQueue, TopicExchange sportsbookTopicExchange) {
        return BindingBuilder.bind(sportsbookSettlementQueue)
                .to(sportsbookTopicExchange).with(SportsbookMqConstants.ROUTING_SETTLEMENT);
    }

    @Bean
    public Binding sportsbookCompensateBinding(Queue sportsbookCompensateQueue, TopicExchange sportsbookTopicExchange) {
        return BindingBuilder.bind(sportsbookCompensateQueue)
                .to(sportsbookTopicExchange).with(SportsbookMqConstants.ROUTING_COMPENSATE);
    }
}
