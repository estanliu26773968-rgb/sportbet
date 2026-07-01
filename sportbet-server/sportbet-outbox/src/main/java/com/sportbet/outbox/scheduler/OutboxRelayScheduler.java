package com.sportbet.outbox.scheduler;

import com.sportbet.outbox.service.OutboxService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class OutboxRelayScheduler {

    private final OutboxService outboxService;

    public OutboxRelayScheduler(OutboxService outboxService) {
        this.outboxService = outboxService;
    }

    @Scheduled(fixedRate = 2000)
    public void relay() {
        try {
            outboxService.relayPendingEvents();
        } catch (Exception ex) {
            log.error("Outbox relay scheduler error", ex);
        }
    }
}
