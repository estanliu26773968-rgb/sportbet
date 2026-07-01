package com.sportbet.sportsbook.parlay.mq;

import com.sportbet.sportsbook.mq.SportsbookMqConstants;
import com.sportbet.wallet.mq.WalletMqConstants;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ParlayMqConfig {

    @Bean
    public Queue parlayBetPlacedQueue() {
        return QueueBuilder.durable(ParlayMqConstants.QUEUE_PARLAY_BET_PLACED)
                .withArgument("x-dead-letter-exchange", SportsbookMqConstants.EXCHANGE_SPORTSBOOK)
                .withArgument("x-dead-letter-routing-key", SportsbookMqConstants.ROUTING_COMPENSATE)
                .build();
    }

    @Bean
    public Queue parlayWalletConfirmQueue() {
        return QueueBuilder.durable(ParlayMqConstants.QUEUE_PARLAY_WALLET_CONFIRM).build();
    }

    @Bean
    public Binding parlayBetPlacedBinding(Queue parlayBetPlacedQueue, TopicExchange sportsbookTopicExchange) {
        return BindingBuilder.bind(parlayBetPlacedQueue)
                .to(sportsbookTopicExchange).with(ParlayMqConstants.ROUTING_PARLAY_BET_PLACED);
    }

    @Bean
    public Binding parlayWalletConfirmBinding(Queue parlayWalletConfirmQueue, TopicExchange walletTopicExchange) {
        return BindingBuilder.bind(parlayWalletConfirmQueue)
                .to(walletTopicExchange).with(WalletMqConstants.ROUTING_CONFIRMED);
    }

    @Bean
    public Queue parlaySettlementQueue() {
        return QueueBuilder.durable(ParlayMqConstants.QUEUE_PARLAY_SETTLEMENT)
                .withArgument("x-dead-letter-exchange", SportsbookMqConstants.EXCHANGE_SPORTSBOOK)
                .withArgument("x-dead-letter-routing-key", SportsbookMqConstants.ROUTING_COMPENSATE)
                .build();
    }

    @Bean
    public Binding parlaySettlementBinding(Queue parlaySettlementQueue, TopicExchange sportsbookTopicExchange) {
        return BindingBuilder.bind(parlaySettlementQueue)
                .to(sportsbookTopicExchange).with(ParlayMqConstants.ROUTING_PARLAY_SETTLEMENT);
    }
}
