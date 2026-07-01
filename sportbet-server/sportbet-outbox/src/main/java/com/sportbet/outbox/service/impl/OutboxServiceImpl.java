package com.sportbet.outbox.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.outbox.domain.entity.EventOutboxEntity;
import com.sportbet.outbox.domain.enums.OutboxEventType;
import com.sportbet.outbox.mapper.EventOutboxMapper;
import com.sportbet.outbox.service.OutboxService;
import com.sportbet.wallet.domain.dto.LedgerCommand;
import com.sportbet.wallet.mq.WalletLedgerMessage;
import com.sportbet.wallet.mq.WalletMqProducer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
public class OutboxServiceImpl implements OutboxService {

    private static final int BATCH_SIZE = 100;
    private static final int MAX_RETRY = 5;

    private final EventOutboxMapper outboxMapper;
    private final WalletMqProducer walletMqProducer;
    private final ObjectMapper objectMapper;
    private final SnowflakeIdGenerator snowflakeIdGenerator;

    public OutboxServiceImpl(EventOutboxMapper outboxMapper, WalletMqProducer walletMqProducer,
                             ObjectMapper objectMapper, SnowflakeIdGenerator snowflakeIdGenerator) {
        this.outboxMapper = outboxMapper;
        this.walletMqProducer = walletMqProducer;
        this.objectMapper = objectMapper;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
    }

    @Override
    @Transactional
    public void save(String aggregateType, String aggregateId, OutboxEventType eventType,
                     String payloadJson, String traceId) {
        EventOutboxEntity entity = new EventOutboxEntity();
        entity.setId(snowflakeIdGenerator.nextId());
        entity.setAggregateType(aggregateType);
        entity.setAggregateId(aggregateId);
        entity.setEventType(eventType.name());
        entity.setPayloadJson(payloadJson);
        entity.setTraceId(traceId != null ? traceId : "");
        entity.setStatus("PENDING");
        entity.setRetryCount(0);
        entity.setCreateTime(LocalDateTime.now());
        entity.setUpdateTime(LocalDateTime.now());
        outboxMapper.insert(entity);
    }

    @Override
    public void relayPendingEvents() {
        List<EventOutboxEntity> pending = outboxMapper.selectList(
                new LambdaQueryWrapper<EventOutboxEntity>()
                        .eq(EventOutboxEntity::getStatus, "PENDING")
                        .lt(EventOutboxEntity::getRetryCount, MAX_RETRY)
                        .orderByAsc(EventOutboxEntity::getCreateTime)
                        .last("LIMIT " + BATCH_SIZE));
        for (EventOutboxEntity event : pending) {
            try {
                dispatch(event);
                event.setStatus("PUBLISHED");
                event.setPublishedAt(LocalDateTime.now());
            } catch (Exception ex) {
                event.setRetryCount(event.getRetryCount() + 1);
                if (event.getRetryCount() >= MAX_RETRY) {
                    event.setStatus("FAILED");
                }
                log.error("Outbox relay failed id={}", event.getId(), ex);
            }
            event.setUpdateTime(LocalDateTime.now());
            outboxMapper.updateById(event);
        }
    }

    private void dispatch(EventOutboxEntity event) throws Exception {
        OutboxEventType type = OutboxEventType.valueOf(event.getEventType());
        if (type == OutboxEventType.WALLET_FREEZE || type == OutboxEventType.WALLET_UNFREEZE
                || type == OutboxEventType.WALLET_SETTLE) {
            WalletLedgerMessage msg = objectMapper.readValue(event.getPayloadJson(), WalletLedgerMessage.class);
            if (msg.getMessageId() == null) {
                msg.setMessageId(String.valueOf(event.getId()));
            }
            if (type == OutboxEventType.WALLET_SETTLE) {
                walletMqProducer.publishSettlement(msg);
            } else {
                walletMqProducer.publishFreeze(msg);
            }
        } else if (type == OutboxEventType.PAYMENT_SUCCESS) {
            log.info("payment success outbox relayed, aggregateId={}", event.getAggregateId());
        }
    }
}
