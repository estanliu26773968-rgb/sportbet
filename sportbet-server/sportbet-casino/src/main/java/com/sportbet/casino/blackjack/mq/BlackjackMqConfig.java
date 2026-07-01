package com.sportbet.casino.blackjack.mq;

import com.sportbet.wallet.mq.WalletMqConstants;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class BlackjackMqConfig {

    @Bean
    public TopicExchange blackjackTopicExchange() {
        return new TopicExchange(BlackjackMqConstants.EXCHANGE_BLACKJACK, true, false);
    }

    @Bean
    public Queue blackjackGameCreatedQueue() {
        return QueueBuilder.durable(BlackjackMqConstants.QUEUE_GAME_CREATED).build();
    }

    @Bean
    public Queue blackjackGameSettledQueue() {
        return QueueBuilder.durable(BlackjackMqConstants.QUEUE_GAME_SETTLED).build();
    }

    @Bean
    public Queue blackjackWalletConfirmQueue() {
        return QueueBuilder.durable(BlackjackMqConstants.QUEUE_WALLET_CONFIRM).build();
    }

    @Bean
    public Binding blackjackGameCreatedBinding(Queue blackjackGameCreatedQueue, TopicExchange blackjackTopicExchange) {
        return BindingBuilder.bind(blackjackGameCreatedQueue)
                .to(blackjackTopicExchange).with(BlackjackMqConstants.ROUTING_GAME_CREATED);
    }

    @Bean
    public Binding blackjackGameSettledBinding(Queue blackjackGameSettledQueue, TopicExchange blackjackTopicExchange) {
        return BindingBuilder.bind(blackjackGameSettledQueue)
                .to(blackjackTopicExchange).with(BlackjackMqConstants.ROUTING_GAME_SETTLED);
    }

    @Bean
    public Binding blackjackWalletConfirmBinding(Queue blackjackWalletConfirmQueue,
                                                 TopicExchange walletTopicExchange) {
        return BindingBuilder.bind(blackjackWalletConfirmQueue)
                .to(walletTopicExchange).with(WalletMqConstants.ROUTING_CONFIRMED);
    }
}
