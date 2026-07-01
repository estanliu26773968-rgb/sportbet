package com.sportbet.common.mq;

import com.sportbet.common.constant.MqConstants;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MqDlqConfig {

    public static final String DLQ_SUFFIX = ".dlq";
    public static final String DLX = "sportbet.dlx";

    @Bean
    public TopicExchange deadLetterExchange() {
        return new TopicExchange(DLX, true, false);
    }

    @Bean
    public TopicExchange walletExchange() {
        return new TopicExchange(MqConstants.EXCHANGE_WALLET, true, false);
    }

    @Bean
    public TopicExchange riskExchange() {
        return new TopicExchange(MqConstants.EXCHANGE_RISK, true, false);
    }

    @Bean
    public Queue walletDebitDlq() {
        return QueueBuilder.durable(MqConstants.QUEUE_WALLET_DEBIT + DLQ_SUFFIX).build();
    }

    @Bean
    public Binding walletDebitDlqBinding() {
        return BindingBuilder.bind(walletDebitDlq()).to(deadLetterExchange()).with(MqConstants.QUEUE_WALLET_DEBIT + DLQ_SUFFIX);
    }

    @Bean
    public Queue bettingSettleDlq() {
        return QueueBuilder.durable(MqConstants.QUEUE_BETTING_SETTLE + DLQ_SUFFIX).build();
    }

    @Bean
    public Binding bettingSettleDlqBinding() {
        return BindingBuilder.bind(bettingSettleDlq()).to(deadLetterExchange()).with(MqConstants.QUEUE_BETTING_SETTLE + DLQ_SUFFIX);
    }
}
