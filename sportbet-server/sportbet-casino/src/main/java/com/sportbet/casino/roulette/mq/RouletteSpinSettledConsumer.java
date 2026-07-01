package com.sportbet.casino.roulette.mq;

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
public class RouletteSpinSettledConsumer {

    private final MqIdempotentService idempotentService;
    private final SnowflakeIdGenerator snowflakeIdGenerator;

    public RouletteSpinSettledConsumer(MqIdempotentService idempotentService,
                                         SnowflakeIdGenerator snowflakeIdGenerator) {
        this.idempotentService = idempotentService;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
    }

    @RabbitListener(queues = RouletteMqConstants.QUEUE_SPIN_SETTLED)
    public void onMessage(RouletteMessage message, Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        String msgId = message.getOrderNo() != null ? message.getOrderNo() + ":settled"
                : String.valueOf(snowflakeIdGenerator.nextId());
        if (!idempotentService.tryConsume(msgId, RouletteMqConstants.QUEUE_SPIN_SETTLED, "roulette-spin-settled")) {
            channel.basicAck(deliveryTag, false);
            return;
        }
        try {
            log.info("roulette.spin.settled orderNo={} userId={} payout={} settleStatus={}",
                    message.getOrderNo(), message.getUserId(), message.getTotalPayout(), message.getSettleStatus());
            channel.basicAck(deliveryTag, false);
        } catch (Exception ex) {
            log.error("roulette.spin.settled consumer failed, orderNo={}", message.getOrderNo(), ex);
            idempotentService.markFailed(msgId, RouletteMqConstants.QUEUE_SPIN_SETTLED, ex.getMessage());
            channel.basicNack(deliveryTag, false, false);
        }
    }
}
