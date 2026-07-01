package com.sportbet.crypto.mq;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CryptoMqConfig {

    @Bean
    public TopicExchange cryptoTopicExchange() {
        return new TopicExchange(CryptoMqConstants.EXCHANGE_CRYPTO, true, false);
    }

    @Bean
    public Queue cryptoRechargeQueue() {
        return QueueBuilder.durable(CryptoMqConstants.QUEUE_CRYPTO_RECHARGE).build();
    }

    @Bean
    public Queue cryptoWithdrawQueue() {
        return QueueBuilder.durable(CryptoMqConstants.QUEUE_CRYPTO_WITHDRAW).build();
    }

    @Bean
    public Queue cryptoConfirmationQueue() {
        return QueueBuilder.durable(CryptoMqConstants.QUEUE_CRYPTO_CONFIRMATION).build();
    }

    @Bean
    public Queue cryptoCompensateQueue() {
        return QueueBuilder.durable(CryptoMqConstants.QUEUE_CRYPTO_COMPENSATE).build();
    }

    @Bean
    public Binding cryptoRechargeBinding(Queue cryptoRechargeQueue, TopicExchange cryptoTopicExchange) {
        return BindingBuilder.bind(cryptoRechargeQueue)
                .to(cryptoTopicExchange).with(CryptoMqConstants.ROUTING_RECHARGE);
    }

    @Bean
    public Binding cryptoWithdrawBinding(Queue cryptoWithdrawQueue, TopicExchange cryptoTopicExchange) {
        return BindingBuilder.bind(cryptoWithdrawQueue)
                .to(cryptoTopicExchange).with(CryptoMqConstants.ROUTING_WITHDRAW);
    }

    @Bean
    public Binding cryptoConfirmationBinding(Queue cryptoConfirmationQueue, TopicExchange cryptoTopicExchange) {
        return BindingBuilder.bind(cryptoConfirmationQueue)
                .to(cryptoTopicExchange).with(CryptoMqConstants.ROUTING_CONFIRMATION);
    }

    @Bean
    public Binding cryptoCompensateBinding(Queue cryptoCompensateQueue, TopicExchange cryptoTopicExchange) {
        return BindingBuilder.bind(cryptoCompensateQueue)
                .to(cryptoTopicExchange).with(CryptoMqConstants.ROUTING_COMPENSATE);
    }
}
