package com.sportbet.lottery.mq;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class LotteryMqConfig {

    @Bean
    public TopicExchange lotteryTopicExchange() {
        return new TopicExchange(LotteryMqConstants.EXCHANGE_LOTTERY, true, false);
    }

    @Bean
    public Queue lotteryBetQueue() {
        return QueueBuilder.durable(LotteryMqConstants.QUEUE_LOTTERY_BET).build();
    }

    @Bean
    public Queue lotteryResultQueue() {
        return QueueBuilder.durable(LotteryMqConstants.QUEUE_LOTTERY_RESULT).build();
    }

    @Bean
    public Queue lotterySettlementQueue() {
        return QueueBuilder.durable(LotteryMqConstants.QUEUE_LOTTERY_SETTLEMENT).build();
    }

    @Bean
    public Queue lotteryChaseQueue() {
        return QueueBuilder.durable(LotteryMqConstants.QUEUE_LOTTERY_CHASE).build();
    }

    @Bean
    public Binding lotteryBetBinding(Queue lotteryBetQueue, TopicExchange lotteryTopicExchange) {
        return BindingBuilder.bind(lotteryBetQueue).to(lotteryTopicExchange).with(LotteryMqConstants.ROUTING_BET);
    }

    @Bean
    public Binding lotteryResultBinding(Queue lotteryResultQueue, TopicExchange lotteryTopicExchange) {
        return BindingBuilder.bind(lotteryResultQueue).to(lotteryTopicExchange).with(LotteryMqConstants.ROUTING_RESULT);
    }

    @Bean
    public Binding lotterySettlementBinding(Queue lotterySettlementQueue, TopicExchange lotteryTopicExchange) {
        return BindingBuilder.bind(lotterySettlementQueue).to(lotteryTopicExchange).with(LotteryMqConstants.ROUTING_SETTLEMENT);
    }

    @Bean
    public Binding lotteryChaseBinding(Queue lotteryChaseQueue, TopicExchange lotteryTopicExchange) {
        return BindingBuilder.bind(lotteryChaseQueue).to(lotteryTopicExchange).with(LotteryMqConstants.ROUTING_CHASE);
    }
}
