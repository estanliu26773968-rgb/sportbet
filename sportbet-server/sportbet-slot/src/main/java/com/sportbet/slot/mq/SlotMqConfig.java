package com.sportbet.slot.mq;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import com.sportbet.slot.reel.mq.ReelSlotMqConstants;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SlotMqConfig {

    @Bean
    public TopicExchange slotTopicExchange() {
        return new TopicExchange(SlotMqConstants.EXCHANGE_SLOT, true, false);
    }

    @Bean
    public Queue slotSpinQueue() {
        return QueueBuilder.durable(SlotMqConstants.QUEUE_SLOT_SPIN).build();
    }

    @Bean
    public Queue slotResultQueue() {
        return QueueBuilder.durable(SlotMqConstants.QUEUE_SLOT_RESULT).build();
    }

    @Bean
    public Queue slotSettlementQueue() {
        return QueueBuilder.durable(SlotMqConstants.QUEUE_SLOT_SETTLEMENT).build();
    }

    @Bean
    public Queue slotCompensateQueue() {
        return QueueBuilder.durable(SlotMqConstants.QUEUE_SLOT_COMPENSATE).build();
    }

    @Bean
    public Queue reelSlotSpinCreatedQueue() {
        return QueueBuilder.durable(ReelSlotMqConstants.QUEUE_SLOT_SPIN_CREATED).build();
    }

    @Bean
    public Binding slotSpinBinding(Queue slotSpinQueue, TopicExchange slotTopicExchange) {
        return BindingBuilder.bind(slotSpinQueue).to(slotTopicExchange).with(SlotMqConstants.ROUTING_SPIN);
    }

    @Bean
    public Binding slotResultBinding(Queue slotResultQueue, TopicExchange slotTopicExchange) {
        return BindingBuilder.bind(slotResultQueue).to(slotTopicExchange).with(SlotMqConstants.ROUTING_RESULT);
    }

    @Bean
    public Binding slotSettlementBinding(Queue slotSettlementQueue, TopicExchange slotTopicExchange) {
        return BindingBuilder.bind(slotSettlementQueue).to(slotTopicExchange).with(SlotMqConstants.ROUTING_SETTLEMENT);
    }

    @Bean
    public Binding slotCompensateBinding(Queue slotCompensateQueue, TopicExchange slotTopicExchange) {
        return BindingBuilder.bind(slotCompensateQueue).to(slotTopicExchange).with(SlotMqConstants.ROUTING_COMPENSATE);
    }

    @Bean
    public Binding reelSlotSpinCreatedBinding(Queue reelSlotSpinCreatedQueue, TopicExchange slotTopicExchange) {
        return BindingBuilder.bind(reelSlotSpinCreatedQueue)
                .to(slotTopicExchange).with(ReelSlotMqConstants.ROUTING_SLOT_SPIN_CREATED);
    }
}
