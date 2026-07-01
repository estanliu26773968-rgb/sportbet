package com.sportbet.casino.mq;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CasinoMqConfig {

    @Bean
    public TopicExchange casinoTopicExchange() {
        return new TopicExchange(CasinoMqConstants.EXCHANGE_CASINO, true, false);
    }

    @Bean
    public Queue casinoBetQueue() {
        return QueueBuilder.durable(CasinoMqConstants.QUEUE_CASINO_BET).build();
    }

    @Bean
    public Queue casinoResultQueue() {
        return QueueBuilder.durable(CasinoMqConstants.QUEUE_CASINO_RESULT).build();
    }

    @Bean
    public Queue casinoSettlementQueue() {
        return QueueBuilder.durable(CasinoMqConstants.QUEUE_CASINO_SETTLEMENT).build();
    }

    @Bean
    public Queue casinoCompensateQueue() {
        return QueueBuilder.durable(CasinoMqConstants.QUEUE_CASINO_COMPENSATE).build();
    }

    @Bean
    public Binding casinoBetBinding(Queue casinoBetQueue, TopicExchange casinoTopicExchange) {
        return BindingBuilder.bind(casinoBetQueue)
                .to(casinoTopicExchange).with(CasinoMqConstants.ROUTING_BET);
    }

    @Bean
    public Binding casinoResultBinding(Queue casinoResultQueue, TopicExchange casinoTopicExchange) {
        return BindingBuilder.bind(casinoResultQueue)
                .to(casinoTopicExchange).with(CasinoMqConstants.ROUTING_RESULT);
    }

    @Bean
    public Binding casinoSettlementBinding(Queue casinoSettlementQueue, TopicExchange casinoTopicExchange) {
        return BindingBuilder.bind(casinoSettlementQueue)
                .to(casinoTopicExchange).with(CasinoMqConstants.ROUTING_SETTLEMENT);
    }

    @Bean
    public Binding casinoCompensateBinding(Queue casinoCompensateQueue, TopicExchange casinoTopicExchange) {
        return BindingBuilder.bind(casinoCompensateQueue)
                .to(casinoTopicExchange).with(CasinoMqConstants.ROUTING_COMPENSATE);
    }
}
