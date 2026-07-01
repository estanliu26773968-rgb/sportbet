package com.sportbet.slot.mq;

import com.rabbitmq.client.Channel;
import com.sportbet.slot.domain.dto.ResultCallbackDTO;
import com.sportbet.slot.service.SlotService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.math.BigDecimal;

@Slf4j
@Component
public class SlotCompensateConsumer {

    private final SlotService slotService;

    public SlotCompensateConsumer(SlotService slotService) {
        this.slotService = slotService;
    }

    @RabbitListener(queues = SlotMqConstants.QUEUE_SLOT_COMPENSATE)
    public void onMessage(SlotMessage message, Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        try {
            log.info("slot compensate task, spinNo={}", message.getSpinNo());
            if (message.getSessionId() != null && message.getSpinNo() != null) {
                ResultCallbackDTO request = new ResultCallbackDTO();
                request.setSessionId(message.getSessionId());
                request.setSpinId(message.getSpinNo());
                request.setResult(message.getGameResult() != null ? message.getGameResult() : "NORMAL");
                request.setWinAmount(message.getWinAmount() != null ? message.getWinAmount() : BigDecimal.ZERO);
                request.setTimestamp(String.valueOf(System.currentTimeMillis()));
                request.setSign("compensate-internal");
                slotService.settleSpin(request);
            }
            channel.basicAck(deliveryTag, false);
        } catch (Exception ex) {
            log.error("slot.compensate consume failed", ex);
            channel.basicNack(deliveryTag, false, false);
        }
    }
}
