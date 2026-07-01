package com.sportbet.casino.dragontiger.mq;

import com.sportbet.wallet.mq.WalletMqConstants;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DragonTigerMqConfig {

    @Bean
    public TopicExchange dragonTigerTopicExchange() {
        return new TopicExchange(DragonTigerMqConstants.EXCHANGE_DRAGON_TIGER, true, false);
    }

    @Bean
    public Queue dragonTigerRoundCreatedQueue() {
        return QueueBuilder.durable(DragonTigerMqConstants.QUEUE_ROUND_CREATED).build();
    }

    @Bean
    public Queue dragonTigerRoundSettledQueue() {
        return QueueBuilder.durable(DragonTigerMqConstants.QUEUE_ROUND_SETTLED).build();
    }

    @Bean
    public Queue dragonTigerWalletConfirmQueue() {
        return QueueBuilder.durable(DragonTigerMqConstants.QUEUE_WALLET_CONFIRM).build();
    }

    @Bean
    public Binding dragonTigerRoundCreatedBinding(Queue dragonTigerRoundCreatedQueue,
                                                  TopicExchange dragonTigerTopicExchange) {
        return BindingBuilder.bind(dragonTigerRoundCreatedQueue)
                .to(dragonTigerTopicExchange).with(DragonTigerMqConstants.ROUTING_ROUND_CREATED);
    }

    @Bean
    public Binding dragonTigerRoundSettledBinding(Queue dragonTigerRoundSettledQueue,
                                                  TopicExchange dragonTigerTopicExchange) {
        return BindingBuilder.bind(dragonTigerRoundSettledQueue)
                .to(dragonTigerTopicExchange).with(DragonTigerMqConstants.ROUTING_ROUND_SETTLED);
    }

    @Bean
    public Binding dragonTigerWalletConfirmBinding(Queue dragonTigerWalletConfirmQueue,
                                                   TopicExchange walletTopicExchange) {
        return BindingBuilder.bind(dragonTigerWalletConfirmQueue)
                .to(walletTopicExchange).with(WalletMqConstants.ROUTING_CONFIRMED);
    }
}
