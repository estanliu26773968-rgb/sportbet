package com.sportbet.activity.mq;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ActivityMqConfig {

    @Bean
    public TopicExchange activityTopicExchange() {
        return new TopicExchange(ActivityMqConstants.EXCHANGE_ACTIVITY, true, false);
    }

    @Bean
    public Queue activitySignupQueue() {
        return QueueBuilder.durable(ActivityMqConstants.QUEUE_ACTIVITY_SIGNUP).build();
    }

    @Bean
    public Queue activityRewardQueue() {
        return QueueBuilder.durable(ActivityMqConstants.QUEUE_ACTIVITY_REWARD).build();
    }

    @Bean
    public Queue activityTurnoverQueue() {
        return QueueBuilder.durable(ActivityMqConstants.QUEUE_ACTIVITY_TURNOVER).build();
    }

    @Bean
    public Queue activityCompensateQueue() {
        return QueueBuilder.durable(ActivityMqConstants.QUEUE_ACTIVITY_COMPENSATE).build();
    }

    @Bean
    public Binding activitySignupBinding(Queue activitySignupQueue, TopicExchange activityTopicExchange) {
        return BindingBuilder.bind(activitySignupQueue).to(activityTopicExchange).with(ActivityMqConstants.ROUTING_SIGNUP);
    }

    @Bean
    public Binding activityRewardBinding(Queue activityRewardQueue, TopicExchange activityTopicExchange) {
        return BindingBuilder.bind(activityRewardQueue).to(activityTopicExchange).with(ActivityMqConstants.ROUTING_REWARD);
    }

    @Bean
    public Binding activityTurnoverBinding(Queue activityTurnoverQueue, TopicExchange activityTopicExchange) {
        return BindingBuilder.bind(activityTurnoverQueue).to(activityTopicExchange).with(ActivityMqConstants.ROUTING_TURNOVER);
    }

    @Bean
    public Binding activityCompensateBinding(Queue activityCompensateQueue, TopicExchange activityTopicExchange) {
        return BindingBuilder.bind(activityCompensateQueue).to(activityTopicExchange).with(ActivityMqConstants.ROUTING_COMPENSATE);
    }
}
