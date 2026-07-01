package com.sportbet.common.config;

import com.sportbet.common.constant.MqConstants;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMqConfig {

    @Bean
    public MessageConverter jacksonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public TopicExchange paymentExchange() {
        return new TopicExchange(MqConstants.EXCHANGE_PAYMENT, true, false);
    }

    @Bean
    public TopicExchange bettingExchange() {
        return new TopicExchange(MqConstants.EXCHANGE_BETTING, true, false);
    }

    @Bean
    public TopicExchange casinoExchange() {
        return new TopicExchange(MqConstants.EXCHANGE_CASINO, true, false);
    }

    @Bean
    public TopicExchange slotExchange() {
        return new TopicExchange(MqConstants.EXCHANGE_SLOT, true, false);
    }

    @Bean
    public TopicExchange notifyExchange() {
        return new TopicExchange(MqConstants.EXCHANGE_NOTIFY, true, false);
    }
}
