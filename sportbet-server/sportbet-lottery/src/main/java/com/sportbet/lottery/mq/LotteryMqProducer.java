package com.sportbet.lottery.mq;

import com.sportbet.common.util.SnowflakeIdGenerator;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class LotteryMqProducer {

    private final RabbitTemplate rabbitTemplate;
    private final SnowflakeIdGenerator snowflakeIdGenerator;

    public LotteryMqProducer(RabbitTemplate rabbitTemplate, SnowflakeIdGenerator snowflakeIdGenerator) {
        this.rabbitTemplate = rabbitTemplate;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
    }

    public void publishBet(String orderNo, Long userId, String issueNo) {
        LotteryMessage message = LotteryMessage.builder()
                .messageId(String.valueOf(snowflakeIdGenerator.nextId()))
                .orderNo(orderNo)
                .userId(userId)
                .issueNo(issueNo)
                .lotteryType("SSQ")
                .build();
        rabbitTemplate.convertAndSend(LotteryMqConstants.EXCHANGE_LOTTERY, LotteryMqConstants.ROUTING_BET, message);
    }

    public void publishResult(String issueNo, String drawNumbers, String callbackId) {
        LotteryMessage message = LotteryMessage.builder()
                .messageId(String.valueOf(snowflakeIdGenerator.nextId()))
                .issueNo(issueNo)
                .drawNumbers(drawNumbers)
                .callbackId(callbackId)
                .lotteryType("SSQ")
                .build();
        rabbitTemplate.convertAndSend(LotteryMqConstants.EXCHANGE_LOTTERY, LotteryMqConstants.ROUTING_RESULT, message);
    }

    public void publishSettlement(String issueNo, String callbackId) {
        LotteryMessage message = LotteryMessage.builder()
                .messageId(String.valueOf(snowflakeIdGenerator.nextId()))
                .issueNo(issueNo)
                .callbackId(callbackId)
                .lotteryType("SSQ")
                .build();
        rabbitTemplate.convertAndSend(LotteryMqConstants.EXCHANGE_LOTTERY, LotteryMqConstants.ROUTING_SETTLEMENT, message);
    }

    public void publishChase(String chaseNo, String issueNo) {
        LotteryMessage message = LotteryMessage.builder()
                .messageId(String.valueOf(snowflakeIdGenerator.nextId()))
                .chaseNo(chaseNo)
                .issueNo(issueNo)
                .lotteryType("SSQ")
                .build();
        rabbitTemplate.convertAndSend(LotteryMqConstants.EXCHANGE_LOTTERY, LotteryMqConstants.ROUTING_CHASE, message);
    }
}
