package com.sportbet.activity.mq;

import com.sportbet.common.util.SnowflakeIdGenerator;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class ActivityMqProducer {

    private final RabbitTemplate rabbitTemplate;
    private final SnowflakeIdGenerator snowflakeIdGenerator;

    public ActivityMqProducer(RabbitTemplate rabbitTemplate, SnowflakeIdGenerator snowflakeIdGenerator) {
        this.rabbitTemplate = rabbitTemplate;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
    }

    public void publishSignup(Long userId, Long activityId, String activityCode) {
        ActivityMessage message = ActivityMessage.builder()
                .messageId(String.valueOf(snowflakeIdGenerator.nextId()))
                .eventType("SIGNUP")
                .userId(userId)
                .activityId(activityId)
                .activityCode(activityCode)
                .build();
        rabbitTemplate.convertAndSend(ActivityMqConstants.EXCHANGE_ACTIVITY,
                ActivityMqConstants.ROUTING_SIGNUP, message);
    }

    public void publishReward(String rewardNo, Long userId, Long activityId) {
        ActivityMessage message = ActivityMessage.builder()
                .messageId(String.valueOf(snowflakeIdGenerator.nextId()))
                .eventType("REWARD")
                .rewardNo(rewardNo)
                .userId(userId)
                .activityId(activityId)
                .build();
        rabbitTemplate.convertAndSend(ActivityMqConstants.EXCHANGE_ACTIVITY,
                ActivityMqConstants.ROUTING_REWARD, message);
    }

    public void publishTurnover(Long userId, String sourceType, BigDecimal amount, String bizRef) {
        ActivityMessage message = ActivityMessage.builder()
                .messageId(String.valueOf(snowflakeIdGenerator.nextId()))
                .eventType("TURNOVER")
                .userId(userId)
                .sourceType(sourceType)
                .amount(amount)
                .bizRef(bizRef)
                .build();
        rabbitTemplate.convertAndSend(ActivityMqConstants.EXCHANGE_ACTIVITY,
                ActivityMqConstants.ROUTING_TURNOVER, message);
    }

    public void publishCompensate(String rewardNo) {
        ActivityMessage message = ActivityMessage.builder()
                .messageId(String.valueOf(snowflakeIdGenerator.nextId()))
                .eventType("COMPENSATE")
                .rewardNo(rewardNo)
                .build();
        rabbitTemplate.convertAndSend(ActivityMqConstants.EXCHANGE_ACTIVITY,
                ActivityMqConstants.ROUTING_COMPENSATE, message);
    }
}
