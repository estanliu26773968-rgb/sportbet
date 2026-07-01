package com.sportbet.casino.roulette.mq;

import com.sportbet.wallet.mq.WalletMqConstants;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RouletteMqConfig {

    @Bean
    public TopicExchange rouletteTopicExchange() {
        return new TopicExchange(RouletteMqConstants.EXCHANGE_ROULETTE, true, false);
    }

    @Bean
    public Queue rouletteSpinCreatedQueue() {
        return QueueBuilder.durable(RouletteMqConstants.QUEUE_SPIN_CREATED).build();
    }

    @Bean
    public Queue rouletteSpinSettledQueue() {
        return QueueBuilder.durable(RouletteMqConstants.QUEUE_SPIN_SETTLED).build();
    }

    @Bean
    public Queue rouletteWalletConfirmQueue() {
        return QueueBuilder.durable(RouletteMqConstants.QUEUE_WALLET_CONFIRM).build();
    }

    @Bean
    public Binding rouletteSpinCreatedBinding(Queue rouletteSpinCreatedQueue, TopicExchange rouletteTopicExchange) {
        return BindingBuilder.bind(rouletteSpinCreatedQueue)
                .to(rouletteTopicExchange).with(RouletteMqConstants.ROUTING_SPIN_CREATED);
    }

    @Bean
    public Binding rouletteSpinSettledBinding(Queue rouletteSpinSettledQueue, TopicExchange rouletteTopicExchange) {
        return BindingBuilder.bind(rouletteSpinSettledQueue)
                .to(rouletteTopicExchange).with(RouletteMqConstants.ROUTING_SPIN_SETTLED);
    }

    @Bean
    public Binding rouletteWalletConfirmBinding(Queue rouletteWalletConfirmQueue,
                                                TopicExchange walletTopicExchange) {
        return BindingBuilder.bind(rouletteWalletConfirmQueue)
                .to(walletTopicExchange).with(WalletMqConstants.ROUTING_CONFIRMED);
    }
}
