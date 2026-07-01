package com.sportbet.outbox.service;

import com.sportbet.outbox.domain.enums.OutboxEventType;

public interface OutboxService {

    void save(String aggregateType, String aggregateId, OutboxEventType eventType,
              String payloadJson, String traceId);

    void relayPendingEvents();
}
