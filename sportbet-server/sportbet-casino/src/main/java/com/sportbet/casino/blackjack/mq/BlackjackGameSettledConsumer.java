package com.sportbet.casino.blackjack.mq;

import com.rabbitmq.client.Channel;
import com.sportbet.common.mq.MqIdempotentService;
import com.sportbet.common.util.SnowflakeIdGenerator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Slf4j
@Component
public class BlackjackGameSettledConsumer {

    private final MqIdempotentService idempotentService;
    private final SnowflakeIdGenerator snowflakeIdGenerator;

    public BlackjackGameSettledConsumer(MqIdempotentService idempotentService,
                                        SnowflakeIdGenerator snowflakeIdGenerator) {
        this.idempotentService = idempotentService;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
    }

    @RabbitListener(queues = BlackjackMqConstants.QUEUE_GAME_SETTLED)
    public void onMessage(BlackjackMessage message, Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        String msgId = message.getOrderNo() != null ? message.getOrderNo() + ":settled"
                : String.valueOf(snowflakeIdGenerator.nextId());
        if (!idempotentService.tryConsume(msgId, BlackjackMqConstants.QUEUE_GAME_SETTLED, "blackjack-game-settled")) {
            channel.basicAck(deliveryTag, false);
            return;
        }
        try {
            log.info("blackjack.game.settled orderNo={} userId={} payout={} settleStatus={}",
                    message.getOrderNo(), message.getUserId(), message.getPayoutAmount(), message.getSettleStatus());
            channel.basicAck(deliveryTag, false);
        } catch (Exception ex) {
            log.error("blackjack.game.settled consumer failed, orderNo={}", message.getOrderNo(), ex);
            idempotentService.markFailed(msgId, BlackjackMqConstants.QUEUE_GAME_SETTLED, ex.getMessage());
            channel.basicNack(deliveryTag, false, false);
        }
    }
}
