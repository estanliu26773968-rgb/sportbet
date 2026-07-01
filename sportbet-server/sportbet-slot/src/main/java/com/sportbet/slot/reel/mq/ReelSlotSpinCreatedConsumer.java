package com.sportbet.slot.reel.mq;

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
public class ReelSlotSpinCreatedConsumer {

    private final MqIdempotentService idempotentService;
    private final SnowflakeIdGenerator snowflakeIdGenerator;

    public ReelSlotSpinCreatedConsumer(MqIdempotentService idempotentService,
                                       SnowflakeIdGenerator snowflakeIdGenerator) {
        this.idempotentService = idempotentService;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
    }

    @RabbitListener(queues = ReelSlotMqConstants.QUEUE_SLOT_SPIN_CREATED)
    public void onMessage(ReelSlotMessage message, Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        String msgId = message.getOrderNo() != null ? message.getOrderNo() : String.valueOf(snowflakeIdGenerator.nextId());
        if (!idempotentService.tryConsume(msgId, ReelSlotMqConstants.QUEUE_SLOT_SPIN_CREATED, "slot-spin-created")) {
            channel.basicAck(deliveryTag, false);
            return;
        }
        try {
            log.info("slot.spin.created orderNo={} userId={} winAmount={} settleStatus={}",
                    message.getOrderNo(), message.getUserId(), message.getWinAmount(), message.getSettleStatus());
            channel.basicAck(deliveryTag, false);
        } catch (Exception ex) {
            log.error("slot.spin.created consumer failed, orderNo={}", message.getOrderNo(), ex);
            idempotentService.markFailed(msgId, ReelSlotMqConstants.QUEUE_SLOT_SPIN_CREATED, ex.getMessage());
            channel.basicNack(deliveryTag, false, false);
        }
    }
}
