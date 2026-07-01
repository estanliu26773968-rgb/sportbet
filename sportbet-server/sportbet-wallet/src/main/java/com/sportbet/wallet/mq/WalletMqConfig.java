package com.sportbet.wallet.mq;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class WalletMqConfig {

    @Bean
    public TopicExchange walletTopicExchange() {
        return new TopicExchange(WalletMqConstants.EXCHANGE_WALLET, true, false);
    }

    @Bean
    public Queue walletLedgerQueue() {
        return QueueBuilder.durable(WalletMqConstants.QUEUE_WALLET_LEDGER).build();
    }

    @Bean
    public Queue walletFreezeQueue() {
        return QueueBuilder.durable(WalletMqConstants.QUEUE_WALLET_FREEZE).build();
    }

    @Bean
    public Queue walletSettlementQueue() {
        return QueueBuilder.durable(WalletMqConstants.QUEUE_WALLET_SETTLEMENT).build();
    }

    @Bean
    public Queue walletCompensateQueue() {
        return QueueBuilder.durable(WalletMqConstants.QUEUE_WALLET_COMPENSATE).build();
    }

    @Bean
    public Queue walletConfirmedQueue() {
        return QueueBuilder.durable(WalletMqConstants.QUEUE_WALLET_CONFIRMED).build();
    }

    @Bean
    public Binding walletLedgerBinding(Queue walletLedgerQueue, TopicExchange walletTopicExchange) {
        return BindingBuilder.bind(walletLedgerQueue)
                .to(walletTopicExchange).with(WalletMqConstants.ROUTING_LEDGER);
    }

    @Bean
    public Binding walletFreezeBinding(Queue walletFreezeQueue, TopicExchange walletTopicExchange) {
        return BindingBuilder.bind(walletFreezeQueue)
                .to(walletTopicExchange).with(WalletMqConstants.ROUTING_FREEZE);
    }

    @Bean
    public Binding walletSettlementBinding(Queue walletSettlementQueue, TopicExchange walletTopicExchange) {
        return BindingBuilder.bind(walletSettlementQueue)
                .to(walletTopicExchange).with(WalletMqConstants.ROUTING_SETTLEMENT);
    }

    @Bean
    public Binding walletCompensateBinding(Queue walletCompensateQueue, TopicExchange walletTopicExchange) {
        return BindingBuilder.bind(walletCompensateQueue)
                .to(walletTopicExchange).with(WalletMqConstants.ROUTING_COMPENSATE);
    }

    @Bean
    public Binding walletConfirmedBinding(Queue walletConfirmedQueue, TopicExchange walletTopicExchange) {
        return BindingBuilder.bind(walletConfirmedQueue)
                .to(walletTopicExchange).with(WalletMqConstants.ROUTING_CONFIRMED);
    }
}
