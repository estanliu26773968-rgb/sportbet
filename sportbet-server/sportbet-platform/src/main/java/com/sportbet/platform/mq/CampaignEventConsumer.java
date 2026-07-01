package com.sportbet.platform.mq;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.Channel;
import com.sportbet.common.mq.MqIdempotentService;
import com.sportbet.platform.campaign.domain.dto.CampaignTriggerDTO;
import com.sportbet.platform.campaign.service.CampaignEngineService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Map;

@Slf4j
@Component
public class CampaignEventConsumer {

    public static final String QUEUE_CAMPAIGN_EVENT = "platform.campaign.event";

    private final CampaignEngineService campaignEngineService;
    private final MqIdempotentService idempotentService;
    private final ObjectMapper objectMapper;

    public CampaignEventConsumer(CampaignEngineService campaignEngineService,
                                 MqIdempotentService idempotentService, ObjectMapper objectMapper) {
        this.campaignEngineService = campaignEngineService;
        this.idempotentService = idempotentService;
        this.objectMapper = objectMapper;
    }

    @RabbitListener(queues = QUEUE_CAMPAIGN_EVENT)
    public void onMessage(Map<String, Object> payload, Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        String msgId = String.valueOf(payload.getOrDefault("messageId", payload.get("bizOrderNo")));
        if (!idempotentService.tryConsume(msgId, QUEUE_CAMPAIGN_EVENT, "campaign-event")) {
            channel.basicAck(deliveryTag, false);
            return;
        }
        try {
            CampaignTriggerDTO trigger = objectMapper.convertValue(payload, CampaignTriggerDTO.class);
            campaignEngineService.evaluateAndExecute(trigger);
            channel.basicAck(deliveryTag, false);
        } catch (Exception ex) {
            log.error("Campaign event consume failed", ex);
            idempotentService.markFailed(msgId, QUEUE_CAMPAIGN_EVENT, ex.getMessage());
            channel.basicNack(deliveryTag, false, false);
        }
    }
}
