package com.sportbet.payment.mq;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class PaymentMqConfig {

    @Bean
    public TopicExchange paymentTopicExchange() {
        return new TopicExchange(PaymentMqConstants.EXCHANGE_PAYMENT, true, false);
    }

    @Bean
    public Queue paymentCallbackQueue() {
        return QueueBuilder.durable(PaymentMqConstants.QUEUE_PAYMENT_CALLBACK).build();
    }

    @Bean
    public Queue paymentSuccessQueue() {
        return QueueBuilder.durable(PaymentMqConstants.QUEUE_PAYMENT_SUCCESS).build();
    }

    @Bean
    public Queue paymentReconciliationQueue() {
        return QueueBuilder.durable(PaymentMqConstants.QUEUE_PAYMENT_RECONCILIATION).build();
    }

    @Bean
    public Binding paymentCallbackBinding(Queue paymentCallbackQueue, TopicExchange paymentTopicExchange) {
        return BindingBuilder.bind(paymentCallbackQueue)
                .to(paymentTopicExchange).with(PaymentMqConstants.ROUTING_CALLBACK);
    }

    @Bean
    public Binding paymentSuccessBinding(Queue paymentSuccessQueue, TopicExchange paymentTopicExchange) {
        return BindingBuilder.bind(paymentSuccessQueue)
                .to(paymentTopicExchange).with(PaymentMqConstants.ROUTING_SUCCESS);
    }

    @Bean
    public Binding paymentReconciliationBinding(Queue paymentReconciliationQueue,
                                                TopicExchange paymentTopicExchange) {
        return BindingBuilder.bind(paymentReconciliationQueue)
                .to(paymentTopicExchange).with(PaymentMqConstants.ROUTING_RECONCILIATION);
    }
}
