package com.sportbet.casino.baccarat.mq;

import com.sportbet.wallet.mq.WalletMqConstants;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class BaccaratMqConfig {

    @Bean
    public TopicExchange baccaratTopicExchange() {
        return new TopicExchange(BaccaratMqConstants.EXCHANGE_BACCARAT, true, false);
    }

    @Bean
    public Queue baccaratBetQueue() {
        return QueueBuilder.durable(BaccaratMqConstants.QUEUE_BET).build();
    }

    @Bean
    public Queue baccaratSettlementQueue() {
        return QueueBuilder.durable(BaccaratMqConstants.QUEUE_SETTLEMENT).build();
    }

    @Bean
    public Queue baccaratWalletConfirmQueue() {
        return QueueBuilder.durable(BaccaratMqConstants.QUEUE_WALLET_CONFIRM).build();
    }

    @Bean
    public Binding baccaratBetBinding(Queue baccaratBetQueue, TopicExchange baccaratTopicExchange) {
        return BindingBuilder.bind(baccaratBetQueue)
                .to(baccaratTopicExchange).with(BaccaratMqConstants.ROUTING_BET);
    }

    @Bean
    public Binding baccaratSettlementBinding(Queue baccaratSettlementQueue, TopicExchange baccaratTopicExchange) {
        return BindingBuilder.bind(baccaratSettlementQueue)
                .to(baccaratTopicExchange).with(BaccaratMqConstants.ROUTING_SETTLEMENT);
    }

    @Bean
    public Binding baccaratWalletConfirmBinding(Queue baccaratWalletConfirmQueue,
                                                TopicExchange walletTopicExchange) {
        return BindingBuilder.bind(baccaratWalletConfirmQueue)
                .to(walletTopicExchange).with(WalletMqConstants.ROUTING_CONFIRMED);
    }
}
