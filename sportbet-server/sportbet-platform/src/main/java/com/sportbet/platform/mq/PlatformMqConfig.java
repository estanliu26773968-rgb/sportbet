package com.sportbet.platform.mq;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class PlatformMqConfig {

    public static final String EXCHANGE_PLATFORM = "platform.topic";
    public static final String ROUTING_CAMPAIGN_EVENT = "platform.campaign.event";

    @Bean
    public TopicExchange platformTopicExchange() {
        return new TopicExchange(EXCHANGE_PLATFORM, true, false);
    }

    @Bean
    public Queue campaignEventQueue() {
        return QueueBuilder.durable(CampaignEventConsumer.QUEUE_CAMPAIGN_EVENT).build();
    }

    @Bean
    public Binding campaignEventBinding(Queue campaignEventQueue, TopicExchange platformTopicExchange) {
        return BindingBuilder.bind(campaignEventQueue)
                .to(platformTopicExchange).with(ROUTING_CAMPAIGN_EVENT);
    }
}
